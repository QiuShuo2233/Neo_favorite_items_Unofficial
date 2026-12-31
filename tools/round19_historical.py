"""Rerun original round-17 drivers on a private candidate copy and new worlds.
No saved game, account, or access token is copied. This runner never changes the
fixtures that provide the local libraries/mods. Run one suite at a time."""
from pathlib import Path as P
import os,sys,shutil,subprocess as sp
p=P(__file__).resolve().parents[1];base=P(sys.argv[1]).resolve();mode=sys.argv[2]
assert mode in ("all","options","ae","reset","wire")
quiet=mode=="ae" and "--no-natural-spawns" in sys.argv[3:]
project=p; root=P(os.environ.get("NFI_QA_PARENT",p.parent))/("r19qa"+os.environ.get("NFI_R19_QA_TAG",""))/mode
if quiet: root=root/"clean-ae"
root.mkdir(parents=True,exist_ok=True)
d=root/("full16-"+{"options":"soak"}.get(mode,mode))
if d.exists():raise SystemExit("Fresh directory required")
d.mkdir();s=base/"full16-f_89jufu"
lite=mode in ("wire","reset")
if lite:
 shutil.copytree(base/"blendnova/mods",d/"mods",ignore=shutil.ignore_patterns("nfi.jar","testonly.jar"))
else:
 for name in "config mods scripts resources patchouli_books ores oresources local libraries resourcepacks fancymenu_data fancymenu_setups NFI-Assets".split():
  if (s/name).is_dir():shutil.copytree(s/name,d/name,ignore=shutil.ignore_patterns("NFI","NFI-before-controls","testonly.jar","nfi.jar") if name in ("mods","config") else None)
 shutil.copyfile(s/"options.txt",d/"options.txt")
 init=s/"config/NFI-before-controls"
 shutil.copytree(init,d/"config/NFI",ignore=shutil.ignore_patterns("slots","reports",*(["server"] if mode=="all" else [])))
for name in ("api.jar","cp","cp8"):
 if not (root/name).exists():shutil.copyfile(base/name,root/name)
jar=next((p/"build/libs").glob("*.jar"));shutil.copyfile(jar,d/"mods/nfi.jar")
env=os.environ.copy();env["PATH"]=r"D:\Download-D\Java\Java25\bin;"+env["PATH"];env["NFI_TEST_JAR"]=str(jar)
assert (d/"mods/nfi.jar").read_bytes()==jar.read_bytes()
sp.run([sys.executable,p/"tools/prepare_seventeen.py",d,"all" if mode=="reset" else mode],cwd=root,env=env,check=True)
if quiet:
 classes=root/"fixture-classes";classes.mkdir()
 cp=str(base/"api.jar")+os.pathsep+(base/"cp8").read_text("utf8").strip()
 j=P(r"D:\Download-D\Java\Java25\bin")
 sp.run([j/"javac.exe","--release","8","-encoding","utf8","-proc:none","-cp",cp,"-d",classes,p/"tests/ReplayEnvironment18.java"],check=True)
 sp.run([j/"jar.exe","uf",d/"mods/testonly.jar","-C",classes,"ReplayEnvironment18.class"],check=True)
assets=P(os.environ["APPDATA"])/"PrismLauncher/assets"
args=["--tweakClass","net.minecraftforge.fml.common.launcher.FMLTweaker","--username","R19Historical","--uuid","4bd308f4cc8f4116a203ac6a25d51d17","--accessToken","0","--userType","legacy","--version","1.12.2","--gameDir",str(d),"--assetsDir",str(assets),"--assetIndex","1.12","--width","854","--height","480"]
(root/"cleanargs").write_text("\n".join(args),"utf8")
launch=(base/"run-full16.py").read_text("utf8")
if mode=="options": launch=launch.replace("args=[","args=['-Dnfi.soak=12000',",1)
if mode=="reset": launch=launch.replace("args=[","args=['-Dnfi.reset17=true',",1)
if mode=="ae": launch=launch.replace("5500M","8192M")
lf=root/(mode+"-launch.py");lf.write_text(launch,"utf8")
for stage in (["edit","restart"] if mode=="all" else [mode]):
 sp.run([sys.executable,lf,d,"1600"],cwd=root,env=env,check=True)
 log=d/"console-new"
 out=d/(stage+".log");shutil.copyfile(log,out)
 lines=out.read_text("utf8",errors="replace").splitlines()
 good=[line[line.index("OPTION DONE"):] for line in lines if "OPTION DONE" in line]
 if mode=="ae":good+=[line[-100:] for line in lines if "DONE" in line and ("CHECK" in line or "NOVA" in line)]
 print("SUITE",stage," ".join(good[-3:]),"log",out,flush=True)
 if mode in ("options","reset","all") and not any("failures=0" in line for line in good):raise SystemExit("Incomplete or failed "+stage)
 if mode in ("ae","wire"):
  need=373 if mode=="ae" else 14
  count=sum("CHECK OK " in line for line in lines)
  done=any(("CHECK DONE failures=0" if mode=="ae" else "CHECK DONE") in line for line in lines)
  if count!=need or not done or any("CHECK FAIL " in line or "CHECK FATAL" in line for line in lines):raise SystemExit("Partial or failed "+mode+" checks="+str(count))
  print("Verified",mode,count,flush=True)
