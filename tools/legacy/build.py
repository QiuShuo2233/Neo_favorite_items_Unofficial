"""Offline emergency build. Use the Gradle build first to populate .nfi-cache."""
import hashlib
import os
from pathlib import Path
import subprocess
import tempfile

root = Path(__file__).resolve().parents[2]
os.chdir(root)
if not subprocess.check_output(['java','-version'], stderr=subprocess.STDOUT).splitlines()[0].split(b'"')[1].startswith(b'1.8.'):
    raise SystemExit('Select JDK 8 in PATH')
files = {'api': [], 'mapper': [], 'game': []}
for line in Path('gradle/inputs.lock').read_text('utf8').splitlines():
    scope, sha, url = line.split()
    if scope not in files:
        continue
    path = Path('.nfi-cache') / url.rsplit('/', 1)[1]
    if not path.is_file() or hashlib.sha256(path.read_bytes()).hexdigest() != sha:
        raise SystemExit('Missing or changed input: ' + path.name)
    files[scope].append(str(path.resolve()))

def run(*args):
    subprocess.run(list(map(str, args)), check=True)

def compile_to(dest, cp, sources):
    dest.mkdir()
    run('javac', '-proc:none', '-encoding', 'UTF-8', '-g:source,lines',
        '-cp', os.pathsep.join(cp), '-d', dest, *sorted(sources))

def game(prefix):
    return next(f for f in files['game'] if Path(f).name.startswith(prefix))

out = root / 'build' / 'emergency'
out.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory(dir=out) as tmp:
    base = Path(tmp)
    helper, classes, runtime = (base / name for name in ['mapper', 'classes', 'runtime'])
    api, index = base / 'api.jar', base / 'index.jar'
    compile_to(helper, files['mapper'], Path('src/mapper/java').glob('*.java'))
    def map_classes(mode, *args):
        cp = os.pathsep.join([str(helper), *files['mapper']])
        run('java', '-cp', cp, 'LegacyMappings', mode, game('forge-'), game('mcp_'), *args)
    map_classes('api', game('client.'), api, index)
    compile_to(classes, [str(api), *files['api']], Path('src/main/java').rglob('*.java'))
    map_classes('reobf', index, classes, runtime)
    run('jar', 'cfm', out / 'nfi.jar', 'manifest.mf', '-C', runtime, '.', '-C', 'src/main/resources', '.')
print('Emergency JAR:', out / 'nfi.jar')
