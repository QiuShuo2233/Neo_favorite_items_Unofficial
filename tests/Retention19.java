package mycraft.yuyears.neofavoriteitems.legacy;
import java.lang.ref.WeakReference;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen;
@Mod(modid="nfi_retention19",version="1",acceptableRemoteVersions="*")
public final class Retention19 {
    final List<WeakReference<Object>> refs=new ArrayList<>();
    int phase,t,closed;NeoFavoriteItemsConfigScreen screen;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    long sample(String mark){System.gc();long alive=refs.stream().filter(r->r.get()!=null).count();
        System.out.println("R19 RETENTION "+mark+" closed="+closed+" retained="+alive);return alive;}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;Minecraft m=Minecraft.func_71410_x();
        try{
            if(phase==0&&m.field_71462_r instanceof GuiMainMenu&&++t>20){
                phase=1;t=0;m.func_71371_a("Retention19","Retention19",new WorldSettings(19,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(phase==1&&m.field_71439_g!=null&&m.field_71441_e!=null&&++t>100){
                phase=2;t=0;m.func_147108_a(null);
            }else if(phase==2){
                t++;
                if(t%20==1){screen=new NeoFavoriteItemsConfigScreen(-1);m.func_147108_a(screen);refs.add(new WeakReference<Object>(screen));}
                if(t%20==8){m.func_147108_a(null);screen=null;closed++;}
                if(t%100==0)sample("cycle"+t);
                if(closed==60){phase=3;t=0;}
            }else if(phase==3){
                if(++t%100==0)sample("idle"+t);
                if(t==600){long alive=sample("final");System.out.println("R19 DONE candidate pass="+(alive==0?1:0)+" fail="+(alive==0?0:1));phase=4;m.func_71400_g();}
            }
        }catch(Throwable x){x.printStackTrace();System.out.println("R19 FATAL retention "+x);phase=4;m.func_71400_g();}
    }
}