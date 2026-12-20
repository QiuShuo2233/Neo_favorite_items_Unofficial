"""Build using existing local libraries, without redistribution of the game or its mappings."""
import argparse,lzma,os,zipfile,subprocess,tempfile
from pathlib import Path
ap=argparse.ArgumentParser()
ap.add_argument('client',help='Minecraft 1.12.2 vanilla client JAR')
ap.add_argument('forge',help='Forge 1.12.2 universal JAR, tested on 14.23.5.2860')
ap.add_argument('libs',help='Java classpath for 1.12.2 libraries, including LWJGL 2 and Log4j API')
ap.add_argument('asm',help='ASM and ASM Commons 9.x classpath for build only')
a=ap.parse_args()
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
    run('javac','-proc:none','-cp',a.asm,'-d',root,'Srg.java')
    run('java','-cp',str(root)+os.pathsep+a.asm,'Srg',tsrg,api,a.client,a.forge)
    out=root/'classes'
    out.mkdir()
    run('javac','--release','8','-proc:none','-encoding','UTF-8','-cp',str(api)+os.pathsep+a.libs,'-d',out,*sorted(Path('src').glob('*.java')))
    run('jar','cfm','rebuilt.jar','manifest.mf','-C',out,'.','-C','resources','.')

