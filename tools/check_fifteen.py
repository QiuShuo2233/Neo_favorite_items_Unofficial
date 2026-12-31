"""Collect only test markers from disposable profiles, never complete logs."""
from pathlib import Path
import os,re,sys,statistics
from check_game import digest

root=Path(__file__).resolve().parents[1]/"tests"
jar=Path(os.environ["NFI_TEST_JAR"])
h=digest(jar)
before,after=map(Path,sys.argv[1:3])
keys=["opacity_label","DROP","color_mode_label","REFILL","rotation","BREAK","CONVERT","LEFT","仅客户端批量操作","USE"]
def fixture(marker):
    return Path(Path(marker+".txt").read_text("utf-8-sig").strip())
def load(folder,file,sha):
    installed=folder/"mods"/"nfi.jar"
    log=folder/file
    if digest(installed)!=sha or log.stat().st_mtime < installed.stat().st_mtime:
        raise ValueError("wrong jar or stale log "+str(folder))
    return log.read_text("utf8","replace")
def bench(folder,sha):
    log=load(folder,"console-new",sha)
    markers=re.findall(r"(?:BENCH |CHECK OK ).*",log)
    assert markers[-1]=="BENCH DONE" and "BENCH FAIL" not in log
    for name in ("player","large","creative","AE"):
        ns=list(map(int,re.findall("BENCH "+name+r" ns=(\d+)",log)))
        assert len(ns)==5
        print(folder.name,name,statistics.median(ns))
    return markers
old="f3d2fd0245e704a6d60c811e579fef0889de0bdf72c2c985472723036bc3aaf9"
base=bench(before,old)
new=bench(after,h)
groups=lambda data:next(line for line in data if line.startswith("BENCH slots "))
assert groups(base)==groups(new) and "player=true=36" in groups(new)
lines=["JAR SHA-256 "+h,"Random "+", ".join(keys),"","Cleanroom",*new]
def options(folder,mode):
    data=load(folder/mode,"console",h)
    checks=re.findall(r"(?:OPTION (?:PASS|FAIL|DONE) |SOAK tick=).*",data)
    assert checks and checks[-1]=="OPTION DONE "+mode+" failures=0",(folder,mode,checks[-2:])
    assert not any("OPTION FAIL" in x for x in checks)
    print(folder.name,mode,sum(x.startswith("OPTION PASS") for x in checks))
    lines.extend(["",folder.name+" "+mode,*checks])
    return data
for mode in ("remote","only"):
    assert "delay 150ms each way" in options(fixture("r15-delay"),mode)
for label in ("r15-rapid","latest-recovery","latest-bag"):
    options(fixture(label),"solo")
for mode in ("A1","B1","A2","B2"):
    result=options(fixture("latest-pair"),mode)
    if mode=="A1":assert "abrupt transport disconnect" in result
soak=options(fixture("latest-stress"),"solo")
assert "SOAK tick=6100 closed=300" in soak
combo=fixture("r15-combo")
log=load(combo,"console-new",h)
assert "FIXTURE BogoSorter warned about Inventory Tweaks" in log
assert "CHECK DONE failures=0" in log and "CHECK FAIL" not in log and "CHECK FATAL" not in log
checks=re.findall("CHECK OK .*",log)
assert len(checks)==373
assert (combo/"mods/InventoryTweaks-1.63.jar").is_file()
lines.extend(["","BogoSorter 1.6.4 + Inventory Tweaks 1.63 + Mouse Tweaks 3.2.1",*checks])
(root/"round15-before.txt").write_text("\n".join(["JAR SHA-256 "+old,*base,""]),"utf8")
(root/"round15-options.txt").write_text("\n".join(lines)+"\n","utf8")
