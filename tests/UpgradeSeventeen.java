package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.world.*;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.CPacketCreativeInventoryAction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
@Mod(modid="upgrade_seventeen",version="1",acceptableRemoteVersions="*")
public class UpgradeSeventeen {
    int t,stage;
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft m=Minecraft.func_71410_x();
        try{
            if(stage==0&&m.field_71462_r instanceof GuiMainMenu&&++t>30){
                stage=1;t=0;m.func_71371_a("Up17","Up17",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));
            }else if(stage==1&&m.field_71439_g!=null&&m.field_71441_e!=null){
                t++;
                Nfi n=ClickGuard.active;
                if(t==50){
                    m.func_147108_a(null);
                    if(Boolean.getBoolean("seed17")){
                        ItemStack stack=new ItemStack(Blocks.field_150348_b,17);
                        m.field_71439_g.field_71071_by.func_70299_a(3,stack);
                        m.func_147114_u().func_147297_a(new CPacketCreativeInventoryAction(39,stack));
                        n.settings.func_151462_b(67);
                        m.field_71474_y.func_74303_b();
                    }
                }
                if(t==70&&Boolean.getBoolean("seed17")){
                    n.set(3,true);
                    Policy q=new Policy();q.change(3,Policy.Action.SWAP,1);Nfi.commitRules(q,3);
                }
                if(t==120){
                    int count=m.field_71439_g.field_71071_by.func_70301_a(3).func_190916_E();
                    int mode=Policy.client.mode(3,Policy.Action.SWAP),key=n.settings.func_151463_i();
                    boolean pass=n.favorites.locked(3)&&count==17&&mode==1&&key==67;
                    System.out.println("UP17 "+pass+" lock="+n.favorites.locked(3)+" count="+count+" mode="+mode+" key="+key);
                    stage=2;m.func_71400_g();
                }
            }
        }catch(Throwable ex){ex.printStackTrace();stage=2;m.func_71400_g();}
    }
}
