package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraft.world.*;
import invtweaks.api.container.ContainerSection;
import invtweaks.container.*;
import vazkii.quark.base.handler.SortingHandler;
import vazkii.quark.base.network.message.MessageChangeHotbar;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.SlotMoveBehavior;
import java.util.concurrent.TimeUnit;

@Mod(modid="nfi_blend_test",version="1",dependencies="required-after:neo_favorite_items")
public class BlendCheck {
    Minecraft mc;
    Nfi n;
    int phase,t,failures;
    @Mod.EventHandler public void init(FMLPostInitializationEvent event){
        n=ClickGuard.active;
        MinecraftForge.EVENT_BUS.register(this);
    }
    void verify(boolean ok,String name){
        System.out.println("CHECK "+(ok?"OK ":"FAIL ")+name);
        if(!ok)failures++;
    }
    void server(Runnable check)throws Exception {
        mc.func_71401_C().func_152344_a(check).get(15,TimeUnit.SECONDS);
    }
    EntityPlayerMP player(){return mc.func_71401_C().func_184103_al().func_181057_v().get(0);}
    int count(InventoryPlayer inv,int i){return inv.func_70301_a(i).func_190916_E();}
    void setup(){
        InventoryPlayer inv=player().field_71071_by;
        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
        inv.func_70299_a(9,new ItemStack(Blocks.field_150348_b,8));
        inv.func_70299_a(15,new ItemStack(Blocks.field_150348_b,12));
        inv.func_70299_a(17,new ItemStack(Blocks.field_150348_b,3));
        inv.func_70299_a(1,new ItemStack(Blocks.field_150346_d,5));
    }
    void verifyTransfer(InventoryPlayer inv,int main,int bar,String label){
        verify(count(inv,9)==8 && count(inv,10)==0 && count(inv,15)==main && count(inv,0)==bar && count(inv,2)==0 && count(inv,17)==0,
            label+" same item lock and free counts "+count(inv,9)+"/"+count(inv,15)+"/"+count(inv,0)+"/"+count(inv,2));
    }
    void market(EntityPlayer who)throws Exception{
        net.blay09.mods.farmingforblockheads.container.ContainerMarket menu=
            new net.blay09.mods.farmingforblockheads.container.ContainerMarket(who,new net.minecraft.util.math.BlockPos(0,64,0));
        Slot input=menu.func_75139_a(0),buy=menu.func_75139_a(1);
        ItemStack payment=new ItemStack(net.minecraft.init.Items.field_151166_bC,1);
        input.func_75215_d(payment);
        verify(!buy.func_82869_a(who) && payment.func_190916_E()==1,"market emerald without selection refuses safely");
        java.lang.reflect.Field selected=menu.getClass().getDeclaredField("selectedEntry");
        selected.setAccessible(true);
        Class<?> entry=selected.getType();
        Object product=java.lang.reflect.Proxy.newProxyInstance(entry.getClassLoader(),new Class<?>[]{entry},
            (proxy,method,args)->method.getName().equals("getCostItem")?
                new ItemStack(net.minecraft.init.Items.field_151166_bC,2):null);
        selected.set(menu,product);
        verify(!buy.func_82869_a(who),"market selected but underpaid");
        payment.func_190920_e(2);
        verify(buy.func_82869_a(who),"market selected and funded");
        selected.set(menu,null);
        verify(!buy.func_82869_a(who) && payment.func_190916_E()==2,"market deselection preserves payment");
    }
    void managers(){
        Container menu=mc.field_71439_g.field_71069_bz;
        ContainerSection section=ContainerSection.INVENTORY;
        for(IContainerManager mgr:new IContainerManager[]{new DirectContainerManager(menu),new MirroredContainerManager(menu)}){
            String name=mgr.getClass().getSimpleName();
            verify(mgr.getSlot(section,0).getSlotIndex()==9,name+" layout");
            verify(!mgr.move(section,0,section,2),name+" source frozen");
            verify(!mgr.moveSome(section,6,section,1,1),name+" target frozen");
            verify(mgr.getFirstEmptyIndex(section)==2,name+" skips empty lock");
        }
    }
    void sort(){
        ServerLocks.state(player().field_71135_a).policy.tier=1;
        InventoryPlayer inv=player().field_71071_by;
        InvWrapper wrapper=new InvWrapper(inv);
        wrapper.setStackInSlot(9,ItemStack.field_190927_a);
        wrapper.setStackInSlot(10,new ItemStack(Blocks.field_150346_d,3));
        verify(count(inv,9)==8&&count(inv,10)==0,"Forge direct protected");
        verify(wrapper.extractItem(9,4,true).func_190926_b()&&wrapper.extractItem(9,4,false).func_190926_b(),"Forge simulate and extract");
        verify(wrapper.getStackInSlot(9).func_190916_E()==8,"reads visible");
        new MessageChangeHotbar().swap(inv,1,9);
        verify(count(inv,1)==5&&count(inv,9)==8,"Quark row protects locked target");
        new MessageChangeHotbar().swap(inv,1,11);
        verify(count(inv,1)==0&&count(inv,11)==5,"Quark free pair moves");
        new MessageChangeHotbar().swap(inv,1,11);
        SortingHandler.sortInventory(wrapper,9,36);
        verify(count(inv,9)==8&&count(inv,10)==0&&count(inv,11)==15&&count(inv,15)==0&&count(inv,17)==0,"Quark sort merges only free slots");
        verify(SorterCompat.dropoff(player(),inv.func_70301_a(9))&&!SorterCompat.dropoff(player(),inv.func_70301_a(11)),"Quark dropoff stack identity");
        verify(SorterCompat.offhand(player(),9)&&!SorterCompat.offhand(player(),11),"Quark offhand permission");
        setup();
        ServerLocks state = ServerLocks.state(player().field_71135_a);
        state.policy.change(9, Policy.Action.SORT, 1);
        SortingHandler.sortInventory(wrapper,9,36);
        verify(count(inv,9)==23 && count(inv,10)==0 && count(inv,15)==0 && count(inv,17)==0,
            "Quark explicit SORT merges exactly 23, empty lock excluded");
        verify(wrapper.extractItem(9,1,false).func_190926_b() && count(inv,9)==23,
            "sort authorization never leaks to extraction");
        state.policy.change(9, Policy.Action.SORT, 0);
        setup();
        inv.field_70461_c=0;
        inv.func_184430_d(9);
        verify(count(inv,9)==8 && count(inv,0)==0,"pick locked source protected");
        inv.func_184430_d(15);
        verify(count(inv,0)==12 && count(inv,15)==0,"unrelated lock permits pick");
        setup();
        inv.field_70461_c=0;
        inv.func_184434_a(new ItemStack(Blocks.field_150348_b));
        verify(count(inv,9)==8 && count(inv,0)==0,"creative pick protects matching source");
        inv.func_184434_a(new ItemStack(Blocks.field_150346_d));
        verify(inv.field_70461_c==1 && count(inv,1)==5,"creative selection of existing hotbar stack");
        inv.field_70461_c=0;
        setup();
        quickMoveSkip();
    }
    void quickMoveSkip(){
    InventoryPlayer inv=player().field_71071_by;
    Container menu=player().field_71069_bz;
    ServerLocks state=ServerLocks.state(player().field_71135_a);
    long saved=state.bits;
    int source=-1;
    for(int k=0;k<menu.field_75151_b.size();k++){
        Slot s=menu.field_75151_b.get(k);
        if(s.field_75224_c==inv&&s.getSlotIndex()==20){source=k;break;}
    }
    verify(SlotGuard.installed()&&source>=0,"slot-level guard installed");
    Policy fresh=new Policy();
    verify(fresh.tier==0,"compatibility default");
    fresh.tier=1;
    fresh.reset(-1);
    verify(fresh.tier==0,"global reset compatibility");
    for(int i=0;i<41;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
    inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,32));
    inv.func_70299_a(20,new ItemStack(Blocks.field_150348_b,16));
    state.bits=saved|1L;
    try{
        boolean denied=ContainerGuard.blocks(player(),menu,menu.func_75139_a(source),0,ClickType.QUICK_MOVE,
            state.policy,Rules.local(),false,false,false,
            slot->ServerLocks.index(player(),menu,slot),index->state.locked(index));
        verify(!denied,"quick move allows alternative destination");
        if(!denied)InventoryOperation.click(menu,source,0,ClickType.QUICK_MOVE,player());
        verify(count(inv,0)==32&&count(inv,1)==16&&count(inv,20)==0,
            "quick move skips locked same-item target");
        inv.func_70299_a(0,ItemStack.field_190927_a);
        inv.func_70299_a(1,ItemStack.field_190927_a);
        inv.func_70299_a(20,new ItemStack(Blocks.field_150348_b,16));
        InventoryOperation.click(menu,source,1,ClickType.QUICK_MOVE,player());
        verify(count(inv,0)==0&&count(inv,1)==16&&count(inv,20)==0,"quick move skips locked empty target");
        verify(!InventoryOperation.active(inv),"slot guard context cleared");
    }finally{
        state.bits=saved;
        setup();
    }
}
    void click(int index,int button,ClickType type){
        mc.field_71442_b.func_187098_a(0,index,button,type,mc.field_71439_g);
    }
    void assertMark(int i,int amount,String label)throws Exception{
        verify(n.favorites.locked(i)&&count(mc.field_71439_g.field_71071_by,i)==amount,label+" client");
        server(()->{
            ServerLocks state=ServerLocks.state(player().field_71135_a);
            verify(state.locked(i)&&count(player().field_71071_by,i)==amount,label+" server");
            verify(state.policy.mode(i,Policy.Action.LEFT)==1,label+" slot override");
        });
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        mc=Minecraft.func_71410_x();
        try{
            if(phase==0&&mc.field_71462_r!=null&&++t>45){
                System.out.println("TEST INIT "+mc.field_71462_r.getClass());phase=1;t=0;
                mc.func_71371_a("Blend-"+System.currentTimeMillis(),"Blend",new WorldSettings(42,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
            }else if(phase==1&&mc.field_71439_g!=null&&mc.field_71441_e!=null&&++t>55){
                phase=2;t=0;mc.func_147108_a(null);n.options.sync=false;
                server(()->{
                    net.minecraft.server.MinecraftServer host=mc.func_71401_C();
                    net.minecraft.command.ICommand cmd=host.func_71187_D().func_71555_a().get("nfi");
                    verify(cmd instanceof HookCommand,"hook command registered");
                    try {cmd.func_184881_a(host,host,new String[]{"hooks"});}
                    catch(Exception ex){throw new AssertionError(ex);}
                    verify(!mycraft.yuyears.neofavoriteitems.bootstrap.HookReport.degraded(),"core adapters healthy");
                    setup();
                });
            }else if(phase==2){
                t++;
                if(t==2){
                    verify(n.settings.func_151463_i()==org.lwjgl.input.Keyboard.KEY_F8,"F8 key bound");
                    net.minecraft.client.settings.KeyBinding.func_74507_a(n.settings.func_151463_i());
                }
                if(t==7){
                    net.minecraft.client.gui.GuiScreen screen=mc.field_71462_r;
                    verify(screen instanceof mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen,"F8 screen opened");
                    verify(screen!=null && screen.field_146294_l>0 && screen.field_146295_m>0,"F8 inherited dimensions");
                    mc.func_147108_a(null);
                }
                if(t==10){
                    verify(mc.field_71462_r==null,"F8 screen closed");
                    market(mc.field_71439_g);
                    server(()->{try{market(player());}catch(Exception ex){throw new RuntimeException(ex);}});
                }
                if(t==15){n.set(9,true);n.set(10,true);}
                if(t==27){
                    verify(Rules.local().slotBehavior.moveBehavior==SlotMoveBehavior.STAY_AT_POSITION,"default fixed");
                    managers();
                    Policy.client.change(10,Policy.Action.SORT,1);
                    IContainerManager mgr=new MirroredContainerManager(mc.field_71439_g.field_71069_bz);
                    verify(mgr.getFirstEmptyIndex(ContainerSection.INVENTORY)==2,
                        "IT preserves independent click restrictions");
                    for(Policy.Action action:new Policy.Action[]{Policy.Action.LEFT,Policy.Action.RIGHT,Policy.Action.STACK})
                        Policy.client.change(10,action,1);
                    verify(mgr.getFirstEmptyIndex(ContainerSection.INVENTORY)==1,"IT permitted empty favorite available");
                    Policy.client.reset(10);
                    server(this::sort);
                    n.set(10,false);
                    Policy.client.change(9,Policy.Action.LEFT,1);
                    Policy.client.change(9,Policy.Action.RIGHT,1);
                    Policy.client.change(9,Policy.Action.SWAP,1);
                    n.sync();
                }
                if(t==42)click(9,1,ClickType.SWAP);
                if(t==55){
                    assertMark(9,5,"fixed swap");
                    click(9,1,ClickType.SWAP);
                }
                if(t==70){
                    Rules.local().slotBehavior.moveBehavior=SlotMoveBehavior.FOLLOW_ITEM;
                    click(9,1,ClickType.SWAP);
                }
                if(t==84){
                    assertMark(1,8,"follow number key");
                    verify(!n.favorites.locked(9),"source released");
                    click(37,1,ClickType.PICKUP);
                }
                if(t==98){
                    assertMark(1,4,"split stays");
                    click(12,0,ClickType.PICKUP);
                }
                if(t==112){
                    verify(!n.favorites.locked(12),"split target remains free");
                    click(37,0,ClickType.PICKUP);
                }
                if(t==126){
                    verify(mc.field_71439_g.field_71071_by.func_70445_o().func_190916_E()==4,"whole stack carried");
                    click(13,0,ClickType.PICKUP);
                }
                if(t==141){
                    assertMark(13,4,"cursor move");
                    verify(!n.favorites.locked(1),"cursor source released");
                    click(13,0,ClickType.QUICK_MOVE);
                }
                if(t==156){
                    assertMark(13,4,"denied shift unchanged");
                    click(13,0,ClickType.PICKUP);
                    click(14,0,ClickType.PICKUP);
                }
                if(t==175){
                    assertMark(14,4,"rapid pickup and placement");
                    server(()->{
                        InventoryPlayer inv=player().field_71071_by;
                        inv.func_70299_a(2,inv.func_70301_a(14).func_77946_l());
                        new MessageChangeHotbar().swap(inv,2,14);
                    });
                }
                if(t==190){
                    assertMark(2,4,"Quark permitted swap follows");
                    server(()->{
                        InventoryPlayer inv=player().field_71071_by;
                        new MessageChangeHotbar().swap(inv,2,14);
                        inv.func_70299_a(2,ItemStack.field_190927_a);
                    });
                }
                if(t==205){
                    assertMark(14,4,"Quark return");
                    Policy.client.change(14,Policy.Action.SHIFT,1);
                    n.sync();
                }
                if(t==220)click(14,0,ClickType.QUICK_MOVE);
                if(t==235){
                    assertMark(0,4,"player shift follows");
                    n.set(0,false);
                    Rules.local().slotBehavior.moveBehavior=SlotMoveBehavior.STAY_AT_POSITION;
                    server(this::setup);
                }
                if(t==251){n.set(9,true);n.set(10,true);}
                if(t==269){
                    mc.func_147108_a(new net.minecraft.client.gui.inventory.GuiInventory(mc.field_71439_g));
                    invtweaks.InvTweaksHandlerSorting sorter=new invtweaks.InvTweaksHandlerSorting(mc,
                        invtweaks.InvTweaks.getConfigManager().getConfig(),ContainerSection.INVENTORY,
                        invtweaks.api.SortingMethod.INVENTORY,9);
                    sorter.sort();
                    java.lang.reflect.Field f=sorter.getClass().getDeclaredField("frozenSlots");
                    f.setAccessible(true);
                    boolean[] frozen=(boolean[])f.get(sorter);
                    verify(frozen[0]&&frozen[1],"Inventory Tweaks actual sort frozen slots");
                }
                if(t==322){
                    server(()->{
                        InventoryPlayer inv=player().field_71071_by;
                        int total=inv.func_70445_o().func_190916_E();
                        for(int i=0;i<36;i++)total+=count(inv,i);
                        verify(count(inv,9)==8&&count(inv,10)==0&&total==28,"Inventory Tweaks sorted locks and total "+total);
                    });
                    mc.func_147108_a(null);
                    Policy.client.tier=0;
                    n.sync();
                    server(()->{
                        setup();
                        // Give Inventory Tweaks an occupied selected slot so auto-refill
                        // cannot move the reserve stack between assertions.
                        InventoryPlayer inv=player().field_71071_by;
                        inv.func_70299_a(0,inv.func_70301_a(17));
                        inv.func_70299_a(17,ItemStack.field_190927_a);
                        inv.func_70299_a(2,new ItemStack(Blocks.field_150348_b,16));
                    });
                }
                if(t==340)click(38,1,ClickType.QUICK_MOVE);
                if(t==355){
                    verifyTransfer(mc.field_71439_g.field_71071_by,28,3,"client inbound");
                    server(()->verifyTransfer(player().field_71071_by,28,3,"server inbound"));
                    click(15,0,ClickType.QUICK_MOVE);
                }
                if(t==370){
                    verifyTransfer(mc.field_71439_g.field_71071_by,0,31,"client outbound");
                    server(()->verifyTransfer(player().field_71071_by,0,31,"server outbound"));
                    server(()->{
                        setup();
                        InventoryPlayer v=player().field_71071_by;
                        v.func_70299_a(15,ItemStack.field_190927_a);
                        v.func_70299_a(17,ItemStack.field_190927_a);
                        v.func_70299_a(0,v.func_70301_a(1));v.func_70299_a(1,ItemStack.field_190927_a);
                    });
                }
                if(t==385||t==425){
                    invtweaks.InvTweaks.getConfigManager().getAutoRefillHandler().autoRefillSlot(28,"minecraft:stone",0);
                }
                if(t==410||t==455){
                    int expected=t==410?0:3;
                    InventoryPlayer client=mc.field_71439_g.field_71071_by;
                    verify(count(client,9)==8&&count(client,1)==expected&&count(client,15)==0,
                        "Inventory Tweaks refill client "+expected+" actual "+count(client,1)+"/"+count(client,9)+"/"+count(client,15));
                    server(()->{
                        InventoryPlayer v=player().field_71071_by;
                        verify(count(v,9)==8&&count(v,1)==expected&&count(v,15)==0,
                            "Inventory Tweaks refill server "+expected+" actual "+count(v,1)+"/"+count(v,9)+"/"+count(v,15));
                        if(expected==0)v.func_70299_a(15,new ItemStack(Blocks.field_150348_b,3));
                    });
                }
                if(t==460){
                    System.out.println("CHECK DONE failures="+failures);phase=3;mc.func_71400_g();
                }
            }
        }catch(Throwable error){System.out.println("CHECK FATAL");error.printStackTrace();phase=4;mc.func_71400_g();}
    }
}
