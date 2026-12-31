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

@Mod(modid="nfi_options_seven",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsSeven {
    Minecraft m; Nfi n; int phase,t,bad;
    String env=System.getProperty("nfi.mode","solo");
    boolean solo=env.equals("solo"),remote=env.equals("remote");
    NeoFavoriteItemsConfigScreen ui;
    String sound;
    java.nio.file.Path oldScope;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    @SubscribeEvent public void played(PlaySoundEvent e){
        if(e.getSound()!=null)sound=e.getSound().func_147650_b().toString();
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
    boolean blocks(ClickType type){return ClickGuard.window(0,36,type==ClickType.QUICK_CRAFT?1:0,type,m.field_71439_g);}
    void renderCheck(String name,int width,float rotation,boolean overflow)throws Exception{
        OverlayProfileConfig profile=Rules.local().overlay.layers(OverlayMode.LOCKED).get(0);
        OverlayFrameCollector collector=new OverlayFrameCollector();
        collector.submit(new SlotRenderTarget(LogicalSlotIndex.of(0),true,10,10,16,16),
            OverlayProfile.fromConfig(OverlayMode.LOCKED,profile,1f));
        OverlayDrawCommand cmd=collector.sortedCommands().get(0);
        check(cmd.width()==width && cmd.height()==width && cmd.rotationDegrees()==rotation
            && profile.allowOverflow==overflow,name+" size="+cmd.width()+" angle="+cmd.rotationDegrees());
    }
    void visual(String key,String value,int width,float rotation,boolean overflow)throws Exception{
        open("RENDERING",-1);
        Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        Object entry=field(controls,key);
        if(key.equals("overflow"))((NfiToggle)entry).widget().onClick(0,0);
        else ((NfiNumberField)entry).widget().setValue(value);
        apply();
        renderCheck(key+" live",width,rotation,overflow);
        ConfigManager.getInstance().reload();
        renderCheck(key+" reload",width,rotation,overflow);
    }
    void logic(String id)throws Exception{
        open("CLIENT_LOGIC",-1);
        if(id!=null)((NfiSearchDropdown)field(ui,"feedbackSoundControl")).searchBox().setValue(id);
        else toggle("nfi14.bogo");
        apply();
        ConfigManager.getInstance().reload();
        if(id!=null){
            check(Rules.local().feedback.feedbackSound.equals(id),"logic.sound_id reload "+id);
            sound=null;n.set(1,true);check(id.equals(sound),"logic.sound_id locked "+sound);
            sound=null;n.set(1,false);check(id.equals(sound),"logic.sound_id unlocked "+sound);
        }
    }
    void tier(int level)throws Exception{
        open("PROTECTION",-1);
        if(Policy.client.tier!=level)press("防护强度");
        call("rebuildWidgetsNow");
        check(button(EXTRACT.label).active==(level==1),"tier controls "+level);
        apply();
        ItemStack picked=new InvWrapper(m.field_71439_g.field_71071_by).extractItem(0,1,true);
        check(saved().tier==level && Policy.client.tier==level && picked.func_190916_E()==1-level,"tier extract reload "+level);
    }
    void strict(boolean value)throws Exception{
        open("PROTECTION",-1);press("仅客户端批量操作");apply();
        ContainerChest chest=new ContainerChest(m.field_71439_g.field_71071_by,new InventoryBasic("test",true,9),m.field_71439_g);
        check(saved().strict()==value&&Policy.client.strict()==value&&BogoClient.smart(n.favorites)!=value
            &&ClickGuard.blockRegion(n,chest,chest.func_75139_a(0))==(value&&!Batch.paired()),"strict routing "+value);
    }
    void trace(boolean value)throws Exception{
        open("DIAGNOSTICS",-1);press("详细拦截日志");apply();
        check(Policy.client.trace==value && saved().trace==value,"trace reload "+value);
        Audit.log("test_trace_repeat",false);
        Audit.log(value?"test_trace_enabled":"test_trace_disabled",false);
    }
    void scopes()throws Exception{
        open("PROTECTION",0);press(LEFT.label);apply();
        check(!blocks(ClickType.PICKUP)&&saved().mode(0,LEFT)==1,"slot allow global deny");
        open("PROTECTION",0);press(LEFT.label);apply();
        open("PROTECTION",-1);press(LEFT.label);press(SHIFT.label);apply();
        check(blocks(ClickType.PICKUP)&&!blocks(ClickType.QUICK_MOVE)&&saved().mode(0,LEFT)==2,"slot deny independent shift");
        open("PROTECTION",0);call("resetActivePage");apply();
        check(!blocks(ClickType.PICKUP)&&saved().mode(0,LEFT)==0,"slot inherit global allow");
        open("PROTECTION",-1);call("resetActivePage");apply();
        check(blocks(ClickType.PICKUP)&&blocks(ClickType.QUICK_MOVE)&&saved().tier==0,"inherit global reset");
        if(remote){
            open("PROTECTION",-1);press(LEFT.label);press(DRAG.label);apply();
        }
    }
    void configureServer(boolean click,boolean drag,boolean reset)throws Exception{
        call("rebuildWidgetsNow");
        check(ServerConfigAccess.canEdit(),"server admin");
        if(reset)call("resetActivePage");
        else{
            if(Nfi.rules().lockBehavior.preventClick!=click)toggle("screen.neo_favorite_items.server.prevent_click");
            if(Nfi.rules().lockBehavior.preventDrag!=drag)toggle("screen.neo_favorite_items.server.prevent_drag");
        }
        apply();
    }
    void serverCheck(boolean click,boolean drag,String stage){
        check(Nfi.rules().lockBehavior.preventClick==click&&blocks(ClickType.PICKUP)==click,"server.prevent_click "+stage+" "+click);
        check(Nfi.rules().lockBehavior.preventDrag==drag&&blocks(ClickType.QUICK_CRAFT)==drag,"server.prevent_drag "+stage+" "+drag);
        if(remote)check(Nfi.mandatory(LEFT)==click&&Nfi.mandatory(DRAG)==drag,"mandatory "+stage);
    }
    void migration(){
        Policy old=new Policy();old.tier=2;old.change(7,DROP,1);old.change(8,USE,2);old.strict(true);
        java.nio.file.Path path=Vault.root.resolve("migration-test.bin");Vault.write(path,384,old);
        ServerLocks result=Vault.read(path);
        check(result.bits==384&&result.policy.tier==1&&result.policy.mode(7,DROP)==1&&result.policy.mode(8,USE)==2&&result.policy.strict(),"legacy extreme migration");
    }
    void finish(){System.out.println("OPTION DONE "+env+" failures="+bad);phase=2;m.func_71400_g();}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>20){
                phase=1;t=0;n=ClickGuard.active;
                if(solo)m.func_71371_a("Options7"+System.currentTimeMillis(),"Options7",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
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
                    migration();
                }
                if(t==57)n.set(0,true);
                if(t==70)tier(0);
                if(t==74)tier(1);
                if(t==78)tier(0);
                if(t==82)strict(true);
                if(t==86)strict(false);
                if(t==90){Audit.log("test_trace_repeat",false);trace(true);}
                if(t==94)trace(false);
                if(t==98)visual("scale","2",16,0,false);
                if(t==102)visual("overflow","",32,0,true);
                if(t==106)visual("rotation","45",32,45,true);
                if(t==110)visual("scale","0.75",12,45,true);
                if(t==114)visual("rotation","-30",12,-30,true);
                if(t==118)visual("overflow","",12,-30,false);
                if(t==122){open("RENDERING",-1);call("resetActivePage");apply();ConfigManager.getInstance().reload();renderCheck("visual reset",8,0,false);}
                if(t==126)logic("minecraft:block.note.harp");
                if(t==130)logic("minecraft:entity.experience_orb.pickup");
                if(t==134||t==138){
                    logic(null);
                    check(n.options.sync==(t==134)&&new Settings(n.options.file).sync==n.options.sync,"nfi14.bogo reload "+n.options.sync);
                }
                if(t==146)scopes();
                if(solo||remote){
                    if(t==160||t==196||t==232||t==268)open("SERVER_RULES",-1);
                    if(t==176)configureServer(true,false,false);
                    if(t==192)serverCheck(true,false,"click");
                    if(t==212)configureServer(false,true,false);
                    if(t==228)serverCheck(false,true,"drag");
                    if(t==248)configureServer(false,false,false);
                    if(t==264)serverCheck(false,false,"off");
                    if(t==284)configureServer(true,true,true);
                    if(t==300){serverCheck(true,true,"reset");ServerConfigAccess.request();}
                    if(t==316)serverCheck(true,true,"reload");
                }else if(t==160)check(ServerConfigAccess.snapshot()==null&&!Nfi.mandatory(LEFT)&&!Nfi.mandatory(DRAG),"unpaired no admin");
                if(t==(solo||remote?320:164)){
                    if(remote){
                        oldScope=n.favorites.scope();
                        check(saved().allow(0,LEFT)&&saved().allow(0,DRAG),"remote preferences saved");
                        m.field_71441_e.func_72882_A();
                        m.func_71403_a(null);
                        m.func_147108_a(new GuiMainMenu());
                        phase=3;t=0;
                    }else finish();
                }
            }else if(phase==3 && ++t==35){
                check(ServerConfigAccess.snapshot()==null&&!Nfi.online()&&n.favorites.scope()==null,"disconnect clears server rules");
                phase=4;t=0;
                m.func_71371_a("Fresh"+System.currentTimeMillis(),"Fresh",new WorldSettings(14,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==4&&m.field_71439_g!=null&&m.field_71441_e!=null&&++t==55){
                check(m.func_71387_A()&&!Nfi.online()&&!Nfi.mandatory(LEFT)&&!Nfi.mandatory(DRAG),"fresh world no remote restrictions");
                check(n.favorites.scope()!=null&&!oldScope.equals(n.favorites.scope())&&!n.favorites.locked(0)
                    &&!Policy.client.allow(0,LEFT)&&!Policy.client.allow(0,DRAG),"fresh world isolated settings");
                check(Vault.read(Vault.local(oldScope)).policy.allow(0,LEFT),"remote settings preserved");
                finish();
            }
        }catch(Throwable ex){System.out.println("OPTION FATAL "+env);ex.printStackTrace();phase=2;m.func_71400_g();}
    }
}
