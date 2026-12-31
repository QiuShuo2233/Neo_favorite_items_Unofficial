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
public class NativeCheck {
    int phase,t;
    ae2.parts.reporting.CraftingTerminalPart terminal;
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
    void protocol()throws Exception{
        var buffer=io.netty.buffer.Unpooled.buffer();
        try{
            new Rules().toBytes(buffer);
            verify(buffer.readableBytes()==3,"query size compatible");
            var incoming=new Rules();incoming.fromBytes(buffer);
            verify(incoming.supergiant&&incoming.snapshot==null,"capability requested");
            buffer.writeZero(3);
            incoming=new Rules();incoming.fromBytes(buffer);
            verify(!incoming.supergiant,"legacy request");
            var method=Rules.class.getDeclaredMethod("supergiantInstalled");
            method.setAccessible(true);
            verify((boolean)method.invoke(null),"server adapter installed");
            for(boolean modern:new boolean[]{false,true}){
                var reply=new Rules(mycraft.yuyears.neofavoriteitems.ServerRulesSnapshot.from(Rules.local()),false);
                reply.supergiant=modern;
                reply.toBytes(buffer);
                verify(buffer.readableBytes()==(modern?17:16),"reply size modern="+modern);
                incoming=new Rules();incoming.fromBytes(buffer);
                verify(!incoming.edit&&incoming.supergiant==modern&&incoming.snapshot.equals(reply.snapshot),"permissions and response modern="+modern);
            }
        }finally{buffer.release();}
    }
    void open(){
        verify(ServerLocks.state(player().field_71135_a).locked(9),"lock synced");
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
    void click(int i)throws Exception{
        GuiContainer g=(GuiContainer)m.field_71462_r;
        Slot s=g.field_147002_h.field_75151_b.stream().filter(k->Nfi.index(k)==i).findFirst().get();
        int x=g.getGuiLeft()+s.field_75223_e+8,y=g.getGuiTop()+s.field_75221_f+8;
        verify(Nfi.locate(g,x,y)==s,"hit "+i);
        for(boolean down:new boolean[]{true,false}){
            var e=new net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre(g);
            n.pointer(e,g,x,y,0,down,false,false,true,false);
            verify(e.isCanceled(),"space left "+i+" consumed down="+down);
        }
        verify(!ClickGuard.blocks(n,g.field_147002_h,s,0,ClickType.PICKUP,true),"pass AE action "+i);
        verify(m.field_71439_g.field_71071_by.func_70445_o().func_190926_b(),"native GUI cursor empty "+i);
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
                    protocol();click(15);
                }
                if(t==84){server(()->check(17,13));server(()->fill(player().field_71071_by));}
                if(t==104)click(9);
                if(t==124){server(()->check(34,26));click(0);}
                if(t==146){
                    server(()->check(34,29));
                    ScreenShotHelper.func_148259_a(m.field_71412_D,"after.png",m.field_71443_c,m.field_71440_d,m.func_147110_a());
                    var inv=m.field_71439_g.field_71071_by;
                    verify(count(inv,0)==4&&count(inv,9)==7&&count(inv,35)==5&&count(inv,15)==0&&count(inv,21)==0&&count(inv,2)==0,"client inventory synced");
                    server(()->{player().func_71053_j();terminal=TerminalNine.build(player());});
                    phase=9;t=0;
                }
            }else if(phase==9){
                if(++t==55)server(()->ae2.core.gui.GuiOpener.openPartGui(player(),ae2.container.GuiIds.GuiKey.CRAFTING_TERMINAL,terminal));
                if(t<85)return;
                int step=(t-85)/30,k=(t-85)%30;
                if(k==0){server(()->TerminalNine.fixture(player(),step));TerminalNine.rules(n,step);}
                if(k==13){
                    if(step==0||step==5)server(()->TerminalNine.commitCheck(player(),step==5));
                    TerminalNine.transfer(m.field_71439_g,step);
                }
                if(k==26)server(()->TerminalNine.check(player(),step));
                if(step==TerminalNine.STEPS&&k==29){
                    phase=13;t=0;TerminalNine.rules(n,0);n.set(10,false);
                }
            }else if(phase==13){
                ++t;
                if(t==12)server(()->TerminalNine.radio(player(),false));
                if(t==35)TerminalNine.move(m,1);
                if(t==42)TerminalNine.move(m,10);
                if(t==60)server(()->TerminalNine.radioCheck(player()));
                if(t==65)server(()->TerminalNine.radio(player(),true));
                if(t<90)return;
                int[] cases={0,1,3,4,5,7};
                int index=(t-90)/32,step=cases[index],k=(t-90)%32;
                if(k==0){
                    verify(m.field_71439_g.field_71070_bA instanceof ae2.container.me.items.ContainerWirelessCraftingTerm,"wireless crafting menu "+step);
                    server(()->TerminalNine.fixture(player(),step));TerminalNine.rules(n,step);
                }
                if(k==15)TerminalNine.transfer(m.field_71439_g,step);
                if(k==28)server(()->TerminalNine.check(player(),step));
                if(index==cases.length-1&&k==31){
                    System.out.println("CHECK DONE");phase=3;m.func_71400_g();
                }
            }
        }catch(Throwable x){System.out.println("CHECK FAIL");x.printStackTrace();phase=4;m.func_71400_g();}
    }
}

