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

/** Loopback fixture only. Observe server-side choices without mutating inventory. */
@Mod(modid="nfi_eight_probe",version="1",acceptableRemoteVersions="*")
public class ServerEight {
    private final Set<Integer> seen=new HashSet<>();
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    @SubscribeEvent public void check(TickEvent.PlayerTickEvent e)throws Exception{
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof EntityPlayerMP))return;
        EntityPlayerMP p=(EntityPlayerMP)e.player;
        ServerLocks s=ServerLocks.state(p.field_71135_a);
        if(s==null||!s.locked(0)||!s.remote||!s.policy.allow(0,Policy.Action.SHIFT))return;
        boolean quick=Rules.local().lockBehavior.preventQuickMove;
        boolean persist=Vault.persistent;
        int mask=(quick?1:0)+(persist?2:0);
        if(!seen.add(mask))return;
        Container c=p.field_71070_bA;
        Method action=ServerLocks.class.getDeclaredMethod("blocked",EntityPlayerMP.class,Container.class,Slot.class,int.class,ClickType.class);
        action.setAccessible(true);
        boolean block=(boolean)action.invoke(s,p,c,c.func_75139_a(36),0,ClickType.QUICK_MOVE);
        boolean ok=block==quick&&(Vault.server(p.field_71135_a)!=null)==persist;
        System.out.println("PROBE "+(ok?"PASS":"FAIL")+" mask="+mask+" quick="+block+" persist="+persist);
    }
}
