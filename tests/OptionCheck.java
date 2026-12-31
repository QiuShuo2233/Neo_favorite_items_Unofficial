package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.*;
import net.minecraft.network.play.client.*;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import java.util.*;
import java.lang.reflect.*;
import mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen;
import mycraft.yuyears.neofavoriteitems.client.ui.control.NfiButton;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

@Mod(modid="nfi_options_test",version="1",acceptableRemoteVersions="*")
public class OptionCheck {
    Minecraft m; Nfi n; int phase,t,bad;
    String env=System.getProperty("nfi.mode","solo");
    Policy.Action[] sample={BREAK,PLACE,EXTRACT,RIGHT,DOUBLE,REFILL,USE,SHIFT,SORT,ATTACK,DROP,THROW,CRAFT};
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    void check(boolean ok,String name){
        System.out.println("OPTION "+(ok?"PASS ":"FAIL ")+env+" "+name);if(!ok)bad++;
    }
    Object field(Object o,String name)throws Exception{
        Field f=o.getClass().getDeclaredField(name); f.setAccessible(true);return f.get(o);
    }
    Policy.Action one;
    boolean expected(Policy.Action a,boolean all){return all||a==one;}
    void configure(boolean allow)throws Exception{
        NeoFavoriteItemsConfigScreen ui=new NeoFavoriteItemsConfigScreen(-1);
        m.func_147108_a(ui);
        Policy draft=(Policy)field(ui,"protection");
        draft.tier=1;
        Method rebuild=ui.getClass().getDeclaredMethod("rebuildWidgetsNow");rebuild.setAccessible(true);rebuild.invoke(ui);
        List<?> rows=(List<?>)field(field(ui,"configPanel"),"rows");
        int found=0;
        for(Object row:rows)for(Policy.Action a:sample)if(a.label.equals(field(row,"label"))){
            NfiButton b=(NfiButton)field(row,"primaryControl");
            if(!b.active)throw new AssertionError("disabled "+a);
            if(draft.allow(-1,a)!=expected(a,allow))b.onClick(0,0);
            found++;
        }
        if(found!=sample.length)throw new AssertionError("rows "+found);
        draft.tier=one!=null&&one!=EXTRACT?0:1;
        Method apply=ui.getClass().getDeclaredMethod("applyDraft");apply.setAccessible(true);apply.invoke(ui);
        m.func_147108_a(null);
        for(Policy.Action a:sample)check(Policy.client.allow(0,a)==expected(a,allow),"UI "+a+" "+expected(a,allow));
    }
    void actions(EntityPlayer p,boolean allow){
        InventoryPlayer inv=p.field_71071_by;
        String k=(one==null?"":"one="+one+" ")+(p instanceof EntityPlayerMP?"server ":"client ")+allow+" ";
        ItemStack old=inv.func_70301_a(0);
        inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,8));
        BlockPos pos=new BlockPos(0,64,0);
        Vec3d vec=new Vec3d(0,64,0);
        try{
            check(MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(p,pos,EnumFacing.UP,vec))!=expected(BREAK,allow),k+"BREAK");
            PlayerInteractEvent.RightClickBlock place=new PlayerInteractEvent.RightClickBlock(p,EnumHand.MAIN_HAND,pos,EnumFacing.UP,vec);
            MinecraftForge.EVENT_BUS.post(place);
            check((place.getUseItem()!=Event.Result.DENY)==expected(PLACE,allow),k+"PLACE");
            check(MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(p,p))!=expected(ATTACK,allow),k+"ATTACK");
            inv.func_70299_a(0,new ItemStack(Items.field_151112_aM,2));
            check(MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p,EnumHand.MAIN_HAND))!=expected(USE,allow),k+"USE");
            inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,8));
            InvWrapper handler=new InvWrapper(inv);
            check(handler.extractItem(0,1,false).func_190916_E()==((one!=null||allow)?1:0),k+"EXTRACT");
            Container c=p.field_71069_bz;
            Slot s=c.func_75139_a(36);
            check(InventoryHooks.sortable(Arrays.asList(s,c.func_75139_a(37)),p,c).size()==(expected(SORT,allow)?2:1),k+"SORT");
            List<Integer> slots=new ArrayList<>(Arrays.asList(0,1));
            check(!InventoryHooks.refill(inv,2,slots)&&slots.contains(0)==expected(REFILL,allow),k+"REFILL");
            check(InventoryHooks.collect(c,s.func_75211_c(),s,p)==expected(DOUBLE,allow),k+"DOUBLE");
            check((inv.func_194014_c(new ItemStack(Blocks.field_150348_b))==0)==expected(CRAFT,allow),k+"CRAFT");
            if(p==m.field_71439_g){
                check(ClickGuard.window(0,36,1,ClickType.PICKUP,p)!=expected(RIGHT,allow),k+"RIGHT");
                check(ClickGuard.window(0,36,0,ClickType.QUICK_MOVE,p)!=expected(SHIFT,allow),k+"SHIFT");
                for(int b=0;b<2;b++)check(ClickGuard.window(0,36,b,ClickType.THROW,p)!=expected(b==0?DROP:THROW,allow),k+(b==0?"DROP":"THROW"));
            }
        }finally{inv.func_70299_a(0,old);}
    }
    void drop(int button){m.field_71442_b.func_187098_a(0,36,button,ClickType.THROW,m.field_71439_g);}
    void verifyCount(int amount,String label)throws Exception{
        int actual=m.field_71439_g.field_71071_by.func_70301_a(0).func_190916_E();
        check(actual==amount,label+" count="+actual);
        if(env.equals("solo"))m.func_71401_C().func_152344_a((Runnable)()->{
            int server=m.func_71401_C().func_184103_al().func_181057_v().get(0).field_71071_by.func_70301_a(0).func_190916_E();
            check(server==amount,label+" integrated="+server);
        }).get();
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>20){
                phase=1;t=0;n=ClickGuard.active;
                if(env.equals("solo"))m.func_71371_a("Options"+System.currentTimeMillis(),"Options",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
                else{
                    ServerData data=new ServerData("Isolated options","127.0.0.1:25593",false);
                    m.func_71351_a(data);m.func_147108_a(new GuiConnecting(m.field_71462_r,m,data));
                }
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(t==45){
                    check(Batch.paired()==!env.equals("only") && Nfi.online()==env.equals("remote"),"mode");
                    m.func_147108_a(null);
                    InventoryPlayer inv=m.field_71439_g.field_71071_by;
                    inv.field_70461_c=0;
                    ItemStack s=new ItemStack(Blocks.field_150348_b,8);
                    inv.func_70299_a(0,s);m.func_147114_u().func_147297_a(new CPacketCreativeInventoryAction(36,s));
                }
                if(t==60){n.set(0,true);configure(false);}
                if(t==78||t==260){
                    boolean allow=t==260;
                    actions(m.field_71439_g,allow);
                    if(env.equals("solo"))m.func_71401_C().func_152344_a((Runnable)()->actions(m.func_71401_C().func_184103_al().func_181057_v().get(0),allow)).get();
                    drop(0);
                }
                if(t==90){verifyCount(8,"single denied");drop(1);}
                if(t==106)verifyCount(8,"whole denied");
                if(t>=110&&t<240){
                    if(t%10==0){one=sample[(t-110)/10];configure(false);}
                    if(t%10==8){
                        actions(m.field_71439_g,false);
                        if(env.equals("solo"))m.func_71401_C().func_152344_a((Runnable)()->actions(m.func_71401_C().func_184103_al().func_181057_v().get(0),false)).get();
                    }
                }
                if(t==240){one=null;configure(true);}
                if(t==272){verifyCount(7,"single allowed");drop(1);}
                if(t==288){verifyCount(0,"whole allowed");System.out.println("OPTION DONE "+env+" failures="+bad);phase=2;m.func_71400_g();}
            }
        }catch(Throwable ex){System.out.println("OPTION FATAL "+env);ex.printStackTrace();phase=2;m.func_71400_g();}
    }
}
