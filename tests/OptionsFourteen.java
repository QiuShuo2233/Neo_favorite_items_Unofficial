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

@Mod(modid="nfi_options_fourteen",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsFourteen {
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
    String world="Trial14"+System.currentTimeMillis();
    void stage()throws Exception{
        if(t==45){
            n.set(0,true);
            for(int slot:new int[]{-1,0}){
                open("PROTECTION",slot);
                for(Object row:(List<?>)field(field(ui,"configPanel"),"rows"))
                    if("耐久消耗".equals(field(row,"label")))throw new AssertionError("wear control");
                check(true,"removed wear control "+slot);
                m.func_147108_a(null);
            }
        }
        if(t==50||t==68){
            Policy p=saved();
            open("PROTECTION",-1);
            Policy.Action[] actions={CONVERT,SORT,REFILL,DOUBLE,FOOD};
            for(Policy.Action a:actions)press(a.label);
            apply();
            Policy result=saved();
            for(Policy.Action a:actions)check(result.allow(0,a)!=p.allow(0,a),"toggle "+a+" "+result.allow(0,a));
        }
        if(t==52||t==70){
            boolean report=saved().autoReport();
            open("DIAGNOSTICS",-1);press("异常自动报告");apply();
            check(saved().autoReport()!=report,"report "+!report);
        }
        if(t==54||t==72){
            boolean b=Nfi.bogo(),sound=Rules.local().feedback.playSoundFeedback;
            open("CLIENT_LOGIC",-1);toggle("nfi14.bogo");toggle("screen.neo_favorite_items.logic.sound_feedback");apply();
            ConfigManager.getInstance().reload();
            check(new Settings(n.options.file).sync!=b,"mirror reload "+!b);
            check(Rules.local().feedback.playSoundFeedback!=sound,"sound reload "+!sound);
        }
        if(t==56||t==74){
            open("SERVER_RULES",-1);toggle("screen.neo_favorite_items.server.prevent_click");apply();
        }
        if(t==62||t==81)check(Nfi.rules().lockBehavior.preventClick==(t==81),"server click "+(t==81));
        if(t==83){
            open("RENDERING",-1);
            Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
            OverlayMaterialMode prev=Rules.local().overlay.layers(OverlayMode.LOCKED).get(0).materialMode;
            ((NfiCycleButton)field(controls,"style")).widget().onClick(0,0);
            apply();ConfigManager.getInstance().reload();
            check(Rules.local().overlay.layers(OverlayMode.LOCKED).get(0).materialMode!=prev,"material mode");
        }
        if(t==85){
            for(int i=0;i<40;i++){
                open("PROTECTION",-1);
                ui.func_146280_a(m,320,240);
                mycraft.yuyears.neofavoriteitems.client.ui.layout.NfiConfigPanel panel=(mycraft.yuyears.neofavoriteitems.client.ui.layout.NfiConfigPanel)field(ui,"configPanel");
                panel.restoreScroll(9999);
                if(panel.scrollOffset()<=0)throw new AssertionError("no scroll");
                panel.restoreScroll(0);
                if(panel.scrollOffset()!=0)throw new AssertionError("reset scroll");
                m.func_147108_a(null);
            }
            check(true,"40 open resize scroll close cycles 320x240");finish();
        }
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
