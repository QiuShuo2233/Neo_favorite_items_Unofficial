package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.init.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid="nfi_round18_trial",version="1",acceptableRemoteVersions="*")
public class Round18Trial {
    int phase,t,ok,bad; Minecraft mc; String mode=System.getProperty("r18.mode","candidate");
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    void check(boolean yes,String name,String detail){System.out.println("R18 "+(yes?"PASS ":"FAIL ")+mode+" "+name+" "+detail);if(yes)ok++;else bad++;}
    static final String P="mycraft.yuyears.neofavoriteitems.legacy.";
    static Class<?> k(String name)throws Exception{return Class.forName(P+name);}
    static Field f(Class<?> c,String s)throws Exception{Field x=c.getDeclaredField(s);x.setAccessible(true);return x;}
    Object state; boolean nfi(){return !mode.equals("no-nfi");}
    void locks(EntityPlayerMP p,long bits)throws Exception{
        if(!nfi())return;
        Method m=k("ServerLocks").getDeclaredMethod("state",net.minecraft.network.NetHandlerPlayServer.class);m.setAccessible(true);
        state=m.invoke(null,p.field_71135_a);
        if(state==null)throw new IllegalStateException("no NFI state for isolated player");
        f(state.getClass(),"bits").setLong(state,bits);
        f(state.getClass(),"bag").setLong(state,0);
        f(state.getClass(),"flags").setInt(state,1);
        var q=k("Policy").getDeclaredConstructor();q.setAccessible(true);
        f(state.getClass(),"policy").set(state,q.newInstance());
    }
    void click(EntityPlayerMP p,Container c,int id,ClickType type)throws Exception{
        if(!nfi()){c.func_184996_a(id,0,type,p);return;}
        Method guard=k("ServerLocks").getDeclaredMethod("blocked",EntityPlayerMP.class,Container.class,Slot.class,int.class,ClickType.class);guard.setAccessible(true);
        if((boolean)guard.invoke(state,p,c,c.func_75139_a(id),0,type))return;
        k("InventoryOperation").getMethod("click",Container.class,int.class,int.class,ClickType.class,EntityPlayer.class).invoke(null,c,id,0,type,p);
    }
    void clean(InventoryPlayer v){for(int i=0;i<41;i++)v.func_70299_a(i,ItemStack.field_190927_a);v.func_70437_b(ItemStack.field_190927_a);}
    ItemStack d(int n){return new ItemStack(Items.field_151045_i,n);}
    int count(ItemStack s){return s.func_190926_b()?0:s.func_190916_E();}
    void chest(EntityPlayerMP p)throws Exception{
        InventoryPlayer v=p.field_71071_by;clean(v);InventoryBasic ext=new InventoryBasic("R18",false,9);
        Container c=new ContainerChest(v,ext,p);p.field_71070_bA=c;
        locks(p,(1L<<0)|(1L<<42));
        v.func_70299_a(0,d(1));v.func_70299_a(9,d(30));ext.func_70299_a(0,d(32));v.func_70437_b(d(1));
        click(p,c,1,ClickType.PICKUP_ALL);
        int l=count(v.func_70301_a(0)),cursor=count(v.func_70445_o()),normal=count(v.func_70301_a(9)),in=count(ext.func_70301_a(0));
        check(l+cursor+normal+in==64,"collect-conservation","sum="+(l+cursor+normal+in));
        check(nfi()?l==1&&cursor==63&&in==0&&normal==0:l==0&&cursor==64,"collect-1-30-32-1","locked="+l+" cursor="+cursor+" ordinary="+normal+" external="+in);
        clean(v);v.func_70299_a(0,d(1));ext.func_70299_a(0,d(3));click(p,c,0,ClickType.QUICK_MOVE);
        int total=0;for(int i=0;i<36;i++)total+=count(v.func_70301_a(i));int rem=count(ext.func_70301_a(0));
        check(total+rem==4,"shift-conservation","total="+(total+rem));check(rem==0 && (!nfi()||count(v.func_70301_a(0))==1),"shift-legal-alternative","remaining="+rem+" locked="+count(v.func_70301_a(0)));
        clean(v);for(int i=0;i<36;i++)v.func_70299_a(i,new ItemStack(Blocks.field_150348_b,64));v.func_70299_a(0,d(1));v.func_70299_a(3,d(63));ext.func_70299_a(0,d(3));
        click(p,c,0,ClickType.QUICK_MOVE);
        check(!nfi() || count(v.func_70301_a(0))==1&&count(v.func_70301_a(3))==64&&count(ext.func_70301_a(0))==2,"partial-remainder","locked="+count(v.func_70301_a(0))+" ordinary="+count(v.func_70301_a(3))+" rem="+count(ext.func_70301_a(0)));
        clean(v);for(int i=0;i<36;i++)v.func_70299_a(i,new ItemStack(Blocks.field_150348_b,64));v.func_70299_a(0,d(1));ext.func_70299_a(0,d(3));click(p,c,0,ClickType.QUICK_MOVE);
        check(!nfi()||count(v.func_70301_a(0))==1&&count(ext.func_70301_a(0))==3,"full-pack-no-loss","locked="+count(v.func_70301_a(0))+" rem="+count(ext.func_70301_a(0)));
        clean(v);ItemStack tagged=d(5);tagged.func_151001_c("different");ext.func_70299_a(0,tagged);v.func_70299_a(3,d(2));v.func_70437_b(d(1));click(p,c,1,ClickType.PICKUP_ALL);
        check(count(v.func_70445_o())==3&&count(ext.func_70301_a(0))==5,"different-nbt","cursor="+count(v.func_70445_o()));
    }
    // Real workstation menu, real library's refill/empty-slot passes. The input is
    // a detached stack; this probe alone is not a UI-level Shift-click assertion.
    void station(EntityPlayerMP p,String kind)throws Exception{
        InventoryPlayer v=p.field_71071_by;clean(v);locks(p,1L<<0);
        Class<?> tile=Class.forName("slimeknights.tconstruct.tools.common.tileentity.Tile"+kind);
        TileEntity te=(TileEntity)tile.getDeclaredConstructor().newInstance();te.func_145834_a(p.field_70170_p);te.func_174878_a(new BlockPos(0,80,0));
        Class<?> type=Class.forName("slimeknights.tconstruct.tools.common.inventory.Container"+kind);
        Container c=(Container)type.getConstructor(InventoryPlayer.class,tile).newInstance(v,te);
        p.field_71070_bA=c;int first=-1,last=-1,hit=0;
        for(int i=0;i<c.field_75151_b.size();i++)if(c.func_75139_a(i).field_75224_c==v){if(first<0)first=i;last=i;hit++;}
        if(hit!=36||last-first+1!=36)throw new IllegalStateException("player range "+first+".."+last+" entries="+hit);
        v.func_70299_a(0,d(1));ItemStack input=d(3);
        Method merge=Class.forName("slimeknights.mantle.inventory.BaseContainer").getDeclaredMethod("func_75135_a",ItemStack.class,int.class,int.class,boolean.class);
        merge.setAccessible(true);merge.invoke(c,input,first,last+1,false);int l=count(v.func_70301_a(0)),sum=0;for(int i=0;i<36;i++)sum+=count(v.func_70301_a(i));
        check(sum+count(input)==4,kind+"-conservation","sum="+(sum+count(input)));
        check((nfi()?l==1:l==4)&&count(input)==0,kind+"-real-merge","locked="+l+" other="+(sum-l)+" rem="+count(input));
        clean(v);v.func_70299_a(0,d(1));
        int source=-1;
        for(int i=0;i<c.field_75151_b.size();i++){
            Slot s=c.func_75139_a(i);String sn=s.getClass().getSimpleName();
            if(s.field_75224_c==v || !(sn.equals("SlotToolStationIn")||sn.equals("SlotPart")) || !s.func_75214_a(d(3)) || s.func_178170_b(d(3))<3)continue;
            s.func_75215_d(d(3));if(count(s.func_75211_c())==3){source=i;break;}
        }
        if(source<0)System.out.println("R18 BOUNDARY "+kind+" no legal 3-diamond menu input in this fixture; real-merge only");
        else{
            click(p,c,source,ClickType.QUICK_MOVE);int kept=count(v.func_70301_a(0)),other=0;
            for(int i=1;i<36;i++)other+=count(v.func_70301_a(i));int left=count(c.func_75139_a(source).func_75211_c());
            check(kept+other+left==4,kind+"-full-click-conservation","total="+(kept+other+left));
            check(nfi()?kept==1&&other==3&&left==0:kept==4&&left==0,kind+"-full-menu-shift","locked="+kept+" other="+other+" source="+left);
        }
    }
    void equipment(EntityPlayerMP p)throws Exception{
        InventoryPlayer v=p.field_71071_by;clean(v);p.field_71070_bA=p.field_71069_bz;
        Object general=null; boolean old=false;
        if(nfi()){
            Method rules=k("Rules").getDeclaredMethod("local");rules.setAccessible(true);
            Object config=rules.invoke(null);general=config.getClass().getField("general").get(config);
            old=general.getClass().getField("allowItemsIntoLockedEmptySlots").getBoolean(general);
            general.getClass().getField("allowItemsIntoLockedEmptySlots").setBoolean(general,false);
        }
        try{
            Item helmet=Item.field_150901_e.func_82594_a(new ResourceLocation("minecraft:diamond_helmet"));
            locks(p,1L<<39);p.func_184611_a(EnumHand.MAIN_HAND,new ItemStack(helmet));helmet.func_77659_a(p.field_70170_p,p,EnumHand.MAIN_HAND);
            check(nfi()?p.func_184582_a(EntityEquipmentSlot.HEAD).func_190926_b()&&!p.func_184614_ca().func_190926_b():!p.func_184582_a(EntityEquipmentSlot.HEAD).func_190926_b(),"armor-locked-rightclick","head="+count(p.func_184582_a(EntityEquipmentSlot.HEAD))+" hand="+count(p.func_184614_ca()));
            clean(v);locks(p,0);p.func_184611_a(EnumHand.MAIN_HAND,new ItemStack(helmet));helmet.func_77659_a(p.field_70170_p,p,EnumHand.MAIN_HAND);
            check(!p.func_184582_a(EntityEquipmentSlot.HEAD).func_190926_b()&&p.func_184614_ca().func_190926_b(),"armor-legal-rightclick","head="+count(p.func_184582_a(EntityEquipmentSlot.HEAD)));
            Item ring=null;for(Item x:Item.field_150901_e)if(x.getClass().getName().equals("baubles.common.items.ItemRing")){ring=x;break;}
            if(ring==null)throw new IllegalStateException("No registered Baubles ring");
            var h=baubles.api.BaublesApi.getBaublesHandler(p);int[] slots=baubles.api.BaubleType.RING.getValidSlots();
            for(int i:slots)h.setStackInSlot(i,ItemStack.field_190927_a);
            int first=slots[0],second=slots[1];
            for(boolean shift:new boolean[]{false,true}){
                clean(v);for(int i:slots)h.setStackInSlot(i,ItemStack.field_190927_a);
                locks(p,1L<<(41+first));p.func_184611_a(EnumHand.MAIN_HAND,new ItemStack(ring));
                if(shift){
                    Container c=new baubles.common.container.ContainerPlayerExpanded(v,false,p);p.field_71070_bA=c;int src=-1;
                    for(int i=0;i<c.field_75151_b.size();i++)if(c.func_75139_a(i).field_75224_c==v&&c.func_75139_a(i).getSlotIndex()==v.field_70461_c){src=i;break;}
                    if(src<0)throw new IllegalStateException("No actual player source");
                    click(p,c,src,ClickType.QUICK_MOVE);
                }else ring.func_77659_a(p.field_70170_p,p,EnumHand.MAIN_HAND);
                int a=count(h.getStackInSlot(first)),b=count(h.getStackInSlot(second)),hand=count(p.func_184614_ca());
                check(nfi()?a==0&&b==1&&hand==0:a==1&&b==0&&hand==0,shift?"ring-shift":"ring-rightclick","first="+a+" second="+b+" hand="+hand);
            }
            for(int i:slots)h.setStackInSlot(i,ItemStack.field_190927_a);
        }finally{if(general!=null)general.getClass().getField("allowItemsIntoLockedEmptySlots").setBoolean(general,old);}
    }
    void run(EntityPlayerMP p){
        try{chest(p);}catch(Throwable e){check(false,"chest-exception",e.toString());e.printStackTrace();}
        for(String kind:new String[]{"ToolStation","PartBuilder"})try{station(p,kind);}catch(Throwable e){check(false,kind+"-exception",e.toString());e.printStackTrace();}
        try{equipment(p);}catch(Throwable e){check(false,"equipment-exception",e.toString());e.printStackTrace();}
        try{locks(p,0);}catch(Exception ignored){}p.field_71070_bA=p.field_71069_bz;clean(p.field_71071_by);
    }
    net.minecraft.client.gui.inventory.GuiContainerCreative gui;
    BlockPos basePos;
    EntityPlayerMP player(){return mc.func_71401_C().func_184103_al().func_181057_v().get(0);}
    void server(Runnable step)throws Exception{mc.func_71401_C().func_152344_a(step).get(20,TimeUnit.SECONDS);}
    void localMark(boolean yes)throws Exception{
        if(!nfi())return;Object n=f(k("ClickGuard"),"active").get(null);
        Method mark=n.getClass().getDeclaredMethod("set",int.class,boolean.class);mark.setAccessible(true);mark.invoke(n,0,yes);
    }
    InventoryBasic wheelChest;
    void wheelSetup()throws Exception{
        localMark(false);localMark(true);
        server(()->{try{
            EntityPlayerMP p=player();InventoryPlayer v=p.field_71071_by;clean(v);locks(p,1);
            for(int i=0;i<36;i++)v.func_70299_a(i,new ItemStack(Blocks.field_150348_b,64));
            v.func_70299_a(0,d(32));v.func_70299_a(9,ItemStack.field_190927_a);
            wheelChest=new InventoryBasic("R18-Wheel",false,9);wheelChest.func_70299_a(0,d(32));p.func_71007_a(wheelChest);
        }catch(Exception ex){throw new RuntimeException(ex);}});
    }
    void wheelScroll(int raw)throws Exception{
        Class<?> mt=Class.forName("yalter.mousetweaks.Main");
        var screen=(net.minecraft.client.gui.inventory.GuiContainer)mc.field_71462_r;
        Object previousMouse=f(mt,"mouseState").get(null),previousHandler=f(mt,"handler").get(null);
        Method find=mt.getDeclaredMethod("findHandler",net.minecraft.client.gui.GuiScreen.class);find.setAccessible(true);
        Object handler=find.invoke(null,screen);if(handler==null)throw new IllegalStateException("no native Mouse Tweaks handler");
        var pointer=new yalter.mousetweaks.impl.IMouseState(){
            int amount=raw;public int consumeScrollAmount(){int result=amount;amount=0;return result;}
            public boolean isButtonPressed(yalter.mousetweaks.impl.MouseButton unused){return false;}
            public void update(){}public void clear(){}
        };
        Method wheel=mt.getDeclaredMethod("handleWheel",Slot.class);wheel.setAccessible(true);
        try{ f(mt,"mouseState").set(null,pointer);f(mt,"handler").set(null,handler);wheel.invoke(null,screen.field_147002_h.func_75139_a(0));}
        finally{f(mt,"mouseState").set(null,previousMouse);f(mt,"handler").set(null,previousHandler);}
    }
    void wheelStep()throws Exception{
        if(t==30)wheelScroll(-32);
        if(t==65){server(()->{var v=player().field_71071_by;
            int l=count(v.func_70301_a(0)),a=count(v.func_70301_a(9)),e=count(wheelChest.func_70301_a(0)),held=count(v.func_70445_o());
            check(l+a+e+held==64,"wheel-forward-conservation","sum="+(l+a+e+held));
            check(nfi()?l==32&&a==32&&e==0&&held==0:e==0,"wheel-forward","locked="+l+" ordinary="+a+" external="+e+" cursor="+held);
            // Pulling into an empty hovered stack with an empty cursor has no
            // native item key. Seed one from the legal source, conserving 64.
            if(a>=1){v.func_70301_a(9).func_190918_g(1);wheelChest.func_70299_a(0,d(1));player().func_71120_a(player().field_71070_bA);}
        });}
        if(t==80)wheelScroll(31);
        if(t==100){server(()->{
            var v=player().field_71071_by;int l=count(v.func_70301_a(0)),a=count(v.func_70301_a(9)),e=count(wheelChest.func_70301_a(0));
            check(!nfi()||l==32&&a==0&&e==32,"wheel-reverse","locked="+l+" ordinary="+a+" external="+e);
            v.func_70299_a(9,new ItemStack(Blocks.field_150348_b,64));v.func_70299_a(0,d(32));wheelChest.func_70299_a(0,d(32));player().func_71120_a(player().field_71070_bA);
        });}
        if(t==130)wheelScroll(-32);
        if(t==160){server(()->{var v=player().field_71071_by;
            check(!nfi()||count(v.func_70301_a(0))==32&&count(wheelChest.func_70301_a(0))==32&&v.func_70445_o().func_190926_b(),"wheel-full-pack","locked="+count(v.func_70301_a(0))+" external="+count(wheelChest.func_70301_a(0)));
        });mc.field_71439_g.func_71053_j();mc.func_147108_a(null);creativeSetup();phase=3;t=0;}
    }
    void creativeSetup()throws Exception{
        server(()->{
            EntityPlayerMP p=player();p.func_71033_a(GameType.CREATIVE);clean(p.field_71071_by);
            p.func_71120_a(p.field_71069_bz);
            basePos=p.func_180425_c().func_177982_a(2,0,0);
            p.field_70170_p.func_175656_a(basePos,Blocks.field_150348_b.func_176223_P());
            p.field_70170_p.func_175698_g(basePos.func_177984_a());
        });
        localMark(false);localMark(true);
    }
    void catalog()throws Exception{
        gui=new net.minecraft.client.gui.inventory.GuiContainerCreative(mc.field_71439_g);
        mc.func_147108_a(gui);
        Method tab=gui.getClass().getDeclaredMethod("func_147050_b",net.minecraft.creativetab.CreativeTabs.class);tab.setAccessible(true);
        Item chest=Item.func_150898_a(Blocks.field_150486_ae);tab.invoke(gui,chest.func_77640_w());
        var menu=(net.minecraft.client.gui.inventory.GuiContainerCreative.ContainerCreative)gui.field_147002_h;
        int match=-1;
        for(int step=0;step<=100&&match<0;step++){
            menu.func_148329_a(step/100f);
            for(int i=0;i<45;i++)if(menu.func_75139_a(i).func_75211_c().func_77973_b()==chest){match=i;break;}
        }
        if(match<0)throw new IllegalStateException("No chest on its creative tab");
        Method hit=gui.getClass().getDeclaredMethod("func_184098_a",Slot.class,int.class,int.class,ClickType.class);hit.setAccessible(true);
        if(nfi()){
            hit.invoke(gui,menu.func_75139_a(match),match,0,ClickType.SWAP);
            check(mc.field_71439_g.field_71071_by.func_70301_a(0).func_190926_b(),"creative-no-predicted-ghost","hotbar0="+count(mc.field_71439_g.field_71071_by.func_70301_a(0)));
        }
        hit.invoke(gui,menu.func_75139_a(match),match,1,ClickType.SWAP);
    }
    void worldUse(BlockPos pos){
        mc.field_71442_b.func_187099_a(mc.field_71439_g,mc.field_71441_e,pos,EnumFacing.UP,
                new net.minecraft.util.math.Vec3d(pos.func_177958_n()+.5,pos.func_177956_o()+1,pos.func_177952_p()+.5),EnumHand.MAIN_HAND);
    }
    void creativeStep()throws Exception{
        if(t==20)catalog();
        if(t==40){
            server(()->{
                ItemStack one=player().field_71071_by.func_70301_a(0),two=player().field_71071_by.func_70301_a(1);
                check(!nfi()||one.func_190926_b(),"creative-denied-server","hotbar0="+count(one));
                check(two.func_77973_b()==Item.func_150898_a(Blocks.field_150486_ae),"creative-free-server","hotbar1="+count(two));
            });
            mc.field_71439_g.func_71053_j();mc.func_147108_a(null);mc.field_71439_g.field_71071_by.field_70461_c=1;
        }
        if(t==55)worldUse(basePos);
        if(t==75){
            server(()->check(player().field_70170_p.func_180495_p(basePos.func_177984_a()).func_177230_c()==Blocks.field_150486_ae,"creative-real-place","server world block"));
            worldUse(basePos.func_177984_a());
        }
        if(t==95){
            server(()->check(player().field_71070_bA instanceof ContainerChest,"creative-interaction","server menu="+player().field_71070_bA.getClass().getSimpleName()));
            mc.field_71439_g.func_71053_j();
            if(mc.field_71441_e!=null)mc.field_71441_e.func_72882_A();
            mc.func_71403_a(null);mc.func_147108_a(new GuiMainMenu());phase=4;t=0;
        }
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent ev){
        if(ev.phase!=TickEvent.Phase.END)return;mc=Minecraft.func_71410_x();
        try{
            if(phase==0&&mc.field_71462_r instanceof GuiMainMenu&&++t>20){
                phase=1;t=0;mc.func_71371_a("R18-Isolated","R18-Isolated",new WorldSettings(18,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
             }else if(phase==1&&mc.field_71439_g!=null&&mc.field_71441_e!=null&&++t==50&&nfi()){
                Field active=f(k("ClickGuard"),"active");Object n=active.get(null);
                Method set=n.getClass().getDeclaredMethod("set",int.class,boolean.class);set.setAccessible(true);set.invoke(n,0,true);
            }else if(phase==1&&mc.field_71439_g!=null&&t>130){
                phase=2;mc.func_147108_a(null);
                mc.func_71401_C().func_152344_a(()->run(mc.func_71401_C().func_184103_al().func_181057_v().get(0))).get(30,TimeUnit.SECONDS);
                wheelSetup();phase=7;t=0;
            }else if(phase==7){++t;wheelStep();}
            else if(phase==3){++t;creativeStep();}
            else if(phase==4 && mc.field_71462_r instanceof GuiMainMenu && ++t>45){
                phase=5;t=0;mc.func_71371_a("R18-Isolated","R18-Isolated",null);
            }else if(phase==5&&mc.field_71439_g!=null&&mc.field_71441_e!=null&&++t>70){
                server(()->check(player().field_70170_p.func_180495_p(basePos.func_177984_a()).func_177230_c()==Blocks.field_150486_ae,"creative-relog-world","same world after reconnect"));
                phase=6;System.out.println("R18 DONE "+mode+" pass="+ok+" fail="+bad);mc.func_71400_g();
            }
        }catch(Throwable e){phase=3;System.out.println("R18 FATAL "+e);e.printStackTrace();mc.func_71400_g();}
    }
}
