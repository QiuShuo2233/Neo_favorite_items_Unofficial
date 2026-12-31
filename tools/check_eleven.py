"""Collect only game assertions. Use --record after reviewing the same draw."""
from pathlib import Path
import hashlib, json, os, re, sys

root=Path(__file__).resolve().parents[1]
clients=Path(sys.argv[1])
paired=clients
digest=hashlib.sha256(Path(os.environ["NFI_TEST_JAR"]).read_bytes()).hexdigest()
features=['logic.volume', 'server.prevent_drop', 'STACK', '长按时间', 'server.allow_bypass', 'MEMORY', 'server.auto_unlock_empty', 'DRAG', 'DURABILITY', 'CONVERT']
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

recheck=["DROP","THROW","SWAP","OFF","LEFT","RIGHT","DOUBLE","SHIFT"]
for env,number in [("solo",92),("remote",70),("only",53)]:
    text,hooks=read(clients/env)
    require("InventoryPlayer APPLIED 10/10" in hooks,env)
    lines=re.findall(r"OPTION (.*)",text)
    require(len(lines)==number+1 and lines[-1]=="DONE "+env+" failures=0" and
            all(s.startswith("PASS "+env+" ") for s in lines[:-1]),(env,len(lines),lines[-3:]))
    required=["keys Alt F8 Tab","inherit false","inherit true","explicit deny","explicit allow",
              "off allowed","off denied","report false","report true","material mode","size 13.0/11.0","opacity mode"]
    required+=["independent split preview","draft not committed","split saved","cancel scopes","reset both","volume 70","hold 750 enabled=true"]
    required+=[prefix+a for prefix in ("default ","preview ") for a in "LEFT RIGHT DOUBLE SHIFT DRAG SWAP OFF DROP THROW".split()]
    required+=[a+" "+b for a in ("stack","drag","memory","convert","durability") for b in ("true","false")]
    if env=="solo":
        required+=["wear guard false","wear guard true"]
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
        required+=["server page global shortcut","drop start ","move FOLLOW_ITEM","move STAY_AT_POSITION"]
        for name in ("auto unlock","bypass key","server drop","empty lock","empty fill","server shift","server swap"):
            required.extend([name+" true",name+" false"])
    for label in required:
        require(any(line.startswith("PASS "+env+" "+label) for line in lines),env+" "+label)
    report.extend(lines)
    print(env,number)
report.append("Rapid container and same-tick actions")
text,hooks=read(Path(sys.argv[2])/"solo")
lines=re.findall(r"OPTION (.*)",text)
require(len(lines)==8 and lines[-1]=="DONE solo failures=0" and all(line.startswith("PASS solo ") for line in lines[:-1]),lines)
for name in ("mode","reload discards draft","global swap","same tick apply Q","same tick deny Q","six container switches","rapid chest Q"):
    require(any(line.startswith("PASS solo "+name) for line in lines),name)
report.extend(lines)
print("rapid",len(lines)-1)
text,hooks=read(clients/"remote-server")
require("InventoryPlayer APPLIED 9/9" in hooks,"dedicated hooks")
blend=(root/"tests/round11-results.txt").read_text("utf8")
require(digest in blend,"current build")
for label in ("Bogo repeat NBT 4","Inventory Tweaks refill client 3","Inventory Tweaks refill server 0","workbench Q and CtrlQ locked","ME terminal Q and CtrlQ locked","follow number key server",
              "Bogo world Q with DROP","Bogo world Q with THROW","Bogo allowed swap follows on server","terminal step=0"):
    require("CHECK OK "+label in blend,label)
output=root/"tests/round11-options.txt"
output.write_text("\n".join(report)+"\n","utf8")
if "--record" in sys.argv:
    file=root/"tests/option-checks.json"
    state=json.loads(file.read_text("utf8"))
    require(features==state["pending"] and not state["recheck"] and set(recheck)<=set(state["passed"]) and not set(features)&set(state["passed"]),"draw")
    state["history"].append(dict(round=11,sha256=digest,random=features,recheck=recheck,passed=features+recheck,failed=[],
        environments=["solo","remote","only"],scope="Scope preview, split permissions, sorting and final ten options. See ROUND11.md.",
        evidence=output.name))
    state["passed"].extend(features)
    state["recheck"]=[];state["pending"]=[]
    file.write_text(json.dumps(state,indent=2)+"\n","utf8")
