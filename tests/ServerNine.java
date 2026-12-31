package mycraft.yuyears.neofavoriteitems.legacy;
import java.util.*;
import java.lang.reflect.Method;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Loopback fixture only. Exercise isolated server callbacks and restore the fixture. */
@Mod(modid="nfi_nine_probe",version="1",acceptableRemoteVersions="*")
public class ServerNine {
    private final Set<Integer> seen=new HashSet<>();
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    @SubscribeEvent public void check(TickEvent.PlayerTickEvent e)throws Exception{
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof EntityPlayerMP))return;
        EntityPlayerMP p=(EntityPlayerMP)e.player;
        ServerLocks s=ServerLocks.state(p.field_71135_a);
        if(s==null||!s.locked(0)||!s.remote)return;
        int mode=Vault.death;
        if(seen.add(mode)){
            boolean ok=DeathNine.exercise(p,mode);
            System.out.println("PROBE "+(ok?"PASS":"FAIL")+" death="+mode);
        }
    }
}
