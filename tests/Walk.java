package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
@Mod(modid="nfi_walk_test",version="1",dependencies="required-after:neo_favorite_items")
public class Walk {
 @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
 volatile int phase,step; int time,t,round,bad;
 volatile EntityItem drop;
 volatile boolean go;
 static void log(String s){System.out.println("WALK "+s);}
 static int count(InventoryPlayer inv,int i){return inv.func_70301_a(i).func_190916_E();}
 static int free(InventoryPlayer inv){int q=0;for(int i=0;i<36;i++)if(i!=1&&inv.func_70301_a(i).func_77973_b()==net.minecraft.item.Item.func_150898_a(Blocks.field_150348_b))q+=count(inv,i);return q;}
 static String status(EntityPlayerMP p){
  ServerLocks f=ServerLocks.state(p.field_71135_a);
  return "lock="+(f==null?"null":f.bits+" flags="+f.flags+" pick="+f.policy.allow(1,Policy.Action.PICK))+" selected="+p.field_71071_by.field_70461_c+" lockedSlot="+count(p.field_71071_by,1)+" free="+free(p.field_71071_by)+" z="+p.field_70161_v;
 }
 @SubscribeEvent(priority=EventPriority.HIGHEST) public void early(EntityItemPickupEvent e){
  if(e.getItem()==drop && step++<2)log("collision "+status((EntityPlayerMP)e.getEntityPlayer()));
 }
 @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true) public void late(EntityItemPickupEvent e){
  if(e.getItem()==drop&&step<=2)log("late "+status((EntityPlayerMP)e.getEntityPlayer())+" canceled="+e.isCanceled()+" result="+e.getResult());
 }
 @SubscribeEvent public void inputs(net.minecraftforge.client.event.InputUpdateEvent e){
  if(go){e.getMovementInput().field_192832_b=1;e.getMovementInput().field_187255_c=true;}
 }
 @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
  if(e.phase!=TickEvent.Phase.END)return;
  Minecraft m=Minecraft.func_71410_x();
  try{
   if(phase==0&&m.field_71462_r!=null&&++time>60){
    String name=m.field_71462_r.getClass().getSimpleName();
    if(time%80==0)log("menu "+name);
    if(!name.contains("MainMenu")&&!name.contains("Custom"))return;
    phase=1;time=0;log("world "+name);
    m.func_71371_a("Walk-"+System.currentTimeMillis(),"Walk",new WorldSettings(12,GameType.SURVIVAL,false,false,WorldType.field_77138_c));return;
   }
   if(phase<1||m.field_71439_g==null||m.field_71441_e==null)return;
   if(m.field_71462_r!=null&&phase<8)m.func_147108_a(null);
   if(++time>1200)throw new AssertionError("timeout "+phase);
   if(phase==1&&time>70){phase=2;}
   if(phase==3&&count(m.field_71439_g.field_71071_by,1)==32){
    m.field_71439_g.field_71071_by.field_70461_c=round==1?0:1;
    Policy q=new Policy();q.change(-1,Policy.Action.PICK,round==2||round==3?1:2);
    if(round==3||round==4)q.change(1,Policy.Action.PICK,round==3?2:1);
    Nfi n=ClickGuard.active;n.set(1,true);Nfi.commitRules(q,-1);
    Nfi.commitRules(q,1);
    log("client round="+round+" bits="+n.favorites.bits+" pick="+Policy.client.allow(1,Policy.Action.PICK));
    phase=4;
   }
   if(phase==6&&m.field_71439_g.field_70161_v>5.2)go=false;
   if(phase==7){
    log("client result "+count(m.field_71439_g.field_71071_by,1)+" free="+free(m.field_71439_g.field_71071_by));
    if(++round>=6){phase=8;log("DONE fails="+bad);m.func_71400_g();}
    else {time=0;phase=2;}
   }
  }catch(Throwable x){log("FAIL");x.printStackTrace();phase=9;m.func_71400_g();}
 }
 @SubscribeEvent public void server(TickEvent.PlayerTickEvent e){
  if(e.phase!=TickEvent.Phase.END||!(e.player instanceof EntityPlayerMP))return;
  EntityPlayerMP p=(EntityPlayerMP)e.player;
  World w=p.field_70170_p;InventoryPlayer inv=p.field_71071_by;
  if(phase==2){
   go=false;
   for(int i=-2;i<4;i++)for(int j=-2;j<12;j++)w.func_175656_a(new BlockPos(i,89,j),Blocks.field_150348_b.func_176223_P());
   p.field_71135_a.func_147364_a(0.5,90,0.5,0,0);
   for(int i=0;i<36;i++)inv.func_70299_a(i,round==5?new ItemStack(Blocks.field_150346_d,64):ItemStack.field_190927_a);
   inv.func_70299_a(1,new ItemStack(Blocks.field_150348_b,32));
   phase=3;t=0;
  }else if(phase==4&&++t>20){
   log("before "+status(p)+" inv="+inv.getClass());
   drop=new EntityItem(w,0.5,90.2,4.5,new ItemStack(Blocks.field_150348_b,8));
   drop.field_70159_w=drop.field_70179_y=0;step=0;
   log("spawn="+w.func_72838_d(drop));t=0;phase=5;
  }else if(phase==5&&++t>15){go=true;t=0;phase=6;}
  else if(phase==6&&++t>65){
   go=false;
   int left=drop.field_70128_L?0:drop.func_92059_d().func_190916_E();
   boolean yes=round==2||round==4;
   boolean ok=count(inv,1)==(yes?40:32)&&free(inv)==(round==5||yes?0:8)&&left==(round==5?8:0)&&p.field_70161_v>4;
   log((ok?"OK":"ERROR")+" round="+round+" "+status(p)+" ground="+left+" events="+step);
   if(!ok)bad++;
   if(!drop.field_70128_L)drop.func_70106_y();phase=7;
  }
 }
}
