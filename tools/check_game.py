"""Verify a completed disposable profile against its expected JAR and assertion count."""
import os
import hashlib
import re
import sys
from pathlib import Path

def digest(file):
    return hashlib.sha256(file.read_bytes()).hexdigest()

def verify(profile, expected, jar):
    root = Path(profile)
    log = root / ('console-new' if root.name == 'blendnova' else 'console')
    installed = root / 'mods' / 'nfi.jar'
    if digest(installed) != digest(jar) or log.stat().st_mtime < installed.stat().st_mtime:
        raise ValueError('Mismatched build or stale log: ' + profile)
    text = log.read_text('utf8', errors='replace')
    checks = re.findall(r'CHECK (?:OK|FAIL|FATAL|DONE).*', text)
    errors = [s for s in checks if not s.startswith('CHECK OK ')]
    if errors not in (['CHECK DONE'], ['CHECK DONE failures=0']) or len(checks) != expected + 1:
        raise ValueError((profile, len(checks), errors))
    hooks = re.findall(r'Click guard installed on ([\w.$]+) \((\d+)\)', text)
    if not hooks or re.search('Click guard skipped|no matched hooks|VerifyError', text):
        raise ValueError('Check hook errors in ' + str(log))
    if '[NFI] NFI hooks |' in text:
        report = root / 'logs' / 'nfi-hooks.log'
        lines = report.read_text('utf8').splitlines()
        if report.stat().st_mtime < installed.stat().st_mtime or 'failed=0 coreDegraded=false' not in lines[0]:
            raise ValueError('Failed or outdated hook status in ' + str(report))
        applied = {}
        for row in lines[1:]:
            parts = row.split()
            if parts[2] in ('ABSENT','PENDING'):
                continue
            done,total = parts[3].split('/')
            if parts[2] != 'APPLIED' or done != total:
                raise ValueError(row)
            applied[parts[1]] = done
        if applied != dict(hooks) or len(lines)!=42 or re.search(r'\[NFI\] (WARN|ERROR) ',text):
            raise ValueError('Hook report differs from runtime log: ' + str(report))
    return checks, dict(hooks)

if __name__ == '__main__':
    jar = Path(os.environ.get('NFI_TEST_JAR','nfi.jar'))
    lines = ['JAR SHA-256 ' + digest(jar)]
    for profile, count in zip(('blendf2','blendnova','blendlegacy'), map(int,sys.argv[2:]), strict=True):
        checks, hooks = verify(profile, count, jar)
        lines.extend(['', profile, *checks, *[f'{name} ({n})' for name,n in sorted(hooks.items())]])
        print(profile,count,len(hooks))
    Path(sys.argv[1]).write_text('\n'.join(lines)+'\n', encoding='utf8')
