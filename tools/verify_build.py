"""Compare a candidate NFI JAR with an independent clean build. Ignore ZIP timestamps."""
import argparse
from collections import Counter
import hashlib
from pathlib import Path
from zipfile import ZipFile

def contents(path):
    with ZipFile(path) as jar:
        names = Counter(jar.namelist())
        duplicates = sorted(name for name, count in names.items() if count != 1)
        if duplicates:
            raise ValueError(f'{path} has duplicate entries {duplicates}')
        return {name: jar.read(name) for name in names}

def verify(candidate, clean):
    before = contents(candidate)
    after = contents(clean)
    extra = sorted(before.keys() - after.keys())
    missing = sorted(after.keys() - before.keys())
    different = sorted(name for name in before.keys() & after.keys() if before[name] != after[name])
    if extra or missing or different:
        raise ValueError(f'extra={extra}, missing={missing}, changed={different}')
    classes = [name for name in before if name.endswith('.class')]
    if not classes or 'mcmod.info' not in before or 'META-INF/MANIFEST.MF' not in before:
        raise ValueError('Incomplete NFI artifact')
    for name in classes:
        data = before[name]
        if data[:4] != bytes.fromhex('cafebabe') or int.from_bytes(data[6:8], 'big') != 52:
            raise ValueError(f'Expected Java 8 class file for {name}')
        if not name.startswith('mycraft/yuyears/neofavoriteitems/'):
            raise ValueError(f'Unexpected external class {name}')
    return len(before), len(classes)

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('candidate', type=Path)
    parser.add_argument('clean', type=Path)
    args = parser.parse_args()
    if args.candidate.samefile(args.clean):
        parser.error('Supply a separate, clean build')
    entries, classes = verify(args.candidate, args.clean)
    print(f'PASS {entries} entries, {classes} Java 8 classes')
    print('Candidate SHA-256', hashlib.sha256(args.candidate.read_bytes()).hexdigest())
