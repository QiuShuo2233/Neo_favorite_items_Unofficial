package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.play.client.CPacketCreativeInventoryAction;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import java.util.*;
import java.lang.reflect.*;
import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.client.*;
import mycraft.yuyears.neofavoriteitems.client.ui.control.*;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.render.*;
import mycraft.yuyears.neofavoriteitems.render.pipeline.*;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraft.init.Items;

import fi.dy.masa.enderutilities.inventory.container.ContainerHandyBag;
import fi.dy.masa.enderutilities.gui.client.GuiHandyBag;
import fi.dy.masa.enderutilities.util.nbt.*;
import static fi.dy.masa.enderutilities.registry.EnderUtilitiesItems.*;

import cpw.mods.ironchest.common.gui.chest.ContainerIronChest;
import cpw.mods.ironchest.common.blocks.chest.IronChestType;
import ovh.corail.tombstone.tileentity.TileEntityPlayerGrave;
import fi.dy.masa.enderutilities.item.base.ItemModule.ModuleType;
@Mod(modid="nfi_options_thirteen",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsThirteen {
    Minecraft m; Nfi n; int phase,t,bad;
    String env=System.getProperty("nfi.mode","solo");
    boolean solo=env.equals("solo");
    NeoFavoriteItemsConfigScreen ui;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    void check(boolean ok,String name){
        System.out.println("OPTION "+(ok?"PASS ":"FAIL ")+env+" "+name);if(!ok)bad++;
    }
    Object field(Object o,String name)throws Exception{
        Field f=o.getClass().getDeclaredField(name); f.setAccessible(true);return f.get(o);
    }
    Object call(String name)throws Exception{
        Method f=ui.getClass().getDeclaredMethod(name); f.setAccessible(true);return f.invoke(ui);
    }
    void open(String page,int slot)throws Exception{
        ui=new NeoFavoriteItemsConfigScreen(slot);
        Field f=ui.getClass().getDeclaredField("configPage");f.setAccessible(true);
        f.set(ui,Enum.valueOf((Class)f.getType(),page));m.func_147108_a(ui);
    }
    void apply()throws Exception{call("applyDraft");m.func_147108_a(null);}
    NfiButton button(String label)throws Exception{
        for(Object row:(List<?>)field(field(ui,"configPanel"),"rows"))
            if(label.equals(field(row,"label")))return (NfiButton)field(row,"primaryControl");
        throw new AssertionError("No control "+label);
    }
    void press(String label)throws Exception{
        NfiButton b=button(label);
        if(!b.active)throw new AssertionError("Disabled "+label);
        b.onClick(0,0);
    }
    void toggle(String key)throws Exception{press(I18n.func_135052_a(key));}
    Policy saved(){return Vault.read(Vault.local(n.favorites.scope())).policy;}

    void server(Runnable task)throws Exception{m.func_71401_C().func_152344_a(task).get(10,java.util.concurrent.TimeUnit.SECONDS);}
    EntityPlayerMP player(){return m.func_71401_C().func_184103_al().func_181057_v().get(0);}
    void finish(){System.out.println("OPTION DONE "+env+" failures="+bad);phase=2;m.func_71400_g();}
    String world="Trial13"+System.currentTimeMillis();
    OverlayDrawCommand command(){
        OverlayFrameCollector collector=new OverlayFrameCollector();
        collector.submit(new SlotRenderTarget(LogicalSlotIndex.of(0),true,10,10,16,16),
            OverlayProfile.fromConfig(OverlayMode.LOCKED,Rules.local().overlay.layers(OverlayMode.LOCKED).get(0),1f));
        return collector.sortedCommands().get(0);
    }
    void controls()throws Exception{
        open("RENDERING",-1);
        Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        for(String key:new String[]{"offsetX","offsetY","width","height","zIndex"})
            ((NfiNumberField)field(controls,key)).widget().setValue(key.equals("offsetX")?"3":key.equals("offsetY")?"2":key.equals("width")?"13":key.equals("height")?"11":"7");
        apply();ConfigManager.getInstance().reload();
        OverlayDrawCommand c=command();
        check(c.zIndex()==7&&c.x()==13&&c.y()==12,"z offset "+c.zIndex()+" "+c.x()+" "+c.y());
        OverlayProfileConfig layer=Rules.local().overlay.layers(OverlayMode.LOCKED).get(0);
        check(layer.width==13&&layer.height==11,"render size");
        open("PROTECTION",-1);press(BREAK.label);press(THROW.label);apply();
        check(!saved().allow(0,BREAK)&&saved().allow(0,THROW),"break throw");
        open("PROTECTION",-1);press(BREAK.label);press(THROW.label);apply();
        check(saved().allow(0,BREAK)&&!saved().allow(0,THROW),"break throw reset");
    }
    int state(){
        NeoFavoriteItemsConfig.LockBehavior r=Nfi.rules().lockBehavior;
        return (r.preventClick?1:0)|(r.preventDrop?2:0)|(r.preventQuickMove?4:0)|(r.preventSwap?8:0)|(r.allowBypassWithKey?16:0);
    }
    int prior;
    void toggleRules()throws Exception{
        open("SERVER_RULES",-1);
        for(String key:new String[]{"prevent_click","prevent_drop","prevent_quick_move","prevent_swap","allow_bypass"})
            toggle("screen.neo_favorite_items.server."+key);
        apply();
    }
    void bag(){
        InventoryPlayer inv=m.field_71439_g.field_71071_by;
        ItemStack old=inv.func_70301_a(8),other=inv.func_70301_a(7);
        try{
            ItemStack bag=new ItemStack(HANDY_BAG,1,0);NBTUtils.setUUID(bag,"UUID",new UUID(131,9));
            for(int i=0;i<2;i++)UtilItemModular.setModuleStackBySlotNumber(bag,i,new ItemStack(ENDER_PART,1,54));
            inv.func_70299_a(8,bag);
            baubles.api.cap.IBaublesItemHandler accessories=baubles.api.BaublesApi.getBaublesHandler(m.field_71439_g);
            for(int i=0;i<accessories.getSlots();i++){
                Slot bauble=new baubles.common.container.SlotBauble(m.field_71439_g,accessories,i,0,0);
                check(Nfi.index(bauble)==96+i && Favorites.mask(96+i)!=0,"Bauble mapping "+i);
            }
            ContainerHandyBag c=new ContainerHandyBag(m.field_71439_g,bag);
            for(int i=0;i<2;i++)c.inventoryItemModular.getModuleInventory().setStackInSlot(i,new ItemStack(ENDER_PART,1,54));
            GuiHandyBag gui=new GuiHandyBag(c);
            for(int i:new int[]{0,1,0}){
                UtilItemModular.setModuleSelection(bag,ModuleType.TYPE_MEMORY_CARD_ITEMS,i);
                c.inventoryItemModular.readFromSelectedModuleStack();n.ender.prepare(gui,n.favorites);
                check(n.ender.page()==i,"card "+i+" actual="+n.ender.page());
                if(i==0&&!n.favorites.locked(118)){n.set(41,true);n.set(118,true);}
                check(n.favorites.locked(41)==(i==0)&&n.favorites.locked(118)&&n.favorites.locked(0),"card isolation "+i);
                int mapped=0;
                for(Slot slot:c.field_75151_b){int id=n.ender.resolve(slot);if(id==41||id==118||id==0)mapped++;}
                check(mapped==3,"bag menu "+mapped);
                int actions=0;
                for(Slot slot:c.field_75151_b){
                    int id=n.ender.resolve(slot);
                    if(id==41||id==118||id==0){
                        boolean expected=id!=41||i==0;
                        if(ClickGuard.blocks(n,c,slot,0,ClickType.PICKUP,false)==expected)actions++;
                        if(ClickGuard.blocks(n,c,slot,0,ClickType.QUICK_MOVE,false)==expected)actions++;
                    }
                }
                check(actions==6,"bag pickup and shift "+i+" actions="+actions);
            }
            ServerLocks view=new ServerLocks(1,n.favorites.bagBits,c.field_75152_c,0,3);
            view.bagId=n.ender.id();
            check(view.bagLocks(c)==view.bag,"server page mask");
            ItemStack card=c.inventoryItemModular.getModuleInventory().getStackInSlot(0);
            c.inventoryItemModular.getModuleInventory().setStackInSlot(0,ItemStack.field_190927_a);
            n.ender.prepare(gui,n.favorites);
            check(c.inventoryItemModular.getContainerItemStack().func_190926_b(),"selected empty");
            check(view.bagLocks(c)==(1L<<55),"stale server mask excludes missing card");
            check(!n.favorites.locked(41)&&n.favorites.locked(118),"removed card releases page keeps socket");
            c.inventoryItemModular.getModuleInventory().setStackInSlot(0,card);
            n.ender.prepare(gui,n.favorites);
            check(n.favorites.locked(41)&&n.favorites.locked(118)&&view.bagLocks(c)==view.bag,"same page reinsert");
            Policy.client.handy=false;n.ender.prepare(gui,n.favorites);
            check(!n.favorites.locked(41)&&!n.favorites.locked(118)&&n.favorites.locked(0),"handy off");
            Policy.client.handy=true;n.ender.prepare(gui,n.favorites);
            check(n.favorites.locked(41)&&n.favorites.locked(118),"handy on same menu");
            inv.func_70299_a(7,bag.func_77946_l());n.ender.prepare(gui,n.favorites);
            check(n.ender.page()==-1&&!n.favorites.locked(41)&&n.favorites.locked(0),"duplicate suspended");
            inv.func_70299_a(7,other);n.ender.prepare(gui,n.favorites);
            check(n.favorites.locked(41)&&n.favorites.locked(118),"bag recovered");
        }finally{inv.func_70299_a(8,old);inv.func_70299_a(7,other);n.ender.reset(n.favorites);}
    }
    static class DankProbe {
        static void execute(OptionsThirteen test,EntityPlayerMP p){
            InventoryPlayer inv=p.field_71071_by;
            ItemStack bag=new ItemStack(net.minecraft.item.Item.func_111206_d("dankstorage:dank_1"));
            inv.func_70299_a(8,bag);
            com.tfar.dankstorage.inventory.PortableDankHandler h=new com.tfar.dankstorage.inventory.PortableDankHandler(bag);
            Container c=new com.tfar.dankstorage.container.DankContainers.PortableDankContainer1(inv,p,h);
            inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,4));
            inv.func_70299_a(1,new ItemStack(Blocks.field_150348_b,3));
            for(Slot slot:c.field_75151_b)if(slot.field_75224_c==inv&&slot.getSlotIndex()<2)
                InventoryOperation.click(c,slot.field_75222_d,0,ClickType.QUICK_MOVE,p);
            int total=0;for(int i=0;i<h.getSlots();i++)total+=h.getStackInSlot(i).func_190916_E();
            test.check(inv.func_70301_a(0).func_190916_E()==4,"Dank locked "+inv.func_70301_a(0));
            test.check(total==3&&inv.func_70301_a(1).func_190926_b(),"Dank free "+total);
            inv.func_70299_a(8,ItemStack.field_190927_a);
        }
    }
    void chest(){
        EntityPlayerMP p=player();InventoryPlayer inv=p.field_71071_by;
        InventoryBasic box=new InventoryBasic("trial",false,54);
        ContainerIronChest menu=new ContainerIronChest(inv,box,IronChestType.IRON,176,222);
        inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,4));
        inv.func_70299_a(1,new ItemStack(Blocks.field_150348_b,3));
        for(Slot slot:menu.field_75151_b)if(slot.field_75224_c==inv&&slot.getSlotIndex()<2)
            InventoryOperation.click(menu,slot.field_75222_d,0,ClickType.QUICK_MOVE,p);
        int count=0;for(int i=0;i<54;i++)count+=box.func_70301_a(i).func_190916_E();
        check(count==3&&inv.func_70301_a(0).func_190916_E()==4&&inv.func_70301_a(1).func_190926_b(),"iron chest "+count);
    }
    void drop(boolean ctrl)throws Exception{
        Field field=org.lwjgl.input.Keyboard.class.getDeclaredField("keyDownBuffer");field.setAccessible(true);
        java.nio.ByteBuffer keys=(java.nio.ByteBuffer)field.get(null);
        byte prior=keys.get(29);
        try{
            keys.put(29,(byte)(ctrl?1:0));
            net.minecraft.client.settings.KeyBinding.func_74507_a(m.field_71474_y.field_74316_C.func_151463_i());
            n.guardWorld();
            Method key=Minecraft.class.getDeclaredMethod("func_184117_aA");key.setAccessible(true);key.invoke(m);
        }finally{keys.put(29,prior);}
    }
    void stage()throws Exception{
        if(t==42&&!solo){
            ItemStack s=new ItemStack(Blocks.field_150348_b,5);
            m.field_71439_g.field_71071_by.func_70299_a(0,s);
            m.func_147114_u().func_147297_a(new CPacketCreativeInventoryAction(36,s));
        }
        if(t==55){m.func_147108_a(null);n.set(0,true);}
        if(t==65){controls();bag();if(solo){prior=state();toggleRules();}}
        if(!solo){
            if(t==80){drop(false);drop(true);}
            if(t==95){
                check(Batch.paired()==env.equals("remote"),"paired "+Batch.paired());
                check(m.field_71439_g.field_71071_by.func_70301_a(0).func_190916_E()==5,"blocked Q after card switch");
                n.set(0,false);
            }
            if(t==105)drop(false);
            if(t==125){check(m.field_71439_g.field_71071_by.func_70301_a(0).func_190916_E()==4,"unlocked Q after card switch");finish();}
            return;
        }
        if(t==75){check((state()^prior)==31,"server five");toggleRules();}
        if(t==90){check(state()==prior,"server restored");server(this::chest);}
        if(t==94&&Loader.isModLoaded("dankstorage"))server(()->DankProbe.execute(this,player()));
        if(t==100)server(()->{
            Vault.death=2;EntityPlayerMP p=player();p.func_71033_a(GameType.SURVIVAL);
            check(DeathGuard.conflict,"tombstone detected");
            for(int i=0;i<41;i++)p.field_71071_by.func_70299_a(i,ItemStack.field_190927_a);
            for(int i=0;i<2;i++)p.field_71071_by.func_70299_a(i,new ItemStack(Blocks.field_150348_b,4-i).func_151001_c("TestGrave"+i));
            p.func_71120_a(p.field_71069_bz);
        });
        if(t==120)server(()->player().func_174812_G());
        if(t==145)m.field_71439_g.func_71004_bE();
        if(t==210)server(()->{
            EntityPlayerMP p=player();int found=0;
            for(Object tile:p.field_70170_p.field_147482_g)if(tile instanceof TileEntityPlayerGrave){
                TileEntityPlayerGrave grave=(TileEntityPlayerGrave)tile;
                if(!grave.isOwner(p))continue;
                net.minecraftforge.items.IItemHandler h=grave.getInventory();
                for(int i=0;i<h.getSlots();i++)if(h.getStackInSlot(i).func_82833_r().startsWith("TestGrave"))found+=h.getStackInSlot(i).func_190916_E();
            }
            check(found==7,"grave contents "+found);
            int kept=0;for(int i=0;i<41;i++)if(p.field_71071_by.func_70301_a(i).func_82833_r().startsWith("TestGrave"))kept++;
            check(kept==0,"no duplicate after respawn");
        });
        if(t==220)finish();
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>20){
                phase=1;t=0;n=ClickGuard.active;
                if(!solo){
                    ServerData data=new ServerData("Local fixture","127.0.0.1:25593",false);
                    m.func_71351_a(data);m.func_147108_a(new GuiConnecting(m.field_71462_r,m,data));
                }else m.func_71371_a(world,world,new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){t++;stage();}
        }catch(Throwable e){e.printStackTrace();bad++;finish();}
    }
}
