"""Compile round nine option fixtures in the isolated test directory, using JDK 25."""
from pathlib import Path
import os, subprocess, tempfile

tests = Path(__file__).resolve().parents[1] / "tests"
jar = Path(os.environ["NFI_TEST_JAR"])
bag = Path(os.environ["NFI_BAG_JAR"])
if not all(p.is_file() for p in (jar, bag, Path("api.jar"), Path("cp8"))):
    raise SystemExit("Missing isolated game dependencies. See docs/refactor/ROUND9.md")
cp = os.pathsep.join(("api.jar", str(jar), Path("cp8").read_text("utf8").strip(), str(bag)))
for fixture, out in (("OptionsNine", "optnine.jar"), ("ServerNine", "servernine.jar")):
    with tempfile.TemporaryDirectory(dir=".") as classes:
        subprocess.run(["javac", "-proc:none", "-Xlint:-options", "-encoding", "UTF-8",
                        "--release", "8", "-cp", cp, "-d", classes,
                        tests / (fixture + ".java"), tests / "DeathNine.java"], check=True)
        subprocess.run(["jar", "cf", out, "-C", classes, "."], check=True)
