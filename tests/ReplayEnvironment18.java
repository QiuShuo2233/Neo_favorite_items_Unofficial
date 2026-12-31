import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
@Mod(modid="nfi_r18_fixture_environment",version="1",acceptableRemoteVersions="*")
public final class ReplayEnvironment18 {
 @Mod.EventHandler public void init(FMLInitializationEvent e){ MinecraftForge.EVENT_BUS.register(this); }
 @SubscribeEvent public void load(WorldEvent.Load e){
  if(!e.getWorld().field_72995_K){
   e.getWorld().func_82736_K().func_82764_b("doMobSpawning","false");
   System.out.println("R18 FIXTURE only: doMobSpawning=false in isolated test world");
  }
 }
}