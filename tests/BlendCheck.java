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
                server(this::setup);
            }else if(phase==2){
                t++;
                if(t==15){n.set(9,true);n.set(10,true);}
                if(t==27){
                    verify(Rules.local().slotBehavior.moveBehavior==SlotMoveBehavior.STAY_AT_POSITION,"default fixed");
                    managers();server(this::sort);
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
                    server(()->new MessageChangeHotbar().swap(player().field_71071_by,2,14));
                }
                if(t==190){
                    assertMark(2,4,"Quark permitted swap follows");
                    server(()->new MessageChangeHotbar().swap(player().field_71071_by,2,14));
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
                    System.out.println("CHECK DONE failures="+failures);phase=3;mc.func_71400_g();
                }
            }
        }catch(Throwable error){System.out.println("CHECK FATAL");error.printStackTrace();phase=4;mc.func_71400_g();}
    }
}
