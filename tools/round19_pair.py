"""Rerun full two-player R17 fixture, with loopback-only server and fresh worlds."""
from pathlib import Path as P
import sys,os,shutil,time,subprocess as sp,ctypes
p=P(__file__).resolve().parents[1];base=P(sys.argv[1]).resolve();root=P(os.environ.get("NFI_QA_PARENT",p.parent))/("r19qa"+os.environ.get("NFI_R19_QA_TAG",""))/"pair"
root.mkdir(parents=True,exist_ok=True)
jar=next((p/"build/libs").glob("*.jar"));env=os.environ.copy()
env["PATH"]=r"D:\Download-D\Java\Java25\bin;"+env["PATH"];env["NFI_TEST_JAR"]=str(jar)
def prep(name,server=False):
 d=root/name
 if d.exists():raise SystemExit("Refusing existing "+str(d))
 d.mkdir();s=base/("server16-69swh7z5" if server else "full16-f_89jufu")
 for k in "config mods scripts resources patchouli_books ores oresources local libraries resourcepacks fancymenu_data fancymenu_setups NFI-Assets".split():
  if (s/k).is_dir():shutil.copytree(s/k,d/k,ignore=shutil.ignore_patterns("NFI","NFI-before-controls","testonly.jar","nfi.jar") if k in ("config","mods") else None)
 shutil.copyfile(jar,d/"mods/nfi.jar")
 if server:
  for k in ("cleanroom.jar","server.jar","minecraft_server.1.12.2.jar","eula.txt","server.properties"):shutil.copyfile(s/k,d/k)
  assert {"server-ip=127.0.0.1","server-port=25596","max-players=2"}<=set((d/"server.properties").read_text("latin1").splitlines())
 else:
  shutil.copyfile(s/"options.txt",d/"options.txt");shutil.copytree(s/"config/NFI-before-controls",d/"config/NFI",ignore=shutil.ignore_patterns("slots","reports"))
  sp.run([sys.executable,p/"tools/prepare_seventeen.py",d,"pair"],cwd=root,env=env,check=True)
 return d
if any((root/("r16-ready-"+k)).exists() for k in ("A1","B1")):raise SystemExit("Stale marker")
for n in ("api.jar","cp8","cp"):
 if not (root/n).exists():shutil.copyfile(base/n,root/n)
resume="--resume-prepared" in sys.argv[2:]
if resume:
 srv,A,B=[root/name for name in ("server16-test","full16-A1","full16-B1")]
 for d in (srv,A,B):
  if not (d/"mods/nfi.jar").is_file() or (d/"mods/nfi.jar").read_bytes()!=jar.read_bytes():raise SystemExit("Prepared hash mismatch "+str(d))
 if (srv/"stop.test").exists() or (srv/"console").exists() or any((d/"console-new").exists() for d in (A,B)):raise SystemExit("Already run")
 assert {"server-ip=127.0.0.1","server-port=25596","max-players=2"}<=set((srv/"server.properties").read_text("latin1").splitlines())
else:srv=prep("server16-test",True);A=prep("full16-A1");B=prep("full16-B1")
(root/"latest-server16.txt").write_text(str(srv),"utf8")
launcher=(base/"run-full16.py").read_text("utf8")
launcher=launcher.replace("if len(sys.argv)>3:",'args[args.index("--gameDir")+1]=str(target)\nargs[args.index("--accessToken")+1]="0"\nif len(sys.argv)>3:')
lf=root/"pair-launch.py";lf.write_text(launcher,"utf8")
assets=P(os.environ["APPDATA"])/"PrismLauncher/assets"
args=["--tweakClass","net.minecraftforge.fml.common.launcher.FMLTweaker","--username","R19Pair","--uuid","4bd308f4cc8f4116a203ac6a25d51d17","--accessToken","0","--userType","legacy","--version","1.12.2","--gameDir",str(A),"--assetsDir",str(assets),"--assetIndex","1.12","--width","854","--height","480"]
(root/"cleanargs").write_text("\n".join(args),"utf8")
if "--prepare-only" in sys.argv[2:]:
 print("Prepared verified pair copies, no server or client launched",flush=True);raise SystemExit(0)
proc=sp.Popen([sys.executable,base/"full16-server.py"],cwd=root,env=env)
clients=[]
try:
 limit=time.monotonic()+570
 while time.monotonic()<limit:
  if proc.poll() is not None:raise RuntimeError("Isolated server exited")
  if (srv/"console").exists() and "Done (" in (srv/"console").read_text("utf8",errors="ignore"):break
  time.sleep(3)
 else:raise RuntimeError("Server startup timeout")
 for d,k in [(A,"A1"),(B,"B1")]:
  clients.append(sp.Popen([sys.executable,lf,d,"860",k],cwd=root,env=env));time.sleep(6)
 for client in clients:client.wait(910)
 for d,k in [(A,"A1"),(B,"B1")]:
  data=(d/"console-new").read_text("utf8",errors="replace");markers=[s[s.index("OPTION "):] for s in data.splitlines() if "OPTION " in s]
  assert sum(s.startswith("OPTION PASS "+k+" ") for s in markers)==6 and "OPTION DONE "+k+" failures=0" in markers
  print(k,"6 / 6",flush=True)
finally:
 (srv/"stop.test").touch();proc.wait(125)
