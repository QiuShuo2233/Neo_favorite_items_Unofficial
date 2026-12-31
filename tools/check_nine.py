"""Collect only game assertions. Use --record after reviewing the same draw."""
from pathlib import Path
import hashlib, json, os, re, sys

root=Path(__file__).resolve().parents[1]
clients=Path(sys.argv[1])
paired=clients
digest=hashlib.sha256(Path(os.environ["NFI_TEST_JAR"]).read_bytes()).hexdigest()
features=["logic.sound_feedback", "FOOD", "clip", "logic.pitch", "死亡保护", "PICK", "临时绕过策略", "opacity_label", "手提包内部锁定", "nfi14.hud"]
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

for env,number in [("solo",30),("only",25),("remote",27)]:
    folder=(paired if env=="remote" else clients)/env
    text,hooks=read(folder)
    require("InventoryPlayer APPLIED 10/10" in hooks, env)
    lines=re.findall("OPTION (.*)",text)
    require(len(lines)==number+1 and lines[-1]=="DONE "+env+" failures=0" and
            all(s.startswith("PASS "+env+" ") for s in lines[:-1]), (env,len(lines),lines[-2:]))
    for s in ("sound true","sound false","pitch 0.5","pitch 1.5","hud false","hud true",
              "clip true","clip false","opacity 0.25","opacity 0.75","bypass 0","bypass 1","bypass 2",
              "bag false internal=false player=true","bag true internal=true player=true","bag lock",
              "food EAT true","food EAT false","food DRINK true","food DRINK false",
              "pickup true 10/0","pickup false 8/2"):
        require(any(s in line for line in lines),env+" "+s)
    require(not (clients/"only-server/mods/nfi.jar").exists(),"unpaired fixture")
    if env!="only":
        for mode in range(3):
            require(f"PASS {env} death {mode} actual={mode}" in lines,env+" death setting")
            if env=="solo":require(f"PASS solo death rule {mode}" in lines,"integrated death callback")
    else:
        require("PASS only unpaired no admin" in lines,env)
    report.extend(lines)
    print(env,number)

text,hooks=read(paired/"remote-server")
require("InventoryPlayer APPLIED 9/9" in hooks,"Dedicated inventory hooks")
probes=re.findall("PROBE (.*)",text)
require(len(probes)==3 and set(probes)=={"PASS death="+str(i) for i in range(3)}, probes)
report.extend([hooks.splitlines()[2],*probes])
blend=(root/"tests/round9-results.txt").read_text("utf8")
require(digest in blend,"build")
for step in range(10):
    require("CHECK OK pressure step="+str(step)+" " in blend,step)
for check in ("full inventory refund","original source exclusions","local recipe source","local recipe refund",
              "recipe availability excludes","ME recipe extraction","ME recipe refund"):
    require("CHECK OK "+check in blend,check)
for step in range(10):
    require(blend.count(f"CHECK OK terminal step={step} ")==2,("AE2S versions",step))
    require(f"CHECK OK terminal preview step={step}\n" in blend,("preview",step))
for label in ("commit accepts locked source=false","commit accepts locked source=true",
              "terminal auto-craft plan 2 without player takes","full bag grid refund to ME"):
    require(blend.count("CHECK OK "+label)==2,label)
require("CHECK OK terminal step=10 locked=2 free=0 grid=1 ME=0" in blend,"unrelated partial")
print("server",len(probes))
output=root/"tests/round9-options.txt"
output.write_text("\n".join(report)+"\n","utf8")
if "--record" in sys.argv:
    file=root/"tests/option-checks.json"
    state=json.loads(file.read_text("utf8"))
    require(features==state["pending"] and not set(features)&set(state["passed"]),"draw")
    state["history"].append(dict(round=9,sha256=digest,random=features,recheck=["CRAFT"],passed=features+["CRAFT"],failed=[],
        environments=["solo","remote","only"],scope="GUI and game callback checks. Server settings solo/paired, HEI and AE2S in integrated Cleanroom. See ROUND9.md.",
        evidence=output.name))
    require(state["recheck"]==["CRAFT"] and "CRAFT" not in state["passed"],"recheck")
    state["recheck"]=[]
    state["passed"].extend(features+["CRAFT"])
    state["pending"]=[]
    file.write_text(json.dumps(state,indent=2)+"\n","utf8")
