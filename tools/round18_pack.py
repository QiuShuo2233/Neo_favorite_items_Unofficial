"""Pack only the authenticated R17 source allowlist and documented R18 additions.
Usage: python tools/round18_pack.py BASELINE_ZIP OUTPUT_DIR [--verify] 
OUTPUT_DIR must be a new subdirectory under this checkout's build directory.
The archive contains no worlds, dependency cache, private logs, or modpack JARs."""
from pathlib import Path as P
import zipfile,hashlib,shutil,sys,os,subprocess as sp
p=P(__file__).resolve().parents[1];base=P(sys.argv[1]);d=P(sys.argv[2]).resolve()
assert (p/"build").resolve() in d.parents and not d.exists()
d.mkdir(parents=True)
def sha(f):return hashlib.sha256(P(f).read_bytes()).hexdigest()
assert sha(base)=="ccabfe2d37af8df5c3c72d1289a49407e79f078e8b7ac443d85320f6c1122597"
with zipfile.ZipFile(base) as z:names=set(z.namelist())
for f in ["tests/Round18Trial.java","tests/ReplayEnvironment18.java","tests/round18-hooks.txt","tools/round18_game.py","tools/round18_historical.py","tools/round18_forge.py","tools/round18_pair.py","tools/round18_pack.py","docs/refactor/ROUND18.md"]:
 if (p/f).is_file():names.add(f)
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
