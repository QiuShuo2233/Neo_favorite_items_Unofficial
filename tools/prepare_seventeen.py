"""Compile isolated tests against actual Nova mods, without replacement MMCE classes."""
from pathlib import Path as P
import tempfile,subprocess as sp,os,sys
tests=P(__file__).resolve().parents[1]/"tests"
d=P(sys.argv[1]).resolve()
assert d.parent==P.cwd() and d.name.startswith("full16-")
assert (d/"mods/nfi.jar").read_bytes()==P(os.environ["NFI_TEST_JAR"]).read_bytes()
cp=os.pathsep.join(["api.jar",str(d/"mods/nfi.jar"),P("cp8").read_text("utf8").strip(),*[str(p) for p in (d/"mods").glob("*.jar") if p.name.lower().startswith(("appliedenergistics","bogosorter","baubles-","enderutilities","ironchest","hadenoughitems","modularui","mousetweaks","scalar legacy"))],P("cp").read_text("utf8").strip()])
with tempfile.TemporaryDirectory(dir=".") as out:
    mode=sys.argv[2]
    sources={"wire":["WirelessSeventeen","TerminalNine","TakeKeys17"],"ae":["BlendNovaCheck","TerminalNine","TakeKeys"],"all":["OptionsSeventeen","TakeKeys"],"options":["OptionsSixteen","TakeKeys"],"cpu":["AutoThirteen","TakeKeys"],"pair":["OptionsTwelve","TakeKeys"]}[mode]
    sp.run(["javac","-encoding","utf8","-proc:none","--release","25","-cp",cp,"-d",out,*[tests/(name+".java") for name in sources]],check=True)
    target=d/"mods/testonly.jar"
    sp.run(["jar","cfm",target,tests/("take17.mf" if mode=="wire" else "take.mf"),"-C",out,"."],check=True)

