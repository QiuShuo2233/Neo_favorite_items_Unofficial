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

import fi.dy.masa.enderutilities.inventory.container.ContainerHandyBag;
import fi.dy.masa.enderutilities.gui.client.GuiHandyBag;
import fi.dy.masa.enderutilities.util.nbt.*;
import static fi.dy.masa.enderutilities.registry.EnderUtilitiesItems.*;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraft.init.Items;

@Mod(modid="nfi_options_nine",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsNine {
    Minecraft m; Nfi n; int phase,t,bad;
    String env=System.getProperty("nfi.mode","solo");
    boolean solo=env.equals("solo"),remote=env.equals("remote");
    NeoFavoriteItemsConfigScreen ui;
    String sound;float pitch;
    java.nio.file.Path oldScope;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    @SubscribeEvent public void played(PlaySoundEvent e){
        // PlaySoundEvent precedes resource resolution. Read the submitted pitch.
        if(e.getSound() instanceof net.minecraft.client.audio.PositionedSound)try{
            sound=e.getSound().func_147650_b().toString();
            Field input=net.minecraft.client.audio.PositionedSound.class.getDeclaredField("field_147663_c");
            input.setAccessible(true);pitch=input.getFloat(e.getSound());
        }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}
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

    void slider(NfiSlider control,double ratio){
        control.onClick(control.getX()+5+ratio*Math.max(1,control.getWidth()-10),0);
    }
    void feedback(boolean on,float hz)throws Exception{
        open("CLIENT_LOGIC",-1);
        if(Rules.local().feedback.playSoundFeedback!=on)toggle("screen.neo_favorite_items.logic.sound_feedback");
        if(on)slider((NfiSlider)field(ui,"feedbackPitchControl"),hz/2);
        apply();ConfigManager.getInstance().reload();
        sound=null;pitch=-1;ClientInteractionFeedback.playToggleSound(1);
        check(Rules.local().feedback.playSoundFeedback==on&&(sound!=null)==on,"sound "+on);
        if(on)check(Math.abs(Rules.local().feedback.feedbackPitch-hz)<.01&&Math.abs(pitch-hz)<.01,"pitch "+hz+" actual="+pitch);
    }
    void hud(boolean on)throws Exception{
        open("CLIENT_LOGIC",-1);toggle("nfi14.hud");apply();
        check(Nfi.hud()==on&&new Settings(n.options.file).hud==on,"hud "+on);
    }
    OverlayDrawCommand command(){
        OverlayFrameCollector collector=new OverlayFrameCollector();
        collector.submit(new SlotRenderTarget(LogicalSlotIndex.of(0),true,10,10,16,16),
            OverlayProfile.fromConfig(OverlayMode.LOCKED,Rules.local().overlay.layers(OverlayMode.LOCKED).get(0),1f));
        return collector.sortedCommands().get(0);
    }
    void visual(float alpha)throws Exception{
        boolean clip=!command().clipToSlot();
        open("RENDERING",-1);
        Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        ((NfiToggle)field(controls,"clip")).widget().onClick(0,0);
        slider((NfiSlider)field(controls,"opacity"),alpha);apply();
        ConfigManager.getInstance().reload();
        OverlayDrawCommand c=command();
        check(c.clipToSlot()==clip&&c.clipWidth()==16&&c.clipHeight()==16,"clip "+clip);
        check(Math.abs(c.opacity()-alpha)<.01,"opacity "+alpha+" actual="+c.opacity());
    }
    void bypass(int mode)throws Exception{
        open("PROTECTION",-1);press("临时绕过策略");apply();
        Field buffer=org.lwjgl.input.Keyboard.class.getDeclaredField("keyDownBuffer");buffer.setAccessible(true);
        java.nio.ByteBuffer keys=(java.nio.ByteBuffer)buffer.get(null);
        int code=Nfi.bypass.func_151463_i();byte prior=keys.get(code);
        try{
            keys.put(code,(byte)0);Nfi.bypassHeld();
            keys.put(code,(byte)1);
            boolean now=Nfi.bypassHeld();
            Field timer=Nfi.class.getDeclaredField("pressed");timer.setAccessible(true);
            timer.setLong(null,System.nanoTime()-(Policy.client.delay+10)*1000000L);
            boolean held=Nfi.bypassHeld(),allow=Nfi.rules().lockBehavior.allowBypassWithKey;
            check(saved().bypass==mode&&now==(allow&&mode==0)&&held==(allow&&mode!=2),"bypass "+mode+" allowed="+allow+" now="+now+" held="+held);
        }finally{keys.put(code,prior);Nfi.bypassHeld();}
    }
    void bag(boolean on)throws Exception{
        open("DIAGNOSTICS",-1);press("手提包内部锁定");apply();
        InventoryPlayer inv=m.field_71439_g.field_71071_by;
        ItemStack before=inv.func_70301_a(8);
        try{
            ItemStack bag=new ItemStack(HANDY_BAG,1,0);
            NBTUtils.setUUID(bag,"UUID",new UUID(321,1));
            UtilItemModular.setModuleStackBySlotNumber(bag,0,new ItemStack(ENDER_PART,1,54));
            inv.func_70299_a(8,bag);
            ContainerHandyBag c=new ContainerHandyBag(m.field_71439_g,bag);
            c.inventoryItemModular.getModuleInventory().setStackInSlot(0,new ItemStack(ENDER_PART,1,54));
            GuiHandyBag gui=new GuiHandyBag(c);
            n.ender.prepare(gui,n.favorites);
            boolean internal=false,external=false;
            for(Slot slot:c.field_75151_b){
                int logical=n.ender.resolve(slot);
                if(logical==41)internal=true;
                if(logical==0)external=true;
            }
            check(saved().handy==on&&internal==on&&external&&n.favorites.locked(0),"bag "+on+" internal="+internal+" player="+external);
            if(on){n.set(41,true);check(n.favorites.locked(41),"bag lock");n.set(41,false);}
        }finally{inv.func_70299_a(8,before);}
    }
    void interaction(boolean allow)throws Exception{
        open("PROTECTION",-1);press(FOOD.label);press(PICK.label);
        if(!Policy.client.allow(-1,CONVERT))press(CONVERT.label);
        apply();
        EntityPlayer player=m.field_71439_g;InventoryPlayer inv=player.field_71071_by;
        ItemStack before=inv.func_70301_a(0),next=inv.func_70301_a(1);
        try{
            for(ItemStack used:new ItemStack[]{new ItemStack(Items.field_151034_e),new ItemStack(Items.field_151068_bn)}){
                inv.func_70299_a(0,used);
                boolean cancel=MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(player,used,32));
                check(saved().allow(0,FOOD)==allow&&cancel!=allow,"food "+used.func_77975_n()+" "+allow);
            }
            inv.func_70299_a(0,new ItemStack(Blocks.field_150348_b,8));
            inv.func_70299_a(1,ItemStack.field_190927_a);
            ItemStack add=new ItemStack(Blocks.field_150348_b,2);
            boolean ok=inv.func_70441_a(add);
            int a=inv.func_70301_a(0).func_190916_E(),b=inv.func_70301_a(1).func_190916_E();
            check(saved().allow(0,PICK)==allow&&ok&&a==(allow?10:8)&&b==(allow?0:2),"pickup "+allow+" "+a+"/"+b);
        }finally{inv.func_70299_a(0,before);inv.func_70299_a(1,next);}
    }
    void death(int mode)throws Exception{
        check(Nfi.death()==mode,"death "+mode+" actual="+Nfi.death());
        if(solo)m.func_71401_C().func_152344_a((Runnable)()->{
            EntityPlayerMP player=m.func_71401_C().func_184103_al().func_181057_v().get(0);
            check(DeathNine.exercise(player,mode),"death rule "+mode);
        }).get(10,java.util.concurrent.TimeUnit.SECONDS);
    }
    void finish(){System.out.println("OPTION DONE "+env+" failures="+bad);phase=2;m.func_71400_g();}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>20){
                phase=1;t=0;n=ClickGuard.active;
                if(solo)m.func_71371_a("Options9"+System.currentTimeMillis(),"Options9",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
                else{
                    ServerData data=new ServerData("Isolated options","127.0.0.1:25593",false);
                    m.func_71351_a(data);m.func_147108_a(new GuiConnecting(m.field_71462_r,m,data));
                }
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(t==45){
                    check(Batch.paired()==(solo||remote)&&Nfi.online()==remote,"mode");
                    m.func_147108_a(null);
                    ItemStack s=new ItemStack(Blocks.field_150348_b,8);
                    m.field_71439_g.field_71071_by.func_70299_a(0,s);
                    m.func_147114_u().func_147297_a(new CPacketCreativeInventoryAction(36,s));
                }
                if(t==60)n.set(0,true);

                if(t==70)feedback(false,0);
                if(t==75)feedback(true,.5f);
                if(t==80)feedback(true,1.5f);
                if(t==85)hud(false);
                if(t==90)hud(true);
                if(t==95)visual(.25f);
                if(t==100)visual(.75f);
                if(t==105)bypass(1);
                if(t==110)bypass(2);
                if(t==115)bypass(0);
                if(t==120)bag(false);
                if(t==125)bag(true);
                if(t==130)interaction(false);
                if(t==144)interaction(true);
                if(solo||remote){
                    if(t==155||t==198||t==241)open("SERVER_RULES",-1);
                    if(t==175||t==218||t==261){press("死亡保护");apply();}
                    if(t==193)death(1);
                    if(t==236)death(2);
                    if(t==279)death(0);
                }else if(t==155)check(!ServerConfigAccess.canEdit()&&ServerConfigAccess.snapshot()==null,"unpaired no admin");
                if(t==(solo||remote?285:165))finish();
            }
        }catch(Throwable ex){System.out.println("OPTION FATAL "+env);ex.printStackTrace();phase=2;m.func_71400_g();}
    }
}
