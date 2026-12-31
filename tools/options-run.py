from pathlib import Path as P
import subprocess as sp,sys,os,shutil,tempfile,time
java=r'D:\Download-D\Java\Java8\bin\java.exe'
w=P.cwd()
root=P(tempfile.mkdtemp(dir=w,prefix="opts-"))
P({'15':'latest-stress.txt','12':'latest-recovery.txt','13':'latest-bag.txt'}.get(os.getenv('NFI_OPTIONS_ROUND'),'latest-opts.txt')).write_text(str(root),'utf8')
jar=P(os.environ['NFI_TEST_JAR'])
cp=P('cp8').read_text('utf8').strip()
old=[x.strip('"') for x in P('cleanargs').read_text('utf8').splitlines()]
thirteen=os.environ.get("NFI_OPTIONS_ROUND")=="13"
twelve=os.environ.get("NFI_OPTIONS_ROUND")=="12"
eleven=os.environ.get("NFI_OPTIONS_ROUND")=="11"
ten=eleven or os.environ.get("NFI_OPTIONS_ROUND")=="10"
nine=os.environ.get("NFI_OPTIONS_ROUND")=="9"
def add_bag(folder):
 if thirteen:
  if os.getenv("NFI_DANK")=="1":
   dank=next(P("../v152walk/pack/mods").glob("dankstorage-*.jar"))
   shutil.copyfile(dank,folder/"mods"/dank.name)
  for name in ("enderutilities-1.12.2-0.7.15.jar","ironchest-1.12.2-7.0.72.847.jar","tombstone-1.12.2-4.7.5.jar","Baubles-1.12-1.5.2.jar"):
   shutil.copyfile(P("../v152walk/pack/mods")/name,folder/"mods"/name)
 if nine:
  bag=P(os.environ["NFI_BAG_JAR"])
  shutil.copyfile(bag,folder/'mods'/bag.name)

for env in sys.argv[1:]:
 if env not in ("solo","remote","only"):raise ValueError(env)
 d=root/env
 (d/'mods').mkdir(parents=True)
 shutil.copyfile(jar,d/'mods/nfi.jar')
 add_bag(d)
 shutil.copyfile('optfifteen.jar' if os.environ.get("NFI_OPTIONS_ROUND")=="15" else 'optfourteen.jar' if os.environ.get("NFI_OPTIONS_ROUND")=="14" else 'optthirteen.jar'  if thirteen else 'opttwelve.jar' if twelve else 'opteleven.jar' if eleven else 'optten.jar' if ten else 'optnine.jar' if nine else 'opttest.jar',d/'mods/opttest.jar')
 (d/'options.txt').write_text('version:1343\nguiScale:2\npauseOnLostFocus:false\nrenderDistance:4\nlang:zh_cn\ntutorialStep:none\nsoundCategory_master:0.0\n')
 args=['-Xmx2000M','-Dnfi.mode='+env,'-Dlog4j2.formatMsgNoLookups=true','-Djava.library.path='+str(w/'natives'),'-cp',cp,'net.minecraft.launchwrapper.Launch']+old[old.index('--tweakClass'):]
 if eleven and env=="solo" and os.environ.get("NFI_RAPID")=="1":args.insert(0,"-Dnfi.rapid=true")
 if eleven and env!="solo" and os.getenv("NFI_LATENCY")=="1":args.insert(0,"-Dnfi.delay=true")
 server=None
 try:
  if env!='solo':
   base=P('../dedicated')
   srv=root/(env+'-server')
   (srv/'mods').mkdir(parents=True)
   add_bag(srv)
   for fn in ['server.jar','eula.txt']:shutil.copyfile(base/fn,srv/fn)
   props=(base/'server.properties').read_text('latin1').replace('server-port=25467','server-port=25593')
   if "server-ip=127.0.0.1" not in props.splitlines() or "server-port=25593" not in props.splitlines():raise ValueError("require loopback profile")
   (srv/'server.properties').write_text(props,'latin1')
   if env=='remote':
    shutil.copyfile(jar,srv/'mods/nfi.jar')
    if os.environ.get("NFI_OPTIONS_ROUND") in ("7","8","9","10","11","13"):
     if ten or thirteen:pass
     elif nine:shutil.copyfile("servernine.jar",srv/"mods/servernine.jar")
     elif os.environ.get("NFI_OPTIONS_ROUND")=="8":shutil.copyfile("servereight.jar",srv/"mods/servereight.jar")
     elif P('serverseven.jar').exists():shutil.copyfile('serverseven.jar',srv/'mods/serverseven.jar')
     # Only the loopback fixture's offline Test player edits the temporary rules.
     (srv/"ops.json").write_text('[{"uuid":"444cf323-978c-3e83-9288-612345bfec67","name":"Test","level":2,"bypassesPlayerLimit":false}]','utf8')
    cfg=P('config/NFI/server/server-rules.toml')
    (srv/cfg.parent).mkdir(parents=True)
    import re
    (srv/cfg).write_text(re.sub(r'(?m)^(prevent\w+) = true',r'\1 = false',(base/cfg).read_text('utf8')),'utf8')
   scp=';'.join(cp.split(';')[:-1]+[str(srv/'server.jar')])
   server=sp.Popen([java,'-Xmx1300M','-Dlog4j2.formatMsgNoLookups=true','-cp',scp,'net.minecraft.launchwrapper.Launch','--tweakClass','net.minecraftforge.fml.common.launcher.FMLServerTweaker','nogui'],cwd=srv,stdin=sp.PIPE,stdout=(srv/'console').open('wb'),stderr=sp.STDOUT)
   for _ in range(100):
    if server.poll()!=None:raise RuntimeError('server failed')
    if 'Done (' in (srv/'console').read_text('utf8','ignore'):break
    time.sleep(1)
   else: raise RuntimeError('server timeout')
  sp.run([java]+args,cwd=d,stdout=(d/'console').open('wb'),stderr=sp.STDOUT,timeout=650 if os.environ.get("NFI_OPTIONS_ROUND")=="15" else 250 if thirteen or twelve else 130)
  print(env,[line.split('OPTION ')[1] for line in (d/'console').read_text('utf8','ignore').splitlines() if 'OPTION ' in line and 'OPTION PASS' not in line][-10:],flush=True)
 finally:
  if server and server.poll()==None:
   server.stdin.write(b'stop\n');server.stdin.flush()
   try: server.wait(25)
   except sp.TimeoutExpired:server.terminate()
