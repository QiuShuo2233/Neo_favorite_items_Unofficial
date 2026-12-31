"""Verify the round-six feature matrix before writing its whitelist entry."""
from pathlib import Path
from hashlib import sha256
import json, os, re, sys

root = Path(__file__).resolve().parents[1]
profile = Path(sys.argv[1])
jar = Path(os.environ['NFI_TEST_JAR'])
digest = sha256(jar.read_bytes()).hexdigest()
state_file = root/'tests/option-checks.json'
state = json.loads(state_file.read_text('utf8'))
actions = re.search(r'sample=\{([A-Z,]+)\}', (root/'tests/OptionCheck.java').read_text('utf8'))[1].split(',')
draw, extra = actions[:10], actions[10:]
if len(set(actions))!=13 or extra!=['DROP','THROW','CRAFT']:
    raise ValueError('Unexpected round-six scenario set')
summary = ['JAR SHA-256 '+digest, 'Random '+','.join(draw), 'Targeted '+','.join(extra)]
for env,expected in [('solo',534),('remote',395),('only',395)]:
    folder = profile/env
    log = folder/'console'
    for path in [folder/'mods/nfi.jar']+([profile/'remote-server/mods/nfi.jar'] if env=='remote' else []):
        if sha256(path.read_bytes()).hexdigest()!=digest or log.stat().st_mtime<path.stat().st_mtime:
            raise ValueError('stale log or JAR mismatch')
    if env=='only' and (profile/'only-server/mods/nfi.jar').exists():
        raise ValueError('Unexpected NFI on client-only server')
    lines = re.findall(r'OPTION (.*)',log.read_text('utf8','replace'))
    passed = [line[len('PASS '+env+' '):] for line in lines if line.startswith('PASS '+env+' ')]
    if len(passed)!=expected or len(lines)!=expected+1 or lines[-1]!='DONE '+env+' failures=0':
        raise ValueError((env,len(passed),[s for s in lines if not s.startswith('PASS')][:6]))
    required = {'mode','single denied count=8','whole denied count=8','single allowed count=7','whole allowed count=0'}
    for option in actions:
        required.update('UI '+option+' '+flag for flag in ('true','false'))
        required.update('client '+flag+' '+option for flag in ('true','false'))
        required.update('one='+other+' client false '+option for other in actions)
    if required-set(passed):
        raise ValueError(required-set(passed))
    summary.extend(['',env+' PASS '+str(len(passed)),*passed])
    print(env,len(passed))
report = root/'tests/round6-options.txt'
report.write_text('\n'.join(summary)+'\n','utf8')
if '--record' in sys.argv:
    if state['pending']!=draw or set(actions)&set(state['passed']):
        raise ValueError('Sample changed or results already stored')
    state['history'].append(dict(round=6, sha256=digest, random=draw, targeted=extra,
        passed=actions, failed=[], environments=['solo','remote','only'],
        scope='GUI controls, Forge events, candidate filters and click decisions. EXTRACT enhanced. Actual container drops. See ROUND6.md.',
        evidence=report.name))
    state['passed'].extend(actions)
    state['pending']=[]
    state_file.write_text(json.dumps(state,indent=2)+'\n','utf8')
