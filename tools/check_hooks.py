"""Run ASM fixture checks on the selected mod JARs, without installing them."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import tempfile

def main():
    args = argparse.ArgumentParser()
    args.add_argument('java_cp', help='ASM 9 (core, tree, analysis) followed by LaunchWrapper')
    args.add_argument('archives', nargs='+', type=Path, help='Optional integration JARs covering all adapters')
    args.add_argument('--out', type=Path)
    options = args.parse_args()
    jar = Path(os.environ.get('NFI_TEST_JAR','nfi.jar'))
    jars = [Path(os.environ.get('NFI_HOOK_FIXTURES','hook-fixtures.jar')), *options.archives]
    if not all(p.is_file() for p in [jar, *jars]):
        raise SystemExit('Missing input JAR. See BUILD.md and tools/legacy/fixtures.py')
    with tempfile.TemporaryDirectory(dir='.') as dest:
        cp = os.pathsep.join([dest, str(jar), options.java_cp])
        subprocess.run(['javac', '--release', '8', '-proc:none', '-Xlint:-options', '-cp', cp,
                        '-d', dest, 'tests/HookCheck.java'], check=True)
        proc = subprocess.run(['java', '-cp', cp, 'mycraft.yuyears.neofavoriteitems.bootstrap.HookCheck',
                               *jars], stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        log = proc.stdout.decode('utf8', 'replace')
        if proc.returncode or 'PASS hook checks' not in log:
            raise SystemExit(log[-1600:])
        print(log[log.index('COVERAGE'):].strip())
        if options.out:
            header = ['JAR SHA-256 ' + hashlib.sha256(jar.read_bytes()).hexdigest(),
                      'ASM BasicVerifier. WARN and ERROR after COVERAGE are expected fault injections.',
                      *[p.name for p in jars]]
            options.out.write_text('\n'.join(header)+'\n'+log.replace('\r\n','\n'), encoding='utf8')

if __name__ == '__main__':
    main()
