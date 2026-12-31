"""Verify isolated world and paired dedicated profiles before recording results."""
from pathlib import Path as P
import os, sys, re, json, hashlib
root=P(__file__).resolve().parents[1]
t=root/"tests"
solo,pair=map(P,sys.argv[1:3])
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
h=digest(P(os.environ["NFI_TEST_JAR"]))
def require(v,reason):
    if not v:raise ValueError(reason)
draw=["DROP","长按时间","SWAP","color_mode_label","详细拦截日志","clip","临时绕过策略","server.prevent_shift_click","数据保存","FOOD"]
lines=["JAR SHA-256 "+h,"Random "+", ".join(draw)]
def installed(folder):
    require(digest(folder/"mods/nfi.jar")==h,folder)
    hooks=(folder/"logs/nfi-hooks.log").read_text("utf8")
    require("failed=0 coreDegraded=false" in hooks,folder)
def check(folder,name,total,labels):
    installed(folder)
    text=(folder/"console").read_text("utf8","replace")
    checks=re.findall(r"OPTION (.*)",text)
    require(len(checks)==total+1 and checks[-1]=="DONE "+name+" failures=0" and all(x.startswith("PASS "+name+" ") for x in checks[:-1]),(name,len(checks),checks[-3:]))
    for label in labels:require("PASS "+name+" "+label in checks,label)
    lines.extend(["",name,*checks])
    print(name,total)
check(solo/"solo","solo",49,["persist false","persist true","reenable live=3 disk=3","hold 750 enabled=true","SWAP DROP FOOD bypass","trace","clip color","shift","old bits","backup recovery","blocked overwrite","save after repair","bag socket reload","exhaustion memory","dimension -1","dimension 1","dimension 0","v14 upgraded","return to first world","offline mode transition"]+["death %d drops=%d"%(i,d) for i,d in enumerate([5,5,1,0])]+["respawn server "+str(i) for i in range(4)])
installed(pair/"server")
for i in ("1","2"):
    for who,bits in [("A",8),("B",64)]:
        name=who+i
        check(pair/name,name,3 if i=="1" else 2,["paired","isolated bits="+str(bits)])
    text=(pair/"server"/("console"+i)).read_text("utf8","replace")
    require(all("Trial"+x+" joined the game" in text for x in "AB") and "Stopping server" in text,"server cycle "+i)
    require(max(text.index("Trial"+x+" joined the game") for x in "AB")<min(text.index("Trial"+x+" left the game") for x in "AB"),"overlap "+i)
    lines.append("Restart cycle "+i+" both players joined, clean stop")
for name in ("results","hooks"):
    require((t/("round12-"+name+".txt")).read_text("utf8").startswith(lines[0]),name)
out=t/"round12-options.txt"
out.write_text("\n".join(lines)+"\n","utf8")
if "--record" in sys.argv:
    path=t/"option-checks.json"
    state=json.loads(path.read_text())
    require(len(set(state["passed"]))==63 and set(draw)<=set(state["passed"]) and state["history"][-1]["round"]==11,"history")
    state["history"].append(dict(round=12,sha256=h,random=draw,recheck=draw,passed=draw,failed=[],environments=["solo","dedicated"],scope="Storage, death, dimensions, 2 players, server restart. See ROUND12.md.",evidence=out.name))
    path.write_text(json.dumps(state,indent=2)+"\n","utf8")
