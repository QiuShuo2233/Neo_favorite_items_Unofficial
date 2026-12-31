"""Collect only game assertions. Use --record after reviewing the same draw."""
from pathlib import Path
import hashlib, json, os, re, sys

root=Path(__file__).resolve().parents[1]
clients=Path(sys.argv[1])
paired=clients
digest=hashlib.sha256(Path(os.environ["NFI_TEST_JAR"]).read_bytes()).hexdigest()
features=["server.lock_empty", "OFF", "material_mode_label", "收藏状态移动方式", "异常自动报告", "server.prevent_swap", "server.allow_into_locked_empty", "opacity_behavior_label", "render_size", "server.prevent_shift_click"]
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

recheck=["DROP","THROW","SWAP"]
for env,number in [("solo",46),("remote",26),("only",17)]:
    text,hooks=read(clients/env)
    require("InventoryPlayer APPLIED 10/10" in hooks,env)
    lines=re.findall(r"OPTION (.*)",text)
    require(len(lines)==number+1 and lines[-1]=="DONE "+env+" failures=0" and
            all(s.startswith("PASS "+env+" ") for s in lines[:-1]),(env,len(lines),lines[-3:]))
    required=["keys Alt F8 Tab","inherit false","inherit true","explicit deny","explicit allow",
              "off allowed","off denied","report false","report true","material mode","size 13.0/11.0","opacity mode"]
    if env=="solo":
        required+=["swap client=3xtile.sapling","world Q denied","world CtrlQ denied","sapling placed",
                   "no forbidden item entities 0","GUI Q and CtrlQ denied","GUI Q allowed","GUI CtrlQ denied",
                   "GUI Q denied","GUI CtrlQ allowed","default swap denied","second lock denies","rapid seven swaps",
                   "world Q allowed after swap","world CtrlQ allowed","reconnect client=","reconnect settings",
                   "survival Q","chest Q"]
    else:
        required+=["remote swap","remote denied","remote Q after swap"]
    if env=="only":
        required+=["no remote settings"]
        require(not (clients/"only-server/mods/nfi.jar").exists(),"unpaired fixture")
    else:
        required+=["move FOLLOW_ITEM","move STAY_AT_POSITION"]
        for name in ("empty lock","empty fill","server shift","server swap"):
            required.extend([name+" true",name+" false"])
    for label in required:
        require(any(line.startswith("PASS "+env+" "+label) for line in lines),env+" "+label)
    report.extend(lines)
    print(env,number)
text,hooks=read(clients/"remote-server")
require("InventoryPlayer APPLIED 9/9" in hooks,"dedicated hooks")
blend=(root/"tests/round10-results.txt").read_text("utf8")
require(digest in blend,"current build")
for label in ("workbench Q and CtrlQ locked","ME terminal Q and CtrlQ locked","follow number key server",
              "Bogo world Q with DROP","Bogo world Q with THROW","Bogo allowed swap follows on server","terminal step=0"):
    require("CHECK OK "+label in blend,label)
output=root/"tests/round10-options.txt"
output.write_text("\n".join(report)+"\n","utf8")
if "--record" in sys.argv:
    file=root/"tests/option-checks.json"
    state=json.loads(file.read_text("utf8"))
    require(features==state["pending"] and state["recheck"]==recheck and not set(features+recheck)&set(state["passed"]),"draw")
    state["history"].append(dict(round=10,sha256=digest,random=features,recheck=recheck,passed=features+recheck,failed=[],
        environments=["solo","remote","only"],scope="Creative swaps, throws, reconnect, server checks and option UI. See ROUND10.md.",
        evidence=output.name))
    state["passed"].extend(features+recheck)
    state["recheck"]=[];state["pending"]=[]
    file.write_text(json.dumps(state,indent=2)+"\n","utf8")
