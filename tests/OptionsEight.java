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

@Mod(modid="nfi_options_eight",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsEight {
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
    void draw(String name,int x,int y,int z,OverlayColorMode mode)throws Exception{
        for(int reload=0;reload<2;reload++){
            if(reload==1)ConfigManager.getInstance().reload();
            OverlayFrameCollector collector=new OverlayFrameCollector();
            collector.submit(new SlotRenderTarget(LogicalSlotIndex.of(0),true,10,10,16,16),
                OverlayProfile.fromConfig(OverlayMode.LOCKED,Rules.local().overlay.layers(OverlayMode.LOCKED).get(0),1f));
            OverlayDrawCommand cmd=collector.sortedCommands().get(0);
            check(cmd.x()==x && cmd.y()==y && cmd.zIndex()==z && cmd.colorMode()==mode,
                name+" reload="+reload+" "+cmd.x()+","+cmd.y()+","+cmd.zIndex()+","+cmd.colorMode());
        }
    }
    void visual(String key,String value,int x,int y,int z,OverlayColorMode mode)throws Exception{
        open("RENDERING",-1);
        Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        if(key.equals("offset")){
            String[] parts=value.split(",");
            ((NfiNumberField)field(controls,"offsetX")).widget().setValue(parts[0]);
            ((NfiNumberField)field(controls,"offsetY")).widget().setValue(parts[1]);
        }else if(key.equals("zIndex"))((NfiNumberField)field(controls,key)).widget().setValue(value);
        else ((NfiCycleButton)field(controls,key)).widget().onClick(0,0);
        apply();draw(key,x,y,z,mode);
    }
    void feedback(boolean enabled)throws Exception{
        open("CLIENT_LOGIC",-1);toggle("screen.neo_favorite_items.logic.visual_feedback");apply();
        ConfigManager.getInstance().reload();
        Field duration=net.minecraft.client.gui.GuiIngame.class.getDeclaredField("field_73845_h");
        duration.setAccessible(true);duration.setInt(m.field_71456_v,0);
        ClientInteractionFeedback.toggled(true);
        check(Rules.local().feedback.showVisualFeedback==enabled && (duration.getInt(m.field_71456_v)>0)==enabled,"feedback "+enabled);
    }
    void precision(int level)throws Exception{
        open("PROTECTION",-1);press("物品记忆精度");apply();
        Policy p=saved();
        ItemStack stone=new ItemStack(Blocks.field_150348_b), named=stone.func_77946_l().func_151001_c("custom");
        ItemStack variant=new ItemStack(Blocks.field_150348_b,1,1);
        check(p.match==level&&p.identity(stone).equals(p.identity(named))==(level>0)
            &&p.identity(stone).equals(p.identity(variant))==(level==2),"precision "+level);
    }
    void clicks(Policy.Action a,boolean left,boolean swap)throws Exception{
        open("PROTECTION",-1);press(a.label);apply();
        boolean swapped=ClickGuard.window(0,36,1,ClickType.SWAP,m.field_71439_g);
        boolean partner=ClickGuard.window(0,37,0,ClickType.SWAP,m.field_71439_g);
        check(blocks(ClickType.PICKUP)!=left&&swapped!=swap&&partner!=swap
            && saved().allow(0,LEFT)==left&&saved().allow(0,SWAP)==swap,"clicks "+left+" "+swap);
    }
    void server(boolean quick,boolean persist)throws Exception{
        call("rebuildWidgetsNow");
        check(ServerConfigAccess.canEdit(),"admin");
        if(Nfi.rules().lockBehavior.preventQuickMove!=quick)toggle("screen.neo_favorite_items.server.prevent_quick_move");
        if(Nfi.rules().lockBehavior.preventShiftClick)toggle("screen.neo_favorite_items.server.prevent_shift_click");
        if(Nfi.persist()!=persist)press("数据保存");
        apply();
    }
    void verifyServer(boolean quick,boolean persist){
        check(Nfi.persist()==persist&&(!solo||Vault.persistent==persist),"persist "+persist);
        check(Nfi.rules().lockBehavior.preventQuickMove==quick&&!Nfi.rules().lockBehavior.preventShiftClick
            &&blocks(ClickType.QUICK_MOVE)==quick,"quick "+quick);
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
                }
                if(t==60)n.set(0,true);
                if(t==70)feedback(false);
                if(t==74)feedback(true);
                if(t==78)visual("colorMode","",10,10,2,OverlayColorMode.MULTIPLY);
                if(t==82)visual("colorMode","",10,10,2,OverlayColorMode.GRAYSCALE);
                if(t==86)visual("anchor","",14,10,2,OverlayColorMode.GRAYSCALE);
                if(t==90)visual("anchor","",18,10,2,OverlayColorMode.GRAYSCALE);
                if(t==94)visual("offset","-3,2",15,12,2,OverlayColorMode.GRAYSCALE);
                if(t==98)visual("offset","0,0",18,10,2,OverlayColorMode.GRAYSCALE);
                if(t==102)visual("zIndex","0",18,10,0,OverlayColorMode.GRAYSCALE);
                if(t==106)visual("zIndex","7",18,10,7,OverlayColorMode.GRAYSCALE);
                if(t==110){open("RENDERING",-1);call("resetActivePage");apply();draw("reset",10,10,2,OverlayColorMode.NATIVE);}
                if(t==114)precision(1);
                if(t==118)precision(2);
                if(t==122)precision(0);
                if(t==126)clicks(LEFT,true,false);
                if(t==130)clicks(SWAP,true,true);
                if(t==134)clicks(LEFT,false,true);
                if(t==138)clicks(SWAP,false,false);
                if(t==142 && remote){open("PROTECTION",-1);press(SHIFT.label);apply();}
                if(solo||remote){
                    if(t==152||t==188||t==224||t==260)open("SERVER_RULES",-1);
                    if(t==168)server(true,true);
                    if(t==184)verifyServer(true,true);
                    if(t==204)server(false,true);
                    if(t==220)verifyServer(false,true);
                    if(t==240)server(false,false);
                    if(t==256)verifyServer(false,false);
                    if(t==276)server(true,true);
                    if(t==292){verifyServer(true,true);ServerConfigAccess.request();}
                    if(t==308)verifyServer(true,true);
                }else if(t==152)check(!ServerConfigAccess.canEdit()&&ServerConfigAccess.snapshot()==null,"unpaired no admin");
                if(t==(solo||remote?312:160))finish();
            }
        }catch(Throwable ex){System.out.println("OPTION FATAL "+env);ex.printStackTrace();phase=2;m.func_71400_g();}
    }
}
