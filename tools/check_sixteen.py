"""Verify test markers only. Inputs are disposable copies, never a live game profile."""
import argparse, hashlib, re
from pathlib import Path

def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()
def require(ok,detail):
    if not ok:raise ValueError(detail)
def read(p):
    return p.read_text("utf8",errors="replace")
def jarset(folder):
    return {f.name:sha(f) for f in (folder/"mods").glob("*.jar") if f.name not in ("testonly.jar","nfi.jar")}
def markers(log):
    return re.findall(r"(?:OPTION (?:PASS|FAIL|DONE) |Q input event=|FULLSOAK ticks=|F8 GUI |CHECK (?:OK|FAIL|DONE|FATAL)).*",log)
def collect(src,solo,first,second,server):
    out=Path(__file__).resolve().parents[1]/"tests"
    h=sha(solo/"mods/nfi.jar")
    line="JAR SHA-256 "+h
    original={k:v for k,v in jarset(src).items() if not k.startswith("neo_favorite_items")}
    require(len(original)==226,"source mod count")
    for d in (solo,first,second,server):
        require(sha(d/"mods/nfi.jar")==h,"NFI build "+str(d))
        mods=jarset(d)
        if d==server:
            require(len(mods)==200 and mods.items()<=original.items(),"server mod subset")
        else:
            require(mods==original,"mod mismatch "+str(d))
    ae=markers(read(solo/"ae16.log"))
    require(len(ae)==374 and ae[-1]=="CHECK DONE failures=0" and all(x.startswith("CHECK OK ") for x in ae[:-1]),"AE checks")
    checks=markers(read(solo/"console-new"))
    require("OPTION DONE solo failures=0" in checks and sum(x.startswith("OPTION PASS solo ") for x in checks)==80,"solo checks")
    require(sum(x.startswith("FULLSOAK ticks=") for x in checks)==10,"soak")
    require(all(not x.startswith("OPTION FAIL") for x in checks),"solo failure")
    require(sum(x.startswith("Q input event=1") for x in checks)==3,"input signal")
    results=[line,"Cleanroom 0.6.13-alpha / Java 25 / 226 original mod JARs plus NFI and test driver",*ae]
    opts=[line,"Random "+", ".join(["server.prevent_drop","RIGHT","PLACE","color_mode_label","logic.pitch","FOOD","clip","logic.visual_feedback","DRAG","offset"]),*checks]
    for mode,d in (("A1",first),("B1",second)):
        logs=markers(read(d/"console-new"))
        require("OPTION DONE "+mode+" failures=0" in logs and not any("OPTION FAIL" in x for x in logs),mode+" tests")
        results.extend(["",mode,*logs])
    hooks=[line]
    for key,p in (("AE",solo/"ae16-hooks.log"),("Solo",solo/"logs/nfi-hooks.log"),("A1",first/"logs/nfi-hooks.log"),("B1",second/"logs/nfi-hooks.log"),("Server",server/"logs/nfi-hooks.log")):
        report=read(p).strip()
        require("failed=0 coreDegraded=false" in report.splitlines()[0],key+" hooks")
        hooks.extend(["",key,report])
    hooks+=["","Client JARs omitted on test server",*sorted(set(original)-set(jarset(server)))]
    for name,rows in (("results",results),("options",opts),("hooks",hooks)):
        (out/("round16-"+name+".txt")).write_text("\n".join(rows)+"\n","utf8")
    print("verified",h)
if __name__=="__main__":
    parser=argparse.ArgumentParser()
    for k in ("src","solo","first","second","server"):parser.add_argument(k,type=Path)
    collect(**vars(parser.parse_args()))
