package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.*;
import java.util.*;
import java.lang.reflect.*;
import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.client.*;
import mycraft.yuyears.neofavoriteitems.client.ui.control.*;
import mycraft.yuyears.neofavoriteitems.render.*;
import mycraft.yuyears.neofavoriteitems.render.pipeline.*;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;




@Mod(modid="nfi_options_seventeen",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsSeventeen {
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
    void finish(){System.out.println("OPTION DONE "+env+" failures="+bad);phase=2;m.func_71400_g();}
    String world="Review17";
    final java.io.File record=new java.io.File("options17.properties");
    final boolean restart=record.isFile();
    final Properties expected=new Properties(), baseline=new Properties();
    final String[] personal={"防护强度","仅客户端批量操作","临时绕过策略","长按时间","物品记忆精度"};
    final String[] diagnostics={"异常自动报告","手提包内部锁定","详细拦截日志"};
    final String[] switches={"allow_into_locked_empty","lock_empty","auto_unlock_empty","prevent_click","prevent_drop","prevent_quick_move","prevent_shift_click","prevent_drag","prevent_swap","allow_bypass"};
    boolean activeAction(Policy.Action a){return !a.label.isEmpty()&&a!=BYPASS;}
    Properties sample(){
        Properties p=new Properties();
        Policy q=Policy.client;
        for(Policy.Action a:Policy.Action.values())if(activeAction(a))p.put(a.name(),""+q.allow(-1,a));
        Object[] v={q.tier,q.strict(),q.bypass,q.delay,q.match,q.autoReport(),q.handy,q.trace};
        int i=0;
        for(String k:personal)p.put(k,""+v[i++]);
        for(String k:diagnostics)p.put(k,""+v[i++]);
        var c=Rules.local();var f=c.feedback;
        p.put("logic.sound_feedback",""+f.playSoundFeedback);p.put("logic.visual_feedback",""+f.showVisualFeedback);
        p.put("logic.sound_id",f.feedbackSound);p.put("logic.pitch",""+f.feedbackPitch);p.put("logic.volume",""+f.feedbackVolume);
        var settings=new Settings(n.options.file);
        p.put("nfi14.hud",""+settings.hud);p.put("nfi14.bogo",""+settings.sync);
        var l=c.overlay.layers(OverlayMode.LOCKED).get(0);
        p.put("offset",l.offsetX+"/"+l.offsetY);p.put("render_size",l.width+"/"+l.height);
        p.put("rotation",""+l.rotationDegrees);p.put("scale",""+l.scale);p.put("z_index",""+l.zIndex);
        p.put("clip",""+l.clipToSlot);p.put("overflow",""+l.allowOverflow);p.put("anchor_label",""+l.anchor);
        p.put("color_mode_label",""+l.colorMode);p.put("material_mode_label",""+l.materialMode);
        p.put("opacity_label",""+l.opacity);p.put("opacity_behavior_label",""+c.overlay.layers(OverlayMode.BYPASS_LOCKED).get(0).opacityBehavior);
        var r=Nfi.rules();var g=r.general;var b=r.lockBehavior;
        boolean[] flags={g.allowItemsIntoLockedEmptySlots,g.lockEmptySlots,g.autoUnlockEmptySlots,b.preventClick,b.preventDrop,b.preventQuickMove,b.preventShiftClick,b.preventDrag,b.preventSwap,b.allowBypassWithKey};
        for(int j=0;j<flags.length;j++)p.put("server."+switches[j],""+flags[j]);
        p.put("死亡保护",""+Nfi.death());p.put("数据保存",""+Nfi.persist());p.put("收藏状态移动方式",""+r.slotBehavior.moveBehavior);
        return p;
    }
    void slide(NfiSlider s,double x){s.onClick(s.getX()+5+x*Math.max(1,s.getWidth()-10),0);}
    void resetCheck()throws Exception{
        Properties edited=sample();
        for(String page:new String[]{"CLIENT_LOGIC","RENDERING","DIAGNOSTICS","PROTECTION","SERVER_RULES"}){
            open(page,-1);call("resetActivePage");call("reloadDraft");m.func_147108_a(null);
            check(sample().equals(edited),"discard "+page);
        }
        for(String page:new String[]{"CLIENT_LOGIC","RENDERING","DIAGNOSTICS","PROTECTION"}){
            open(page,-1);call("resetActivePage");apply();
        }
        ui=new NeoFavoriteItemsConfigScreen(-1);
        for(String k:new String[]{"configPage","profileTab"}){
            Field tab=ui.getClass().getDeclaredField(k);tab.setAccessible(true);
            tab.set(ui,Enum.valueOf((Class)tab.getType(),k.equals("configPage")?"RENDERING":"CTRL"));
        }
        m.func_147108_a(ui);call("resetActivePage");apply();
        ConfigManager.getInstance().reload();
    }
    void edit()throws Exception{
        open("PROTECTION",-1);
        check(!button(EXTRACT.label).active,"compatibility disables extract");
        for(String k:personal)press(k);call("rebuildWidgetsNow");
        for(Policy.Action a:Policy.Action.values())if(activeAction(a))press(a.label);
        apply();
        open("DIAGNOSTICS",-1);for(String k:diagnostics)press(k);apply();
        open("CLIENT_LOGIC",-1);
        ((NfiSearchDropdown)field(ui,"feedbackSoundControl")).searchBox().setValue("minecraft:block.note.harp");
        slide((NfiSlider)field(ui,"feedbackPitchControl"),.6);slide((NfiSlider)field(ui,"feedbackVolumeControl"),.7);
        toggle("nfi14.hud");toggle("nfi14.bogo");toggle("screen.neo_favorite_items.logic.visual_feedback");apply();
        open("CLIENT_LOGIC",-1);toggle("screen.neo_favorite_items.logic.sound_feedback");apply();
        open("RENDERING",-1);Object layer=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        for(String k:new String[]{"style","anchor","colorMode"})((NfiCycleButton)field(layer,k)).widget().onClick(0,0);
        for(String k:new String[]{"overflow","clip"})((NfiToggle)field(layer,k)).widget().onClick(0,0);
        int j=0;
        String[] values={"3","2","13","11","45","0.75","7"};
        for(String k:new String[]{"offsetX","offsetY","width","height","rotation","scale","zIndex"})
            ((NfiNumberField)field(layer,k)).widget().setValue(values[j++]);
        slide((NfiSlider)field(layer,"opacity"),.6);apply();
        ui=new NeoFavoriteItemsConfigScreen(-1);
        for(String k:new String[]{"configPage","profileTab"}){
            Field tab=ui.getClass().getDeclaredField(k);tab.setAccessible(true);
            tab.set(ui,Enum.valueOf((Class)tab.getType(),k.equals("configPage")?"RENDERING":"CTRL"));
        }
        m.func_147108_a(ui);
        layer=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        ((NfiCycleButton)field(layer,"opacityBehavior")).widget().onClick(0,0);
        apply();ConfigManager.getInstance().reload();
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>30){
                n=ClickGuard.active;t=0;phase=1;
                m.func_71371_a(world,world,new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){
                ++t;
                if(t==100){
                    m.func_147108_a(null);
                    if(restart){try(var in=new java.io.FileInputStream(record)){expected.load(in);}}
                    else{baseline.putAll(sample());edit();}
                }
                if(!restart&&t==135)open("SERVER_RULES",-1);
                if(!restart&&t==160){
                    for(String k:switches)toggle("screen.neo_favorite_items.server."+k);
                    for(String k:new String[]{"死亡保护","数据保存","收藏状态移动方式"})press(k);
                    apply();
                }
                if(t==240){
                    Properties now=sample();
                    for(String k:now.stringPropertyNames()){
                        String old=(restart?expected:baseline).getProperty(k),live=now.getProperty(k);
                        check(old!=null&&restart==old.equals(live),"R17 "+(restart?"restart ":"edit ")+k+" "+old+" => "+live);
                    }
                    check(now.size()==62,"size "+now.size());
                    if(Boolean.getBoolean("nfi.reset17")){resetCheck();return;}
                    if(!restart)try(var out=new java.io.FileOutputStream(record)){now.store(out,"r17");}
                    finish();
                }
                if(t==260)open("SERVER_RULES",-1);
                if(t==285){call("resetActivePage");apply();}
                if(t==335){
                    Properties values=sample();
                    for(String k:baseline.stringPropertyNames())check(baseline.get(k).equals(values.get(k)),"reset "+k+" "+baseline.get(k)+" => "+values.get(k));
                    finish();
                }
            }
        }catch(Throwable x){x.printStackTrace();bad++;finish();}
    }
}

