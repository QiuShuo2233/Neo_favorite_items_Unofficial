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
public class BlendNovaCheck {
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
    void mouseCapture(GuiContainer g)throws Exception{
        var field=yalter.mousetweaks.Main.class.getDeclaredField("mouseState");
        field.setAccessible(true);
        Object old=field.get(null);
        int[] count={0};
        var proxy=java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{yalter.mousetweaks.impl.IMouseState.class},(p,method,args)->{
                if(method.getName().equals("update"))count[0]++;
                return null;
            });
        try{
            field.set(null,proxy);
            yalter.mousetweaks.Main.onMouseInput();
            verify(count[0]==1,"Mouse Tweaks ordinary input");
            var s=at(g,31);
            int x=g.getGuiLeft()+s.field_75223_e+8,y=g.getGuiTop()+s.field_75221_f+8;
            n.pointer(new GuiScreenEvent.MouseInputEvent.Pre(g),g,x,y,0,true,true,false,false,false);
            yalter.mousetweaks.Main.onMouseInput();
            verify(n.favorites.locked(31)&&count[0]==1,"Mouse Tweaks ignores marking gesture");
            n.pointer(new GuiScreenEvent.MouseInputEvent.Pre(g),g,x,y,0,false,true,false,false,false);
            yalter.mousetweaks.Main.onMouseInput();
            verify(count[0]==2,"Mouse Tweaks resumes on release");
            n.set(31,false);
        }finally{field.set(null,old);}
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

