"""Build a disposable performance and bypass fixture."""
from pathlib import Path as P
import os, subprocess as sp, tempfile, shutil
d=P(tempfile.mkdtemp(prefix="bench14-",dir="."))
P("latest-bench.txt").write_text(str(d),"utf8")
(d/"mods").mkdir()
for f in P("blendnova/mods").glob("*.jar"):
 if f.name not in ("nfi.jar","testonly.jar"):shutil.copyfile(f,d/"mods"/f.name)
shutil.copyfile(os.environ["NFI_TEST_JAR"],d/"mods/nfi.jar")
import hashlib
if hashlib.sha256((d/"mods/nfi.jar").read_bytes()).hexdigest()=="bf65dbefc68ce7c25cecb9b7265d54d76012365cf871266988c57eb38f837a7f":
 (d/"baseline13").touch()
cp=os.pathsep.join(["api.jar",P("cp8").read_text("utf8").strip(),*[str(f) for f in (d/"mods").glob("*.jar")],P("cp").read_text("utf8").strip()])
tests=P(__file__).resolve().parents[1]/"tests"
cfg=d/"config/NFI";cfg.mkdir(parents=True)
(cfg/"client.properties").write_text("syncBogoSingleplayer=true\n","ascii")
with tempfile.TemporaryDirectory(dir=".") as out:
 sp.run(["javac","-encoding","utf8","-proc:none","--release","25","-cp",cp,"-d",out,tests/"BenchFourteen.java",tests/"TerminalNine.java",tests/"TakeKeys.java"],check=True)
 sp.run(["jar","cfm",d/"mods/bench.jar",tests/"take.mf","-C",out,"."],check=True)
