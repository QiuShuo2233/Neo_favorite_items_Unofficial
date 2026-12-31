"""Two simultaneous players on loopback, then restart with fresh clients."""
from pathlib import Path as P
import subprocess as sp,sys,os,shutil,tempfile,time,uuid,concurrent.futures
java=r'D:\Download-D\Java\Java8\bin\java.exe'
w=P.cwd()
root=P(tempfile.mkdtemp(dir=w,prefix="pair12-"))
P('latest-pair.txt').write_text(str(root),'utf8')
jar=P(os.environ['NFI_TEST_JAR'])
cp=P('cp8').read_text('utf8').strip()
old=[x.strip('"') for x in P('cleanargs').read_text('utf8').splitlines()]

srv=root/"server"
(srv/"mods").mkdir(parents=True)
base=P("../dedicated")
for fn in ("server.jar","eula.txt"):shutil.copyfile(base/fn,srv/fn)
props=(base/"server.properties").read_text("latin1").replace("server-port=25467","server-port=25594")
props=props.replace("max-players=1\n","max-players=2\n")
assert "max-players=2" in props.splitlines()
assert "server-ip=127.0.0.1" in props.splitlines() and "server-port=25594" in props.splitlines()
(srv/"server.properties").write_text(props,"latin1")
shutil.copyfile(jar,srv/"mods/nfi.jar")
def client(env):
 d=root/env
 (d/"mods").mkdir(parents=True)
 shutil.copyfile(jar,d/"mods/nfi.jar")
 shutil.copyfile("opttwelve.jar",d/"mods/test.jar")
 (d/'options.txt').write_text('version:1343\nguiScale:2\npauseOnLostFocus:false\nrenderDistance:4\nlang:zh_cn\ntutorialStep:none\nsoundCategory_master:0.0\n')
 args=['-Xmx2000M','-Dnfi.mode='+env,'-Dlog4j2.formatMsgNoLookups=true','-Djava.library.path='+str(w/'natives'),'-cp',cp,'net.minecraft.launchwrapper.Launch']+old[old.index('--tweakClass'):]

 if env=="A1" and os.getenv("NFI_DISCONNECT")=="1":args.insert(0,"-Dnfi.disconnect=true")
 name="Trial"+env[0]
 args[args.index("--username")+1]=name
 args[args.index("--uuid")+1]=uuid.uuid5(uuid.NAMESPACE_DNS,name).hex
 try:
  with (d/"console").open("wb") as log:
   sp.run([java]+args,cwd=d,stdout=log,stderr=sp.STDOUT,timeout=190,check=True)
 except sp.SubprocessError:
  raise RuntimeError("Client failed, see isolated console: "+env) from None
 text=(d/"console").read_text("utf8","replace")
 print(env,[l.split("OPTION ")[1] for l in text.splitlines() if "OPTION " in l],flush=True)
 assert "OPTION DONE "+env+" failures=0" in text
for i in ("1","2"):
 server=None
 try:
   scp=';'.join(cp.split(';')[:-1]+[str(srv/'server.jar')])
   server=sp.Popen([java,'-Xmx1300M','-Dlog4j2.formatMsgNoLookups=true','-cp',scp,'net.minecraft.launchwrapper.Launch','--tweakClass','net.minecraftforge.fml.common.launcher.FMLServerTweaker','nogui'],cwd=srv,stdin=sp.PIPE,stdout=(srv/'console').open('wb'),stderr=sp.STDOUT)
   for _ in range(100):
    if server.poll()!=None:raise RuntimeError('server failed')
    if 'Done (' in (srv/'console').read_text('utf8','ignore'):break
    time.sleep(1)
   else: raise RuntimeError('server timeout')

   with concurrent.futures.ThreadPoolExecutor(2) as pool:
    list(pool.map(client,["A"+i,"B"+i]))
 finally:
  if server and server.poll()==None:
   server.stdin.write(b"stop\n");server.stdin.flush();server.wait(35)
  shutil.copyfile(srv/"console",srv/("console"+i))
