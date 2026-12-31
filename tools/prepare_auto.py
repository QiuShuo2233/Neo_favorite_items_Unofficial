"""Build a disposable powered AE2S crafting network fixture."""
from pathlib import Path as P
import os, subprocess as sp, tempfile, shutil
d=P(tempfile.mkdtemp(prefix="auto13-",dir="."))
P("latest-auto.txt").write_text(str(d),"utf8")
(d/"mods").mkdir()
for f in P("blendnova/mods").glob("*.jar"):
 if f.name not in ("nfi.jar","testonly.jar"):shutil.copyfile(f,d/"mods"/f.name)
shutil.copyfile(os.environ["NFI_TEST_JAR"],d/"mods/nfi.jar")
cp=os.pathsep.join(["api.jar",P("cp8").read_text("utf8").strip(),*[str(f) for f in (d/"mods").glob("*.jar")],P("cp").read_text("utf8").strip()])
with tempfile.TemporaryDirectory(dir=".") as out:
 sp.run(["javac","-encoding","utf8","-proc:none","--release","25","-cp",cp,"-d",out,P(__file__).resolve().parents[1]/"tests/AutoThirteen.java"],check=True)
 sp.run(["jar","cf",d/"mods/autotest.jar","-C",out,"."],check=True)
