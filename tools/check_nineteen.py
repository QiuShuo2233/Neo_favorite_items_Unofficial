"""Read only the round 19 history markers from disposable fixtures."""
import argparse,json,re
from pathlib import Path
from check_sixteen import sha,read,jarset,markers,require

def collect(src,root,jar):
    project=Path(__file__).resolve().parents[1]
    out=project/'build'/'r19-history-check'
    out.mkdir(parents=True,exist_ok=True)
    h=sha(jar)
    line='JAR SHA-256 '+h
    folders={'ae':root/'ae'/'clean-ae'/'full16-ae','soak':root/'options'/'full16-soak',
             'all':root/'all'/'full16-all','A1':root/'pair'/'full16-A1','B1':root/'pair'/'full16-B1',
             'wire':root/'wire'/'full16-wire','reset':root/'reset'/'full16-reset'}
    folders['server']=root/'pair'/'server16-test'
    original={k:v for k,v in jarset(src).items() if not k.startswith('neo_favorite_items')}
    require(len(original)==226,'reference mods')
    hooks=[line]
    for key,d in folders.items():
        require(sha(d/'mods/nfi.jar')==h,key+' NFI mismatch')
        if key not in ('wire','reset'):
            mods=jarset(d)
            if key=='server':
                require(len(mods)==200 and mods.items()<=original.items(),'server mods')
            else:
                require(mods==original,key+' mod mismatch')
        report=read(d/'logs/nfi-hooks.log').strip()
        require('failed=0 coreDegraded=false' in report.splitlines()[0],key+' hooks')
        hooks.extend(['',key,report])
    hooks+=['','Client JARs omitted on test server',*sorted(set(original)-set(jarset(folders['server'])))]
    results=[line]
    for name,count,mode in [('ae',373,None),('soak',80,'solo'),('A1',6,'A1'),('B1',6,'B1'),('wire',14,None)]:
        rows=markers(read(folders[name]/'console-new'))
        prefix='OPTION PASS '+mode+' ' if mode else 'CHECK OK '
        require(sum(x.startswith(prefix) for x in rows)==count,name+' count')
        require(not any(re.search(r'\b(FAIL|FATAL)\b',x) for x in rows),name+' failure')
        done='OPTION DONE '+mode+' failures=0' if mode else 'CHECK DONE'+(' failures=0' if name=='ae' else '')
        require(done in rows,name+' completion')
        if name=='soak':
            require(sum(x.startswith('Q input event=1') for x in rows)==3,'Q input')
            points=[tuple(map(int,re.findall(r'\d+',x))) for x in rows if x.startswith('FULLSOAK')]
            require([p[0] for p in points]==list(range(600,12001,600)),'soak duration')
            require(all(p[4]<3 and p[3]==p[0]//200 for p in points),'retention')
        results+=['',name,*rows]
    keys=json.loads(read(project/'tests'/'option-checks.json'))['passed']
    require(len(set(keys))==len(keys)==62,'option inventory')
    options=[line]
    saved={}
    for kind,log in [('edit','edit.log'),('restart','console-new')]:
        rows=markers(read(folders['all']/log))
        require('OPTION DONE solo failures=0' in rows and not any('OPTION FAIL' in x for x in rows),kind)
        values=[m.groups() for x in rows if (m:=re.fullmatch('OPTION PASS solo R17 '+kind+r' (\S+) (\S+) => (\S+)',x))]
        require(len(values)==62 and {k for k,_,_ in values}==set(keys),kind+' keys')
        for k,a,b in values:
            require(a!=b if kind=='edit' else a==b==saved[k],kind+' '+k)
            saved[k]=b
        options+=['',kind,*rows]
    rows=markers(read(folders['reset']/'console-new'))
    require("OPTION DONE solo failures=0" in rows and not any("OPTION FAIL" in x for x in rows),"reset failures")
    defaults=[m.groups() for x in rows if (m:=re.fullmatch(r"OPTION PASS solo reset (\S+) (\S+) => (\S+)",x))]
    require(len(defaults)==62 and {k for k,_,_ in defaults}==set(keys) and all(a==b for _,a,b in defaults),"reset values")
    require({x.split()[-1] for x in rows if x.startswith("OPTION PASS solo discard ")}==set("PROTECTION CLIENT_LOGIC DIAGNOSTICS SERVER_RULES RENDERING".split()),"discard")
    options+=['','reset',*rows]
    for name,rows in [('results',results),('options',options),('hooks',hooks)]:
        (out/('round19-history-'+name+'.txt')).write_text('\n'.join(rows)+'\n','utf8')
    print('PASS',h,'465 + 14, 62 edit/restart pairs, 20 samples')

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    for k in ('src','root','jar'):parser.add_argument(k,type=Path)
    collect(**vars(parser.parse_args()))
