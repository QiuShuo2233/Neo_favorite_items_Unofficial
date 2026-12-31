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

@Mod(modid="nfi_options_nineteen",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsNineteen {
    Minecraft m; Nfi n; int phase,t,bad;
    String env=System.getProperty("nfi.mode","solo");
    boolean solo=env.equals("solo"),remote=env.equals("remote");
    NeoFavoriteItemsConfigScreen ui;
    final boolean extras=Boolean.getBoolean("nfi.extendedTrial");
    final net.minecraftforge.items.ItemStackHandler alpha=new net.minecraftforge.items.ItemStackHandler(60),beta=new net.minecraftforge.items.ItemStackHandler(60);
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){
        if(extras){AccessorySlots.register("test:alpha",p->alpha);AccessorySlots.register("test:beta",p->beta);}
        MinecraftForge.EVENT_BUS.register(this);
    }
    void checkExtended(){
        check(AccessorySlots.isLocked(m.field_71439_g,alpha,38)&&AccessorySlots.isLocked(m.field_71439_g,beta,39)
            && !AccessorySlots.isLocked(m.field_71439_g,beta,38)&&!AccessorySlots.isLocked(m.field_71439_g,alpha,39),"independent accessory locks");
    }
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

    net.minecraft.client.gui.inventory.GuiContainerCreative gui;
    void server(Runnable task)throws Exception{m.func_71401_C().func_152344_a(task).get(10,java.util.concurrent.TimeUnit.SECONDS);}
    EntityPlayerMP player(){return m.func_71401_C().func_184103_al().func_181057_v().get(0);}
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
    void rules(int swap,int one,int all){
        Policy p=new Policy();p.change(0,SWAP,swap);p.change(0,DROP,one);p.change(0,THROW,all);
        Nfi.commitRules(p,0);
    }
    void rapid()throws Exception{
        if(t==70){
            seed();open("PROTECTION",0);scope();press(SWAP.label);scope();press(THROW.label);press(THROW.label);apply();
            open("PROTECTION",0);scope();press(SWAP.label);call("reloadDraft");call("rebuildWidgetsNow");scope();
            check(button(SWAP.label).getMessage().equals("全局-允许")&&button(THROW.label).getMessage().equals("禁止"),"reload discards draft");
            ui.onClose();
        }
        if(t==80){show();number();m.field_71439_g.func_71053_j();}
        if(t==90){
            assertPair(3,8,true,"global swap");
            open("PROTECTION",0);press(DROP.label);apply();drop(false);
        }
        if(t==100){
            assertPair(2,8,true,"same tick apply Q");
            open("PROTECTION",0);press(DROP.label);apply();drop(false);
        }
        if(t==110){
            assertPair(2,8,true,"same tick deny Q");
            server(()->{for(int i=0;i<6;i++)player().func_71007_a(new InventoryBasic("rapid"+i,false,27));});
        }
        if(t==120){
            Container c=m.field_71439_g.field_71070_bA;
            check(c instanceof ContainerChest&&n.favorites.locked(0)&&Policy.client.mode(0,DROP)==2,"six container switches");
            for(int i=0;i<2;i++)m.field_71442_b.func_187098_a(c.field_75152_c,54,i,ClickType.THROW,m.field_71439_g);
        }
        if(t==130){assertPair(2,8,true,"rapid chest Q");finish();}
    }
    void creative()throws Exception{
        if(t==70){
            Rules.local().lockBehavior.preventDrop=false;Nfi.rules().lockBehavior.preventDrop=false;
            ServerConfigAccess.request();
            rules(1,0,0);seed();
            server(()->{
                ground=player().func_180425_c().func_177982_a(2,-1,0);
                player().field_70170_p.func_175656_a(ground,Blocks.field_150346_d.func_176223_P());
                player().field_70170_p.func_175698_g(ground.func_177984_a());
            });
        }
        if(t==85){assertPair(8,3,false,"initial");show();}
        if(t==90)number();
        if(t==100){assertPair(3,8,true,"swap");m.field_71439_g.func_71053_j();}
        if(t==110)drop(false);
        if(t==120){assertPair(3,8,true,"world Q denied");drop(true);}
        if(t==130){
            assertPair(3,8,true,"world CtrlQ denied");
            m.field_71442_b.func_187099_a(m.field_71439_g,m.field_71441_e,ground,net.minecraft.util.EnumFacing.UP,
                new net.minecraft.util.math.Vec3d(ground).func_72441_c(.5,1,.5),net.minecraft.util.EnumHand.MAIN_HAND);
        }
        if(t==140){
            server(()->check(player().field_70170_p.func_180495_p(ground.func_177984_a()).func_177230_c()==Blocks.field_150345_g,"sapling placed"));
            show();
        }
        if(t==145){assertPair(3,8,true,"reopen");click(36,ClickType.THROW,0);click(36,ClickType.THROW,1);}
        if(t==155){server(()->check(drops==0,"no forbidden item entities "+drops));assertPair(3,8,true,"GUI Q and CtrlQ denied");rules(1,1,2);}
        if(t==165)click(36,ClickType.THROW,0);
        if(t==175){assertPair(2,8,true,"GUI Q allowed");click(36,ClickType.THROW,1);}
        if(t==185){assertPair(2,8,true,"GUI CtrlQ denied");rules(1,2,1);}
        if(t==195)click(36,ClickType.THROW,0);
        if(t==205){assertPair(2,8,true,"GUI Q denied");click(36,ClickType.THROW,1);}
        if(t==215){assertPair(0,8,true,"GUI CtrlQ allowed");m.field_71439_g.func_71053_j();seed();rules(0,0,0);}
        if(t==230)show();
        if(t==235)click(9,ClickType.SWAP,0);
        if(t==245){assertPair(8,3,false,"default swap denied");rules(1,0,0);n.set(9,true);}
        if(t==255)click(9,ClickType.SWAP,0);
        if(t==265){assertPair(8,3,false,"second lock denies");Policy p=new Policy();p.change(9,SWAP,1);Nfi.commitRules(p,9);}
        if(t==275)for(int i=0;i<7;i++)click(9,ClickType.SWAP,0);
        if(t==290){assertPair(3,8,true,"rapid seven swaps");m.field_71439_g.func_71053_j();rules(1,1,2);}
        if(t==300)drop(false);
        if(t==310){assertPair(2,8,true,"world Q allowed after swap");rules(1,2,1);}
        if(t==320)drop(true);
        if(t==330){assertPair(0,8,true,"world CtrlQ allowed");n.set(9,false);rules(0,0,0);seed();}
    }
    void inherit(boolean allowed)throws Exception{
        open("PROTECTION",0);
        check(button(SWAP.label).getMessage().equals(allowed?"全局-允许":"全局-禁止")
            &&Policy.client.mode(0,SWAP)==0&&Policy.client.allow(0,SWAP)==allowed,"inherit "+allowed);
        apply();
    }
    void scope()throws Exception{
        press("设置范围");call("rebuildWidgetsNow");
    }
    void linked()throws Exception{
        open("PROTECTION",0);
        Policy.Action[] all={LEFT,RIGHT,DOUBLE,SHIFT,DRAG,SWAP,OFF,DROP,THROW};
        for(Policy.Action a:all)check(button(a.label).getMessage().equals("全局-禁止"),"default "+a);
        scope();
        for(Policy.Action a:all)press(a.label);
        scope();
        for(Policy.Action a:all)check(button(a.label).getMessage().equals("全局-允许"),"preview "+a);
        press(OFF.label);press(THROW.label);press(THROW.label);
        scope();press(SWAP.label);press(OFF.label);scope();
        check(button(SWAP.label).getMessage().equals("全局-禁止")&&button(OFF.label).getMessage().equals("允许")
            &&button(DROP.label).getMessage().equals("全局-允许")&&button(THROW.label).getMessage().equals("禁止"),"independent split preview");
        check(!Policy.client.allow(0,DROP),"draft not committed");
        apply();
        Policy p=saved();
        check(!p.allow(0,SWAP)&&p.allow(0,OFF)&&!p.allow(1,OFF)&&p.allow(0,DROP)&&!p.allow(0,THROW)&&p.allow(1,THROW),"split saved");
        open("PROTECTION",0);call("resetActivePage");scope();call("resetActivePage");call("rebuildWidgetsNow");
        scope();check(button(DROP.label).getMessage().equals("全局-禁止"),"reset preview");
        ui.onClose();check(saved().same(p)&&Policy.client.same(p),"cancel scopes");
        open("PROTECTION",0);call("resetActivePage");scope();call("resetActivePage");apply();
        check(saved().mode(0,OFF)==0&&!saved().allow(0,DROP),"reset both");
        if(solo||remote){
            open("SERVER_RULES",0);press("个人锁定规则");call("rebuildWidgetsNow");press(SWAP.label);scope();
            check(button(SWAP.label).getMessage().equals("全局-允许"),"server page global shortcut");ui.onClose();
        }
        open("CLIENT_LOGIC",-1);
        NfiSlider slider=(NfiSlider)field(ui,"feedbackVolumeControl");
        slider.setWidth(110);slider.onClick(slider.getX()+75,0);apply();
        open("CLIENT_LOGIC",-1);
        check(Math.abs((Float)field(ui,"feedbackVolumeDraft")-.7)<.01&&Math.abs(Rules.local().feedback.feedbackVolume-.7)<.01,"volume 70");
        apply();
    }
    void options(boolean allow)throws Exception{
        open("PROTECTION",-1);
        if(allow){press("临时绕过策略");press("长按时间");press("防护强度");call("rebuildWidgetsNow");}
        for(Policy.Action a:new Policy.Action[]{STACK,MEMORY,DRAG,CONVERT})
            if(Policy.client.allow(-1,a)!=allow)press(a.label);
        apply();
        Policy p=saved();
        InventoryPlayer inv=m.field_71439_g.field_71071_by;
        ItemStack prev=inv.func_70301_a(0),stone=new ItemStack(Blocks.field_150348_b,8);
        try{
            inv.func_70299_a(0,stone);
            Slot slot=new Slot(inv,0,0,0);
            check(p.block(Nfi.rules(),0,slot,ClickType.PICKUP,0,stone.func_77946_l(),remote)!=allow,"stack "+allow);
            check(p.block(Nfi.rules(),0,slot,ClickType.QUICK_CRAFT,1,stone,remote)!=allow,"drag "+allow);
            p.memory[0]=null;
            check(p.remembers(0,stone)==allow&&(!allow||(p.accepts(0,ItemStack.field_190927_a,stone,Nfi.rules())
                &&!p.accepts(0,ItemStack.field_190927_a,new ItemStack(Blocks.field_150345_g),Nfi.rules()))),"memory "+allow);
            ItemStack drink=new ItemStack(Items.field_151068_bn);
            inv.func_70299_a(0,drink);
            check(MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(m.field_71439_g,drink,32))!=allow,"convert "+allow);
            check(p.tier==1,"enhanced tier "+allow);
        }finally{inv.func_70299_a(0,prev);}
    }
    void hold(boolean enabled)throws Exception{
        Field buffer=org.lwjgl.input.Keyboard.class.getDeclaredField("keyDownBuffer");buffer.setAccessible(true);
        java.nio.ByteBuffer keys=(java.nio.ByteBuffer)buffer.get(null);
        int code=Nfi.bypass.func_151463_i();byte prior=keys.get(code);
        Field timer=Nfi.class.getDeclaredField("pressed");timer.setAccessible(true);
        try{
            keys.put(code,(byte)1);
            timer.setLong(null,System.nanoTime()-500000000L);boolean early=Nfi.bypassHeld();
            timer.setLong(null,System.nanoTime()-800000000L);
            check(!early&&Nfi.bypassHeld()==enabled&&saved().delay==750,"hold 750 enabled="+enabled);
        }finally{keys.put(code,prior);Nfi.bypassHeld();}
    }
    void extra(int k)throws Exception{
        if(k==0)linked();
        if(k==4){options(true);hold(true);}
        if(k==8&&solo)server(()->player().field_71071_by.func_70299_a(0,new ItemStack(Items.field_151046_w)));
        if((k==15||k==27)&&solo)server(()->{
            ItemStack tool=player().field_71071_by.func_70301_a(0);
            int damage=tool.func_77952_i();
            tool.func_96631_a(1,new Random(1),player());
            check(tool.func_77952_i()==damage+1,"vanilla wear "+k);
        });
        if(k==18)options(false);
        if(k==29&&solo)seed();
        if(k==30){open("PROTECTION",-1);call("resetActivePage");apply();}
    }
    boolean dropStart;
    void general(int k)throws Exception{
        if(k==0){
            check(n.lock.func_151463_i()==56 && n.settings.func_151463_i()==66 && n.bypass.func_151463_i()==15,"keys Alt F8 Tab");
            inherit(false);
        }
        if(k==4){open("PROTECTION",-1);press(SWAP.label);apply();}
        if(k==8)inherit(true);
        if(k==12){open("PROTECTION",0);press(SWAP.label);press(SWAP.label);apply();}
        if(k==16){check(!saved().allow(0,SWAP)&&saved().mode(0,SWAP)==2,"explicit deny");open("PROTECTION",-1);press(SWAP.label);apply();}
        if(k==20){open("PROTECTION",0);press(SWAP.label);press(SWAP.label);apply();}
        if(k==24){check(saved().allow(0,SWAP)&&saved().mode(0,SWAP)==1&&!saved().allow(-1,SWAP),"explicit allow");rules(0,0,0);}
        if(k==28){open("PROTECTION",-1);press(OFF.label);apply();check(!n.blocksKey(m.field_71474_y.field_186718_X.func_151463_i(),0),"off allowed");}
        if(k==32){open("PROTECTION",-1);press(OFF.label);apply();check(n.blocksKey(m.field_71474_y.field_186718_X.func_151463_i(),0),"off denied");}
        if(k==36||k==40){open("DIAGNOSTICS",-1);press("异常自动报告");apply();check(saved().autoReport()==(k==40),"report "+(k==40));}
        if(k==44){
            open("RENDERING",-1);
            Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
            OverlayMaterialMode prev=Rules.local().overlay.layers(OverlayMode.LOCKED).get(0).materialMode;
            ((NfiCycleButton)field(controls,"style")).widget().onClick(0,0);
            ((NfiNumberField)field(controls,"width")).widget().setValue("13");
            ((NfiNumberField)field(controls,"height")).widget().setValue("11");
            apply();ConfigManager.getInstance().reload();
            OverlayProfileConfig layer=Rules.local().overlay.layers(OverlayMode.LOCKED).get(0);
            check(layer.materialMode!=prev,"material mode");
            check(layer.width==13&&layer.height==11,"size "+layer.width+"/"+layer.height);
        }
        if(k==48){
            ui=new NeoFavoriteItemsConfigScreen(-1);
            Field page=ui.getClass().getDeclaredField("configPage");page.setAccessible(true);page.set(ui,Enum.valueOf((Class)page.getType(),"RENDERING"));
            Field tab=ui.getClass().getDeclaredField("profileTab");tab.setAccessible(true);tab.set(ui,Enum.valueOf((Class)tab.getType(),"CTRL"));
            m.func_147108_a(ui);
            Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
            Object prev=Rules.local().overlay.layers(OverlayMode.BYPASS_LOCKED).get(0).opacityBehavior;
            ((NfiCycleButton)field(controls,"opacityBehavior")).widget().onClick(0,0);
            apply();ConfigManager.getInstance().reload();
            check(Rules.local().overlay.layers(OverlayMode.BYPASS_LOCKED).get(0).opacityBehavior!=prev,"opacity mode");
        }
        if(solo||remote){
            if(k==54||k==100){
                open("SERVER_RULES",-1);
                if(k==54){
                    dropStart=ServerConfigAccess.snapshot().preventDrop();
                    check(dropStart==Nfi.rules().lockBehavior.preventDrop,"drop start "+dropStart);
                }
            }
            if(k==74||k==120){
                String prefix="screen.neo_favorite_items.server.";
                if(k==120)toggle(prefix+"auto_unlock_empty");
                if(k==74)toggle(prefix+"allow_into_locked_empty");
                toggle(prefix+"lock_empty");
                if(k==120)toggle(prefix+"allow_into_locked_empty");
                toggle(prefix+"prevent_drop");toggle(prefix+"allow_bypass");if(k==74)toggle(prefix+"auto_unlock_empty");
                toggle(prefix+"prevent_swap");toggle(prefix+"prevent_shift_click");press("收藏状态移动方式");apply();
            }
            if(k==94||k==140){
                boolean first=k==94;
                NeoFavoriteItemsConfig r=Nfi.rules();
                check(r.general.autoUnlockEmptySlots==first,"auto unlock "+first);
                check(r.lockBehavior.allowBypassWithKey!=first,"bypass key "+!first);
                boolean expected=first?!dropStart:dropStart;
                check(r.lockBehavior.preventDrop==expected&&ServerConfigAccess.snapshot().preventDrop()==expected
                    &&Nfi.mandatory(DROP)==(expected&&remote)&&Nfi.mandatory(THROW)==(expected&&remote),"server drop "+expected);
                check(r.general.lockEmptySlots!=first,"empty lock "+r.general.lockEmptySlots);
                check(r.general.allowItemsIntoLockedEmptySlots==first,"empty fill "+r.general.allowItemsIntoLockedEmptySlots);
                check(r.lockBehavior.preventSwap==(first!=solo),"server swap "+r.lockBehavior.preventSwap);
                check(r.lockBehavior.preventShiftClick==(first!=solo),"server shift "+r.lockBehavior.preventShiftClick);
                check((r.slotBehavior.moveBehavior==NeoFavoriteItemsConfig.SlotMoveBehavior.FOLLOW_ITEM)==first,"move "+r.slotBehavior.moveBehavior);
            }
        }else if(k==54)check(!ServerConfigAccess.canEdit(),"no remote settings");
        if(k==(solo||remote?145:60)){
            if(!solo){finish();return;}
            rules(1,0,0);show();
        }
        if(solo&&k==155)number();
        if(solo&&k==170){
            assertPair(3,8,true,"before reconnect");m.field_71439_g.func_71053_j();
            m.field_71441_e.func_72882_A();m.func_71403_a(null);m.func_147108_a(new GuiMainMenu());
            phase=3;t=0;
        }
    }
    // Optional latency fixture for the disposable loopback server only.
    static class Delay extends io.netty.channel.ChannelDuplexHandler {
        volatile int reads,writes;
        volatile long minimum=Long.MAX_VALUE;
        public void channelRead(io.netty.channel.ChannelHandlerContext ctx,Object message){
            long started=System.nanoTime();
            ctx.executor().schedule(()->{
                reads++;minimum=Math.min(minimum,System.nanoTime()-started);
                ctx.fireChannelRead(message);ctx.fireChannelReadComplete();
            },150,java.util.concurrent.TimeUnit.MILLISECONDS);
        }
        public void write(io.netty.channel.ChannelHandlerContext ctx,Object message,io.netty.channel.ChannelPromise promise){
            long started=System.nanoTime();
            ctx.executor().schedule(()->{
                writes++;minimum=Math.min(minimum,System.nanoTime()-started);
                ctx.writeAndFlush(message,promise);
            },150,java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }
    Delay delay;
    void latency()throws Exception{
        Object network=m.func_147114_u().func_147298_b();
        io.netty.channel.Channel channel=(io.netty.channel.Channel)network.getClass().getMethod("channel").invoke(network);
        java.net.InetSocketAddress addr=(java.net.InetSocketAddress)channel.remoteAddress();
        if(!addr.getAddress().isLoopbackAddress()||addr.getPort()!=25593)throw new AssertionError("fixture server only");
        delay=new Delay();channel.pipeline().addBefore("packet_handler","round15_latency",delay);
    }
    void network()throws Exception{
        if(t==75){
            if(extras){
                n.set(PlayerSlots.resolve(new net.minecraftforge.items.SlotItemHandler(alpha,38,0,0),m.field_71439_g.field_71071_by),true);
                n.set(PlayerSlots.resolve(new net.minecraftforge.items.SlotItemHandler(beta,39,0,0),m.field_71439_g.field_71071_by),true);
                checkExtended();
            }
            rules(1,0,0);
            ItemStack sapling=new ItemStack(Blocks.field_150345_g,3);
            m.field_71439_g.field_71071_by.func_70299_a(9,sapling);
            m.func_147114_u().func_147297_a(new CPacketCreativeInventoryAction(9,sapling));
        }
        if(t==92)show();
        if(t==100)number();
        if(t==118){
            check(m.field_71439_g.field_71071_by.func_70301_a(0).func_190916_E()==3,"remote swap "+pair(m.field_71439_g));
            m.field_71439_g.func_71053_j();
        }
        if(t==125){drop(false);drop(true);}
        if(t==140){
            check(m.field_71439_g.field_71071_by.func_70301_a(0).func_190916_E()==3,"remote denied "+pair(m.field_71439_g));
            rules(1,1,2);
        }
        if(t==151)drop(false);
        if(t==169){
            InventoryPlayer inv=m.field_71439_g.field_71071_by;
            check(inv.func_70301_a(0).func_190916_E()==2&&inv.func_70301_a(0).func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150345_g)
                &&inv.func_70301_a(9).func_190916_E()==8,"remote Q after swap "+pair(m.field_71439_g));
            rules(0,0,0);
        }
    }
    void catalogPick(net.minecraft.item.Item item)throws Exception{
        gui=new net.minecraft.client.gui.inventory.GuiContainerCreative(m.field_71439_g);m.func_147108_a(gui);
        Method tab=gui.getClass().getDeclaredMethod("func_147050_b",net.minecraft.creativetab.CreativeTabs.class);tab.setAccessible(true);tab.invoke(gui,item.func_77640_w());
        net.minecraft.client.gui.inventory.GuiContainerCreative.ContainerCreative c=(net.minecraft.client.gui.inventory.GuiContainerCreative.ContainerCreative)gui.field_147002_h;
        int match=-1;
        for(int step=0;step<=100&&match<0;step++){
            c.func_148329_a(step/100f);
            for(int j=0;j<45;j++)if(c.func_75139_a(j).func_75211_c().func_77973_b()==item){match=j;break;}
        }
        if(match<0)throw new AssertionError("catalog template missing");
        click(match,ClickType.SWAP,0);
    }
    void delayedCatalog()throws Exception{
        if(t==178){
            Policy draft=new Policy();draft.from(Policy.client);
            draft.change(-1,SWAP,1);draft.change(0,SWAP,1);draft.change(-1,LEFT,2);draft.change(-1,RIGHT,2);
            Nfi.commitRules(draft,0,true);
        }
        if(t==194)catalogPick(net.minecraft.item.Item.func_150898_a(Blocks.field_150486_ae));
        if(t==219){

            ItemStack s=m.field_71439_g.field_71071_by.func_70301_a(0);
            if(Boolean.getBoolean("nfi.legacyServer")){
                check(s.func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150345_g)&&s.func_190916_E()==2,
                    "legacy server kept protected hotbar "+s);
                check(delay.reads>0&&delay.writes>0&&delay.minimum>=145000000L,"legacy delayed link");
                finish();return;
            }
            check(s.func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150486_ae)&&s.func_190916_E()==64,"remote catalog allowed "+s);
            Policy draft=new Policy();draft.from(Policy.client);draft.change(0,SWAP,2);Nfi.commitRules(draft,0,false);
        }
        if(t==235)catalogPick(net.minecraft.item.Item.func_150898_a(Blocks.field_150348_b));
        if(t==260){
            ItemStack s=m.field_71439_g.field_71071_by.func_70301_a(0);
            check(s.func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150486_ae)&&s.func_190916_E()==64,"remote catalog denied "+s);
            m.field_71439_g.func_71053_j();m.func_147108_a(null);m.field_71439_g.field_71071_by.field_70461_c=0;
            net.minecraft.util.math.BlockPos p=m.field_71439_g.func_180425_c().func_177982_a(2,-1,0);
            for(int j=0;j<8&&m.field_71441_e.func_175623_d(p);j++)p=p.func_177977_b();
            ground=p;
        }
        if(t==277)m.field_71442_b.func_187099_a(m.field_71439_g,m.field_71441_e,ground,net.minecraft.util.EnumFacing.UP,
                new net.minecraft.util.math.Vec3d(ground).func_72441_c(.5,1,.5),net.minecraft.util.EnumHand.MAIN_HAND);
        if(t==302){
            check(m.field_71441_e.func_180495_p(ground.func_177984_a()).func_177230_c()==Blocks.field_150486_ae,"remote catalog real block");
            m.field_71442_b.func_187099_a(m.field_71439_g,m.field_71441_e,ground.func_177984_a(),net.minecraft.util.EnumFacing.UP,
                new net.minecraft.util.math.Vec3d(ground.func_177984_a()).func_72441_c(.5,1,.5),net.minecraft.util.EnumHand.MAIN_HAND);
        }
        if(t==330)check(m.field_71439_g.field_71070_bA instanceof ContainerChest,"remote server interaction "+m.field_71439_g.field_71070_bA.getClass().getSimpleName());
    }
    void finish(){System.out.println("OPTION DONE "+env+" failures="+bad);phase=2;m.func_71400_g();}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>20){
                phase=1;t=0;n=ClickGuard.active;
                if(solo)m.func_71371_a(worldName,"Options11",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
                else{
                    ServerData data=new ServerData("Isolated options","127.0.0.1:25593",false);
                    m.func_71351_a(data);m.func_147108_a(new GuiConnecting(m.field_71462_r,m,data));
                }
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(t==45){
                    check(Batch.paired()==(solo||remote)&&Nfi.online()==remote,"mode");
                    if(!solo&&Boolean.getBoolean("nfi.delay"))latency();
                    m.func_147108_a(null);
                    ItemStack s=new ItemStack(Blocks.field_150348_b,8);
                    m.field_71439_g.field_71071_by.func_70299_a(0,s);
                    m.func_147114_u().func_147297_a(new CPacketCreativeInventoryAction(36,s));
                }
                if(t==60)n.set(0,true);

                if(solo&&Boolean.getBoolean("nfi.rapid"))rapid();
                else if(solo&&t<350)creative();
                else if(!solo&&t<175)network();
                else if(!solo&&t<335)delayedCatalog();
                else if(delay!=null){
                    check(delay.reads>0&&delay.writes>0&&delay.minimum>=145000000L,"delay 150ms each way packets "+delay.reads+"/"+delay.writes+" min ns "+delay.minimum);
                    if(!solo){
                        m.field_71439_g.func_71053_j();
                        Object network=m.func_147114_u().func_147298_b();
                        io.netty.channel.Channel channel=(io.netty.channel.Channel)network.getClass().getMethod("channel").invoke(network);
                        if(channel.pipeline().get("round15_latency")!=null)channel.pipeline().remove("round15_latency");
                        phase=7;t=0;
                    }else finish();
                }
                else {
                    int k=t-(solo?350:175);
                    if(k<40)extra(k);else general(k-40);
                }
            }else if(phase==7 && ++t==15){
                // Let the already queued synthetic latency events drain before
                // vanilla tears down its world. Reinstall on the new connection.
                m.field_71441_e.func_72882_A();m.func_71403_a(null);m.func_147108_a(new GuiMainMenu());phase=5;t=0;
            }else if(phase==5 && m.field_71462_r instanceof GuiMainMenu && ++t>40){
                phase=6;t=0;
                ServerData data=new ServerData("R19 isolated reconnect","127.0.0.1:25593",false);
                m.func_71351_a(data);m.func_147108_a(new GuiConnecting(m.field_71462_r,m,data));
            }else if(phase==6&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(t==45){
                    if(Boolean.getBoolean("nfi.delay"))latency();
                    m.func_147108_a(null);
                    ItemStack s=m.field_71439_g.field_71071_by.func_70301_a(0);
                    check(s.func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150486_ae)&&s.func_190916_E()==64,"remote rejoin hotbar "+s);
                    check(m.field_71441_e.func_180495_p(ground.func_177984_a()).func_177230_c()==Blocks.field_150486_ae,"remote rejoin world block");
                }
                if(t==60)m.field_71442_b.func_187099_a(m.field_71439_g,m.field_71441_e,ground.func_177984_a(),net.minecraft.util.EnumFacing.UP,
                    new net.minecraft.util.math.Vec3d(ground.func_177984_a()).func_72441_c(.5,1,.5),net.minecraft.util.EnumHand.MAIN_HAND);
                if(t==90){
                    if(extras)checkExtended();
                    check(m.field_71439_g.field_71070_bA instanceof ContainerChest,"remote rejoin server interaction");
                    finish();
                }
            }else if(phase==3&&++t==50){
                phase=4;t=0;m.func_71371_a(worldName,"Options11",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==4&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(t==70){
                    m.func_147108_a(null);assertPair(3,8,true,"reconnect");
                    check(n.favorites.locked(0)&&Policy.client.allow(0,SWAP),"reconnect settings");
                    server(()->player().func_71033_a(GameType.SURVIVAL));
                }
                if(t==85){drop(false);drop(true);}
                if(t==100){
                    assertPair(3,8,true,"survival Q");
                    server(()->player().func_71007_a(new InventoryBasic("ten",false,27)));
                }
                if(t==115){
                    Container c=m.field_71439_g.field_71070_bA;
                    check(c instanceof ContainerChest,"chest opened");
                    for(int i=0;i<2;i++)m.field_71442_b.func_187098_a(c.field_75152_c,54,i,ClickType.THROW,m.field_71439_g);
                }
                if(t==130){
                    assertPair(3,8,true,"chest Q");
                    m.field_71439_g.func_71053_j();
                    finish();
                }
            }
        }catch(Throwable ex){System.out.println("OPTION FATAL "+env);ex.printStackTrace();phase=2;m.func_71400_g();}
    }
}
