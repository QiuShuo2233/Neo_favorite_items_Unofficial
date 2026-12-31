"""Build isolated harnesses with local dependencies, including the two MMCE fixture classes."""
from pathlib import Path
import os, shutil, subprocess, tempfile, zipfile, sys

jar=Path(os.environ.get('NFI_TEST_JAR','nfi.jar'))
tests_root=Path(__file__).resolve().parent.parent/'tests'

def run(*args):
    subprocess.run(list(map(str,args)),check=True)

def compile_checks(profile, name, version):
    mods=Path(profile)/'mods'
    files=['api.jar',str(jar),Path('cp8').read_text('utf8').strip()]
    files.extend(str(p) for p in mods.glob('*.jar') if p.name not in ('testonly.jar','nfi.jar'))
    if version!=8:
        files.append(Path('cp').read_text('utf8').strip())
    with tempfile.TemporaryDirectory(dir='.') as tmp:
        out=Path(tmp)
        manifest=[]
        tests=[tests_root/(name+'.java')]
        if version!=8: tests.append(tests_root/'TerminalNine.java')
        if profile=='blendnova':
            manifest=[tests_root/'take.mf']
            tests.append(tests_root/'TakeKeys.java')
            if len(sys.argv)>1:
                tools=out/'helper'
                run('javac','-proc:none','-cp',files[-1],'-d',tools,tests_root/'PrepareBus.java')
                run('java','-cp',str(tools)+os.pathsep+files[-1],'PrepareBus',sys.argv[1],out)
                shutil.rmtree(tools)
            else:
                with zipfile.ZipFile(mods/'testonly.jar') as z:
                    for cls in ('ContainerBase','ContainerUpgradeBus'):
                        z.extract('hellfirepvp/modularmachinery/common/container/'+cls+'.class',out)
        if profile=='blendlegacy':
            manifest=[tests_root/'sim.mf']
            tests.append(tests_root/'SimInput.java')
        files.append(str(out))
        run('javac','-encoding','utf8','-proc:none','--release',version,'-cp',os.pathsep.join(files),'-d',out,*tests)
        run('jar','cfm' if manifest else 'cf',mods/'testonly.jar',*manifest,'-C',out,'.')

compile_checks('blendf2','BlendCheck',8)
compile_checks('blendnova','BlendNovaCheck',25)
compile_checks('blendlegacy','NativeCheck',25)
for profile in ('blendf2','blendnova','blendlegacy'):
    dest=Path(profile)/'mods/nfi.jar'
    if not dest.exists() or dest.read_bytes()!=jar.read_bytes():
        shutil.copyfile(jar,dest)
