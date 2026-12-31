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

@Mod(modid="nfi_options_fifteen",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsFifteen {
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
    String world="Trial15"+System.currentTimeMillis();
    OverlayDrawCommand command(){
        OverlayFrameCollector collector=new OverlayFrameCollector();
        collector.submit(new SlotRenderTarget(LogicalSlotIndex.of(0),true,10,10,16,16),
            OverlayProfile.fromConfig(OverlayMode.LOCKED,Rules.local().overlay.layers(OverlayMode.LOCKED).get(0),1f));
        return collector.sortedCommands().get(0);
    }

    void keys()throws Exception{
        Field field=org.lwjgl.input.Keyboard.class.getDeclaredField("keyDownBuffer");field.setAccessible(true);
        java.nio.ByteBuffer keys=(java.nio.ByteBuffer)field.get(null);
        byte tab=keys.get(15),ctrl=keys.get(29);
        Class<?> mod=net.minecraftforge.client.settings.KeyModifier.class;
        Method bind=Nfi.bypass.getClass().getMethod("setKeyModifierAndCode",mod,int.class);
        try{
            keys.put(15,(byte)1);keys.put(29,(byte)0);
            check(Nfi.bypassHeld(),"Tab alone");
            bind.invoke(Nfi.bypass,net.minecraftforge.client.settings.KeyModifier.CONTROL,15);
            check(!Nfi.bypassHeld(),"Tab reserved for player list without Ctrl");
            keys.put(29,(byte)1);
            check(Nfi.bypassHeld(),"Ctrl+Tab");
            keys.put(15,(byte)0);
            check(!Nfi.bypassHeld(),"Tab release");
            bind.invoke(Nfi.bypass,net.minecraftforge.client.settings.KeyModifier.NONE,0);
            check(!Nfi.bypassHeld(),"unbound");
        }finally{
            keys.put(15,tab);keys.put(29,ctrl);
            bind.invoke(Nfi.bypass,net.minecraftforge.client.settings.KeyModifier.NONE,15);n.sync();
        }
    }
    List<java.lang.ref.WeakReference<Object>> closed=new ArrayList<>();
    long started;
    void sample(){
        System.gc();
        int alive=0;
        for(java.lang.ref.WeakReference<Object> ref:closed)if(ref.get()!=null)alive++;
        long used=Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory();
        System.out.println("SOAK tick="+t+" closed="+closed.size()+" retained="+alive+" heapMiB="+used/1048576+" seconds="+(System.nanoTime()-started)/1000000000L);
        if(t==6100)check(alive<5,"closed screens retained "+alive);
    }
    void stage()throws Exception{
        if(t==45){
            m.func_147108_a(null);n.set(0,true);keys();
        }
        if(t==50||t==65){
            Policy prev=saved();open("PROTECTION",-1);
            Policy.Action[] actions={DROP,REFILL,BREAK,CONVERT,LEFT,USE};
            for(Policy.Action a:actions)press(a.label);
            press("仅客户端批量操作");apply();
            Policy p=saved();
            for(Policy.Action a:actions)check(prev.allow(0,a)!=p.allow(0,a),"toggle "+a+" "+p.allow(0,a));
            check(prev.strict()!=p.strict(),"strict "+p.strict());
        }
        if(t==70){
            Object color=command().colorMode();
            open("RENDERING",-1);
            Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
            NfiSlider slider=(NfiSlider)field(controls,"opacity");
            slider.onClick(slider.getX()+5+.65*Math.max(1,slider.getWidth()-10),0);
            ((NfiCycleButton)field(controls,"colorMode")).widget().onClick(0,0);
            ((NfiNumberField)field(controls,"rotation")).widget().setValue("45");
            apply();ConfigManager.getInstance().reload();
            check(command().colorMode()!=color,"color mode");
            check(Math.abs(command().opacity()-.65)<.01,"opacity "+command().opacity());
            check(command().rotationDegrees()==45,"rotation");
            ui=null;
            server(()->{
                player().field_71071_by.func_70299_a(0,new ItemStack(Blocks.field_150348_b,8));
                player().func_71120_a(player().field_71069_bz);
            });
        }
        if(t==90){
            for(int i=0;i<100;i++)for(ClickType type:new ClickType[]{ClickType.PICKUP,ClickType.THROW,ClickType.SWAP,ClickType.QUICK_CRAFT}){
                int b=type==ClickType.QUICK_CRAFT?1:i%2;
                if(!ClickGuard.window(0,36,b,type,m.field_71439_g))throw new AssertionError("guard "+type);
                m.field_71442_b.func_187098_a(0,36,b,type,m.field_71439_g);
            }
            check(true,"400 guarded click throw swap drag inputs");
        }
        if(t==100){
            check(m.field_71439_g.field_71071_by.func_70301_a(0).func_190916_E()==8,"stress client count");
            server(()->check(player().field_71071_by.func_70301_a(0).func_190916_E()==8,"stress server count"));
            started=System.nanoTime();
        }
        if(t>100&&t<6100&&t%20==5){
            open("PROTECTION",-1);
            closed.add(new java.lang.ref.WeakReference<Object>(ui));
            m.func_147108_a(null);ui=null;
        }
        if(t>=100&&(t-100)%1000==0)sample();
        if(t==6100){check(n.favorites.locked(0)&&saved().mode(0,LEFT)==0,"soak lock state");finish();}
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>20){
                phase=1;t=0;n=ClickGuard.active;
                m.func_71371_a(world,world,new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){t++;stage();}
        }catch(Throwable e){e.printStackTrace();bad++;finish();}
    }
}
