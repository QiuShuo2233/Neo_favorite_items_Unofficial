"""Isolated 1.12.2 Forge suite. No live saves or credentials; binds loopback only."""
from pathlib import Path as P
import os,sys,shutil,subprocess as sp,time,ctypes
base=P(sys.argv[1]).resolve();p=P(__file__).resolve().parents[1]
mode=sys.argv[2];assert mode in ("delay","creative","grave","saves","pair","upgrade")
root=P(os.environ.get("NFI_QA_PARENT",p.parent))/("r19qa"+os.environ.get("NFI_R19_QA_TAG",""))/("forge-"+mode)
if root.exists():raise SystemExit("Refusing to reuse existing suite")
root.mkdir(parents=True)
djava=P(r"D:\Download-D\Java\Java8\bin")
env=os.environ.copy();env["PATH"]=str(djava)+";"+env["PATH"]
jar=next((p/"build/libs").glob("*.jar"));env["NFI_TEST_JAR"]=str(jar)
cp=(base/"cp8").read_text("utf8").strip();(root/"cp8").write_text(cp,"utf8")
args=["--tweakClass","net.minecraftforge.fml.common.launcher.FMLTweaker","--username","Test","--uuid","444cf323978c3e839288612345bfec67","--accessToken","0","--userType","legacy","--version","1.12.2","--gameDir",".","--assetsDir",str(P(os.environ["APPDATA"])/"PrismLauncher/assets"),"--assetIndex","1.12","--width","854","--height","480"]
(root/"cleanargs").write_text("\n".join(args),"utf8")
if mode=="upgrade":
 out=root/"classes";out.mkdir()
 sp.run([djava/"javac.exe","-proc:none","-encoding","utf8","-cp",str(base/"api.jar")+";"+str(jar)+";"+cp,"-d",out,p/"tests/UpgradeSeventeen.java"],check=True)
 test=root/"upgrade.jar";sp.run([djava/"jar.exe","cf",test,"-C",out,"."],check=True)
 for label,old in [("153",base.parent/"v152ae/nfi.jar"),("13",next((base/"delivery13").glob("*.jar"))),("17",next((base/"delivery17").glob("*.jar")))]:
  d=root/label;(d/"mods").mkdir(parents=True);shutil.copyfile(test,d/"mods/upgrade.jar")
  (d/"options.txt").write_text("version:1343\nguiScale:2\npauseOnLostFocus:false\nrenderDistance:4\nlang:zh_cn\ntutorialStep:none\nsoundCategory_master:0.0\n","utf8")
  for stage,build in [("seed",old),("read",jar)]:
   shutil.copyfile(build,d/"mods/nfi.jar")
   with (d/(stage+".log")).open("wb") as f:sp.run([djava/"java.exe","-Xmx1750M","-Dseed17="+str(stage=="seed").lower(),"-Djava.library.path="+str(base/"natives"),"-cp",cp,"net.minecraft.launchwrapper.Launch",*args],cwd=d,env=env,stdout=f,stderr=sp.STDOUT,timeout=230)
   marks=[v[v.index("UP17 "):] for v in (d/(stage+".log")).read_text("utf8",errors="replace").splitlines() if "UP17 " in v]
   print("UPGRADE",label,stage,marks[-2:],flush=True)
   if not marks:raise SystemExit("No upgrade evidence")
else:
 code=(p/"tools"/("pair_twelve.py" if mode=="pair" else "options-run.py")).read_text("utf8")
 for token,repl in [("P('../dedicated')",repr(str(base.parent/"dedicated"))),('P("../dedicated")',repr(str(base.parent/"dedicated"))),('P("../v152walk/pack/mods")',repr(str(base.parent/"v152walk/pack/mods")))]:
  code=code.replace(token,"P("+repl+")")
 code=code.replace("str(w/'natives')",repr(str(base/"natives")))
 file={"delay":"opteleven.jar","creative":"opteleven.jar","grave":"optthirteen.jar","saves":"opttwelve.jar","pair":"opttwelve.jar"}[mode]
 if mode=="creative":
  classes=root/"classes";classes.mkdir()
  sp.run([djava/"javac.exe","-proc:none","-encoding","utf8","-cp",str(base/"api.jar")+";"+str(jar)+";"+cp,"-d",classes,p/"tests/OptionsNineteen.java"],check=True)
  sp.run([djava/"jar.exe","cf",root/file,"-C",classes,"."],check=True)
 else:shutil.copyfile(base/file,root/file)
 peer=os.environ.get("NFI_LEGACY_SIDE","")
 if peer:
  import hashlib
  old=P(os.environ["NFI_LEGACY_JAR"]).resolve()
  assert hashlib.sha256(old.read_bytes()).hexdigest()=="50ecc38df18e8e45b8f50624d61ac2f1537050c5267dc847c000c27e69771285"
  assert (mode,peer) in (("creative","server"),("delay","client"))
  role="srv" if peer=="server" else "d"
  original="shutil.copyfile(jar,"+role+"/'mods/nfi.jar')"
  assert code.count(original)==1
  code=code.replace(original,"shutil.copyfile(P("+repr(str(old))+"),"+role+"/'mods/nfi.jar')")
  if peer=="server":code=code.replace("args=['-Xmx2000M'","args=['-Dnfi.legacyServer=true','-Xmx2000M'")
 extra=os.environ.get("NFI_EXTRA_LINK")=="1"
 if extra:
  assert mode=="creative" and not peer
  fixture=root/"link";fixture.mkdir()
  sp.run([djava/"javac.exe","-proc:none","-encoding","utf8","-cp",str(base/"api.jar")+";"+str(jar)+";"+cp,"-d",fixture,p/"tests/AccessoryServerTrial.java"],check=True)
  sp.run([djava/"jar.exe","cf",root/"accessorytest.jar","-C",fixture,"."],check=True)
  code=code.replace("args=['-Xmx2000M'","args=['-Dnfi.extendedTrial=true','-Xmx2000M'")
  code=code.replace("shutil.copyfile(jar,srv/'mods/nfi.jar')","shutil.copyfile(jar,srv/'mods/nfi.jar');shutil.copyfile('accessorytest.jar',srv/'mods/accessorytest.jar')")
 if mode=="pair":env["NFI_DISCONNECT"]="1"
 env["NFI_OPTIONS_ROUND"]={"pair":"12","saves":"12","grave":"13","delay":"11","creative":"11"}[mode]
 if mode in ("delay","creative"):env["NFI_LATENCY"]="1"
 d=root/"driver.py";d.write_text(code,"utf8")
 sp.run([sys.executable,d,*(["remote"] if peer or extra else {"pair":[],"delay":["remote","only"],"creative":["remote","only"],"grave":["solo"],"saves":["solo"]}[mode])],cwd=root,env=env,check=True)
 if extra:
  server=next(root.glob("*/remote-server/console")).read_text("utf8",errors="replace")
  assert server.count("EXTRA SERVER PASS")==2,"missing server or reconnect evidence"
 results=[]
 for log in root.rglob("console"):
  if log.parent.name.endswith("server") or log.parent.name=="server":continue
  lines=log.read_text("utf8",errors="replace").splitlines()
  marks=[line[line.index("OPTION DONE"):] for line in lines if "OPTION DONE" in line];count=sum("OPTION PASS" in line for line in lines)
  results.append((log.parent.name,count,marks[-1:]))
 print("FORGE",mode,results,flush=True)
 if not results or any(not k or "failures=0" not in k[0] for _,_,k in results):raise SystemExit("Incomplete Forge evidence")
