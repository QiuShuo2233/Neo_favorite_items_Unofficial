"""Validate isolated compatibility runs before recording the round."""
from pathlib import Path as P
import os, sys, re, json, hashlib
root=P(__file__).resolve().parents[1]
t=root/"tests"
clients,dank,auto=map(P,sys.argv[1:4])
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
h=digest(P(os.environ["NFI_TEST_JAR"]))
def require(v,reason):
    if not v:raise ValueError(reason)
draw=["server.prevent_quick_move","z_index","THROW","server.allow_bypass","server.prevent_click","render_size","server.prevent_swap","BREAK","offset","server.prevent_drop"]
lines=["JAR SHA-256 "+h,"Random "+", ".join(draw)]
def verify(folder):
    require(digest(folder/"mods/nfi.jar")==h,folder)
    hooks=(folder/"logs/nfi-hooks.log").read_text("utf8")
    require("failed=0 coreDegraded=false" in hooks,folder)
def check(folder,name,total):
    verify(folder)
    text=(folder/"console").read_text("utf8","replace")
    checks=re.findall(r"OPTION (.*)",text)
    require(len(checks)==total+1 and checks[-1]=="DONE "+name+" failures=0" and all(x.startswith("PASS "+name+" ") for x in checks[:-1]),(name,len(checks),checks[-3:]))
    labels=["break throw reset","render size","z offset 7 13 12","card isolation 1","stale server mask excludes missing card","removed card releases page keeps socket","same page reinsert","handy on same menu","duplicate suspended","bag recovered"]
    if name=="solo":labels+=["server five","server restored","iron chest 3","grave contents 7","no duplicate after respawn"]
    else:labels+=["paired "+str(name=="remote").lower(),"blocked Q after card switch","unlocked Q after card switch"]
    if total==33:labels+=["Dank free 3","Dank locked 4xtile.stone@0"]
    labels+=["bag pickup and shift 0 actions=6","bag pickup and shift 1 actions=6"]
    for label in labels:require("PASS "+name+" "+label in checks,label)
    lines.extend(["",name,*checks])
    print(name,total)
for name,total in (("remote",28),("only",28)):check(clients/name,name,total)
verify(clients/"remote-server")
require(not (clients/"only-server/mods/nfi.jar").exists(),"unpaired")
lines.append("Dank Storage")
check(dank/"solo","solo",33)
for name in ("results","hooks"):
    require((t/("round13-"+name+".txt")).read_text("utf8").startswith(lines[0]),name)
text=(t/"round13-results.txt").read_text("utf8")
for label in ["wireless HEI menu","wireless shift locked=2xtile.stone@0 free=0xtile.air@0 ME=3","wireless crafting menu 7","terminal auto-craft plan 2 without player takes","Inventory Tweaks refill server 3"]:
    require("CHECK OK "+label in text,label)
verify(auto)
checks=re.findall(r"CHECK (.*)",(auto/"console-new").read_text("utf8","replace"))
require(len(checks)==11 and checks[-1]=="DONE" and all(x.startswith("OK ") for x in checks[:-1]),checks)
lines.extend(["","Auto",*checks])
print("Auto",len(checks)-1)
out=t/"round13-options.txt"
out.write_text("\n".join(lines)+"\n","utf8")
if "--record" in sys.argv:
    path=t/"option-checks.json"
    state=json.loads(path.read_text())
    require(len(set(state["passed"]))==63 and set(draw)<=set(state["passed"]) and state["history"][-1]["round"]==12,"history")
    state["history"].append(dict(round=13,sha256=h,random=draw,recheck=draw,passed=draw,failed=[],environments=["solo","remote","only"],scope="Wireless AE2S, bag page, special containers and grave. See ROUND13.md.",evidence=out.name))
    path.write_text(json.dumps(state,indent=2)+"\n","utf8")
