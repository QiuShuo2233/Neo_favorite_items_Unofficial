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

@Mod(modid="nfi_options_ten",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsTen {
    Minecraft m; Nfi n; int phase,t,bad;
    String env=System.getProperty("nfi.mode","solo");
    boolean solo=env.equals("solo"),remote=env.equals("remote");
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
    String worldName="Options10"+System.currentTimeMillis();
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
    void creative()throws Exception{
        if(t==70){
            Rules.local().lockBehavior.preventDrop=false;Nfi.rules().lockBehavior.preventDrop=false;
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
        check(button(SWAP.label).getMessage().equals(allowed?"继承-允许":"继承-禁止")
            &&Policy.client.mode(0,SWAP)==0&&Policy.client.allow(0,SWAP)==allowed,"inherit "+allowed);
        apply();
    }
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
            if(k==54||k==100)open("SERVER_RULES",-1);
            if(k==74||k==120){
                String prefix="screen.neo_favorite_items.server.";
                if(k==74)toggle(prefix+"allow_into_locked_empty");
                toggle(prefix+"lock_empty");
                if(k==120)toggle(prefix+"allow_into_locked_empty");
                toggle(prefix+"prevent_swap");toggle(prefix+"prevent_shift_click");press("收藏状态移动方式");apply();
            }
            if(k==94||k==140){
                boolean first=k==94;
                NeoFavoriteItemsConfig r=Nfi.rules();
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
    void network()throws Exception{
        if(t==75){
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
    void finish(){System.out.println("OPTION DONE "+env+" failures="+bad);phase=2;m.func_71400_g();}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0 && m.field_71462_r instanceof GuiMainMenu && ++t>20){
                phase=1;t=0;n=ClickGuard.active;
                if(solo)m.func_71371_a(worldName,"Options10",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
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

                if(solo&&t<350)creative();
                else if(!solo&&t<175)network();
                else general(t-(solo?350:175));
            }else if(phase==3&&++t==50){
                phase=4;t=0;m.func_71371_a(worldName,"Options10",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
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
