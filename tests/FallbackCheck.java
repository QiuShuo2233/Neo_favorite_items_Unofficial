package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import ae2.api.config.Actionable;
import ae2.api.stacks.AEItemKey;
import ae2.core.definitions.AEItems;
import ae2.core.gui.locator.GuiHostLocators;
import ae2.core.network.InitNetwork;
import ae2.core.network.serverbound.InventoryActionPacket;
import ae2.helpers.InventoryAction;
import ae2.container.me.common.ContainerMEStorage;
import java.util.concurrent.TimeUnit;
@Mod(modid="nfi_sg_test",version="1",dependencies="required-after:neo_favorite_items;required-after:ae2")
public class FallbackCheck {
    int phase,t;
    Nfi n;
    Minecraft m;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){
        n=ClickGuard.active;
        MinecraftForge.EVENT_BUS.register(this);
    }
    void verify(boolean ok,String desc){
        if(!ok)throw new AssertionError(desc);
        System.out.println("CHECK OK "+desc);
    }
    void server(Runnable r)throws Exception{
        m.func_71401_C().func_152344_a(r).get(15,TimeUnit.SECONDS);
    }
    EntityPlayerMP player(){return m.func_71401_C().func_184103_al().func_181057_v().get(0);}
    void prepare(){
        EntityPlayerMP p=player();
        InventoryPlayer inv=p.field_71071_by;
        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
        var def=AEItems.PORTABLE_ITEM_CELL1K;
        ItemStack cell=def.stack();
        def.asItem().injectAEPower(cell,10000,Actionable.MODULATE);
        inv.func_70299_a(8,cell);
        inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,4));
        inv.func_70299_a(2,new ItemStack(Blocks.field_150346_d,3));
        fill(inv);
    }
    void fill(InventoryPlayer inv){
        inv.func_70299_a(9,new ItemStack(Blocks.field_150348_b,7));
        inv.func_70299_a(15,new ItemStack(Blocks.field_150348_b,17));
        inv.func_70299_a(21,new ItemStack(Blocks.field_150346_d,13));
        inv.func_70299_a(35,new ItemStack(Blocks.field_150346_d,5));
    }
    void open(){
        ServerLocks.state(player().field_71135_a).bits=0;
        verify(ServerLocks.state(player().field_71135_a).bits==0,"server lock mask cleared");
        verify(AEItems.PORTABLE_ITEM_CELL1K.asItem().openFromInventory(player(),GuiHostLocators.forInventorySlot(8)),"open AE2S cell");
    }
    int count(InventoryPlayer inv,int i){return inv.func_70301_a(i).func_190916_E();}
    void check(int stone,int dirt){
        var p=player();
        var c=(ContainerMEStorage)p.field_71070_bA;
        InventoryPlayer inv=p.field_71071_by;
        var storage=c.getHost().getInventory().getAvailableStacks();
        long a=storage.get(AEItemKey.of(new ItemStack(Blocks.field_150348_b)));
        long b=storage.get(AEItemKey.of(new ItemStack(Blocks.field_150346_d)));
        verify(a==stone&&b==dirt,"storage "+a+"/"+b+" expected "+stone+"/"+dirt);
        verify(count(inv,9)==7&&count(inv,35)==5&&count(inv,0)==4&&count(inv,8)==1,"locked stacks and host preserved");
        verify(count(inv,15)==0&&count(inv,21)==0&&count(inv,2)==(dirt==29?0:3),"unlocked sources and other group");
    }
    void click(int i){
        GuiContainer g=(GuiContainer)m.field_71462_r;
        Slot s=g.field_147002_h.field_75151_b.stream().filter(k->Nfi.index(k)==i).findFirst().get();
        int x=g.getGuiLeft()+s.field_75223_e+8,y=g.getGuiTop()+s.field_75221_f+8;
        verify(Nfi.locate(g,x,y)==s,"hit "+i);
        for(boolean down:new boolean[]{true,false}){
            var e=new net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre(g);
            n.pointer(e,g,x,y,0,down,false,false,true,false);
            verify(e.isCanceled(),"suppress original batch "+i+" down="+down);
        }
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>25){
                phase=1;t=0;
                m.func_71371_a("SuperTest-"+System.currentTimeMillis(),"SuperTest",new WorldSettings(12,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
            }else if(phase==1 && m.field_71439_g!=null && m.field_71441_e!=null && ++t>60){
                phase=2;t=0;
                m.func_147108_a(null);
                server(this::prepare);
            }else if(phase==2){
                ++t;
                if(t==15){n.set(9,true);n.set(35,true);n.set(0,true);}
                if(t==32)server(this::open);
                if(t==65){
                    System.out.println("GUI "+m.field_71462_r);
                    ScreenShotHelper.func_148259_a(m.field_71412_D,"before.png",m.field_71443_c,m.field_71440_d,m.func_147110_a());
                    verify(!Batch.paired(),"client-only mode");
                    Policy.client.strict(true);
                    click(15);
                }
                if(t==78){
                    server(()->{
                        var inv=player().field_71071_by;
                        verify(count(inv,15)==17&&count(inv,21)==13&&count(inv,9)==7,"strict leaves entire group");
                    });
                    Policy.client.strict(false);
                    click(15);
                }
                if(t==110){server(()->check(17,13));server(()->fill(player().field_71071_by));}
                if(t==133)click(9);
                if(t==167){server(()->check(34,26));click(0);}
                if(t==202){
                    server(()->check(34,29));
                    var inv=m.field_71439_g.field_71071_by;
                    verify(count(inv,0)==4&&count(inv,9)==7&&count(inv,35)==5&&count(inv,15)==0&&count(inv,21)==0&&count(inv,2)==0,"client inventory synced");
                    System.out.println("CHECK DONE");phase=3;m.func_71400_g();
                }
            }
        }catch(Throwable x){System.out.println("CHECK FAIL");x.printStackTrace();phase=4;m.func_71400_g();}
    }
}

