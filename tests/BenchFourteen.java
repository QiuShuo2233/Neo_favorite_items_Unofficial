package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.*;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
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
import com.cleanroommc.bogosorter.common.lock.SlotLock;
@Mod(modid="nfi_bench14",version="1",dependencies="required-after:neo_favorite_items;required-after:ae2")
public class BenchFourteen {
    int phase,t;
    ae2.parts.reporting.CraftingTerminalPart terminal;
    Nfi n;
    Minecraft m;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){
        n=ClickGuard.active;
        MinecraftForge.EVENT_BUS.register(this);
    }
    void verify(boolean ok,String desc){
        if(!ok)throw new AssertionError(desc);
        System.out.println("CHECK OK "+desc);
    }
    void server(Runnable r)throws Exception{
        m.func_71401_C().func_152344_a(r).get(15,TimeUnit.SECONDS);
    }
    EntityPlayerMP player(){return m.func_71401_C().func_184103_al().func_181057_v().get(0);}
    static volatile int sink;
    void measure(String key,int count,Runnable work){
        long[] times=new long[7];
        for(int pass=-3;pass<7;pass++){
            long start=System.nanoTime();
            for(int i=0;i<count;i++)work.run();
            if(pass>=0)times[pass]=(System.nanoTime()-start)/count;
        }
        java.util.Arrays.sort(times);System.out.println("BENCH "+key+" ns="+times[3]);
    }
    void menu(String name,Container c){
        if(name.equals("AE")){
            java.util.Map<String,Integer> kinds=new java.util.TreeMap<>();
            for(Slot s:c.field_75151_b){
                String type=s.getClass().getName()+" inventory="+(s.field_75224_c==null?"null":s.field_75224_c.getClass().getName())+" player="+(n.ender.resolve(s)>=0);
                kinds.merge(type,1,Integer::sum);
            }
            System.out.println("BENCH slots "+kinds);
        }
        for(int trial=0;trial<5;trial++)measure(name,5000,()->{
            int sum=0;
            for(Slot s:c.field_75151_b)sum+=n.ender.resolve(s);
            sink=sum;
        });
    }
    void bench()throws Exception{
        var player=m.field_71439_g;
        var field=Nfi.class.getDeclaredField("lockSync");field.setAccessible(true);
        var sync=field.get(n);
        var rev=sync.getClass().getDeclaredField("revision");rev.setAccessible(true);
        n.sync();long beforeRev=rev.getLong(sync);
        measure("idle-sync",10000,n::sync);
        verify(rev.getLong(sync)==beforeRev,"100000 unchanged syncs");
        System.out.println("BENCH idle-revisions="+(rev.getLong(sync)-beforeRev));
        menu("player",player.field_71069_bz);
        menu("large",new ContainerChest(player.field_71071_by,new InventoryBasic("large",false,54),player));
        var gui=new net.minecraft.client.gui.inventory.GuiContainerCreative(player);
        m.func_147108_a(gui);
        var tab=gui.getClass().getDeclaredMethod("func_147050_b",net.minecraft.creativetab.CreativeTabs.class);
        tab.setAccessible(true);tab.invoke(gui,net.minecraft.creativetab.CreativeTabs.field_78036_m);
        menu("creative",gui.field_147002_h);
        m.func_147108_a(null);
        var path=Vault.local(n.favorites.scope());
        int saves=0;
        for(int i=0;i<12;i++){
            var before=java.nio.file.Files.getLastModifiedTime(path);
            Thread.sleep(4);Nfi.preferences(Nfi.hud(),Nfi.bogo());
            if(!java.nio.file.Files.getLastModifiedTime(path).equals(before))saves++;
        }
        verify(saves==(baseline?12:0),"unchanged preferences writes");
        System.out.println("BENCH unchanged-writes="+saves);
    }
    boolean q()throws Exception{
        var key=m.field_71474_y.field_74316_C;
        return (boolean)net.minecraft.client.settings.KeyBinding.class.getMethod("isActiveAndMatches",int.class).invoke(key,key.func_151463_i());
    }
    void tab(boolean down)throws Exception{
        System.setProperty("test.nfi.tab",""+down);n.sync();
        var cap=SlotLock.getClientCap();
        System.out.println("BENCH tab="+Nfi.bypassHeld()+" mirror="+cap.isSlotLocked(0)+" own="+cap.isSlotLocked(1)+" q="+q()+" clickBlocked="+ClickGuard.window(0,36,0,ClickType.THROW,m.field_71439_g));
    }
    final boolean baseline=java.nio.file.Files.exists(java.nio.file.Paths.get("baseline13"));
    void exercise()throws Exception{
        if(t==50){
            m.func_147108_a(null);
            var cap=SlotLock.getClientCap();cap.setLockedSlots(2L);n.set(0,true);
            System.out.println("BENCH legacy-mirror="+cap.isSlotLocked(0)+" sync="+Nfi.bogo());
            if(baseline){
                verify(cap.isSlotLocked(0)&&Nfi.bogo(),"old mirror active");
                tab(false);tab(true);verify(!q(),"old Tab still blocked");return;
            }
            verify(!cap.isSlotLocked(0)&&!Nfi.bogo(),"old sync preference retired");
            cap.setLockedSlots(3L);n.favorites.mirrored=1;var refresh=Nfi.class.getDeclaredMethod("refreshMirrors");refresh.setAccessible(true);refresh.invoke(n);
            verify(cap.getLockedSlots()==2L,"migration releases recorded lock only");
            Nfi.preferences(true,true);tab(false);tab(true);
            verify(!cap.isSlotLocked(0)&&cap.isSlotLocked(1)&&q(),"Tab Q");
            n.favorites.save();
        }
        if(t==55){tab(false);
            if(!baseline){
            verify(java.nio.file.Files.readAllLines(n.favorites.scope()).get(1).equals("1"),"restored ownership after save during Tab");
            verify(SlotLock.getClientCap().getLockedSlots()==3L&&!q(),"restored lock after release");
            Policy hard=new Policy();hard.bypass=2;Nfi.commit(hard);tab(true);
            verify(!Nfi.bypassHeld()&&!q(),"hard lock still applies");tab(false);
            }
            Nfi.preferences(true,false);
            Policy policy=new Policy();policy.tier=1;policy.no[0]|=1<<20;policy.no[36]|=1<<20;
            Nfi.commit(policy);n.set(36,true);
            server(()->{
                var inv=player().field_71071_by;
                inv.func_70299_a(0,new ItemStack(net.minecraft.item.Item.func_111206_d("minecraft:iron_pickaxe")));
                inv.func_70299_a(36,new ItemStack(net.minecraft.item.Item.func_111206_d("minecraft:iron_boots")));
            });
        }
        if(t==70)server(()->{
            for(int index:new int[]{0,36}){
                var stack=player().field_71071_by.func_70301_a(index);
                stack.func_96631_a(1,new java.util.Random(1),player());
                verify(stack.func_77952_i()==(baseline?0:1),"vanilla damage "+index);
                System.out.println("BENCH wear slot="+index+" damage="+stack.func_77952_i());
            }
        });
        if(t==80)bench();
        if(t==90)server(()->terminal=TerminalNine.build(player()));
        if(t==145)server(()->ae2.core.gui.GuiOpener.openPartGui(player(),ae2.container.GuiIds.GuiKey.CRAFTING_TERMINAL,terminal));
        if(t==170){
            verify(m.field_71439_g.field_71070_bA instanceof ae2.container.me.items.ContainerCraftingTerm,"AE menu");
            menu("AE",m.field_71439_g.field_71070_bA);m.field_71439_g.func_71053_j();
            long bits=n.favorites.bits;
            for(int i=0;i<50;i++){n.set(8,true);n.set(8,false);}
            verify(bits==n.favorites.bits,"100 toggles");
            System.out.println("BENCH DONE");phase=2;m.func_71400_g();
        }
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>20){
                phase=1;t=0;m.func_71371_a("Bench14-"+System.currentTimeMillis(),"Bench14",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null){++t;exercise();}
        }catch(Throwable x){System.out.println("BENCH FAIL");x.printStackTrace();phase=2;m.func_71400_g();}
    }
}