    static class OtherMenu extends Container {
        OtherMenu(EntityPlayer player,boolean wrapped){
            func_75146_a(new Slot(new InventoryBasic("External",true,1),0,0,0));
            for(int i=9;i<36;i++)func_75146_a(wrapped?new SlotItemHandler(new PlayerMainInvWrapper(player.field_71071_by),i,0,0):new Slot(player.field_71071_by,i,0,0));
        }
        public boolean func_75145_c(EntityPlayer p){return true;}
        public ItemStack func_82846_b(EntityPlayer p,int id){
            Slot src=func_75139_a(id);
            ItemStack stack=src.func_75211_c(),before=stack.func_77946_l();
            if(id!=0||!func_75135_a(stack,1,28,false))return ItemStack.field_190927_a;
            if(stack.func_190926_b())src.func_75215_d(ItemStack.field_190927_a);
            return before;
        }
    }
    static class UnsafeMenu extends OtherMenu {
        UnsafeMenu(EntityPlayer p){super(p,false);}
        public ItemStack func_82846_b(EntityPlayer p,int id){return ItemStack.field_190927_a;}
    }
    void exercise(EntityPlayer player,int mode,int button, int limit)throws Exception{
        var inv=player.field_71071_by;
        reset(inv);
        var old=player.field_71070_bA;
        Container c=mode==0?(Container)Class.forName("hellfirepvp.modularmachinery.common.container.ContainerUpgradeBus")
            .getConstructor(EntityPlayer.class).newInstance(player):mode==3?new UnsafeMenu(player):new OtherMenu(player,mode==2);
        int src=mode==0?36:0;
        var stack=ae2.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.stack();
        stack.func_190920_e(32);
        for(int i=0;i<36;i++)inv.func_70299_a(i,limit==33?ItemStack.field_190927_a:new ItemStack(Blocks.field_150346_d,64));
        inv.func_70299_a(9,stack.func_77946_l());
        if(limit<33){var partial=stack.func_77946_l();partial.func_190920_e(64-limit);inv.func_70299_a(10,partial);}
        stack.func_190920_e(33);c.func_75139_a(src).func_75215_d(stack);
        player.field_71070_bA=c;
        try{
            boolean denied;
            if(player instanceof EntityPlayerMP mp){
                var guard=ServerLocks.class.getDeclaredMethod("blocked",EntityPlayerMP.class,Container.class,Slot.class,int.class,ClickType.class);
                guard.setAccessible(true);
                denied=(boolean)guard.invoke(ServerLocks.state(mp.field_71135_a),mp,c,c.func_75139_a(src),button,ClickType.QUICK_MOVE);
            }else denied=ClickGuard.blocks(n,c,c.func_75139_a(src),button,ClickType.QUICK_MOVE,false);
            String label=(player instanceof EntityPlayerMP?"server ":"client ")+c.getClass().getSimpleName()+" mode="+mode+" button="+button+" room="+limit;
            if(mode==3){verify(denied,label+" unsupported route protected");return;}
            if(limit==33&&mode==0&&button==0){
                verify(InventoryHooks.skip(c.func_75139_a(0),stack),label+" locked partial target protected");
                inv.func_70299_a(9,ItemStack.field_190927_a);
                verify(InventoryHooks.skip(c.func_75139_a(0),stack),label+" locked empty target protected");
                var restored=stack.func_77946_l();restored.func_190920_e(32);inv.func_70299_a(9,restored);
            }
            verify(!denied,label+" quick move allowed");
            if(!denied)c.func_184996_a(src,button,ClickType.QUICK_MOVE,player);
            verify(count(inv,9)==32&&count(inv,10)==(limit==33?33:64)&&c.func_75139_a(src).func_75211_c().func_190916_E()==33-limit,label+" lock=32 remainder="+c.func_75139_a(src).func_75211_c().func_190916_E());
        }finally{player.field_71070_bA=old;reset(inv);}
    }
    void protocol(){
        var buf=io.netty.buffer.Unpooled.buffer();
        try{
            new Rules().toBytes(buf);
            var request=new Rules();request.fromBytes(buf);
            verify(request.supergiant&&request.destinations&&request.snapshot==null,"new request advertises destination support");
            for(int bit=0;bit<=1;bit++){
                buf.writeByte(2).writeByte(bit).writeByte(0);
                request=new Rules();request.fromBytes(buf);
                verify(request.supergiant&&!request.destinations,"legacy request source only "+bit);
            }
            for(int caps:new int[]{0,1,3}){
                var response=new Rules(mycraft.yuyears.neofavoriteitems.ServerRulesSnapshot.from(Rules.local()),false);
                response.supergiant=caps!=0;response.destinations=caps==3;
                response.toBytes(buf);
                var decoded=new Rules();decoded.fromBytes(buf);
                verify(decoded.supergiant==(caps!=0)&&decoded.destinations==(caps==3)&&!decoded.edit&&buf.readableBytes()==0,"server capability "+caps);
            }
        }finally{buf.release();}
    }
    void interfaces(){
        var player=p();
        InventoryPlayer inv=player.field_71071_by;
        var ae=new ae2.util.inv.PlayerInternalInventory(inv);
        var state=ServerLocks.state(player.field_71135_a);
        var policy=state.policy;
        verify(ae.getStackInSlot(9).func_190916_E()==7,"AE locked item visible");
        for(boolean sim:new boolean[]{true,false}){
            verify(ae.extractItem(9,2,sim).func_190926_b(),"AE denies automated extraction simulate="+sim);
            verify(ae.insertItem(9,new ItemStack(Blocks.field_150346_d,1),sim).func_190916_E()==1,"AE mismatched insert simulate="+sim);
        }
        ae.setItemDirect(9,ItemStack.field_190927_a);
        verify(count(inv,9)==7,"AE direct removal denied");
        policy.change(9,Policy.Action.PICK,2);
        for(boolean sim:new boolean[]{true,false})
            verify(ae.insertItem(9,new ItemStack(Blocks.field_150348_b,2),sim).func_190916_E()==2,"AE automatic stack deny simulate="+sim);
        policy.change(9,Policy.Action.PICK,1);
        verify(ae.insertItem(9,new ItemStack(Blocks.field_150348_b,2),true).func_190926_b()&&count(inv,9)==7,"AE simulation has no side effect");
        verify(ae.insertItem(9,new ItemStack(Blocks.field_150348_b,2),false).func_190926_b()&&count(inv,9)==9,"AE explicit stack allow");
        policy.change(9,Policy.Action.EXTRACT,1);
        verify(ae.extractItem(9,2,false).func_190916_E()==2&&count(inv,9)==7,"AE explicit extract allow");
        policy.change(9,Policy.Action.EXTRACT,0);
        policy.change(9,Policy.Action.PICK,0);
        verify(ae.extractItem(15,3,false).func_190916_E()==3&&count(inv,15)==14,"AE free stack works");
        var handler=new net.minecraftforge.items.wrapper.InvWrapper(inv);
        var wrapped=new OtherMenu(player,true){
            public ItemStack func_184996_a(int id,int btn,ClickType type,EntityPlayer who){
                if(btn==1)throw new IllegalStateException("test exception");
                verify(InventoryOperation.action(inv,9)==Policy.Action.SHIFT,"scoped quick move");
                return handler.insertItem(9,new ItemStack(Blocks.field_150348_b,2),false);
            }
        };
        verify(InventoryOperation.click(wrapped,1,0,ClickType.QUICK_MOVE,player).func_190916_E()==2&&count(inv,9)==7,"Shift distinct from ground pickup");
        try{InventoryOperation.click(wrapped,1,1,ClickType.QUICK_MOVE,player);}catch(IllegalStateException expected){}
        verify(InventoryOperation.action(inv,9)==null,"context cleared on exception");
        verify(handler.insertItem(9,new ItemStack(Blocks.field_150348_b,2),false).func_190926_b()&&count(inv,9)==9,"automatic input restored");
        reset(inv);
    }
    void exercises(EntityPlayer p){
        try{
            for(int b=0;b<2;b++)exercise(p,0,b,33);
            exercise(p,0,1,4);exercise(p,0,0,0);
            exercise(p,1,0,33);exercise(p,2,1,33);exercise(p,3,0,33);
        }catch(Exception ex){throw new RuntimeException(ex);}
    }
    void take(int button, net.minecraft.block.Block block)throws Exception{
        GuiContainer g=(GuiContainer)m.field_71462_r;
        var field=ae2.client.gui.me.common.GuiMEStorage.class.getDeclaredField("repoSlots");
        field.setAccessible(true);
        var key=AEItemKey.of(new ItemStack(block));
        for(Object obj:(List<?>)field.get(g)){
            var s=(ae2.client.gui.me.common.RepoSlot)obj;
            if(s.getEntry()==null||!key.equals(s.getEntry().what()))continue;
            hover(g,s);
            verify(ClickGuard.blocks(n,g.field_147002_h,s,0,ClickType.SWAP,true),"space does not bypass protected hotbar swap");
            var ev=new GuiScreenEvent.MouseInputEvent.Pre(g);
            int x=g.getGuiLeft()+s.field_75223_e+8,y=g.getGuiTop()+s.field_75221_f+8;
            n.pointer(ev,g,x,y,button,true,false,false,true,false);
            verify(!ev.isCanceled(),"ME grid press button "+button+" passed to native handler");
            if(!ev.isCanceled()){
                System.setProperty("test.nfi.space","true");
                try{
                    var click=ae2.client.gui.me.common.GuiMEStorage.class.getDeclaredMethod("func_184098_a",Slot.class,int.class,int.class,ClickType.class);
                    click.setAccessible(true);click.invoke(g,s,s.field_75222_d,button,ClickType.PICKUP);
                }finally{System.clearProperty("test.nfi.space");}
            }
            n.pointer(new GuiScreenEvent.MouseInputEvent.Pre(g),g,x,y,button,false,false,false,true,false);
            return;
        }
        throw new AssertionError("missing grid item "+key);
    }
    void verifyCells(int expectedStored,int expectedFree){
        var inv=p().field_71071_by;
        var cell=ae2.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.stack();
        long left=((ContainerMEStorage)p().field_71070_bA).getHost().getInventory().getAvailableStacks().get(AEItemKey.of(cell));
        int total=0;
        for(int i=0;i<36;i++)if(i!=9&&ItemStack.func_179545_c(inv.func_70301_a(i),cell))total+=count(inv,i);
        verify(left==expectedStored&&total==expectedFree&&count(inv,9)==33,"ME creative energy cells stored="+left+" unlocked="+total+" locked="+count(inv,9));
    }
    void takeResult(int stored,int free){
        var inv=p().field_71071_by;
        long left=((ContainerMEStorage)p().field_71070_bA).getHost().getInventory().getAvailableStacks().get(AEItemKey.of(new ItemStack(Blocks.field_150348_b)));
        int total=0;
        for(int i=0;i<36;i++)if(i!=9&&i!=0&&ItemStack.func_179545_c(inv.func_70301_a(i),new ItemStack(Blocks.field_150348_b)))total+=count(inv,i);
        verify(left==stored&&total==free,"ME remaining "+left+" free "+total+" expected "+stored+"/"+free);
        verify(count(inv,9)==7&&count(inv,0)==4,"ME protected partial stacks unchanged");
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
                        interfaces();exercises(p());sort(p(),false);sort(p(),true);
                        int a=count(p().field_71071_by,0),b=count(p().field_71071_by,15);
                        new CHotbarSwap(0,15).executeServer(p().field_71135_a);
                        verify(count(p().field_71071_by,0)==a&&count(p().field_71071_by,15)==b,"Bogo hotbar swap protected");
                        reset(p().field_71071_by);
                    });
                    protocol();exercises(m.field_71439_g);sort(m.field_71439_g,false);sort(m.field_71439_g,true);
                    server(()->{
                        chest=new InventoryBasic("MaintenanceChest",true,27);
                        p().func_71007_a(chest);
                    });
                }
                if(t==55)mouseCapture((GuiContainer)m.field_71462_r);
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
                    server(()->{
                        var inv=p().field_71071_by;
                        for(int i=0;i<36;i++)if(i!=9&&i!=0)inv.func_70299_a(i,new ItemStack(Blocks.field_150346_d,64));
                    });
                }
                if(t==425)take(1,Blocks.field_150348_b);
                if(t==440)server(()->{takeResult(51,0);p().field_71071_by.func_70299_a(10,new ItemStack(Blocks.field_150348_b,60));});
                if(t==455)take(0,Blocks.field_150348_b);
                if(t==470)server(()->{takeResult(47,64);p().field_71071_by.func_70299_a(11,ItemStack.field_190927_a);});
                if(t==485)take(1,Blocks.field_150348_b);
                if(t==500){
                    server(()->takeResult(0,111));
                    server(()->{
                        var inv=p().field_71071_by;
                        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
                        for(int i:new int[]{9,12,13}){
                            var cell=ae2.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.stack();
                            cell.func_190920_e(i==9?33:i==12?64:32);inv.func_70299_a(i,cell);
                        }
                    });
                }
                if(t==520){
                    GuiContainer g=(GuiContainer)m.field_71462_r;
                    Slot src=at(g,12);
                    for(boolean down:new boolean[]{true,false}){
                        var ev=new GuiScreenEvent.MouseInputEvent.Pre(g);
                        n.pointer(ev,g,g.getGuiLeft()+src.field_75223_e+8,g.getGuiTop()+src.field_75221_f+8,1,down,false,false,true,false);
                        verify(ev.isCanceled(),"space right forward consumed "+down);
                    }
                }
                if(t==540){
                    server(()->verifyCells(96,0));
                    take(0,ae2.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
                }
                if(t==560){
                    server(()->verifyCells(0,96));
                    verify(count(m.field_71439_g.field_71071_by,9)==33,"ME grid client still locked 33");
                    Rules.local().slotBehavior.moveBehavior=mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.SlotMoveBehavior.FOLLOW_ITEM;
                    Policy.client.change(9,Policy.Action.SWAP,1);
                    n.sync();
                }
                if(t==575)server(()->new CHotbarSwap(4,9).executeServer(p().field_71135_a));
                if(t==590){
                    server(()->verify(ServerLocks.state(p().field_71135_a).locked(4)&&count(p().field_71071_by,4)==33,"Bogo allowed swap follows on server"));
                    verify(n.favorites.locked(4)&&!n.favorites.locked(9),"Bogo follow synchronized");
                    System.out.println("CHECK DONE failures="+failures);phase=3;m.func_71400_g();
                }
            }
        }catch(Throwable x){System.out.println("CHECK FATAL");x.printStackTrace();phase=4;m.func_71400_g();}
    }
}

