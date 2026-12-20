package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.*;
import net.minecraft.client.settings.*;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.InventoryPlayer;
import java.util.*;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import appeng.api.AEApi;
import appeng.client.gui.implementations.GuiCraftingTerm;
import appeng.parts.reporting.PartCraftingTerminal;
import appeng.helpers.WirelessTerminalGuiObject;
import com.github.aeddddd.ae2enhanced.client.gui.GuiOmniTerm;
import com.github.aeddddd.ae2enhanced.item.ItemOmniWirelessTerminal;
import net.minecraft.item.Item;
@Mod(modid="nfi_test",version="1",dependencies="required-after:neo_favorite_items;required-after:appliedenergistics2;required-after:ae2enhanced")
public class AeCheck {
    int phase,t;
    Nfi n;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){
        for(Object ch:AEApi.instance().storage().storageChannels())System.out.println("AE CHECK channel "+ch.getClass().getName());
        n=ClickGuard.active;
        MinecraftForge.EVENT_BUS.register(this);
    }
    void verify(boolean ok,String desc){if(!ok)throw new AssertionError(desc);System.out.println("CHECK OK "+desc);}
    void shot(Minecraft m,String file){ScreenShotHelper.func_148259_a(m.field_71412_D,file+".png",m.field_71443_c,m.field_71440_d,m.func_147110_a());}

    boolean press(GuiContainer g,Slot s,int button,boolean down,boolean mark,boolean bypass,boolean space,boolean shift){
        net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre e=new net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre(g);
        n.pointer(e,g,g.getGuiLeft()+s.field_75223_e+8,g.getGuiTop()+s.field_75221_f+8,button,down,mark,bypass,space,shift);
        return e.isCanceled();
    }
    void checkGui(Minecraft m,GuiContainer g)throws Exception{
        m.func_147108_a(g);
        Map<Integer,Slot> slots=new TreeMap<>();
        for(Slot s:g.field_147002_h.field_75151_b){
            int i=n.ender.resolve(s);
            if(i>=0){
                slots.put(i,s);
                if(Nfi.locate(g,g.getGuiLeft()+s.field_75223_e+8,g.getGuiTop()+s.field_75221_f+8)!=s)throw new AssertionError("position "+i);
            }
        }
        System.out.println("AE SLOTS "+slots.keySet());
        verify(slots.size()==36,"36 player slots "+g.getClass().getSimpleName());
        InventoryPlayer inv=m.field_71439_g.field_71071_by;
        inv.func_70437_b(new ItemStack(Blocks.field_150348_b,8));
        for(int id:new int[]{0,9,35}){
            Slot s=slots.get(id);
            for(int b=0;b<2;b++){
                for(boolean shift:new boolean[]{true,false}){
                    verify(press(g,s,b,true,false,false,false,shift)&&press(g,s,b,false,false,false,false,shift),"press/release "+id+" "+b+" "+shift);
                    verify(!press(g,s,b,true,false,true,false,shift)&&!press(g,s,b,false,false,true,false,shift),"bypass "+id);
                }
                verify(ClickGuard.gui(g,s,s.field_75222_d,b,ClickType.PICKUP),"AE held "+id+" "+b);
                verify(ClickGuard.gui(g,s,s.field_75222_d,b,ClickType.QUICK_MOVE),"AE shift "+id+" "+b);
            }
        }
        Slot same=slots.get(0);
        inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,31));
        inv.func_70437_b(new ItemStack(Blocks.field_150348_b,27));
        Policy rules=Policy.client;
        int defaults=rules.defaults;
        for(int b=0;b<2;b++){
            Policy.Action button=b==0?Policy.Action.LEFT:Policy.Action.RIGHT;
            verify(press(g,same,b,true,false,false,false,false)&&press(g,same,b,false,false,false,false,false),"terminal same default press release "+b);
            verify(ClickGuard.gui(g,same,same.field_75222_d,b,ClickType.PICKUP),"terminal default held same "+b);
            rules.change(-1,button,1);
            rules.change(-1,Policy.Action.STACK,1);rules.change(0,Policy.Action.STACK,2);
            verify(ClickGuard.gui(g,same,same.field_75222_d,b,ClickType.PICKUP),"terminal single deny over global allow "+b);
            rules.change(-1,button,0);
            rules.change(-1,Policy.Action.STACK,0);rules.change(0,Policy.Action.STACK,1);
            rules.change(-1,Policy.Action.PICK,0);
            verify(!ClickGuard.gui(g,same,same.field_75222_d,b,ClickType.PICKUP),"terminal single allow over global deny "+b);
            rules.change(0,Policy.Action.STACK,0);
            verify(ClickGuard.gui(g,same,same.field_75222_d,b,ClickType.PICKUP),"terminal restored inheritance "+b);
        }
        rules.defaults=defaults;
        verify(inv.func_70301_a(0).func_190916_E()==31&&inv.func_70445_o().func_190916_E()==27,"terminal no cursor loss 31 + 27");
        inv.func_70299_a(0,ItemStack.field_190927_a);
        Slot free=slots.get(10);
        verify(!ClickGuard.blocks(n,g.field_147002_h,free,0,ClickType.PICKUP,true),"space from unlocked");
        verify(Batch.enabled(g)&&Batch.hasServerHook(g.field_147002_h),"AE native region available");
        verify(!press(g,slots.get(9),0,true,false,false,true,false)&&!press(g,slots.get(9),0,false,false,false,true,false),"locked anchor accepted");
        verify(!ClickGuard.gui(g,free,free.field_75222_d,0,ClickType.PICKUP),"free click");
        verify(!press(g,free,0,true,false,false,true,false)&&!press(g,free,0,false,false,false,false,false),"space release");
        verify(press(g,free,0,true,true,false,false,false)&&press(g,free,0,false,false,false,false,false),"lock from AE");
        verify(n.favorites.locked(10),"shared lock");
        n.set(0,false);
        verify(!ClickGuard.region(n,g.field_147002_h,slots.get(1)),"unaffected hotbar");
        n.set(0,true);
        verify(ClickGuard.gui(g,free,free.field_75222_d,0,ClickType.PICKUP),"new lock");
        inv.func_70437_b(ItemStack.field_190927_a);
    }
    net.minecraft.util.math.BlockPos pos;
    void grid(Minecraft m,boolean create){
        try{
            net.minecraft.entity.player.EntityPlayerMP p=m.func_71401_C().func_184103_al().func_181057_v().get(0);
            World w=p.field_70170_p;
            appeng.api.definitions.IDefinitions defs=AEApi.instance().definitions();
            if(create){
                pos=new net.minecraft.util.math.BlockPos((int)p.field_70165_t,169,(int)p.field_70161_v);
                w.func_175698_g(pos);w.func_175698_g(pos.func_177982_a(1,0,0));
                w.func_175656_a(pos,defs.blocks().chest().maybeBlock().get().func_176223_P());
                w.func_175656_a(pos.func_177982_a(1,0,0),defs.blocks().energyCellCreative().maybeBlock().get().func_176223_P());
                appeng.tile.storage.TileChest chest=(appeng.tile.storage.TileChest)w.func_175625_s(pos);
                ((net.minecraftforge.items.IItemHandlerModifiable)chest.getInternalInventory()).setStackInSlot(1,defs.items().cell1k().maybeStack(1).get());
                verify(!chest.getCell().func_190926_b(),"ME 1k cell installed");
                return;
            }
            appeng.tile.storage.TileChest chest=(appeng.tile.storage.TileChest)w.func_175625_s(pos);
            verify(chest.getProxy().getEnergy().isNetworkPowered()&&chest.getProxy().isActive(),"powered ME grid");
            appeng.api.storage.channels.IItemStorageChannel channel=AEApi.instance().storage().getStorageChannel(appeng.api.storage.channels.IItemStorageChannel.class);
            appeng.api.storage.IMEMonitor<appeng.api.storage.data.IAEItemStack> monitor=chest.getProxy().getStorage().getInventory(channel);
            InventoryPlayer inv=p.field_71071_by;
            for(int i=0;i<36;i++)inv.func_70299_a(i,ItemStack.field_190927_a);
            inv.func_70299_a(9,new ItemStack(Blocks.field_150348_b,7));
            inv.func_70299_a(15,new ItemStack(Blocks.field_150348_b,17));
            inv.func_70299_a(21,new ItemStack(Blocks.field_150346_d,13));
            inv.func_70299_a(2,new ItemStack(Blocks.field_150346_d,4));
            Container prev=p.field_71070_bA;
            appeng.container.implementations.ContainerMEMonitorable c=new appeng.container.implementations.ContainerMEMonitorable(inv,chest);
            ServerLocks locks=ServerLocks.state(p.field_71135_a);
            verify(locks!=null&&locks.locked(9),"server saw lock");
            p.field_71070_bA=c;
            try{
                int locked=-1,free=-1;
                for(Slot s:c.field_75151_b){
                    int i=ServerLocks.index(p,c,s);
                    if(i==9)locked=s.field_75222_d;
                    if(i==15)free=s.field_75222_d;
                }
                verify(locked>=0&&free>=0,"mapped ME group");
                inv.func_70437_b(new ItemStack(Blocks.field_150348_b,27));
                for(int button=0;button<2;button++){
                    net.minecraft.network.play.client.CPacketClickWindow packet=new net.minecraft.network.play.client.CPacketClickWindow(c.field_75152_c,locked,button,ClickType.PICKUP,ItemStack.field_190927_a,(short)2);
                    verify(ServerLocks.packet(p.field_71135_a,packet),"server terminal blocked held same "+button);
                    verify(inv.func_70301_a(9).func_190916_E()==7&&inv.func_70445_o().func_190916_E()==27,"server kept both stacks "+button);
                }
                inv.func_70437_b(ItemStack.field_190927_a);
                Policy original=locks.policy;locks.policy=new Policy();
                try{
                    inv.field_70461_c=0;
                    inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,31));
                    for(int k=0;k<3;k++){
                        locks.policy.change(9,Policy.Action.PICK,2);
                        locks.policy.change(-1,Policy.Action.PICK,k==2?0:1);
                        locks.policy.change(0,Policy.Action.PICK,k==0?2:k==1?0:1);
                        net.minecraft.entity.item.EntityItem d=new net.minecraft.entity.item.EntityItem(w,p.field_70165_t,p.field_70163_u,p.field_70161_v,new ItemStack(Blocks.field_150348_b,3));
                        d.func_70100_b_(p);
                        verify(d.field_70128_L&&inv.func_70301_a(0).func_190916_E()==(k==0?31:k==1?34:37)&&inv.func_70301_a(15).func_190916_E()==20,"AE pickup with terminal open "+k);
                    }
                    inv.func_70299_a(0,ItemStack.field_190927_a);inv.func_70299_a(15,new ItemStack(Blocks.field_150348_b,17));
                }finally{locks.policy=original;}
                c.doAction(p,appeng.helpers.InventoryAction.MOVE_REGION,locked,0);
                long total=0;for(appeng.api.storage.data.IAEItemStack x:monitor.getStorageList())total+=x.getStackSize();
                verify(total==30&&inv.func_70301_a(9).func_190916_E()==7&&inv.func_70301_a(15).func_190926_b()&&inv.func_70301_a(21).func_190926_b()&&inv.func_70301_a(2).func_190916_E()==4,"locked anchor grid +30 preserved7 hotbar4 actual="+total);
                inv.func_70299_a(15,new ItemStack(Blocks.field_150348_b,12));
                c.doAction(p,appeng.helpers.InventoryAction.MOVE_REGION,free,0);
                total=0;for(appeng.api.storage.data.IAEItemStack x:monitor.getStorageList())total+=x.getStackSize();
                verify(total==42&&inv.func_70301_a(9).func_190916_E()==7&&inv.func_70301_a(15).func_190926_b(),"free anchor total42");
                inv.func_70299_a(15,new ItemStack(Blocks.field_150348_b,11));
                appeng.api.networking.energy.IEnergySource energy=c.getPowerSource();
                c.setPowerSource((amount,mode,multiplier)->0.0);
                c.doAction(p,appeng.helpers.InventoryAction.MOVE_REGION,locked,0);
                verify(inv.func_70301_a(15).func_190916_E()==11&&inv.func_70301_a(9).func_190916_E()==7,"zero energy retains items");
                c.setPowerSource(energy);
                appeng.api.storage.data.IAEItemStack fill=channel.createStack(new ItemStack(Blocks.field_150348_b,1));
                fill.setStackSize(200000);
                appeng.api.storage.data.IAEItemStack remaining=monitor.injectItems(fill,appeng.api.config.Actionable.MODULATE,c.getActionSource());
                verify(remaining!=null&&remaining.getStackSize()>0,"cell full");
                fill.setStackSize(5);
                verify(monitor.extractItems(fill,appeng.api.config.Actionable.MODULATE,c.getActionSource()).getStackSize()==5,"make room for five");
                long before=0;for(appeng.api.storage.data.IAEItemStack x:monitor.getStorageList())before+=x.getStackSize();
                c.doAction(p,appeng.helpers.InventoryAction.MOVE_REGION,free,0);
                long after=0;for(appeng.api.storage.data.IAEItemStack x:monitor.getStorageList())after+=x.getStackSize();
                verify(after-before==5&&inv.func_70301_a(15).func_190916_E()==6&&inv.func_70301_a(9).func_190916_E()==7,"partial insert 5 retained 6 locked 7 delta="+(after-before));
            }finally{p.field_71070_bA=prev;}
        }catch(Exception ex){throw new RuntimeException(ex);}
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>25){
                phase=1;t=0;
                m.func_71371_a("NfiTest-"+System.currentTimeMillis(),"NfiTest",new WorldSettings(12,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
            }else if(phase==1 && m.field_71439_g!=null && m.field_71441_e!=null && ++t>60){
                phase=2;t=0;
                if(n.sorting.available()){ n.options.sync=true; n.set(8,true);verify((n.favorites.mirrored&256)!=0,"BogoSorter mirror");n.set(8,false);verify(n.favorites.mirrored==0,"BogoSorter unlock");n.options.sync=false;} n.favorites.bits=0; n.options.sound=true;
                n.set(0,true);n.set(40,true);n.set(9,true);n.set(35,true);n.set(39,true);
                Favorites saved=new Favorites(new java.io.File(m.field_71412_D,"config"));saved.update(m);
                verify(saved.bits==n.favorites.bits && saved.bits!=0,"persistence");
                verify(n.blocksKey(m.field_71474_y.field_74316_C.func_151463_i(),9),"drop in GUI");
                verify(n.blocksKey(m.field_71474_y.field_151456_ac[0].func_151463_i(),10),"number swap");
                verify(!n.blocksKey(m.field_71474_y.field_74316_C.func_151463_i(),10),"unlocked slot");
                if(m.field_71462_r!=null)m.func_147108_a(null);
                KeyBinding q=m.field_71474_y.field_74316_C;
                KeyBinding.func_74507_a(q.func_151463_i());n.guardWorld();
                verify(!q.func_151468_f(),"drop press consumed");

                ItemStack part=AEApi.instance().definitions().parts().craftingTerminal().maybeStack(1).get();
                checkGui(m,new GuiCraftingTerm(m.field_71439_g.field_71071_by,new PartCraftingTerminal(part)));
            }else if(phase==2){
                ++t;
                if(t==15)shot(m,"craft");
                if(t==20){
                    n.set(10,false);
                    ItemOmniWirelessTerminal item=null;
                    for(Item x:Item.field_150901_e)if(x instanceof ItemOmniWirelessTerminal)item=(ItemOmniWirelessTerminal)x;
                    ItemStack stack=new ItemStack(item);
                    ItemOmniWirelessTerminal.setStorageId(stack,new UUID(1,2));
                    WirelessTerminalGuiObject host=new WirelessTerminalGuiObject(item,stack,m.field_71439_g,m.field_71441_e,0,0,0){
                        // This client-only screen fixture has no wireless access point.
                        @Override public <T extends appeng.api.storage.data.IAEStack<T>> appeng.api.storage.IMEMonitor<T> getInventory(appeng.api.storage.IStorageChannel<T> channel){return null;}
                    };
                    checkGui(m,new GuiOmniTerm(m.field_71439_g.field_71071_by,host));
                }
                if(t==40)shot(m,"omni");
                if(t==44){m.func_147108_a(null);m.func_71401_C().func_152344_a(()->grid(m,true)).get(12,java.util.concurrent.TimeUnit.SECONDS);}
                if(t==130){m.func_71401_C().func_152344_a(()->grid(m,false)).get(12,java.util.concurrent.TimeUnit.SECONDS);System.out.println("CHECK DONE");phase=3;m.func_71400_g();}
            }
        }catch(Throwable x){System.out.println("CHECK FAIL");x.printStackTrace();phase=4;m.func_71400_g();}
    }
}

