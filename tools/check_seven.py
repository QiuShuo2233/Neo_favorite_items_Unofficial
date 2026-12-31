"""Collect only game assertions. Use --record after reviewing the same draw."""
from pathlib import Path
import hashlib, json, os, re, sys

root=Path(__file__).resolve().parents[1]
clients=Path(sys.argv[1])
paired=Path(sys.argv[2])
digest=hashlib.sha256(Path(os.environ["NFI_TEST_JAR"]).read_bytes()).hexdigest()
features=["overflow","logic.sound_id","防护强度","详细拦截日志","仅客户端批量操作",
          "rotation","scale","server.prevent_click","server.prevent_drag","nfi14.bogo"]
report=["JAR SHA-256 "+digest, "Random "+", ".join(features)]
def require(condition,context):
    if not condition:raise ValueError(context)
def read(folder):
    log=folder/"console"
    jar=folder/"mods/nfi.jar"
    require(hashlib.sha256(jar.read_bytes()).hexdigest()==digest and log.stat().st_mtime>=jar.stat().st_mtime,folder)
    hooks=(folder/"logs/nfi-hooks.log").read_text("utf8")
    require("failed=0 coreDegraded=false" in hooks and not re.search("MISMATCH| ERROR ",hooks),folder)
    text=log.read_text("utf8","replace")
    require(not re.search(r"\[NFI\] (?:ERROR|WARN) |VerifyError",text),folder)
    report.extend(["",folder.name,hooks.splitlines()[0]])
    return text,hooks

for env,number in [("solo",51),("only",38),("remote",61)]:
    folder=(paired if env=="remote" else clients)/env
    text,hooks=read(folder)
    require("InventoryPlayer APPLIED 10/10" in hooks, env)
    lines=re.findall("OPTION (.*)",text)
    require(len(lines)==number+1 and lines[-1]=="DONE "+env+" failures=0" and
            all(s.startswith("PASS "+env+" ") for s in lines[:-1]), (env,len(lines),lines[-2:]))
    for item in ("test_trace_enabled","test_trace_repeat","test_trace_disabled"):
        expected=0 if item.endswith("disabled") else 1
        require(text.count("[NFI]: "+item)==expected,env+" "+item)
    for s in ("tier controls 0","tier controls 1","tier extract reload 1","trace reload true",
              "strict routing true","strict routing false","legacy extreme migration","logic.sound_id locked minecraft:block.note.harp",
              "nfi14.bogo reload true","nfi14.bogo reload false","slot allow global deny","slot deny independent shift",
              "overflow reload size=32","scale reload size=12","rotation reload size=12 angle=-30.0","visual reset"):
        require(any(s in line for line in lines),env+" "+s)
    require(not (clients/"only-server/mods/nfi.jar").exists(),"unpaired fixture")
    if env!="only":
        for stage in ("click","drag","off","reset","reload"):
            for setting in ("prevent_click","prevent_drag"):
                require(any("server."+setting+" "+stage in line for line in lines),env+" "+stage)
    report.extend(lines)
    print(env,number)

text,hooks=read(paired/"remote-server")
require("InventoryPlayer APPLIED 9/9" in hooks,"Dedicated inventory hooks")
probes=re.findall("PROBE (.*)",text)
require(len(probes)==4 and all(any(s.startswith("PASS mask="+str(i)+" ") for s in probes) for i in range(4)), probes)
report.extend([hooks.splitlines()[2],*probes])
blend=(root/"tests/round7-results.txt").read_text("utf8")
require(digest in blend and "CHECK OK Bogo off releases only own mirror" in blend and "CHECK OK Bogo on restores mirror" in blend,"Bogo")
print("server",len(probes))
output=root/"tests/round7-options.txt"
output.write_text("\n".join(report)+"\n","utf8")
if "--record" in sys.argv:
    file=root/"tests/option-checks.json"
    state=json.loads(file.read_text("utf8"))
    require(features==state["pending"] and not set(features)&set(state["passed"]),"draw")
    state["history"].append(dict(round=7,sha256=digest,random=features,passed=features,failed=[],
        environments=["solo","remote","only"],scope="GUI and game callback checks. Server settings solo/paired, Bogo mirror in Cleanroom. See ROUND7.md.",
        evidence=output.name))
    state["passed"].extend(features)
    state["pending"]=[]
    file.write_text(json.dumps(state,indent=2)+"\n","utf8")
