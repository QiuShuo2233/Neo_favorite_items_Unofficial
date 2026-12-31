"""Round 18 local Cleanroom probe. Runs only in a fresh child of this checkout."""
from pathlib import Path as P
import argparse, json, hashlib, os, shutil, subprocess as sp, uuid
a=argparse.ArgumentParser()
for key in ("resources","fixtures","prism","java","mode","runtime"):a.add_argument("--"+key,required=True)
args=a.parse_args(); work=P(__file__).resolve().parents[1]
mode=args.mode
assert mode in ("candidate","round18","no-nfi")
base=P(args.fixtures).resolve(); prism=P(args.prism).resolve(); java=P(args.java).resolve()/"bin"
tag=os.environ.get("NFI_R19_TRIAL_TAG","")
assert not tag or tag.isalnum()
d=work/"build"/("round19-game"+("-"+tag if tag else ""))/mode
if d.exists():raise SystemExit("Refusing to reuse an existing trial dir: "+str(d))
d.mkdir(parents=True);mods=d/"mods";mods.mkdir(); runtime=P(args.runtime).resolve()
if mode!="no-nfi":shutil.copyfile(runtime,mods/"nfi.jar")
old=base/"blendnova"/"mods"
for f in old.glob("*.jar"):
 if f.name.lower() not in ("nfi.jar","testonly.jar"): shutil.copyfile(f,mods/f.name)
for name in ("Mantle-1.12-1.3.3.55.jar","TinkersAntique-1.12.2-2.13.0.210.jar"):
 shutil.copyfile(P(args.resources)/name,mods/name)
for name in os.environ.get("NFI_R19_EXTRA_MODS","").split("|"):
 if name: shutil.copyfile(P(args.resources)/name,mods/name)
cp=os.pathsep.join([str(base/"api.jar"),str(next((work/"build/libs").glob("*.jar"))),(base/"cp8").read_text("utf8").strip(),*(str(f) for f in mods.glob("*.jar")),(base/"cp").read_text("utf8").strip()])
classes=d/"testclasses";classes.mkdir()
fixture=os.environ.get("NFI_R19_FIXTURE","Round19Trial")
assert fixture in ("Round19Trial","Retention19")
wheel=os.environ.get("NFI_WHEEL_TRIAL")=="1"
sp.run([java/"javac.exe","-encoding","UTF-8","--release","25","-proc:none","-cp",cp,"-d",classes,*([work/"tests/WheelKeys.java"] if wheel else []),work/"tests"/(fixture+".java"),*([work/"tests/EndpointTrials.java",work/"tests/AccessoryStorageTrial.java"] if fixture=="Round19Trial" else [])],check=True)
sp.run([java/"jar.exe","cfm" if wheel else "cf",mods/"testonly.jar",*([work/"tests/wheel.mf"] if wheel else []),"-C",classes,"."],check=True)
libs=prism/"libraries"; patches=prism/"instances"/"NovaEngineering-World"/"patches";entries=[]
for n in ("net.minecraftforge","org.lwjgl3"):entries+=json.loads((patches/(n+".json")).read_text("utf8"))["libraries"]
paths=[]
for entry in entries:
 name=entry["name"];rules=entry.get("rules",[]);allowed=not rules
 for rule in rules:
  if rule.get("os",{}).get("name") in (None,"windows","windows-x86_64"):allowed=rule["action"]=="allow"
 if not allowed or any(x in name for x in ("natives-linux","natives-macos","natives-windows-arm64","natives-windows-x86","-linux-x86_64")):continue
 parts=name.split(":");g,ar,v=parts[:3]
 rel=entry.get("downloads",{}).get("artifact",{}).get("path")
 path=libs/(rel or (g.replace(".","/")+"/"+ar+"/"+v+"/"+ar+"-"+v+("-"+parts[3] if len(parts)>3 else "")+".jar"))
 if not path.is_file() and v.endswith("-unsafe"):path=libs/(g.replace(".","/")+"/"+ar+"/"+v+"/"+ar+"-"+v+".jar")
 if path.is_file() and path not in paths:paths.append(path)
 if entry.get("natives",{}).get("windows"):
  paths.append(libs/(g.replace(".","/")+"/"+ar+"/"+v+"/"+ar+"-"+v+"-"+entry["natives"]["windows"]+".jar"))
paths.append(libs/"com/mojang/minecraft/1.12.2/minecraft-1.12.2-client.jar")
(d/"options.txt").write_text("version:1343\nguiScale:2\npauseOnLostFocus:false\nrenderDistance:3\nlang:en_us\ntutorialStep:none\nsoundCategory_master:0.0\n","utf8")
cmd=[java/"java.exe","-Dfile.encoding=UTF-8","-Dnfi.testWheel="+str(wheel).lower(),"-Dnfi.extra="+os.environ.get("NFI_EXTRA","false"),"-Dr19.mode="+mode,"-XX:+UseG1GC","-Xmx4096M","--enable-native-access=ALL-UNNAMED","-cp",os.pathsep.join(map(str,paths)),"top.outlands.foundation.boot.Foundation","--tweakClass","net.minecraftforge.fml.common.launcher.FMLTweaker","--username","R19Tester","--uuid",uuid.uuid5(uuid.NAMESPACE_DNS,"NFI-R19-local").hex,"--accessToken","0","--userType","legacy","--version","1.12.2","--gameDir",str(d),"--assetsDir",str(prism/"assets"),"--assetIndex","1.12","--width","854","--height","480"]
with (d/"console.log").open("wb") as log:
 proc=sp.Popen(cmd,cwd=d,stdout=log,stderr=sp.STDOUT)
 try:code=proc.wait(600)
 except sp.TimeoutExpired:
  proc.terminate();proc.wait(15);raise SystemExit("Timed out: isolated trial stopped")
lines=(d/"console.log").read_text("utf8",errors="replace").splitlines()
for line in lines:
 if "R19 " in line:print(line[-180:])
if not any("R19 DONE "+mode in line for line in lines):raise SystemExit("No completion marker: "+str(d/"console.log"))
if mode=="candidate" and not any("R19 DONE candidate" in x and "fail=0" in x for x in lines):raise SystemExit("Candidate assertions failed")
