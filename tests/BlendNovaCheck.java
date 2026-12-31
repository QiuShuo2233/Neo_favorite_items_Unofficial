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
import com.cleanroommc.bogosorter.common.network.*;
import com.cleanroommc.bogosorter.common.lock.SlotLock;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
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
        inv.func_70301_a(9).func_151001_c("NFI-locked-11");
        ItemStack locked=inv.func_70301_a(9).func_77946_l();
        List<ISlot> group=new ArrayList<>();
        for(int i=9;i<36;i++){
            Slot slot=wrapped?new SlotItemHandler(new PlayerMainInvWrapper(inv),i,0,0):new Slot(inv,i,0,0);
            group.add(BogoSortAPI.INSTANCE.getSlot(slot));
        }
        for(int pass=0;pass<5;pass++){
            new SortHandler(player,player.field_71069_bz,new Int2ObjectOpenHashMap<>())
                .sortHorizontal(new SlotGroup(new ArrayList<>(group),9));
            verify(ItemStack.func_77989_b(locked,inv.func_70301_a(9)),"Bogo repeat NBT "+pass+" wrapped="+wrapped+" server="+(player instanceof EntityPlayerMP));
        }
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
    void singleEnd() throws Exception {
        GuiContainer g=(GuiContainer)m.field_71462_r;
        Container c=g.field_147002_h;
        int id=at(g,15).field_75222_d;
        var cap=SlotLock.getClientCap();
        long saved=cap.getLockedSlots();
        boolean strict=Policy.client.strict();
        try {
            cap.setLockedSlots(1L<<18);
            Policy.client.strict(false);
            List<IMessage> packets=new ArrayList<>();
            CShortcut transfer=new CShortcut(CShortcut.Type.MOVE_ALL,id);
            BogoClient.dispatch(transfer,c,n.favorites,packets::add);
            verify(packets.size()==3 && packets.get(1)==transfer,"Bogo scoped native shortcut order");
            verify(cap.getLockedSlots()==(1L<<18),"Bogo local capability preserved");
            if(packets.size()==3)server(()->{
                var player=p();
                var guard=ServerLocks.state(player.field_71135_a);
                var serverCap=com.cleanroommc.bogosorter.common.lock.LockSlotCapability.getForPlayer(player);
                long bits=guard.bits, old=serverCap.getLockedSlots();
                try {
                    guard.bits=0;
                    for(IMessage message:packets)((IPacket)message).executeServer(player.field_71135_a);
                    verify(serverCap.getLockedSlots()==(1L<<18),"Bogo server restores prior lock");
                    verify(count(player.field_71071_by,9)==7 && count(player.field_71071_by,35)==5 &&
                        count(player.field_71071_by,15)==0 && count(player.field_71071_by,21)==0,
                        "Bogo native mask alone keeps lock and moves free stacks");
                } finally {
                    guard.bits=bits;
                    serverCap.setLockedSlots(old);
                    chest.func_174888_l();
                    reset(player.field_71071_by);
                }
            });
            packets.clear();
            BogoClient.dispatch(new CHotbarSwap(2,15),c,n.favorites,packets::add);
            verify(packets.size()==1,"single-end free hotbar pair");
            packets.clear();
            BogoClient.dispatch(new CHotbarSwap(0,15),c,n.favorites,packets::add);
            verify(packets.isEmpty(),"single-end protected hotbar pair");
            BogoClient.dispatch(new CShortcut(CShortcut.Type.MOVE_ALL,at(g,9).field_75222_d),c,n.favorites,packets::add);
            verify(packets.isEmpty(),"single-end protected shortcut source");
            CSort sort=new CSort(Collections.emptyList(),Collections.emptyList(),Collections.emptyList(),id,true);
            BogoClient.dispatch(sort,c,n.favorites,packets::add);
            verify(packets.size()==3 && packets.get(1)==sort,"single-end scoped sort");
            packets.clear();
            try {
                BogoClient.dispatch(transfer,c,n.favorites,msg->{
                    if(msg==transfer)throw new IllegalStateException("test send");
                    packets.add(msg);
                });
            } catch(IllegalStateException expected) {
                verify(packets.size()==2 && packets.get(1) instanceof UpdateSlotLock,"restore after failed send");
            }
            Policy.client.strict(true);
            packets.clear();
            BogoClient.dispatch(transfer,c,n.favorites,packets::add);
            verify(packets.isEmpty(),"single-end strict mode");
            verify(!ClickGuard.blocks(n,c,at(g,15),2,ClickType.SWAP,true),"unrelated space key does not block free swap");
        } finally {
            cap.setLockedSlots(saved);
            Policy.client.strict(strict);
        }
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
        terminal=TerminalNine.build(p());
        reset(p().field_71071_by);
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
    static class ForwardingMenu extends OtherMenu {
        ForwardingMenu(EntityPlayer p){super(p,true);}
        @Override public ItemStack func_82846_b(EntityPlayer p,int id){return super.func_82846_b(p,id);}
        @Override protected boolean func_75135_a(ItemStack stack,int start,int end,boolean reverse){
            return super.func_75135_a(stack,start,end,reverse);
        }
        @Override public ItemStack func_184996_a(int id,int button,ClickType type,EntityPlayer p){
            return super.func_184996_a(id,button,type,p);
        }
    }
    static class MixedMenu extends ForwardingMenu {
        MixedMenu(EntityPlayer p){super(p);}
        @Override public ItemStack func_82846_b(EntityPlayer p,int id){
            p.field_71071_by.func_70299_a(9,ItemStack.field_190927_a);
            return super.func_82846_b(p,id);
        }
    }
    static class AlteredMenu extends ForwardingMenu {
        AlteredMenu(EntityPlayer p){super(p);}
        @Override protected boolean func_75135_a(ItemStack stack,int start,int end,boolean reverse){
            return super.func_75135_a(stack,0,end,reverse);
        }
    }
    static class HelperMenu extends OtherMenu {
        HelperMenu(EntityPlayer p){super(p,false);}
        private boolean insertRange(ItemStack stack,int first,int last,boolean reverse){
            return func_75135_a(stack,first,last,reverse);
        }
        public ItemStack func_82846_b(EntityPlayer p,int id){
            Slot src=func_75139_a(id);
            ItemStack stack=src.func_75211_c(),before=stack.func_77946_l();
            if(id!=0||!insertRange(stack,1,28,false))return ItemStack.field_190927_a;
            if(stack.func_190926_b())src.func_75215_d(ItemStack.field_190927_a);
            return before;
        }
    }
    // Modded menu with a reserved button and a disabled range. Normal clicks
    // still use the native merge and collection loops.
    static class CallbackMenu extends OtherMenu {
        int visits;
        CallbackMenu(EntityPlayer p){super(p,true);}
        @Override public ItemStack func_184996_a(int id,int button,ClickType type,EntityPlayer p){
            visits++;
            return super.func_184996_a(id,button,type,p);
        }
    }
    static class CheckedMenu extends OtherMenu {
        CheckedMenu(EntityPlayer p){super(p,true);}
        @Override public ItemStack func_184996_a(int id,int button,ClickType type,EntityPlayer p){
            if(button>1)return ItemStack.field_190927_a;
            return super.func_184996_a(id,button,type,p);
        }
        @Override protected boolean func_75135_a(ItemStack stack,int first,int last,boolean reverse){
            if(first>=last)return false;
            return super.func_75135_a(stack,first,last,reverse);
        }
    }
    static class AutoStoreMenu extends OtherMenu {
        AutoStoreMenu(EntityPlayer p){super(p,false);}
        @Override public ItemStack func_82846_b(EntityPlayer p,int id){
            if(id!=0)return ItemStack.field_190927_a;
            Slot src=func_75139_a(id);
            ItemStack in=src.func_75211_c(),before=in.func_77946_l();
            if(!p.field_71071_by.func_70441_a(in))return ItemStack.field_190927_a;
            if(in.func_190926_b())src.func_75215_d(ItemStack.field_190927_a);
            return before;
        }
    }
    static class UnsafeMenu extends OtherMenu {
        UnsafeMenu(EntityPlayer p){super(p,false);}
        public ItemStack func_82846_b(EntityPlayer p,int id){return ItemStack.field_190927_a;}
    }
    Container upgradeBus(EntityPlayer player)throws Exception{
        Class<?> menu=Class.forName("hellfirepvp.modularmachinery.common.container.ContainerUpgradeBus");
        if(!net.minecraftforge.fml.common.Loader.isModLoaded("modularmachinery"))
            return (Container)menu.getConstructor(EntityPlayer.class).newInstance(player);
        Class<?> bus=Class.forName("hellfirepvp.modularmachinery.common.tiles.TileUpgradeBus");
        var tile=(net.minecraft.tileentity.TileEntity)bus.getConstructor(int.class).newInstance(18);
        tile.func_145834_a(player.field_70170_p);
        return (Container)menu.getConstructor(bus,EntityPlayer.class).newInstance(tile,player);
    }
    void exercise(EntityPlayer player,int mode,int button, int limit)throws Exception{
        var inv=player.field_71071_by;
        reset(inv);
        var old=player.field_71070_bA;
        Container c=mode==0?upgradeBus(player):mode==3?new UnsafeMenu(player):
                mode==4?new ForwardingMenu(player):mode==5?new MixedMenu(player):
                mode==6?new AlteredMenu(player):mode==7?new HelperMenu(player):
                mode==8?new CheckedMenu(player):mode==9?new AutoStoreMenu(player):mode==10?new CallbackMenu(player):new OtherMenu(player,mode==2);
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
            if(mode==3||mode==5||mode==6){
                // The legacy classifier vetoed these at the input stage. Probe the
                // decision only: mode 5 contains a deliberate direct inventory wipe
                // and mode 6 merges back into its source, outside the Slot contract.
                verify(!denied,label+" no item-wide preflight");
                verify(count(inv,9)==32 && stack.func_190916_E()==33,label+" preflight did not mutate inventory");
                if(mode==3) {
                    InventoryOperation.click(c,src,button,ClickType.QUICK_MOVE,player);
                    verify(count(inv,9)==32 && stack.func_190916_E()==33,label+" native no-op preserved");
                }
                return;
            }
            if(limit==33&&mode==0&&button==0){
                verify(InventoryHooks.skip(c.func_75139_a(0),stack),label+" locked partial target protected");
                inv.func_70299_a(9,ItemStack.field_190927_a);
                verify(InventoryHooks.skip(c.func_75139_a(0),stack),label+" locked empty target protected");
                var restored=stack.func_77946_l();restored.func_190920_e(32);inv.func_70299_a(9,restored);
            }
            verify(!denied,label+" quick move allowed");
            if(!denied)InventoryOperation.click(c,src,button,ClickType.QUICK_MOVE,player);
            if(mode==10)verify(((CallbackMenu)c).visits==1,label+" native callback exactly once");
            int target=mode==9 && limit==33 ? 1 : 10;
            int remainder=c.func_75139_a(src).func_75211_c().func_190916_E();
            verify(count(inv,9)==32 && count(inv,target)==(limit==33?33:64) && remainder==33-limit
                && count(inv,0)==(limit==33?0:64) && count(inv,35)==(limit==33?0:64),
                label+" lock="+count(inv,9)+" target="+target+" count="+count(inv,target)+" remainder="+remainder);
        }finally{player.field_71070_bA=old;reset(inv);}
    }
    void openAutoStore(EntityPlayer who){
        var menu=new AutoStoreMenu(who);
        menu.field_75152_c=47;
        menu.func_75139_a(0).func_75215_d(new ItemStack(Blocks.field_150348_b,6));
        who.field_71070_bA=menu;
    }
    void checkAutoStore(EntityPlayer who){
        var inv=who.field_71071_by;
        verify(who.field_71070_bA instanceof AutoStoreMenu
            && who.field_71070_bA.func_75139_a(0).func_75211_c().func_190926_b()
            && count(inv,0)==4 && count(inv,9)==7 && count(inv,15)==23,
            (who instanceof EntityPlayerMP?"server":"client")+" controller Shift skips two locked stacks");
        who.field_71070_bA=who.field_71069_bz;
        reset(inv);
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
    void mirrorCheck()throws Exception{
        var cap=SlotLock.getClientCap();
        long saved=cap.getLockedSlots();
        n.options.sync=true;
        cap.setLockedSlots(2L);
        n.set(0,true);n.set(1,true);
        verify(cap.isSlotLocked(0),"Bogo initial mirror");
        var q=m.field_71474_y.field_74316_C;
        m.field_71439_g.field_71071_by.field_70461_c=0;
        int key=q.func_151463_i();
        var matches=net.minecraft.client.settings.KeyBinding.class.getMethod("isActiveAndMatches",int.class);
        verify(!(boolean)matches.invoke(q,key),"Bogo mirror suppresses world Q");
        try{
            System.setProperty("test.nfi.tab","true");n.sync();
            verify(!cap.isSlotLocked(0)&&cap.isSlotLocked(1),"Tab releases only mirrored Bogo lock");
            verify((boolean)matches.invoke(q,key)&&!ClickGuard.window(0,36,0,ClickType.THROW,m.field_71439_g),"Tab permits Q and throw");
        }finally{System.clearProperty("test.nfi.tab");n.sync();}
        verify(cap.isSlotLocked(0)&&cap.isSlotLocked(1),"Tab release restores Bogo mirror");
        for(var a:List.of(Policy.Action.DROP,Policy.Action.THROW)){
            Policy opts=new Policy();opts.change(-1,a,1);
            Nfi.commitRules(opts,-1);
            verify(!cap.isSlotLocked(0)&&cap.isSlotLocked(1),"Bogo selective release "+a);
            verify((boolean)matches.invoke(q,key)&&n.blocksKey(key,0)==(a!=Policy.Action.DROP),"Bogo world Q with "+a);
            verify(ClickGuard.window(0,36,0,ClickType.THROW,m.field_71439_g)==(a!=Policy.Action.DROP)
                &&ClickGuard.window(0,36,1,ClickType.THROW,m.field_71439_g)==(a!=Policy.Action.THROW),"Bogo independent "+a);
            Nfi.commitRules(new Policy(),-1);
            verify(cap.isSlotLocked(0),"Bogo restored mirror "+a);
        }
        for(var a:List.of(Policy.Action.DRAG,Policy.Action.LEFT)){
            Policy opts=new Policy();opts.change(-1,a,1);
            Nfi.commitRules(opts,-1);
            verify(!cap.isSlotLocked(0)&&cap.isSlotLocked(1),"Bogo mode release "+a);
            Nfi.commitRules(new Policy(),-1);
        }
        Nfi.preferences(Nfi.hud(),false);
        verify(!cap.isSlotLocked(0)&&cap.isSlotLocked(1),"Bogo off releases only own mirror");
        Nfi.preferences(Nfi.hud(),true);
        verify(cap.isSlotLocked(0),"Bogo on restores mirror");
        n.set(0,false);n.set(1,false);Nfi.preferences(Nfi.hud(),false);
        verify(cap.getLockedSlots()==2L,"Bogo own lock kept");
        cap.setLockedSlots(saved);
    }
    void hei(){
        var player=p();
        var inv=player.field_71071_by;
        var menu=player.field_71070_bA;
        var policy=ServerLocks.state(player.field_71135_a).policy;
        var grid=menu.func_75139_a(1);
        for(int i=0;i<3;i++){
            reset(inv);
            if(i==2)policy.change(9,Policy.Action.CRAFT,1);
            var sources=i==0?List.of(9,15):List.of(9);
            mezz.jei.transfer.BasicRecipeTransferHandlerServer.setItems(player,Map.of(0,9),List.of(1,2,3,4),sources,false,false);
            verify(count(inv,9)==(i==2?6:7)&&count(inv,15)==(i==0?16:17)&&grid.func_75211_c().func_190916_E()==(i==1?0:1),
                "HEI actual transfer "+i+" counts "+count(inv,9)+","+count(inv,15)+","+grid.func_75211_c().func_190916_E());
            grid.func_75215_d(ItemStack.field_190927_a);
        }
        policy.change(9,Policy.Action.CRAFT,0);reset(inv);
    }
    void interfaces(){
        var player=p();
        InventoryPlayer inv=player.field_71071_by;
        var ae=new ae2.util.inv.PlayerInternalInventory(inv);
        var state=ServerLocks.state(player.field_71135_a);
        var policy=state.policy;
        policy.tier=1;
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
            Policy policy=p instanceof EntityPlayerMP mp?ServerLocks.state(mp.field_71135_a).policy:Policy.client;
            int savedTier=policy.tier;
            boolean strict=policy.strict();
            try {
                policy.tier=0;
                policy.strict(false);
                for(int mode:new int[]{8,9,10}){
                    exercise(p,mode,0,33);
                    exercise(p,mode,1,4);
                    exercise(p,mode,0,0);
                }
                for(int unsafe:new int[]{3,5,6})exercise(p,unsafe,1,33);
                var menu=new CallbackMenu(p);
                var inv=p.field_71071_by;
                reset(inv);
                if(p==m.field_71439_g) {
                    for(int button=0;button<=1;button++){
                        verify(!ClickGuard.blocks(n,menu,menu.func_75139_a(7),button,ClickType.PICKUP,true),"space free source "+button);
                        verify(ClickGuard.blocks(n,menu,menu.func_75139_a(1),button,ClickType.PICKUP,true),"space locked source "+button);
                    }
                    menu.func_75139_a(0).func_75215_d(new ItemStack(Blocks.field_150348_b,4));
                    verify(!ContainerGuard.blocks(p,menu,menu.func_75139_a(0),0,ClickType.QUICK_MOVE,
                        policy,Rules.local(),false,false,false,n.ender::resolve,n.favorites::locked),
                        "unpaired client passes unlocked transfer");
                    menu.func_75139_a(0).func_75215_d(ItemStack.field_190927_a);
                }
                inv.func_70437_b(new ItemStack(Blocks.field_150348_b,1));
                try {
                    verify(Transfer.hasMerge(),"native collection guard present");
                    if(p==m.field_71439_g)verify(!ClickGuard.blocks(n,menu,menu.func_75139_a(0),0,ClickType.PICKUP_ALL,false),"double click reaches native collection");
                    InventoryOperation.click(menu,0,0,ClickType.PICKUP_ALL,p);
                    verify(count(inv,9)==7 && count(inv,15)==0 && inv.func_70445_o().func_190916_E()==18,
                        "double click collects only unlocked matching stack");
                } finally {inv.func_70437_b(ItemStack.field_190927_a);reset(inv);}
                policy.strict(true);
                for(int tier=0;tier<=1;tier++) {
                    policy.tier=tier;
                    exercise(p,10,1,4);
                    verify(ContainerGuard.blocks(p,menu,menu.func_75139_a(1),0,ClickType.QUICK_MOVE,
                        policy,Rules.local(),false,false,false,
                        slot->PlayerSlots.resolve(slot,inv),i->i==9),"locked source stays protected tier="+tier);
                    for(boolean paired:new boolean[]{false,true}) {
                        for(ClickType type:new ClickType[]{ClickType.QUICK_MOVE,ClickType.PICKUP_ALL}){
                            verify(!ContainerGuard.blocks(p,menu,menu.func_75139_a(7),1,type,
                                policy,Rules.local(),false,paired,false,
                                slot->{if(slot!=menu.func_75139_a(7))throw new AssertionError("unrelated slot probed");
                                    return 15;},i->i==9),"no scan "+type+" tier="+tier+" paired="+paired);
                        }
                    }
                }
            } finally {policy.tier=savedTier;policy.strict(strict);}
            for(int b=0;b<2;b++)exercise(p,0,b,33);
            exercise(p,0,1,4);exercise(p,0,0,0);
            exercise(p,1,0,33);exercise(p,2,1,33);exercise(p,3,0,33);
            exercise(p,4,0,33);exercise(p,4,1,4);exercise(p,5,0,33);exercise(p,6,0,33);exercise(p,7,0,33);exercise(p,7,1,4);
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
    void sourceChecks(){
        var inv=p().field_71071_by;
        var key=AEItemKey.of(new ItemStack(Blocks.field_150348_b));
        for(int i=0;i<36;i++)if(i!=1)inv.func_70299_a(i,new ItemStack(Blocks.field_150346_d,64));
        try{
            var src=ae2.integration.modules.itemlists.transfer.RecipeTransferSources.forPlayer(p(),null,i->true);
            var left=src.refund(new ItemStack(Blocks.field_150348_b,2));
            verify(src.available(key)==0&&left.func_190916_E()==2&&count(inv,1)==2,"full inventory refund returns entire remainder");
            inv.func_70299_a(10,new ItemStack(Blocks.field_150348_b,3));
            var restricted=ae2.integration.modules.itemlists.transfer.RecipeTransferSources.forPlayer(p(),null,i->i!=10);
            verify(restricted.available(key)==0&&restricted.extract(key,2).func_190926_b(),"original source exclusions preserved");
            var taken=src.extract(key,4);
            verify(taken.func_190916_E()==3&&count(inv,1)==2&&count(inv,10)==0,"local recipe source caps extraction");
            verify(src.refund(taken).func_190926_b()&&count(inv,1)==2&&count(inv,10)==3,"local recipe refund respects lock");
        }finally{
            for(int i=0;i<36;i++)if(i!=1)inv.func_70299_a(i,ItemStack.field_190927_a);
        }
    }
    void networkChecks(){
        var inv=p().field_71071_by;
        var menu=(ContainerMEStorage)p().field_71070_bA;
        var store=menu.getHost().getInventory();
        var key=AEItemKey.of(new ItemStack(Blocks.field_150348_b));
        try{
            var energy=ContainerMEStorage.class.getDeclaredField("energySource");
            energy.setAccessible(true);
            var local=ae2.integration.modules.itemlists.transfer.RecipeTransferSources.forPlayer(p(),null,i->true);
            var network=new ae2.integration.modules.itemlists.transfer.NetworkRecipeTransferSource(
                (ae2.api.networking.energy.IEnergySource)energy.get(menu),store,
                ae2.api.networking.security.IActionSource.ofPlayer(p()),store.getAvailableStacks());
            var mixed=new ae2.integration.modules.itemlists.transfer.CompositeRecipeTransferSource(java.util.List.of(local,network));
            verify(mixed.available(key)==17,"recipe availability excludes locked stacks but includes ME");
            var taken=mixed.extract(key,2);
            verify(taken.func_190916_E()==2&&store.getAvailableStacks().get(key)==15&&count(inv,9)==7&&count(inv,0)==4,"ME recipe extraction preserves locked stacks");
            verify(mixed.refund(taken).func_190926_b()&&store.getAvailableStacks().get(key)==17&&count(inv,9)==7&&count(inv,0)==4,"ME recipe refund returns to origin");
        }catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}
    }
    int recipeTick,terminalTick;
    boolean terminalRecipes()throws Exception{
        int step=terminalTick/32,k=terminalTick++%32;
        if(step==TerminalNine.STEPS){
            n.set(1,false);
            Nfi.commitRules(new Policy(),-1);
            server(()->{
                var c=TerminalNine.menu(p());
                for(int i=0;i<9;i++)c.getCraftingMatrix().setItemDirect(i,ItemStack.field_190927_a);
                c.getHost().getInventory().extract(AEItemKey.of(new ItemStack(Blocks.field_150346_d)),3,Actionable.MODULATE,
                    ae2.api.networking.security.IActionSource.ofPlayer(p()));
                reset(p().field_71071_by);
            });
            return true;
        }
        if(k==0){server(()->TerminalNine.fixture(p(),step));TerminalNine.rules(n,step);}
        if(k==15){
            if(step==0||step==5)server(()->TerminalNine.commitCheck(p(),step==5));
            pressure(step==6?4:0);
            // Independently exercise the server when a client ignores the disabled button.
            if(step==0||step==2)TerminalNine.transfer(m.field_71439_g,step);
        }
        if(k==28)server(()->TerminalNine.check(p(),step));
        return false;
    }
    void fixture(EntityPlayer who,int step){
        var inv=who.field_71071_by;
        for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
        inv.func_70299_a(1,new ItemStack(Blocks.field_150348_b,2));
        int free=switch(step){case 1,6->2;case 2,8->1;case 4->6;default->0;};
        if(free>0)inv.func_70299_a(10,new ItemStack(Blocks.field_150348_b,free));
        if(step==8)inv.func_70299_a(1,new ItemStack(Blocks.field_150346_d,2));
        if(step==9){
            inv.func_70299_a(1,new ItemStack(Blocks.field_150344_f,2,0));
            inv.func_70299_a(10,new ItemStack(Blocks.field_150344_f,2,2));
        }
        if(step<6||step>=8){
            var pos=who.func_180425_c().func_177982_a(1,0,0);
            if(who instanceof EntityPlayerMP)who.field_70170_p.func_175656_a(pos,Blocks.field_150462_ai.func_176223_P());
            var c=new ContainerWorkbench(inv,who.field_70170_p,pos);
            c.field_75152_c=82;
            who.field_71070_bA=c;
        }else{
            who.field_71070_bA=who.field_71069_bz;
            for(int i=1;i<=4;i++)who.field_71070_bA.func_75139_a(i).func_75215_d(ItemStack.field_190927_a);
        }
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    void pressure(int step){
        var who=m.field_71439_g;
        var c=who.field_71070_bA;
        var registry=mezz.jei.Internal.getRuntime().getRecipeRegistry();
        mezz.jei.api.recipe.IRecipeCategory cat=registry.getRecipeCategory("minecraft.crafting");
        var recipe=net.minecraft.item.crafting.CraftingManager.func_193373_a(new net.minecraft.util.ResourceLocation(step==9?"minecraft:wooden_pressure_plate":"minecraft:stone_pressure_plate"));
        var wrapper=registry.getRecipeWrapper(recipe,"minecraft.crafting");
        var layout=mezz.jei.gui.recipes.RecipeLayout.create(0,cat,wrapper,null,0,0);
        var button=layout.getRecipeTransferButton();
        button.init(c,who);
        if(c instanceof ae2.container.me.items.ContainerCraftingTerm term){
            var map=new Int2ObjectOpenHashMap<net.minecraft.item.crafting.Ingredient>();
            var ingredient=net.minecraft.item.crafting.Ingredient.func_193369_a(TerminalNine.stone(1));
            map.put(0,ingredient);map.put(1,ingredient);
            var missing=term.findMissingIngredients(map);
            int s=(terminalTick-1)/32;
            System.out.println("PREVIEW step="+s+" missing="+missing.missingSlots()+" button="+button.field_146124_l);
            verify(missing.missingSlots().size()==(s==0?2:s==2?1:0)
                && button.field_146124_l==(s!=0&&s!=2),"terminal preview step="+s);
        }
        System.out.println("PRESSURE "+step+" handler="+registry.getRecipeTransferHandler(c,cat).getClass().getName()+" enabled="+button.field_146124_l);
        if(button.field_146124_l)mezz.jei.transfer.RecipeTransferUtil.transferRecipe(c,layout,who,step==4);
    }
    void dropProbe(int index,String label){
        var player=m.field_71439_g;
        var menu=player.field_71070_bA;
        var slot=menu.field_75151_b.stream().filter(s->Nfi.index(s)==index).findFirst().get();
        int before=count(player.field_71071_by,index);
        for(int i=0;i<2;i++)m.field_71442_b.func_187098_a(menu.field_75152_c,slot.field_75222_d,i,ClickType.THROW,player);
        verify(before>0 && count(player.field_71071_by,index)==before,label+" Q and CtrlQ locked");
    }
    void recipes()throws Exception{
        int step=recipeTick/20, tick=recipeTick++%20;
        if(tick==0){
            server(()->fixture(p(),step));fixture(m.field_71439_g,step);
            n.set(1,true);
            var opts=new Policy();
            if(step==5)opts.tier=1;
            Nfi.commitRules(opts,-1);
            opts.change(1,Policy.Action.CRAFT,step==3||step==5?1:0);
            Nfi.commitRules(opts,1);
        }
        if(step==0 && tick==5)dropProbe(1,"workbench");
        if(tick==7)pressure(step);
        if(tick==17)server(()->{
            var inv=p().field_71071_by;var c=p().field_71070_bA;
            int amount=0;
            for(int i=1;i<=(step<6||step>=8?9:4);i++)amount+=c.func_75139_a(i).func_75211_c().func_190916_E();
            int expect=switch(step){case 0,2,7->0;case 4->6;case 8->1;default->2;};
            verify(count(inv,1)==(step==3||step==5?0:2)&&count(inv,10)==(step==2?1:0)&&amount==expect,
                "pressure step="+step+" locked="+count(inv,1)+" free="+count(inv,10)+" grid="+amount);
        });
        if(step==0&&tick==17)server(this::sourceChecks);
        if(step==9&&tick==19){
            n.set(1,false);Nfi.commitRules(new Policy(),-1);
            server(()->{p().field_71070_bA=p().field_71069_bz;reset(p().field_71071_by);});
            m.field_71439_g.field_71070_bA=m.field_71439_g.field_71069_bz;
            reset(m.field_71439_g.field_71071_by);
            phase=2;t=0;
        }
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r!=null&&m.field_71462_r.getClass().getName().equals(
                    "com.cleanroommc.bogosorter.compat.screen.WarningScreen")
                    &&net.minecraftforge.fml.common.Loader.isModLoaded("inventorytweaks")){
                System.out.println("FIXTURE BogoSorter warned about Inventory Tweaks");
                m.func_147108_a(new GuiMainMenu());
            }
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>25){
                phase=1;t=0;
                m.func_71371_a("NovaMaintenance-"+System.currentTimeMillis(),"NovaMaintenance",new WorldSettings(12,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null&&++t>60){
                phase=8;t=0;m.func_147108_a(null);
                n.options.sync=false;
                server(()->reset(p().field_71071_by));
            }else if(phase==8){recipes();}else if(phase==2){
                ++t;
                if(t==10)mirrorCheck();
                if(t==20){
                    Class.forName("mezz.jei.transfer.BasicRecipeTransferHandler");
                    var c=m.field_71439_g.field_71069_bz;
                    verify(RecipeGuard.sources(List.of(c.func_75139_a(9),c.func_75139_a(15))).equals(List.of(c.func_75139_a(15))),"HEI client source list");
                    server(()->hei());
                }
                if(t==15){n.set(9,true);n.set(35,true);n.set(0,true);}
                if(t==24){
                    server(()->openAutoStore(p()));
                    openAutoStore(m.field_71439_g);
                    m.field_71442_b.func_187098_a(47,0,1,ClickType.QUICK_MOVE,m.field_71439_g);
                }
                if(t==33){
                    checkAutoStore(m.field_71439_g);
                    server(()->checkAutoStore(p()));
                }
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
                if(t==51)singleEnd();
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
                if(t==257)server(()->TerminalNine.radio(p(),true));
                if(t==279){
                    if(terminalTick==0)verify(m.field_71439_g.field_71070_bA instanceof ae2.container.me.items.ContainerWirelessCraftingTerm,"wireless HEI menu");
                    if(terminalTick==TerminalNine.STEPS*32){
                        server(()->{
                            var c=TerminalNine.menu(p());
                            for(int i=0;i<9;i++)c.getCraftingMatrix().setItemDirect(i,ItemStack.field_190927_a);
                            c.getHost().getInventory().extract(AEItemKey.of(new ItemStack(Blocks.field_150346_d)),3,Actionable.MODULATE,
                                ae2.api.networking.security.IActionSource.ofPlayer(p()));
                            p().func_71053_j();
                            reset(p().field_71071_by);
                        });
                        terminalTick=0;n.set(1,false);Nfi.commitRules(new Policy(),-1);
                    }else{terminalRecipes();--t;return;}
                }
                if(t==285)server(()->{
                    verify(terminal.getMainNode().isActive(),"ME network active");
                    ae2.core.gui.GuiOpener.openPartGui(p(),ae2.container.GuiIds.GuiKey.CRAFTING_TERMINAL,terminal);
                });
                if(t==300 && !terminalRecipes()){--t;return;}
                if(t==306)dropProbe(9,"ME terminal");
                if(t==310){
                    verify(m.field_71462_r instanceof ae2.client.gui.me.items.GuiCraftingTerm,"real crafting terminal GUI");
                    aeClick(15);
                }
                if(t==330){server(()->checkCrafting(17,13,5));server(this::networkChecks);server(()->fill(p().field_71071_by));}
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

