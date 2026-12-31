"""Same headless dedicated Forge, same seed, one real synthetic inventory
transaction/tick, three 300-tick windows. Never use a real world/port."""
from pathlib import Path as P
import sys,os,shutil,subprocess as sp,hashlib
project=P(__file__).resolve().parents[1];base=P(sys.argv[1]).resolve();old=P(sys.argv[2]).resolve()
new=next((project/"build/libs").glob("*.jar"))
assert hashlib.sha256(old.read_bytes()).hexdigest()=="3bef70bb7b63b6fd40d4a3303aee1a40dd53dd0bcf465db2bfb328ebb76525ea"
root=project/"build"/("round19-perf-"+sys.argv[3]);assert sys.argv[3].isalnum() and not root.exists()
root.mkdir();jdk=P(r"D:\Download-D\Java\Java8\bin")
cp=(base/"cp8").read_text("utf8").strip();classes=root/"classes";classes.mkdir()
sp.run([jdk/"javac.exe","-encoding","utf8","-proc:none","-cp",str(base/"api.jar")+";"+cp,"-d",classes,project/"tests/PerfNineteen.java"],check=True)
test=root/"fixture.jar";sp.run([jdk/"jar.exe","cf",test,"-C",classes,"."],check=True)
runs=[("round18",old),("candidate",new)]
if len(sys.argv)==6:
 r17,r19=map(lambda arg:P(arg).resolve(),sys.argv[4:6])
 assert hashlib.sha256(r17.read_bytes()).hexdigest()=="50ecc38df18e8e45b8f50624d61ac2f1537050c5267dc847c000c27e69771285"
 assert hashlib.sha256(r19.read_bytes()).hexdigest()=="df39af42c73b1fce6f06ab45f655ab11370bff4e3fb90d500667972a49a26ccf"
 runs=[("round17",r17),("round18",old),("round19",r19),("candidate",new)]
for label,runtime in runs:
 d=root/label;(d/"mods").mkdir(parents=True)
 for fn in ["server.jar","eula.txt"]:shutil.copyfile(base.parent/"dedicated"/fn,d/fn)
 props=(base.parent/"dedicated/server.properties").read_text("latin1").splitlines()
 settings={k:v for line in props if not line.startswith("#") and "=" in line for k,v in [line.split("=",1)]}
 settings.update({"server-ip":"127.0.0.1","server-port":"25597","level-name":"Perf19","level-seed":"19","spawn-monsters":"false","spawn-animals":"false","spawn-npcs":"false","view-distance":"3","online-mode":"false"})
 (d/"server.properties").write_text("".join(k+"="+v+"\n" for k,v in sorted(settings.items())),"latin1")
 shutil.copyfile(runtime,d/"mods/nfi.jar");shutil.copyfile(test,d/"mods/perf19.jar")
 scp=";".join(cp.split(";")[:-1]+[str(d/"server.jar")])
 with (d/"console.log").open("wb") as f:
  proc=sp.Popen([jdk/"java.exe","-Xmx1300M","-Dlog4j2.formatMsgNoLookups=true","-cp",scp,"net.minecraft.launchwrapper.Launch","--tweakClass","net.minecraftforge.fml.common.launcher.FMLServerTweaker","nogui"],cwd=d,stdin=sp.PIPE,stdout=f,stderr=sp.STDOUT)
  try:proc.wait(180)
  except sp.TimeoutExpired:
   proc.stdin.write(b"stop\n");proc.stdin.flush()
   try:proc.wait(15)
   except sp.TimeoutExpired:proc.terminate();proc.wait(10)
 lines=(d/"console.log").read_text("utf8",errors="replace").splitlines()
 markers=[line[line.index("P19 "):] for line in lines if "P19 " in line]
 print(label,*markers,sep="\n",flush=True)
 if "P19 DONE" not in markers or sum(s.startswith("P19 OP") for s in markers)!=6 or sum(s.startswith("P19 TICK") for s in markers)!=3:raise SystemExit("Incomplete "+label)