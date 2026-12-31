package mycraft.yuyears.neofavoriteitems.legacy;
import java.util.*;
import java.lang.reflect.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
/** Test-only dedicated real Forge server. Identical deterministic fake actor/
 * actual container and world ticks against each authenticated runtime. */
@Mod(modid="nfi_perf19",version="1",acceptableRemoteVersions="*")
public class PerfNineteen {
    MinecraftServer server;EntityPlayerMP actor;InventoryBasic ext;Container menu;Object state;
    Field bits;Method guard,click;
    int warm,rep,within;long mark;long[] tick=new long[300];boolean active,done;
    @Mod.EventHandler public void init(FMLInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    @Mod.EventHandler public void serverStarted(FMLServerStartedEvent e){server=FMLCommonHandler.instance().getMinecraftServerInstance();}
    Field field(Class<?> t,String n)throws Exception{Field f=t.getDeclaredField(n);f.setAccessible(true);return f;}
    ItemStack diamonds(int n){return new ItemStack(Items.field_151045_i,n);}
    int count(ItemStack s){return s.func_190926_b()?0:s.func_190916_E();}
    void initBench()throws Exception{
        actor=FakePlayerFactory.get(server.func_71218_a(0),new GameProfile(UUID.fromString("488bd1ff-54b4-4d52-9c2b-0867ff190019"),"NFIPerf19"));
        ext=new InventoryBasic("Perf19",false,9);menu=new ContainerChest(actor.field_71071_by,ext,actor);actor.field_71070_bA=menu;
        Class<?> locks=Class.forName("mycraft.yuyears.neofavoriteitems.legacy.ServerLocks");
        state=locks.getDeclaredConstructor().newInstance();bits=field(locks,"bits");field(locks,"flags").setInt(state,3);
        ((Map)field(locks,"states").get(null)).put(actor.field_71135_a,state);
        guard=locks.getDeclaredMethod("blocked",EntityPlayerMP.class,Container.class,Slot.class,int.class,ClickType.class);guard.setAccessible(true);
        click=Class.forName("mycraft.yuyears.neofavoriteitems.legacy.InventoryOperation").getMethod("click",Container.class,int.class,int.class,ClickType.class,EntityPlayer.class);
    }
    void reset(){
        InventoryPlayer v=actor.field_71071_by;
        for(int i=0;i<36;i++)v.func_70299_a(i,ItemStack.field_190927_a);
        v.func_70299_a(0,diamonds(1));ext.func_70299_a(0,diamonds(3));
    }
    long operate()throws Exception{
        long begin=System.nanoTime();
        if(!(Boolean)guard.invoke(state,actor,menu,menu.func_75139_a(0),0,ClickType.QUICK_MOVE))click.invoke(null,menu,0,0,ClickType.QUICK_MOVE,actor);
        return System.nanoTime()-begin;
    }
    void bench()throws Exception{
        for(int locked=0;locked<=1;locked++){
            bits.setLong(state,locked);
            for(int rep=0;rep<3;rep++){
                long[] values=new long[1500];
                for(int i=0;i<1800;i++){
                    reset();long n=operate();if(i>=300)values[i-300]=n;
                    int total=count(ext.func_70301_a(0));for(int j=0;j<36;j++)total+=count(actor.field_71071_by.func_70301_a(j));
                    if(total!=4||locked==1&&count(actor.field_71071_by.func_70301_a(0))!=1)throw new AssertionError("perf item conservation");
                }
                Arrays.sort(values);System.out.println("P19 OP lock="+locked+" run="+rep+" p50ns="+values[749]+" p95ns="+values[1424]+" count=1500");
            }
        }
        bits.setLong(state,1);
    }
    @SubscribeEvent public void tick(TickEvent.ServerTickEvent e){
        if(server==null||done||e.phase!=TickEvent.Phase.END)return;
        try{
            if(!active){
                if(++warm<100)return;
                initBench();bench();active=true;warm=0;return;
            }
            if(warm++<100)return;
            // Native server tick-time ring uses the previous completed tick,
            // measured by Minecraft, not a synthetic sleep. One real Shift
            // transaction is executed each sample as deterministic workload.
            reset();operate();
            int previous=Math.max(0,server.func_71259_af()-1)%server.field_71311_j.length;
            long n=server.field_71311_j[previous];if(n<=0)return;
            if(within==0)mark=System.nanoTime();
            tick[within++]=n;
            if(within==tick.length){
                double tps=(tick.length-1)*1e9/(System.nanoTime()-mark);Arrays.sort(tick);
                System.out.println("P19 TICK run="+rep+" p95ns="+tick[284]+" p50ns="+tick[149]+" tps="+tps+" count=300");
                within=0;
                if(++rep>=3){
                    ((Map)field(state.getClass(),"states").get(null)).remove(actor.field_71135_a);
                    done=true;System.out.println("P19 DONE");server.func_71263_m();
                }
            }
        }catch(Throwable failure){done=true;failure.printStackTrace();System.out.println("P19 FAILED "+failure);server.func_71263_m();}
    }
}