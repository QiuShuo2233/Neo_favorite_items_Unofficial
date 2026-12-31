"""Build using existing local libraries, without redistribution of the game or its mappings."""
import shutil,argparse,lzma,os,zipfile,subprocess,tempfile
from pathlib import Path
os.chdir(Path(__file__).resolve().parents[2])
game=Path('.nfi-cache')
class Inputs:
    forge=next(game.glob('forge-*.jar'))
    client=game/'client.jar'
    asm=os.pathsep.join(str(f) for f in game.glob('asm*-9.9.1.jar'))
a=Inputs()
def run(*args):
    subprocess.run([str(arg) for arg in args],check=True)
with tempfile.TemporaryDirectory(dir='.') as t:
    root=Path(t)
    data=lzma.decompress(zipfile.ZipFile(a.forge).read('deobfuscation_data-1.12.2.lzma')).decode()
    classes={}
    for line in data.splitlines():
        p=line.split()
        if p[0]=='CL:':classes[p[1]]=[p[1]+' '+p[2]]
        if p[0] in ('FD:','MD:'):
            o,n=p[1].rsplit('/',1)
            member=(n+' '+p[2]+' '+p[3].split('/')[-1]) if p[0]=='MD:' else n+' '+p[2].split('/')[-1]
            classes[o].append('\t'+member)
    tsrg=root/'mapping.tsrg'
    tsrg.write_text('\n'.join(x for c in classes.values() for x in c),'utf8')
    api=root/'api.jar'
    run('javac','-proc:none','-cp',a.asm,'-d',root,'tools/legacy/Srg.java')
    run('java','-cp',str(root)+os.pathsep+a.asm,'Srg',tsrg,api,a.client,a.forge)
    run('java','-Dnfi.testBodies=true','-cp',str(root)+os.pathsep+a.asm,'Srg',tsrg,'hook-fixtures.jar',a.client,a.forge)
    shutil.copyfile(api,'api.jar')
