package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraft.world.*;
import com.cleanroommc.bogosorter.BogoSortAPI;
import com.cleanroommc.bogosorter.ShortcutHandler;
import com.cleanroommc.bogosorter.api.ISlot;
import com.cleanroommc.bogosorter.common.sort.*;
import com.cleanroommc.bogosorter.common.network.CHotbarSwap;
import ae2.api.config.Actionable;
import ae2.api.stacks.AEItemKey;
import ae2.core.definitions.AEItems;
import ae2.core.gui.locator.GuiHostLocators;
import ae2.container.me.common.ContainerMEStorage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Mod(modid="nfi_nova_test",version="1",dependencies="required-after:neo_favorite_items;required-after:ae2;required-after:bogosorter")
public class NovaMaintenanceCheck {
    Minecraft m;
    Nfi n;
    int phase,t,failures;
    InventoryBasic chest;
    ae2.parts.reporting.CraftingTerminalPart terminal;
    @Mod.EventHandler public void init(FMLPostInitializationEvent event){
        n=ClickGuard.active;
        MinecraftForge.EVENT_BUS.register(this);
    }
    void verify(boolean result,String desc){
        System.out.println((result?"CHECK OK ":"CHECK FAIL ")+desc);
        if(!result)failures++;
    }
    void server(Runnable r)throws Exception{
        m.func_71401_C().func_152344_a(r).get(15,TimeUnit.SECONDS);
    }
    EntityPlayerMP p(){return m.func_71401_C().func_184103_al().func_181057_v().get(0);}
    int count(InventoryPlayer inv,int i){return inv.func_70301_a(i).func_190916_E();}
    void reset(InventoryPlayer inv){
        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
        fill(inv);
    }
    void fill(InventoryPlayer inv){
        inv.func_70299_a(9,new ItemStack(Blocks.field_150348_b,7));
        inv.func_70299_a(15,new ItemStack(Blocks.field_150348_b,17));
        inv.func_70299_a(21,new ItemStack(Blocks.field_150346_d,13));
        inv.func_70299_a(35,new ItemStack(Blocks.field_150346_d,5));
        inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,4));
        inv.func_70299_a(2,new ItemStack(Blocks.field_150346_d,3));
    }
    void sort(EntityPlayer player,boolean wrapped){
        InventoryPlayer inv=player.field_71071_by;
        reset(inv);
        List<ISlot> group=new ArrayList<>();
        for(int i=9;i<36;i++){
            Slot slot=wrapped?new SlotItemHandler(new PlayerMainInvWrapper(inv),i,0,0):new Slot(inv,i,0,0);
            group.add(BogoSortAPI.INSTANCE.getSlot(slot));
        }
        new SortHandler(player,player.field_71069_bz,new Int2ObjectOpenHashMap<>())
            .sortHorizontal(new SlotGroup(group,9));
        int sum=0;
        for(int i=9;i<36;i++)sum+=count(inv,i);
        verify(count(inv,9)==7&&count(inv,35)==5&&sum==42,
            (player instanceof EntityPlayerMP?"server":"client")+" "+(wrapped?"wrapped":"vanilla")+" sort preserves slots and total "+sum);
        verify(count(inv,15)==0&&count(inv,21)==0,
            (player instanceof EntityPlayerMP?"server":"client")+" "+(wrapped?"wrapped":"vanilla")+" unlocked stacks actually sorted");
        reset(inv);
    }
    Slot at(GuiContainer g,int i){
        return g.field_147002_h.field_75151_b.stream().filter(s->Nfi.index(s)==i).findFirst().get();
    }
    boolean pointer(GuiContainer g,Slot s,boolean down){
        var e=new GuiScreenEvent.MouseInputEvent.Pre(g);
        n.pointer(e,g,g.getGuiLeft()+s.field_75223_e+8,g.getGuiTop()+s.field_75221_f+8,0,down,false,false,true,false);
        return e.isCanceled();
    }
    void hover(GuiContainer g,Slot slot)throws Exception{
        var field=GuiContainer.class.getDeclaredField("field_147006_u");
        field.setAccessible(true);field.set(g,slot);
    }
    void chestClick(boolean reverse)throws Exception{
        GuiContainer g=(GuiContainer)m.field_71462_r;
        Slot s=reverse?g.field_147002_h.func_75139_a(0):at(g,15);
        hover(g,s);
        boolean down=pointer(g,s,true);
        verify(!down,"chest space+left press "+(reverse?"reverse":"forward"));
        if(!down)verify(ShortcutHandler.moveAllItems(g,false),"Bogo native shortcut sent");
        pointer(g,s,false);
    }
    void aeClick(int i)throws Exception{
        GuiContainer g=(GuiContainer)m.field_71462_r;
        Slot s=at(g,i);
        hover(g,s);
        boolean down=pointer(g,s,true);
        boolean up=pointer(g,s,false);
        verify(down&&up,"AE native press and release consumed "+i);
        if(!down){
            // The original build forwards this press to the input subscribers.
            System.setProperty("test.nfi.space","true");
            try{
                if(!ShortcutHandler.moveAllItems(g,false)){
                    var click=ae2.client.gui.AEBaseGui.class.getDeclaredMethod("func_184098_a",Slot.class,int.class,int.class,ClickType.class);
                    click.setAccessible(true);click.invoke(g,s,s.field_75222_d,0,ClickType.PICKUP);
                }
            }finally{System.clearProperty("test.nfi.space");}
        }
    }
    void checkAe(long stone,long dirt){
        var player=p();var inv=player.field_71071_by;
        var storage=((ContainerMEStorage)player.field_71070_bA).getHost().getInventory().getAvailableStacks();
        long a=storage.get(AEItemKey.of(new ItemStack(Blocks.field_150348_b)));
        long b=storage.get(AEItemKey.of(new ItemStack(Blocks.field_150346_d)));
        verify(a==stone&&b==dirt,"AE stored "+a+"/"+b+" expected "+stone+"/"+dirt);
        verify(count(inv,9)==7&&count(inv,35)==5&&count(inv,0)==4&&count(inv,8)==1,"AE locks unchanged");
    }
    void buildCraftingTerminal(){
        var player=p();
        var world=player.field_70170_p;
        var pos=player.func_180425_c().func_177982_a(2,0,0);
        var cablePos=pos.func_177982_a(0,0,1);
        var drivePos=pos.func_177982_a(0,0,2);
        world.func_180501_a(pos,ae2.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().func_176223_P(),3);
        world.func_180501_a(drivePos,ae2.core.definitions.AEBlocks.DRIVE.block().func_176223_P(),3);
        var drive=(ae2.tile.storage.TileDrive)world.func_175625_s(drivePos);
        drive.getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_1K.stack());
        world.func_180501_a(cablePos,ae2.core.definitions.AEBlocks.CABLE_BUS.block().func_176223_P(),3);
        var cable=(ae2.tile.networking.TileCableBus)world.func_175625_s(cablePos);
        cable.addPart(ae2.core.definitions.AEParts.GLASS_CABLE.item(ae2.api.util.AEColor.TRANSPARENT),null,player);
        terminal=cable.addPart(ae2.core.definitions.AEParts.CRAFTING_TERMINAL.asItem(),net.minecraft.util.EnumFacing.EAST,player);
        verify(terminal!=null,"real ME crafting terminal built");
        reset(player.field_71071_by);
    }
    void checkCrafting(long stone,long dirt,int lockedDirt){
        var player=p();var inv=player.field_71071_by;
        verify(player.field_71070_bA instanceof ae2.container.me.items.ContainerCraftingTerm,"real crafting terminal container");
        var storage=((ContainerMEStorage)player.field_71070_bA).getHost().getInventory().getAvailableStacks();
        long a=storage.get(AEItemKey.of(new ItemStack(Blocks.field_150348_b)));
        long b=storage.get(AEItemKey.of(new ItemStack(Blocks.field_150346_d)));
        verify(a==stone&&b==dirt,"crafting terminal stored "+a+"/"+b+" expected "+stone+"/"+dirt);
        verify(count(inv,9)==7&&count(inv,35)==lockedDirt&&count(inv,0)==4,"crafting terminal locked slots");
        verify(count(inv,15)==0&&count(inv,21)==0,"crafting terminal free slots transferred");
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>25){
                phase=1;t=0;
                m.func_71371_a("NovaMaintenance-"+System.currentTimeMillis(),"NovaMaintenance",new WorldSettings(12,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null&&++t>60){
                phase=2;t=0;m.func_147108_a(null);
                n.options.sync=false;
                server(()->reset(p().field_71071_by));
            }else if(phase==2){
                ++t;
                if(t==15){n.set(9,true);n.set(35,true);n.set(0,true);}
                if(t==35){
                    server(()->{
                        verify(ServerLocks.state(p().field_71135_a).locked(9),"server received locks");
                        sort(p(),false);sort(p(),true);
                        int a=count(p().field_71071_by,0),b=count(p().field_71071_by,15);
                        new CHotbarSwap(0,15).executeServer(p().field_71135_a);
                        verify(count(p().field_71071_by,0)==a&&count(p().field_71071_by,15)==b,"Bogo hotbar swap protected");
                        reset(p().field_71071_by);
                    });
                    sort(m.field_71439_g,false);sort(m.field_71439_g,true);
                    server(()->{
                        chest=new InventoryBasic("MaintenanceChest",true,27);
                        p().func_71007_a(chest);
                    });
                }
                if(t==65)chestClick(false);
                if(t==85){
                    server(()->{
                        int moved=0;for(int i=0;i<27;i++)moved+=chest.func_70301_a(i).func_190916_E();
                        verify(moved==30&&count(p().field_71071_by,9)==7&&count(p().field_71071_by,35)==5,"chest forward moved "+moved);
                        verify(count(p().field_71071_by,15)==0&&count(p().field_71071_by,21)==0,"chest source unlocked slots moved");
                    });
                    chestClick(true);
                }
                if(t==108){
                    server(()->{
                        int remaining=0;for(int i=0;i<27;i++)remaining+=chest.func_70301_a(i).func_190916_E();
                        verify(remaining==0&&count(p().field_71071_by,9)==7&&count(p().field_71071_by,35)==5,"chest reverse remains "+remaining);
                        p().func_71053_j();
                        reset(p().field_71071_by);
                        var def=AEItems.PORTABLE_ITEM_CELL1K;
                        ItemStack cell=def.stack();
                        def.asItem().injectAEPower(cell,10000,Actionable.MODULATE);
                        p().field_71071_by.func_70299_a(8,cell);
                    });
                }
                if(t==127)server(()->verify(AEItems.PORTABLE_ITEM_CELL1K.asItem().openFromInventory(p(),ae2.core.gui.locator.GuiHostLocators.forInventorySlot(8)),"open AE2S cell"));
                if(t==155)aeClick(15);
                if(t==175){server(()->checkAe(17,13));server(()->fill(p().field_71071_by));}
                if(t==195)aeClick(9);
                if(t==215){server(()->checkAe(34,26));aeClick(0);}
                if(t==235){
                    server(()->checkAe(34,29));
                    verify(count(m.field_71439_g.field_71071_by,9)==7&&count(m.field_71439_g.field_71071_by,15)==0,"AE client synchronized");
                    server(()->{p().func_71053_j();buildCraftingTerminal();});
                }
                if(t==285)server(()->{
                    verify(terminal.getMainNode().isActive(),"ME network active");
                    ae2.core.gui.GuiOpener.openPartGui(p(),ae2.container.GuiIds.GuiKey.CRAFTING_TERMINAL,terminal);
                });
                if(t==310){
                    verify(m.field_71462_r instanceof ae2.client.gui.me.items.GuiCraftingTerm,"real crafting terminal GUI");
                    aeClick(15);
                }
                if(t==330){server(()->checkCrafting(17,13,5));server(()->fill(p().field_71071_by));}
                if(t==350)aeClick(9);
                if(t==370){server(()->checkCrafting(34,26,5));n.set(35,false);server(()->fill(p().field_71071_by));}
                if(t==390)aeClick(21);
                if(t==410){
                    server(()->checkCrafting(51,44,0));
                    System.out.println("CHECK DONE failures="+failures);phase=3;m.func_71400_g();
                }
            }
        }catch(Throwable x){System.out.println("CHECK FATAL");x.printStackTrace();phase=4;m.func_71400_g();}
    }
}

