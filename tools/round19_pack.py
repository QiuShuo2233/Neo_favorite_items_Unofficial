"""Pack only the authenticated R18 source allowlist and documented R19 additions.
Usage: python tools/round19_pack.py BASELINE_ZIP OUTPUT_DIR [--verify] 
OUTPUT_DIR must be a new subdirectory under this checkout's build directory.
The archive contains no worlds, dependency cache, private logs, or modpack JARs."""
from pathlib import Path as P
import zipfile,hashlib,shutil,sys,os,subprocess as sp
p=P(__file__).resolve().parents[1];base=P(sys.argv[1]);d=P(sys.argv[2]).resolve()
assert (p/"build").resolve() in d.parents and not d.exists()
d.mkdir(parents=True)
def sha(f):return hashlib.sha256(P(f).read_bytes()).hexdigest()
assert sha(base)=="d4f5040a9725113fdf2888a6273d23051ce9d7a0892ddd27b6e608b790d042d7"
with zipfile.ZipFile(base) as z:names=set(z.namelist())
for f in ["tests/AccessoryStorageTrial.java","tests/EndpointTrials.java","tests/AccessoryServerTrial.java","tests/WheelKeys.java","tests/wheel.mf",
          "src/main/java/mycraft/yuyears/neofavoriteitems/legacy/AccessorySlots.java",
          "src/main/java/mycraft/yuyears/neofavoriteitems/legacy/AccessoryLocks.java",
          "docs/refactor/ACCESSORY_SLOTS.md","tests/Round19Trial.java","tests/Retention19.java","tests/PerfNineteen.java","tests/StructuralAudit19.java","tests/OptionsNineteen.java","tests/round19-final-hooks.txt","tools/round19_game.py","tools/round19_historical.py","tools/round19_forge.py","tools/round19_pair.py","tools/round19_perf.py","tools/check_nineteen.py","tools/round19_pack.py","docs/refactor/ROUND19.md",
          "src/main/java/mycraft/yuyears/neofavoriteitems/bootstrap/GenericHooks.java",
          "src/main/java/mycraft/yuyears/neofavoriteitems/legacy/CreativePick.java",
          "src/main/java/mycraft/yuyears/neofavoriteitems/legacy/EndpointPolicy.java",
          "src/main/java/mycraft/yuyears/neofavoriteitems/legacy/SlotProbe.java"]:
 assert (p/f).is_file(),f
 names.add(f)
runtime=next((p/"build/libs").glob("*.jar"));shutil.copyfile(runtime,d/runtime.name)
out=d/(runtime.stem+"-sources.zip")
with zipfile.ZipFile(out,"w",zipfile.ZIP_DEFLATED,compresslevel=9) as z:
 for k in sorted(names):
  assert ".." not in P(k).parts and not k.startswith((".nfi-cache/","build/",".gradle","/")) and (p/k).is_file()
  info=zipfile.ZipInfo(k,(2000,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;info.external_attr=0o100644<<16
  z.writestr(info,(p/k).read_bytes(),compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
with zipfile.ZipFile(out) as z:
 assert z.testzip() is None and all(z.read(k)==(p/k).read_bytes() for k in names)
 if "--verify" in sys.argv:
  scratch=d/"rebuild";scratch.mkdir();z.extractall(scratch)
  shutil.copytree(p/".nfi-cache",scratch/".nfi-cache")
  env=os.environ.copy();env["JAVA_HOME"]=r"D:\Download-D\Java\Java8"
  env["PATH"]=env["JAVA_HOME"]+"\\bin;"+env["PATH"];env["GRADLE_USER_HOME"]=str(scratch/".temp-gradle")
  runner=os.environ["NFI_LOCAL_GRADLE"]
  with (d/"independent-build.log").open("wb") as log:
   sp.run([runner,"--offline","--no-daemon","test","reobfJar","verifyJar"],cwd=scratch,env=env,stdout=log,stderr=sp.STDOUT,check=True)
  other=next((scratch/"build/libs").glob("*.jar"))
  assert sha(other)==sha(runtime),"Independent runtime differs"
  print("Independent rebuild SHA-256",sha(other),flush=True)
(d/"SHA256.txt").write_text(sha(runtime)+"  "+runtime.name+"\n"+sha(out)+"  "+out.name+"\n","utf8")
print("Source entries",len(names),"source SHA-256",sha(out),"runtime",sha(runtime),flush=True)
