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

@Mod(modid="nfi_options_twelve",version="1",acceptableRemoteVersions="*")
@SuppressWarnings({"unchecked","rawtypes"})
public class OptionsTwelve {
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
    String world="Trial12"+System.currentTimeMillis();
    void persist(boolean enabled)throws Exception{
        open("SERVER_RULES",-1);if(Nfi.persist()!=enabled)press("数据保存");apply();
        check(Nfi.persist()==enabled,"persist "+enabled);
    }
    OverlayDrawCommand command(){
        OverlayFrameCollector collector=new OverlayFrameCollector();
        collector.submit(new SlotRenderTarget(LogicalSlotIndex.of(0),true,10,10,16,16),
            OverlayProfile.fromConfig(OverlayMode.LOCKED,Rules.local().overlay.layers(OverlayMode.LOCKED).get(0),1f));
        return collector.sortedCommands().get(0);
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
    void randomChecks()throws Exception{
        open("PROTECTION",-1);
        press("长按时间");press("临时绕过策略");press(FOOD.label);press(SWAP.label);press(DROP.label);apply();
        hold(true);
        check(saved().allow(0,SWAP)&&saved().allow(0,DROP)&&!saved().allow(0,FOOD)&&saved().bypass==1,"SWAP DROP FOOD bypass");
        open("DIAGNOSTICS",-1);press("详细拦截日志");apply();check(saved().trace,"trace");
        boolean clip=command().clipToSlot();Object color=command().colorMode();
        open("RENDERING",-1);Object controls=((Map)field(ui,"layerControls")).get(call("activeProfile"));
        ((NfiToggle)field(controls,"clip")).widget().onClick(0,0);
        ((NfiCycleButton)field(controls,"colorMode")).widget().onClick(0,0);
        apply();ConfigManager.getInstance().reload();
        check(command().clipToSlot()!=clip&&command().colorMode()!=color,"clip color");
        open("SERVER_RULES",-1);boolean shift=Nfi.rules().lockBehavior.preventShiftClick;
        toggle("screen.neo_favorite_items.server.prevent_shift_click");apply();
        check(Nfi.rules().lockBehavior.preventShiftClick!=shift,"shift");
        open("PROTECTION",0);press(MEMORY.label);press(DROP.label);press(DROP.label);apply();
    }
    void files()throws Exception{
        java.nio.file.Path dir=java.nio.file.Files.createTempDirectory(Vault.root,"probe-");
        java.nio.file.Path p=dir.resolve("fixture");
        Policy old=new Policy();old.defaults&=~(1<<28);old.defaults|=STACK.bit();
        old.change(4,STACK,1);old.change(5,PICK,2);
        Vault.write(p,17,old);ServerLocks migrated=Vault.read(p);
        check(!migrated.policy.allow(-1,STACK)&&migrated.policy.allow(4,STACK)&&!migrated.policy.allow(5,PICK),"old bits");
        Vault.write(p,19,new Policy());java.nio.file.Files.write(p,new byte[]{5});
        check(Vault.read(p).bits==17&&Vault.read(p).bits==17,"backup recovery");
        java.nio.file.Files.write(p,new byte[]{6});java.nio.file.Files.write(Vault.bak(p),new byte[]{7});
        check(Vault.read(p)==null,"both invalid");Vault.write(p,21,new Policy());
        check(java.nio.file.Files.size(p)==1,"blocked overwrite");
        java.nio.file.Files.copy(Vault.local(n.favorites.scope()),p,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        check(Vault.read(p)!=null,"external repair");Vault.write(p,25,new Policy());check(Vault.read(p).bits==25,"save after repair");
        Favorites fav=new Favorites(m.field_71412_D);
        java.nio.file.Path bag=dir.resolve("bag"),socket=dir.resolve("socket");
        fav.useBag(bag);fav.useSockets(socket);fav.toggleBag(41);fav.toggleBag(118);fav.useBag(null);
        check(!fav.locked(41)&&!fav.locked(118),"clear bag");
        fav.useBag(bag);fav.useSockets(socket);check(fav.locked(41)&&fav.locked(118),"bag socket reload");
    }
    volatile int dropped;
    @SubscribeEvent public void spawned(net.minecraftforge.event.entity.EntityJoinWorldEvent e){
        if(!e.getWorld().field_72995_K&&e.getEntity() instanceof net.minecraft.entity.item.EntityItem){
            ItemStack item=((net.minecraft.entity.item.EntityItem)e.getEntity()).func_92059_d();
            if(item.func_82833_r().startsWith("trial12"))dropped+=item.func_190916_E();
        }
    }
    void death(int mode,int tick)throws Exception{
        if(tick==0){
            Vault.death=mode==3?2:mode;
            server(()->{
                EntityPlayerMP p=player();p.func_71033_a(GameType.SURVIVAL);
                p.field_70170_p.func_82736_K().func_82764_b("keepInventory",""+(mode==3));
                p.func_70606_j(20);p.func_70634_a(120+mode*40,100,120);
                for(int i=0;i<41;i++)p.field_71071_by.func_70299_a(i,ItemStack.field_190927_a);
                for(int i:new int[]{0,2,40})p.field_71071_by.func_70299_a(i,new ItemStack(Blocks.field_150348_b,i==0?3:1).func_151001_c("trial12-"+i));
                p.func_71120_a(p.field_71069_bz);
            });
        }
        if(tick==7){n.set(0,true);n.set(40,true);}
        if(tick==14)server(()->{dropped=0;player().func_174812_G();});
        if(tick==26){
            check(m.field_71439_g.func_110143_aJ()<=0&&dropped==(mode==3?0:mode==2?1:5),"death "+mode+" drops="+dropped);
            m.field_71439_g.func_71004_bE();
        }
        if(tick==82){
            boolean keep=mode>=2;
            InventoryPlayer inv=m.field_71439_g.field_71071_by;
            check(m.field_71439_g.func_110143_aJ()>0&&inv.func_70301_a(0).func_190916_E()==(keep?3:0)
                &&inv.func_70301_a(40).func_190916_E()==(keep?1:0)&&inv.func_70301_a(2).func_190916_E()==(mode==3?1:0),"respawn "+mode);
            check(n.favorites.locked(0)&&n.favorites.locked(40),"death locks "+mode);
            server(()->check(player().field_71071_by.func_70301_a(0).func_190916_E()==(keep?3:0)
                &&(!keep||player().field_71071_by.func_70301_a(0).func_82833_r().equals("trial12-0")),"respawn server "+mode));
        }
    }
    int together;
    void dedicated()throws Exception{
        if(Integer.getInteger("nfi.testPort",25594)==25596){
            fullPair();return;
        }
        int index=env.startsWith("A")?3:6;
        if(t==55){
            check(Nfi.online(),"paired");
            if(env.endsWith("1")){
                check(n.favorites.bits==0,"new profile");
                n.set(index,true);
                Policy p=new Policy();p.change(index,DROP,1);Nfi.commitRules(p,index);
            }
        }
        if(t==105){
            check(n.favorites.bits==(1L<<index)&&Policy.client.mode(index,DROP)==1&&Policy.client.mode(9-index,DROP)==0,
                "isolated bits="+n.favorites.bits);
            if(env.equals("A1")&&Boolean.getBoolean("nfi.disconnect")){
                Object manager=m.func_147114_u().func_147298_b();
                io.netty.channel.Channel ch=(io.netty.channel.Channel)manager.getClass().getMethod("channel").invoke(manager);
                java.net.InetSocketAddress peer=(java.net.InetSocketAddress)ch.remoteAddress();
                if(!peer.getAddress().isLoopbackAddress()||peer.getPort()!=25594)throw new AssertionError("expected fixture");
                ch.close().sync();
                check(!ch.isOpen(),"abrupt transport disconnect");
            }
            finish();
        }
    }
    void fullPair()throws Exception{
        int index=env.startsWith("A")?3:6;
        if(t==70){
            check(Nfi.online(),"paired");
            check(m.field_71439_g.field_71075_bZ.field_75098_d,"server creative");
            EntityPlayer who=m.field_71439_g;
            ItemStack stack=new ItemStack(Blocks.field_150348_b,index+2);
            who.field_71071_by.func_70299_a(index,stack);
            m.func_147114_u().func_147297_a(new CPacketCreativeInventoryAction(36+index,stack));
        }
        if(t==95){
            n.set(index,true);
            Policy opts=new Policy();opts.change(index,DROP,2);Nfi.commitRules(opts,index);
        }
        if(t>100&&m.func_147114_u().func_175106_d().size()==2)together++;
        if(together==15){
            check(n.favorites.bits==(1L<<index)&&Policy.client.mode(index,DROP)==2&&Policy.client.mode(9-index,DROP)==0,"isolated bits="+n.favorites.bits);
            check(ClickGuard.window(0,36+index,0,ClickType.THROW,m.field_71439_g),"paired throw guard");
            m.field_71442_b.func_187098_a(0,36+index,0,ClickType.THROW,m.field_71439_g);
            java.nio.file.Files.write(java.nio.file.Paths.get("..","r16-ready-"+env),new byte[]{1});
            together++;
        }
        if(together>=16&&t>175&&java.nio.file.Files.exists(java.nio.file.Paths.get("..","r16-ready-"+(index==3?"B1":"A1")))){
            check(m.field_71439_g.field_71071_by.func_70301_a(index).func_190916_E()==index+2,"protected count");
            check(together>=16,"two players present");finish();
        }else if(t>4900){check(false,"peer timeout");finish();}
    }
    int visit;
    java.nio.file.Path legacy,firstPath;
    void leave(){
        // Let unloadWorld initiate integrated shutdown exactly once.
        m.func_71403_a(null);m.func_147108_a(new GuiMainMenu());
        phase=3;t=0;visit++;
    }
    void worlds()throws Exception{
        if(t!=62)return;
        m.func_147108_a(null);
        if(visit==1){
            check(n.favorites.bits==16&&n.favorites.scope().equals(legacy)&&!Policy.client.trace,"v14 scope");
            check(java.nio.file.Files.exists(legacy.resolveSibling(legacy.getFileName()+".v14.bak")),"v14 backup");
            n.set(5,true);check(Vault.read(Vault.local(legacy)).bits==48,"v14 upgraded");
            persist(true);leave();
        }else{
            check(n.favorites.scope().equals(firstPath)&&n.favorites.locked(7)&&!n.favorites.locked(5)
                &&Policy.client.mode(0,DROP)==2&&Policy.client.trace,"return to first world");
            server(()->check(Vault.read(Vault.server(player().field_71135_a)).bits==n.favorites.bits,"offline mode transition"));
            finish();
        }
    }
    void stage()throws Exception{
        if(t==45){m.func_147108_a(null);n.set(0,true);}
        if(t==60)persist(false);
        if(t==68){n.set(1,true);check(n.favorites.locked(1),"client edit");}
        if(t==80)persist(true);
        if(t==98)server(()->{
            ServerLocks live=ServerLocks.state(player().field_71135_a);
            ServerLocks disk=Vault.read(Vault.server(player().field_71135_a));
            check(live.bits==3&&disk.bits==3,"reenable live="+live.bits+" disk="+disk.bits);
        });
        if(t==100){randomChecks();files();}
        if(t==110)server(()->player().field_71071_by.func_70299_a(0,new ItemStack(Blocks.field_150348_b,4)));
        if(t==130)server(()->player().field_71071_by.func_70299_a(0,ItemStack.field_190927_a));
        if(t==145)check(saved().memory[0]!=null&&saved().mode(0,DROP)==2,"exhaustion memory");
        if(t>=150&&t<310){
            int dim=new int[]{-1,0,1,0}[(t-150)/40];
            if((t-150)%40==0)server(()->{
                try{
                    net.minecraftforge.common.util.ITeleporter bridge=(world,entity,yaw)->entity.func_70107_b(10,90,10);
                    Object list=m.func_71401_C().func_184103_al();
                    list.getClass().getMethod("transferPlayerToDimension",EntityPlayerMP.class,int.class,net.minecraftforge.common.util.ITeleporter.class)
                        .invoke(list,player(),dim,bridge);
                }catch(Exception e){throw new RuntimeException(e);}
            });
            if((t-150)%40==30){
                check(m.field_71439_g.field_71093_bK==dim&&n.favorites.bits==3&&Policy.client.memory[0]!=null&&Policy.client.mode(0,DROP)==2,"dimension "+dim);
                server(()->check(player().field_71093_bK==dim&&ServerLocks.state(player().field_71135_a).bits==3,"dimension server "+dim));
            }
        }
        if(t>=310&&t<670)death((t-310)/90,(t-310)%90);
        if(t==671){persist(false);n.set(7,true);}
        if(t==685){
            firstPath=n.favorites.scope();
            String key="save/"+world+"B/"+m.field_71439_g.func_110124_au();
            legacy=firstPath.resolveSibling(UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".txt");
            java.nio.file.Files.write(legacy,Arrays.asList("10","0"),java.nio.charset.StandardCharsets.UTF_8,java.nio.file.StandardOpenOption.CREATE_NEW);
            leave();
        }
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>20){
                phase=1;t=0;n=ClickGuard.active;
                if(!solo){
                    ServerData data=new ServerData("Local fixture","127.0.0.1:"+Integer.getInteger("nfi.testPort",25594),false);
                    m.func_71351_a(data);m.func_147108_a(new GuiConnecting(m.field_71462_r,m,data));
                }else m.func_71371_a(world,world,new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==3&&++t==55){
                phase=1;t=0;String w=world+(visit==1?"B":"");
                m.func_71371_a(w,w,new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){t++;if(visit>0)worlds();else if(solo)stage();else dedicated();}
        }catch(Throwable e){e.printStackTrace();bad++;finish();}
    }
}
