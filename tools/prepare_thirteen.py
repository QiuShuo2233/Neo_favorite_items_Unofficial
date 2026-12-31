"""Compile the isolated thirteenth round fixture with JDK 25, targeting Java 8."""
from pathlib import Path
import os, subprocess, tempfile
test=Path(__file__).resolve().parents[1]/"tests/OptionsThirteen.java"
cp=os.pathsep.join(("api.jar",os.environ["NFI_TEST_JAR"],Path("cp8").read_text("utf8").strip()))
for mask in ("enderutilities*","tombstone*","dankstorage*","ironchest*","Baubles-*"):
    cp+=os.pathsep+str(next(Path("../v152walk/pack/mods").glob(mask+".jar")))
with tempfile.TemporaryDirectory(dir=".") as out:
    subprocess.run(["javac","-proc:none","-Xlint:-options","-encoding","UTF-8","--release","8","-cp",cp,"-d",out,test],check=True)
    subprocess.run(["jar","cf","optthirteen.jar","-C",out,"."],check=True)
