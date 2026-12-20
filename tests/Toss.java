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
public class Toss {
 @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
 volatile int phase,step; int time,t,round,bad;
 volatile EntityItem drop;
 volatile boolean go;
 static volatile net.minecraft.item.Item item;
 @SubscribeEvent public void joining(net.minecraftforge.event.entity.EntityJoinWorldEvent ev){
  if(phase==6 && !ev.getWorld().field_72995_K && ev.getEntity() instanceof EntityItem && ((EntityItem)ev.getEntity()).func_92059_d().func_77973_b()==item){
   drop=(EntityItem)ev.getEntity();log("spawned by Q "+net.minecraft.item.Item.field_150901_e.func_177774_c(item)+" size="+drop.func_92059_d().func_190916_E());
  }
 }
 static void log(String s){System.out.println("TOSS "+s);}
 static int count(InventoryPlayer inv,int i){return inv.func_70301_a(i).func_190916_E();}
 static int free(InventoryPlayer inv){int q=0;for(int i=0;i<36;i++)if(i!=1&&inv.func_70301_a(i).func_77973_b()==item)q+=count(inv,i);return q;}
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
    m.func_71371_a("Walk-"+System.currentTimeMillis(),"Walk",new WorldSettings(12,GameType.CREATIVE,false,false,WorldType.field_77138_c));return;
   }
   if(phase<1||m.field_71439_g==null||m.field_71441_e==null)return;
   if(m.field_71462_r!=null&&phase<8)m.func_147108_a(null);
   if(++time>1200)throw new AssertionError("timeout "+phase);
   if(phase==1&&time>70){phase=2;}
   if(phase==3&&count(m.field_71439_g.field_71071_by,1)==32){
    m.field_71439_g.field_71071_by.field_70461_c=0;
    Policy q=new Policy();q.change(-1,Policy.Action.PICK,round==2||round==3?1:2);
    if(round==3||round==4)q.change(1,Policy.Action.PICK,round==3?2:1);
    Nfi n=ClickGuard.active;n.set(1,true);Nfi.commitRules(q,-1);
    Nfi.commitRules(q,1);
    log("client round="+round+" bits="+n.favorites.bits+" pick="+Policy.client.allow(1,Policy.Action.PICK));
    phase=4;time=0;
   }
   if(phase==4&&time>25){
    time=0;step=0;t=0;drop=null;phase=6;
    net.minecraft.client.settings.KeyBinding.func_74507_a(m.field_71474_y.field_74316_C.func_151463_i());
    log("pressed Q");
   }
   if(phase==7){if(round<2)net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"q"+round+".png",m.field_71443_c,m.field_71440_d,m.func_147110_a());
    log("client result "+count(m.field_71439_g.field_71071_by,1)+" free="+free(m.field_71439_g.field_71071_by));
    if(++round>=8){phase=8;log("DONE fails="+bad);m.func_71400_g();}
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
   p.field_71135_a.func_147364_a(0.5,90,0.5,0,90);
   for(int i=0;i<36;i++)inv.func_70299_a(i,round==5&&i!=0?new ItemStack(Blocks.field_150346_d,64):ItemStack.field_190927_a);
   item=net.minecraft.item.Item.func_150898_a(round%2==0?Blocks.field_150325_L:appeng.api.AEApi.instance().definitions().blocks().energyCellCreative().maybeBlock().get());
   inv.func_70299_a(1,new ItemStack(item,32));
   inv.func_70299_a(0,new ItemStack(item,round==5?2:1));
   if(round==6)inv.func_70299_a(8,new ItemStack(item,63));
   if(round==7)inv.func_70299_a(10,new ItemStack(item,3));
   phase=3;t=0;
  }else if(phase==6&&++t>70){
   if(drop==null){log("ERROR no entity "+round+" "+status(p));bad++;phase=7;return;}
   int left=drop.field_70128_L?0:drop.func_92059_d().func_190916_E();
   boolean yes=round==2||round==4;
   boolean ok=p.field_71075_bZ.field_75098_d&&step>0&&count(inv,1)==(yes?33:32)&&free(inv)==(yes?0:round==5?2:round==6?64:round==7?4:1)&&left==0;
   log((ok?"OK":"ERROR")+" round="+round+" "+status(p)+" ground="+left+" events="+step);
   if(!ok)bad++;
   if(!drop.field_70128_L)drop.func_70106_y();phase=7;
  }
 }
}


