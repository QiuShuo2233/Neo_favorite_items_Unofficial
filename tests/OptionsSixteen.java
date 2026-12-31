package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.ScreenShotHelper;
import ae2.api.config.Actionable;
import ae2.api.stacks.AEItemKey;
import ae2.core.definitions.AEItems;
import ae2.core.gui.locator.GuiHostLocators;
import ae2.core.network.InitNetwork;
import ae2.core.network.serverbound.InventoryActionPacket;
import ae2.helpers.InventoryAction;
import ae2.container.me.common.ContainerMEStorage;
import java.util.concurrent.TimeUnit;
import ae2.api.networking.crafting.*;
import ae2.api.networking.security.IActionSource;
import ae2.core.definitions.AEBlocks;
import ae2.api.crafting.PatternDetailsHelper;
import ae2.tile.crafting.TilePatternProvider;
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

import fi.dy.masa.enderutilities.item.base.ItemModule.ModuleType;
@Mod(modid="nfi_options_sixteen",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsSixteen {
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
    String world="Trial16"+System.currentTimeMillis();
    OverlayDrawCommand command(){
        OverlayFrameCollector collector=new OverlayFrameCollector();
        collector.submit(new SlotRenderTarget(LogicalSlotIndex.of(0),true,10,10,16,16),
            OverlayProfile.fromConfig(OverlayMode.LOCKED,Rules.local().overlay.layers(OverlayMode.LOCKED).get(0),1f));
        return collector.sortedCommands().get(0);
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
    net.minecraft.client.gui.inventory.GuiContainerCreative gui;
    void show()throws Exception{
        gui=new net.minecraft.client.gui.inventory.GuiContainerCreative(m.field_71439_g);
        m.func_147108_a(gui);
        java.lang.reflect.Method tab=gui.getClass().getDeclaredMethod("func_147050_b",net.minecraft.creativetab.CreativeTabs.class);
        tab.setAccessible(true);tab.invoke(gui,net.minecraft.creativetab.CreativeTabs.field_78036_m);
    }
    void click(int i,ClickType action,int button)throws Exception{
        Slot target=gui.field_147002_h.func_75139_a(i);
        System.out.println("TEN slot="+i+" logical="+Nfi.index(target)+" class="+target.getClass().getName());
        java.lang.reflect.Method hit=gui.getClass().getDeclaredMethod("func_184098_a",Slot.class,int.class,int.class,ClickType.class);
        hit.setAccessible(true);hit.invoke(gui,target,i,button,action);
    }
    void seed()throws Exception{
        server(()->{
            InventoryPlayer inv=player().field_71071_by;
            inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,8));
            inv.func_70299_a(9,new ItemStack(Blocks.field_150345_g,3));
            player().func_71120_a(player().field_71069_bz);
        });
    }
    net.minecraft.util.math.BlockPos ground;
    int drops;
    String worldName="Options11"+System.currentTimeMillis();
    @SubscribeEvent public void item(net.minecraftforge.event.entity.EntityJoinWorldEvent e){
        if(!e.getWorld().field_72995_K&&e.getEntity() instanceof net.minecraft.entity.item.EntityItem){
            ItemStack item=((net.minecraft.entity.item.EntityItem)e.getEntity()).func_92059_d();
            if(item.func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150345_g)
              ||item.func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150348_b))drops+=item.func_190916_E();
        }
    }
    String value(ItemStack s){return s.func_190926_b()?"empty":s.toString();}
    String pair(EntityPlayer p){return value(p.field_71071_by.func_70301_a(0))+" / "+value(p.field_71071_by.func_70301_a(9));}
    void number()throws Exception{
        Class<?> base=net.minecraft.client.gui.inventory.GuiContainer.class;
        Field hover=base.getDeclaredField("field_147006_u");hover.setAccessible(true);
        hover.set(gui,gui.field_147002_h.func_75139_a(9));
        Method key=base.getDeclaredMethod("func_146983_a",int.class);key.setAccessible(true);
        key.invoke(gui,m.field_71474_y.field_151456_ac[0].func_151463_i());
    }
    void assertPair(int a,int b,boolean swapped,String label)throws Exception{
        final String local=pair(m.field_71439_g);
        server(()->{
            InventoryPlayer inv=player().field_71071_by;
            ItemStack x=inv.func_70301_a(0),y=inv.func_70301_a(9);
            check(local.equals(pair(player()))&&x.func_190916_E()==a&&y.func_190916_E()==b
                &&(a==0||x.func_77973_b()==net.minecraft.item.Item.func_150898_a(swapped?Blocks.field_150345_g:Blocks.field_150348_b))
                &&y.func_77973_b()==net.minecraft.item.Item.func_150898_a(swapped?Blocks.field_150348_b:Blocks.field_150345_g),
                label+" client="+local+" server="+pair(player()));
        });
    }
    void drop(boolean all)throws Exception{
        if(all){
            Container c=m.field_71439_g.field_71070_bA;
            m.field_71442_b.func_187098_a(c.field_75152_c,36,1,ClickType.THROW,m.field_71439_g);
        }else{
            var binding=m.field_71474_y.field_74316_C;
            int code=binding.func_151463_i();
            var pressed=net.minecraft.client.settings.KeyBinding.class.getDeclaredField("field_151474_i");
            pressed.setAccessible(true);
            try{
                net.minecraft.client.settings.KeyBinding.func_74510_a(code,true);
                net.minecraft.client.settings.KeyBinding.func_74507_a(code);
                int count=pressed.getInt(binding);
                if(count==0)pressed.setInt(binding,1);
                n.guardWorld();
                System.out.println("Q input event="+count+" afterGuard="+pressed.getInt(binding)+" selected="+m.field_71439_g.field_71071_by.field_70461_c+" screen="+m.field_71462_r+" mode="+Policy.client.mode(0,DROP));
                check((pressed.getInt(binding)>0)==Policy.client.allow(0,DROP),"Q action queue");
                Method key=Minecraft.class.getDeclaredMethod("func_184117_aA");key.setAccessible(true);key.invoke(m);
            }finally{net.minecraft.client.settings.KeyBinding.func_74510_a(code,false);}
        }
    }
    void rules(int swap,int one,int all){
        Policy p=new Policy();p.change(0,SWAP,swap);p.change(0,DROP,one);p.change(0,THROW,all);
        Nfi.commitRules(p,0);
    }

    ae2.tile.crafting.TileMolecularAssembler assembler;
    java.util.concurrent.Future<ICraftingPlan> job;
    AEItemKey target,material;
    ItemStack stack(int count){return new ItemStack(Blocks.field_150348_b,count);}
    void build(){
        var p=player();var w=p.field_70170_p;
        var b=p.func_180425_c().func_177982_a(3,1,0);
        w.func_180501_a(b,AEBlocks.CREATIVE_ENERGY_CELL.block().func_176223_P(),3);
        var drive=b.func_177982_a(0,0,1);
        w.func_180501_a(drive,AEBlocks.DRIVE.block().func_176223_P(),3);
        ((ae2.tile.storage.TileDrive)w.func_175625_s(drive)).getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_1K.stack());
        w.func_180501_a(b.func_177982_a(0,0,-1),AEBlocks.CRAFTING_STORAGE_1K.block().func_176223_P(),3);
        var location=b.func_177982_a(1,0,0);
        w.func_180501_a(location,AEBlocks.PATTERN_PROVIDER.block().func_176223_P(),3);
        w.func_180501_a(b.func_177982_a(2,0,0),AEBlocks.MOLECULAR_ASSEMBLER.block().func_176223_P(),3);
        assembler=(ae2.tile.crafting.TileMolecularAssembler)w.func_175625_s(b.func_177982_a(2,0,0));
        var recipe=net.minecraft.item.crafting.CraftingManager.func_193373_a(new net.minecraft.util.ResourceLocation("minecraft:stone_pressure_plate"));
        var inputs=new ItemStack[9];java.util.Arrays.fill(inputs,ItemStack.field_190927_a);
        inputs[0]=stack(1);inputs[1]=stack(1);
        var out=recipe.func_77571_b().func_77946_l();
        material=AEItemKey.of(stack(1));target=AEItemKey.of(out);
        var pattern=PatternDetailsHelper.encodeCraftingPattern(recipe,inputs,out,false,false);
        verify(assembler.getPatternInventory().addItems(pattern).func_190926_b(),"assembler accepts crafting pattern");
        p.field_71071_by.func_70299_a(1,stack(2));
        p.func_71120_a(p.field_71069_bz);
    }
    void begin(){
        System.out.println("AUTO available="+assembler.getAvailablePatterns());
        var grid=assembler.getGrid();var craft=grid.getCraftingService();
        var src=IActionSource.ofPlayer(player());
        verify(!craft.getCpus().isEmpty(),"real crafting CPU");
        verify(!craft.getCraftingFor(target).isEmpty(),"real encoded pattern");
        verify(ServerLocks.state(player().field_71135_a).locked(1),"server lock");
        verify(grid.getStorageService().getInventory().insert(material,2,Actionable.MODULATE,src)==2,"two network inputs");
        job=craft.beginCraftingCalculation(player().field_70170_p,()->src,target,1,CalculationStrategy.REPORT_MISSING_ITEMS);
    }
    void submit(){
        try{
            var plan=job.get(3,TimeUnit.SECONDS);
            verify(!plan.simulation()&&plan.usedItems().get(material)==2,"network plan");
            var result=assembler.getGrid().getCraftingService().submitJob(plan,null,null,false,IActionSource.ofPlayer(player()));
            verify(result.successful(),"job accepted "+result.errorCode());
        }catch(Exception x){throw new RuntimeException(x);}
    }
    void verify(boolean ok,String message){check(ok,"CPU "+message);}
    long begin;List<java.lang.ref.WeakReference<Object>> refs=new ArrayList<>();
    boolean dropDefault,opened;
    @SubscribeEvent public void gui(net.minecraftforge.client.event.GuiOpenEvent event){
        if(phase==1&&t>=80&&t<90){
            System.out.println("F8 GUI "+(event.getGui()==null?"closed":event.getGui().getClass().getName()));
            if(event.getGui() instanceof NeoFavoriteItemsConfigScreen)opened=true;
        }
    }
    void randomChecks()throws Exception{
        Policy before=saved();open("PROTECTION",-1);
        Policy.Action[] actions={RIGHT,PLACE,FOOD,DRAG};
        for(Policy.Action a:actions)press(a.label);
        apply();Policy after=saved();
        for(Policy.Action a:actions)check(after.allow(0,a)!=before.allow(0,a),"rule "+a);
        boolean visual=Rules.local().feedback.showVisualFeedback;
        open("CLIENT_LOGIC",-1);
        if(!Rules.local().feedback.playSoundFeedback)toggle("screen.neo_favorite_items.logic.sound_feedback");
        toggle("screen.neo_favorite_items.logic.visual_feedback");
        NfiSlider slider=(NfiSlider)field(ui,"feedbackPitchControl");
        slider.onClick(slider.getX()+5+.6*Math.max(1,slider.getWidth()-10),0);
        apply();ConfigManager.getInstance().reload();
        check(Rules.local().feedback.showVisualFeedback!=visual,"visual feedback");
        check(Math.abs(Rules.local().feedback.feedbackPitch-1.2)<.01,"pitch");
        boolean clip=command().clipToSlot();Object color=command().colorMode();
        open("RENDERING",-1);
        Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        ((NfiToggle)field(controls,"clip")).widget().onClick(0,0);
        ((NfiCycleButton)field(controls,"colorMode")).widget().onClick(0,0);
        ((NfiNumberField)field(controls,"offsetX")).widget().setValue("3");
        ((NfiNumberField)field(controls,"offsetY")).widget().setValue("2");
        apply();ConfigManager.getInstance().reload();
        check(command().clipToSlot()!=clip,"clip");
        check(command().colorMode()!=color,"color");
        check(command().x()==13&&command().y()==12,"offset "+command().x()+","+command().y());
        dropDefault=Nfi.rules().lockBehavior.preventDrop;
        toggleServer();
    }
    void toggleServer()throws Exception{
        open("SERVER_RULES",-1);toggle("screen.neo_favorite_items.server.prevent_drop");apply();
    }
    void stage()throws Exception{
        if(t==80){
            m.func_147108_a(null);
            check(!Nfi.bogo(),"no second Bogo mirror on upgrade");
            check(Nfi.lock.func_151463_i()==56&&Nfi.bypass.func_151463_i()==15&&n.settings.func_151463_i()==66,"Alt Tab F8");
        }
        if(t==82){
            net.minecraft.client.settings.KeyBinding.func_74510_a(66,true);
            net.minecraft.client.settings.KeyBinding.func_74507_a(66);
            System.out.println("F8 binding "+n.settings.func_151464_g()+" "+n.settings.func_151463_i()+" screen="+m.field_71462_r);
        }
        if(t==83){
            net.minecraft.client.settings.KeyBinding.func_74510_a(66,false);
        }
        if(t==84){
            check(opened,"F8 opens settings");
            if(!opened){
                var queued=net.minecraft.client.settings.KeyBinding.class.getDeclaredField("field_151474_i");
                queued.setAccessible(true);queued.setInt(n.settings,1);
            }
        }
        if(t==89){
            check(opened,"settings handler");
            m.func_147108_a(null);seed();n.set(0,true);rules(0,0,0);
        }
        if(t==95){
            try{bag();server(this::chest);}catch(Throwable x){x.printStackTrace();check(false,"bag chest");}
            seed();
        }
        if(t==99){
            var who=m.field_71439_g;
            var cap=com.cleanroommc.bogosorter.common.lock.SlotLock.getClientCap();
            check(!cap.isSlotLocked(0),"manual marker only");
            check(ClickGuard.window(0,36,0,ClickType.THROW,who),"guard without Tab");
            System.setProperty("test.nfi.tab","true");n.sync();
            check(Nfi.bypassHeld()&&!ClickGuard.window(0,36,0,ClickType.THROW,who),"Tab with key patch");
            System.clearProperty("test.nfi.tab");n.sync();
            check(!Nfi.bypassHeld()&&ClickGuard.window(0,36,0,ClickType.THROW,who),"Tab release with key patch");
        }
        if(t==105){show();number();}
        if(t==115){assertPair(8,3,false,"deny number");rules(1,0,0);}
        if(t==122)number();
        if(t==135){
            assertPair(3,8,true,"allow number");m.field_71439_g.func_71053_j();
            check(n.favorites.locked(9)&&!n.favorites.locked(0),"follow stone to slot 9 bits="+n.favorites.bits);
            server(()->check(ServerLocks.state(player().field_71135_a).bits==512L,"server follow stone"));
            check(ClickGuard.window(0,9,0,ClickType.THROW,m.field_71439_g)&&
                 !ClickGuard.window(0,36,0,ClickType.THROW,m.field_71439_g),"follow guards original item only");
            n.set(9,false);
            open("SERVER_RULES",-1);press("收藏状态移动方式");apply();
            seed();
        }
        if(t==148){
            check(Rules.local().slotBehavior.moveBehavior==NeoFavoriteItemsConfig.SlotMoveBehavior.STAY_AT_POSITION,"fixed mode");
            n.set(0,true);rules(1,0,0);show();
        }
        if(t==155)number();
        if(t==165){
            assertPair(3,8,true,"fixed swap");
            check(n.favorites.locked(0)&&!n.favorites.locked(9),"fixed lock stays on slot 0");
            m.field_71439_g.func_71053_j();drop(false);drop(true);
        }
        if(t==175){assertPair(3,8,true,"deny Q and stack throw");rules(1,1,2);}
        if(t==185){m.field_71439_g.field_71071_by.field_70461_c=0;drop(false);}
        if(t==200){assertPair(2,8,true,"allow Q after number");rules(0,0,0);try{randomChecks();}catch(Throwable x){x.printStackTrace();check(false,"random controls");m.func_147108_a(null);}}
        if(t==212){check(Nfi.rules().lockBehavior.preventDrop!=dropDefault,"server rule changed");toggleServer();}
        if(t==225){
            check(Nfi.rules().lockBehavior.preventDrop==dropDefault,"server rule restored");
            server(()->{player().func_71033_a(GameType.SURVIVAL);});
            seed();
        }
        if(t==240){
            check(!m.field_71439_g.field_71075_bZ.field_75098_d,"survival");
            drop(false);drop(true);
        }
        if(t==255){assertPair(8,3,false,"survival deny Q");server(()->{
            check(player().field_70170_p.func_82736_K().func_82766_b("keepInventory"),"keepInventory gamerule");
            player().func_174812_G();
        });}
        if(t==285&&m.field_71439_g.func_110143_aJ()<=0)m.field_71439_g.func_71004_bE();
        if(t==360){
            check(m.field_71439_g.func_110143_aJ()>0&&n.favorites.locked(0),"respawn lock");
            assertPair(8,3,false,"death retention");
            m.func_71403_a(null);m.func_147108_a(new GuiMainMenu());t=0;phase=3;
        }
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>30){
                n=ClickGuard.active;t=0;phase=1;
                m.func_71371_a(world,world,new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==3&&++t==80){
                phase=4;t=0;m.func_71371_a(world,world,new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if((phase==1||phase==4)&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(phase==1)stage();
                else if(t==100){
                    check(n.favorites.locked(0),"reload lock");
                    assertPair(8,3,false,"reload items");
                    begin=System.nanoTime();
                    t=0;phase=5;
                }
            }else if(phase==5){
                t++;
                if(t==10)server(this::build);
                if(t==30)n.set(1,true);
                if(t==95)server(this::begin);
                if(t==130)server(this::submit);
                if(t==270){
                    server(()->{
                        var items=assembler.getGrid().getStorageService().getInventory().getAvailableStacks();
                        verify(items.get(target)==1&&items.get(material)==0,"crafted output="+items.get(target)+" remaining="+items.get(material));
                        var held=player().field_71071_by.func_70301_a(1);
                        verify(held.func_190916_E()==2&&material.matches(held),"locked stack intact");
                    });
                    verify(m.field_71439_g.field_71071_by.func_70301_a(1).func_190916_E()==2,"client lock intact");
                }
                if(t%200==1){
                    open("PROTECTION",-1);
                    refs.add(new java.lang.ref.WeakReference<Object>(ui));
                }
                if(t%200==15){m.func_147108_a(null);ui=null;}
                if(t%600==0){
                    System.gc();
                    long alive=refs.stream().filter(ref->ref.get()!=null).count();
                    long seconds=(System.nanoTime()-begin)/1000000000L;
                    System.out.println("FULLSOAK ticks="+t+" elapsed="+seconds+" heapMiB="+(Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory())/1048576+" closed="+refs.size()+" retained="+alive);
                    if(t==Integer.getInteger("nfi.soak",6000)){
                        check(alive<3&&n.favorites.locked(0),"retention and lock");
                        assertPair(8,3,false,"post soak counts");finish();
                    }
                }
            }
        }catch(Throwable x){x.printStackTrace();bad++;finish();}
    }
}
