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

@Mod(modid="nfi_round19_trial",version="1",acceptableRemoteVersions="*")
public class Round19Trial {
    int phase,t,ok,bad; Minecraft mc; String mode=System.getProperty("r19.mode","candidate");
    @Mod.EventHandler public void init(FMLPostInitializationEvent e){MinecraftForge.EVENT_BUS.register(this);}
    void check(boolean yes,String name,String detail){System.out.println("R19 "+(yes?"PASS ":"FAIL ")+mode+" "+name+" "+detail);if(yes)ok++;else bad++;}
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
        InventoryPlayer v=p.field_71071_by;clean(v);InventoryBasic ext=new InventoryBasic("R19",false,9);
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
        if(source<0)System.out.println("R19 BOUNDARY "+kind+" no legal 3-diamond menu input in this fixture; real-merge only");
        else{
            click(p,c,source,ClickType.QUICK_MOVE);int kept=count(v.func_70301_a(0)),other=0;
            for(int i=1;i<36;i++)other+=count(v.func_70301_a(i));int left=count(c.func_75139_a(source).func_75211_c());
            check(kept+other+left==4,kind+"-full-click-conservation","total="+(kept+other+left));
            check(nfi()?kept==1&&other==3&&left==0:kept==4&&left==0,kind+"-full-menu-shift","locked="+kept+" other="+other+" source="+left);
        }
    }
    void allow(Object policy,int index,String action,int value)throws Exception{
        Class a=k("Policy$Action");
        k("Policy").getMethod("change",int.class,a,int.class).invoke(policy,index,Enum.valueOf(a,action),value);
    }
    Object serverPolicy()throws Exception{return f(state.getClass(),"policy").get(state);}
    void armorMatrix(EntityPlayerMP p,Object general)throws Exception{
        if(general==null)return;
        InventoryPlayer v=p.field_71071_by;
        Field empty=general.getClass().getField("allowItemsIntoLockedEmptySlots");
        String[] ids={"diamond_boots","diamond_leggings","diamond_chestplate","diamond_helmet","elytra"};
        EntityEquipmentSlot[] es={EntityEquipmentSlot.FEET,EntityEquipmentSlot.LEGS,EntityEquipmentSlot.CHEST,EntityEquipmentSlot.HEAD,EntityEquipmentSlot.CHEST};
        for(int j=0;j<ids.length;j++)for(EnumHand hand:EnumHand.values())for(int trial=0;trial<4;trial++){
            clean(v);v.field_70461_c=0;p.field_71070_bA=p.field_71069_bz;
            int dst=36+es[j].func_188454_b(),src=hand==EnumHand.MAIN_HAND?0:40;
            locks(p,(1L<<dst)|(trial==3?1L<<src:0));
            empty.setBoolean(general,trial!=2);
            if(trial!=0)allow(serverPolicy(),dst,"RIGHT",1);
            if(trial==3)allow(serverPolicy(),src,"RIGHT",2);
            Item item=Item.field_150901_e.func_82594_a(new ResourceLocation("minecraft:"+ids[j]));
            p.func_184611_a(hand,new ItemStack(item));item.func_77659_a(p.field_70170_p,p,hand);
            boolean success=trial==1;
            int worn=count(p.func_184582_a(es[j])),held=count(p.func_184586_b(hand));
            check(worn==(success?1:0)&&held==(success?0:1),"armor-"+ids[j]+"-"+hand+"-"+trial,"worn="+worn+" held="+held);
        }
        empty.setBoolean(general,false);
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
            armorMatrix(p,general);clean(v);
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
    void probes(EntityPlayerMP p)throws Exception{
        if(!nfi())return;
        var v=p.field_71071_by;clean(v);p.field_71070_bA=p.field_71069_bz;locks(p,1);
        v.func_70299_a(0,d(7));
        var wrapper=new net.minecraftforge.items.wrapper.PlayerMainInvWrapper(v);
        var slot=new net.minecraftforge.items.SlotItemHandler(wrapper,0,0,0);
        boolean valid=slot.func_75214_a(d(3));int room=slot.func_178170_b(d(3));
        check(valid&&room==64&&count(v.func_70301_a(0))==7,"forge-probe-real-capacity","valid="+valid+" room="+room+" preserved="+count(v.func_70301_a(0)));
        var alias=new net.minecraftforge.items.IItemHandlerModifiable(){
            public int getSlots(){return 1;}
            public ItemStack getStackInSlot(int i){return wrapper.getStackInSlot(0).func_77946_l();}
            public ItemStack insertItem(int i,ItemStack s,boolean simulate){return wrapper.insertItem(0,s,simulate);}
            public ItemStack extractItem(int i,int count,boolean simulate){return wrapper.extractItem(0,count,simulate);}
            public void setStackInSlot(int i,ItemStack s){wrapper.setStackInSlot(0,s);}
            public int getSlotLimit(int i){return wrapper.getSlotLimit(0);}
            public boolean isItemValid(int i,ItemStack s){return wrapper.isItemValid(0,s);}
        };
        var unknown=new net.minecraftforge.items.SlotItemHandler(alias,0,0,0);
        boolean admitted=unknown.func_75214_a(d(3));
        check(!admitted&&count(v.func_70301_a(0))==7,"forge-probe-unproven-alias","admitted="+admitted+" preserved="+count(v.func_70301_a(0)));
        var throwing=new net.minecraftforge.items.ItemStackHandler(1){
            public ItemStack insertItem(int i,ItemStack s,boolean simulate){if(simulate)throw new IllegalStateException("fixture probe");return super.insertItem(i,s,simulate);}
        };
        throwing.setStackInSlot(0,d(7));boolean threw=false;
        try{new net.minecraftforge.items.SlotItemHandler(throwing,0,0,0).func_75214_a(d(3));}catch(IllegalStateException expected){threw=true;}
        check(threw&&count(throwing.getStackInSlot(0))==7,"forge-probe-exception-restore","threw="+threw+" preserved="+count(throwing.getStackInSlot(0)));
    }
    void modular(EntityPlayerMP p)throws Exception{
        var v=p.field_71071_by;
        var c=new com.cleanroommc.modularui.screen.ModularContainer();
        f(c.getClass(),"player").set(c,p);
        var ext=new net.minecraftforge.items.ItemStackHandler(1);
        var player=new net.minecraftforge.items.wrapper.PlayerMainInvWrapper(v);
        var a=new com.cleanroommc.modularui.widgets.slot.SlotGroup("external",1);
        var b=new com.cleanroommc.modularui.widgets.slot.SlotGroup("player",2);
        var origin=new com.cleanroommc.modularui.widgets.slot.ModularSlot(ext,0).slotGroup(a);
        var locked=new com.cleanroommc.modularui.widgets.slot.ModularSlot(player,0).slotGroup(b);
        var free=new com.cleanroommc.modularui.widgets.slot.ModularSlot(player,9).slotGroup(b);
        Method add=Container.class.getDeclaredMethod("func_75146_a",Slot.class);add.setAccessible(true);
        add.invoke(c,origin);add.invoke(c,locked);add.invoke(c,free);
        List slots=(List)f(c.getClass(),"shiftClickSlots").get(c);slots.add(locked);slots.add(free);
        p.field_71070_bA=c;
        for(int test=0;test<3;test++){
            clean(v);locks(p,1);v.func_70299_a(0,d(1));ext.setStackInSlot(0,d(3));
            if(test==1&&nfi())allow(serverPolicy(),0,"SHIFT",1);
            if(test==2)v.func_70299_a(9,d(63));
            click(p,c,0,ClickType.QUICK_MOVE);
            int x=count(v.func_70301_a(0)),y=count(v.func_70301_a(9)),z=count(ext.getStackInSlot(0));
            check(x+y+z==(test==2?67:4),"modular-conservation-"+test,"total="+(x+y+z));
            boolean expected=nfi()?(test==1?x==4&&y==0&&z==0:test==2?x==1&&y==64&&z==2:x==1&&y==3&&z==0):x==4;
            check(expected,"modular-actual-transfer-"+test,"locked="+x+" ordinary="+y+" remaining="+z);
        }
    }
    void botania(EntityPlayerMP p)throws Exception{
        if(!net.minecraftforge.fml.common.Loader.isModLoaded("botania"))return;
        var v=p.field_71071_by;var h=baubles.api.BaublesApi.getBaublesHandler(p);
        Item item=null;
        for(Item x:Item.field_150901_e){
            if(!(x instanceof baubles.api.IBauble)||!x.getClass().getName().startsWith("vazkii.botania."))continue;
            if(((baubles.api.IBauble)x).getBaubleType(new ItemStack(x))!=baubles.api.BaubleType.RING)continue;
            if(!x.getClass().getMethod("func_77659_a",World.class,EntityPlayer.class,EnumHand.class).getDeclaringClass().getName().endsWith(".ItemBauble"))continue;
            item=x;break;
        }
        if(item==null)throw new IllegalStateException("No real Botania ItemBauble ring");
        int[] slots=baubles.api.BaubleType.RING.getValidSlots();
        for(int t=0;t<3;t++){
            clean(v);p.field_71070_bA=p.field_71069_bz;
            for(int i:slots)h.setStackInSlot(i,ItemStack.field_190927_a);
            locks(p,(1L<<(41+slots[0]))|(t==1?1L<<(41+slots[1]):0)|(t==2?1L:0));
            p.func_184611_a(EnumHand.MAIN_HAND,new ItemStack(item));item.func_77659_a(p.field_70170_p,p,EnumHand.MAIN_HAND);
            int first=count(h.getStackInSlot(slots[0])),second=count(h.getStackInSlot(slots[1])),held=count(p.func_184614_ca());
            check(!nfi()?first==1:nfi()&&t==0?first==0&&second==1&&held==0:first==0&&second==0&&held==1,
                "botania-ring-"+t, item.getClass().getName()+" first="+first+" second="+second+" hand="+held);
        }
        for(int i:slots)h.setStackInSlot(i,ItemStack.field_190927_a);
    }
    void followArmor(EntityPlayerMP p)throws Exception{
        if(!nfi())return;
        Method rules=k("Rules").getDeclaredMethod("local");rules.setAccessible(true);Object conf=rules.invoke(null);
        Object behavior=conf.getClass().getField("slotBehavior").get(conf);
        Field mf=behavior.getClass().getField("moveBehavior");Object old=mf.get(behavior);
        mf.set(behavior,Enum.valueOf((Class)mf.getType(),"FOLLOW_ITEM"));
        try{
            clean(p.field_71071_by);p.field_71071_by.field_70461_c=0;locks(p,1L);
            allow(serverPolicy(),0,"RIGHT",1);
            Item helmet=Item.field_150901_e.func_82594_a(new ResourceLocation("minecraft:diamond_helmet"));
            p.func_184611_a(EnumHand.MAIN_HAND,new ItemStack(helmet));helmet.func_77659_a(p.field_70170_p,p,EnumHand.MAIN_HAND);
            long bits=f(state.getClass(),"bits").getLong(state);
            check((bits&1)==0&&(bits&(1L<<39))!=0&&count(p.func_184582_a(EntityEquipmentSlot.HEAD))==1,"armor-follow-source","bits="+bits);
        }finally{mf.set(behavior,old);}
    }
    void swaps(EntityPlayerMP p)throws Exception{
        if(!nfi())return;
        var v=p.field_71071_by;clean(v);Container menu=p.field_71069_bz;p.field_71070_bA=menu;
        ItemStack a=d(8),b=d(3);a.func_151001_c("one");b.func_151001_c("two");
        locks(p,(1L<<0)|(1L<<9));allow(serverPolicy(),0,"SWAP",1);allow(serverPolicy(),9,"SWAP",1);
        v.func_70299_a(0,a.func_77946_l());v.func_70299_a(9,b.func_77946_l());click(p,menu,9,ClickType.SWAP);
        check(ItemStack.func_77989_b(b,v.func_70301_a(0))&&ItemStack.func_77989_b(a,v.func_70301_a(9)),"ordinary-pair-full-nbt","both complete");
        allow(serverPolicy(),9,"SWAP",2);click(p,menu,9,ClickType.SWAP);
        check(ItemStack.func_77989_b(b,v.func_70301_a(0))&&ItemStack.func_77989_b(a,v.func_70301_a(9)),"ordinary-pair-deny-partner","both unchanged");
        clean(v);locks(p,1);allow(serverPolicy(),0,"SWAP",1);v.func_70299_a(0,d(32));
        InventoryBasic tiny=new InventoryBasic("R19Tiny",false,1);tiny.func_70299_a(0,d(1));
        Container small=new Container(){public boolean func_75145_c(EntityPlayer unused){return true;}};
        Slot limited=new Slot(tiny,0,0,0){public int func_75219_a(){return 1;}};
        Method add=Container.class.getDeclaredMethod("func_75146_a",Slot.class);add.setAccessible(true);add.invoke(small,limited);p.field_71070_bA=small;
        click(p,small,0,ClickType.SWAP);
        check(count(v.func_70301_a(0))==32&&count(tiny.func_70301_a(0))==1,"ordinary-partial-swap-denied","hotbar="+count(v.func_70301_a(0))+" tiny="+count(tiny.func_70301_a(0)));
    }
    void benchmark(EntityPlayerMP p)throws Exception{
        if(!nfi())return;
        var v=p.field_71071_by;InventoryBasic ext=new InventoryBasic("R19Perf",false,9);
        Container c=new ContainerChest(v,ext,p);p.field_71070_bA=c;
        Method op=k("InventoryOperation").getMethod("click",Container.class,int.class,int.class,ClickType.class,EntityPlayer.class);
        Method guard=k("ServerLocks").getDeclaredMethod("blocked",EntityPlayerMP.class,Container.class,Slot.class,int.class,ClickType.class);guard.setAccessible(true);
        for(int protection=0;protection<2;protection++){
            locks(p,protection);
            for(int rep=0;rep<3;rep++){
                long[] times=new long[1200];clean(v);
                for(int i=0;i<1400;i++){
                    v.func_70299_a(0,d(1));v.func_70299_a(9,ItemStack.field_190927_a);
                    for(int j=1;j<36;j++)if(j!=9)v.func_70299_a(j,ItemStack.field_190927_a);
                    ext.func_70299_a(0,d(3));
                    long begin=System.nanoTime();
                    if(!(boolean)guard.invoke(state,p,c,c.func_75139_a(0),0,ClickType.QUICK_MOVE))op.invoke(null,c,0,0,ClickType.QUICK_MOVE,p);
                    long duration=System.nanoTime()-begin;if(i>=200)times[i-200]=duration;
                }
                Arrays.sort(times);System.out.println("R19 PERF "+mode+" protected="+protection+" repeat="+rep+" p50ns="+times[599]+" p95ns="+times[1139]+" n="+times.length);
            }
        }
    }
    void run(EntityPlayerMP p){
        try{chest(p);}catch(Throwable e){check(false,"chest-exception",e.toString());e.printStackTrace();}
        for(String kind:new String[]{"ToolStation","PartBuilder"})try{station(p,kind);}catch(Throwable e){check(false,kind+"-exception",e.toString());e.printStackTrace();}
        try{equipment(p);}catch(Throwable e){check(false,"equipment-exception",e.toString());e.printStackTrace();}
        try{probes(p);}catch(Throwable e){check(false,"probe-exception",e.toString());e.printStackTrace();}
        try{modular(p);}catch(Throwable e){check(false,"modular-exception",e.toString());e.printStackTrace();}
        try{botania(p);}catch(Throwable e){check(false,"botania-exception",e.toString());e.printStackTrace();}
        try{followArmor(p);}catch(Throwable e){check(false,"follow-exception",e.toString());e.printStackTrace();}
        try{swaps(p);}catch(Throwable e){check(false,"swap-exception",e.toString());e.printStackTrace();}
        if(Boolean.getBoolean("nfi.extra"))try{EndpointTrials.run(this,p);}catch(Throwable e){check(false,"extra-exception",e.toString());e.printStackTrace();}
        try{benchmark(p);}catch(Throwable e){check(false,"benchmark-exception",e.toString());e.printStackTrace();}
        try{locks(p,0);}catch(Exception ignored){}p.field_71070_bA=p.field_71069_bz;clean(p.field_71071_by);
    }
    net.minecraft.client.gui.inventory.GuiContainerCreative gui;
    BlockPos basePos;
    EntityPlayerMP player(){return mc.func_71401_C().func_184103_al().func_181057_v().get(0);}
    void server(Runnable step)throws Exception{mc.func_71401_C().func_152344_a(step).get(20,TimeUnit.SECONDS);}
    void localMark(boolean yes)throws Exception{localMark(0,yes);}
    void localMark(int index,boolean yes)throws Exception{
        if(!nfi())return;Object n=f(k("ClickGuard"),"active").get(null);
        Method mark=n.getClass().getDeclaredMethod("set",int.class,boolean.class);mark.setAccessible(true);mark.invoke(n,index,yes);
    }
    InventoryBasic wheelChest;
    void wheelSetup()throws Exception{
        localMark(false);localMark(true);
        server(()->{try{
            EntityPlayerMP p=player();InventoryPlayer v=p.field_71071_by;clean(v);locks(p,1);
            for(int i=0;i<36;i++)v.func_70299_a(i,new ItemStack(Blocks.field_150348_b,64));
            v.func_70299_a(0,d(32));v.func_70299_a(9,ItemStack.field_190927_a);
            wheelChest=new InventoryBasic("R19-Wheel",false,9);wheelChest.func_70299_a(0,d(32));p.func_71007_a(wheelChest);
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
        if(Boolean.getBoolean("nfi.testWheel")){
            System.setProperty("test.wheelCtrl","true");System.setProperty("test.wheelDelta",String.valueOf(raw));
        }
        try{
            if(Boolean.getBoolean("nfi.testWheel")){
                check(net.minecraft.client.gui.GuiScreen.func_146271_m(),"wheel-ctrl-"+raw,"modifier active");
                var src=screen.field_147002_h.func_75139_a(0);
                Slot protectedSlot=null;
                for(Slot s:screen.field_147002_h.field_75151_b)
                    if(s.field_75224_c==mc.field_71439_g.field_71071_by&&s.getSlotIndex()==0){protectedSlot=s;break;}
                if(protectedSlot==null)throw new IllegalStateException("Missing hotbar");
                for(Slot hovered:new Slot[]{src,protectedSlot}){
                    var event=new net.minecraftforge.client.event.GuiScreenEvent.MouseInputEvent.Pre(screen);
                    ClickGuard.active.pointer(event,screen,screen.getGuiLeft()+hovered.field_75223_e+3,
                        screen.getGuiTop()+hovered.field_75221_f+3,-1,false,false,false,false,false);
                    check(event.isCanceled()==(hovered==protectedSlot),"wheel-event-"+raw+"-"+(hovered==protectedSlot),"cancel="+event.isCanceled());
                }
            }
            f(mt,"mouseState").set(null,pointer);f(mt,"handler").set(null,handler);wheel.invoke(null,screen.field_147002_h.func_75139_a(0));}
        finally{System.clearProperty("test.wheelCtrl");System.clearProperty("test.wheelDelta");f(mt,"mouseState").set(null,previousMouse);f(mt,"handler").set(null,previousHandler);}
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
        });mc.field_71439_g.func_71053_j();mc.func_147108_a(null);if(nfi()){networkArmorSetup();phase=8;}else{creativeSetup();phase=3;}t=0;}
    }
    void networkArmorSetup()throws Exception{
        localMark(0,false);
        server(()->{try{
            EntityPlayerMP p=player();clean(p.field_71071_by);p.field_71071_by.field_70461_c=0;
            Method r=k("Rules").getDeclaredMethod("local");r.setAccessible(true);Object conf=r.invoke(null);
            Object general=conf.getClass().getField("general").get(conf);
            general.getClass().getField("allowItemsIntoLockedEmptySlots").setBoolean(general,true);
            general.getClass().getField("lockEmptySlots").setBoolean(general,true);
            general.getClass().getField("autoUnlockEmptySlots").setBoolean(general,false);
            Item helmet=Item.field_150901_e.func_82594_a(new ResourceLocation("minecraft:diamond_helmet"));
            p.func_184611_a(EnumHand.MAIN_HAND,new ItemStack(helmet));p.func_71120_a(p.field_71069_bz);
        }catch(Exception e){throw new RuntimeException(e);}});
        mc.field_71439_g.field_71071_by.field_70461_c=0;
        Object policy=f(k("Policy"),"client").get(null);allow(policy,-1,"RIGHT",2);allow(policy,39,"RIGHT",2);
        localMark(39,true);
    }
    void networkArmorStep()throws Exception{
        if(t==25)mc.field_71442_b.func_187101_a(mc.field_71439_g,mc.field_71441_e,EnumHand.MAIN_HAND);
        if(t==45){
            server(()->check(count(player().func_184582_a(EntityEquipmentSlot.HEAD))==0&&count(player().func_184614_ca())==1,"network-armor-denied-server","head/hand"));
            check(count(mc.field_71439_g.func_184582_a(EntityEquipmentSlot.HEAD))==0&&count(mc.field_71439_g.func_184614_ca())==1,"network-armor-denied-client","head/hand");
            Object policy=f(k("Policy"),"client").get(null);allow(policy,39,"RIGHT",1);
        }
        if(t==65)mc.field_71442_b.func_187101_a(mc.field_71439_g,mc.field_71441_e,EnumHand.MAIN_HAND);
        if(t==85){
            server(()->check(count(player().func_184582_a(EntityEquipmentSlot.HEAD))==1&&count(player().func_184614_ca())==0,"network-armor-allowed-server","head/hand"));
            check(count(mc.field_71439_g.func_184582_a(EntityEquipmentSlot.HEAD))==1&&count(mc.field_71439_g.func_184614_ca())==0,"network-armor-allowed-client","head/hand");
            server(()->{
                EntityPlayerMP p=player();p.field_71071_by.func_70299_a(39,ItemStack.field_190927_a);
                p.func_184611_a(EnumHand.OFF_HAND,new ItemStack(Item.field_150901_e.func_82594_a(new ResourceLocation("minecraft:diamond_helmet"))));
                p.func_71120_a(p.field_71069_bz);
                basePos=p.func_180425_c().func_177982_a(2,0,0);p.field_70170_p.func_175656_a(basePos,Blocks.field_150348_b.func_176223_P());
            });
            Object policy=f(k("Policy"),"client").get(null);allow(policy,39,"RIGHT",2);
        }
        if(t==110||t==150){
            EnumActionResult result=mc.field_71442_b.func_187099_a(mc.field_71439_g,mc.field_71441_e,basePos,EnumFacing.UP,
                new net.minecraft.util.math.Vec3d(basePos.func_177958_n()+.5,basePos.func_177956_o()+1,basePos.func_177952_p()+.5),EnumHand.OFF_HAND);
            if(result==EnumActionResult.PASS)mc.field_71442_b.func_187101_a(mc.field_71439_g,mc.field_71441_e,EnumHand.OFF_HAND);
        }
        if(t==130){
            server(()->check(count(player().func_184582_a(EntityEquipmentSlot.HEAD))==0&&count(player().func_184592_cb())==1,"network-block-offhand-denied-server","head/offhand"));
            Object policy=f(k("Policy"),"client").get(null);allow(policy,39,"RIGHT",1);
        }
        if(t==170){
            server(()->check(count(player().func_184582_a(EntityEquipmentSlot.HEAD))==1&&count(player().func_184592_cb())==0,"network-block-offhand-allowed-server","head/offhand"));
            check(count(mc.field_71439_g.func_184582_a(EntityEquipmentSlot.HEAD))==1&&count(mc.field_71439_g.func_184592_cb())==0,"network-block-offhand-allowed-client","head/offhand");
            localMark(39,false);creativeSetup();phase=3;t=0;
        }
    }
    void forgedCreative()throws Exception{
        if(!mode.equals("candidate"))return;
        EntityPlayerMP p=player();
        Class<?> pick=k("CreativePick");Object grant=((Map<?,?>)f(pick,"GRANTS").get(null)).get(p.field_71135_a);
        long token=f(grant.getClass(),"nonce").getLong(grant),used=f(grant.getClass(),"used").getLong(grant);
        Method stateMethod=k("ServerLocks").getDeclaredMethod("state",net.minecraft.network.NetHandlerPlayServer.class);stateMethod.setAccessible(true);
        Object locks=stateMethod.invoke(null,p.field_71135_a);long rev=f(locks.getClass(),"revision").getLong(locks);
        Constructor<?> ctor=pick.getDeclaredConstructor(int.class,long.class,long.class,long.class,ItemStack.class,ItemStack.class);ctor.setAccessible(true);
        Method apply=pick.getDeclaredMethod("apply",net.minecraft.network.NetHandlerPlayServer.class);apply.setAccessible(true);
        ItemStack old=p.field_71071_by.func_70301_a(1).func_77946_l(),replacement=new ItemStack(Blocks.field_150348_b,64);
        Object invalidToken=ctor.newInstance(1,token^1,used+1,rev,old,replacement);apply.invoke(invalidToken,p.field_71135_a);
        check(ItemStack.func_77989_b(old,p.field_71071_by.func_70301_a(1)),"creative-forged-token","unchanged");
        Object stale=ctor.newInstance(1,token,used+1,rev-1,old,replacement);apply.invoke(stale,p.field_71135_a);
        check(ItemStack.func_77989_b(old,p.field_71071_by.func_70301_a(1)),"creative-stale-revision","unchanged");
        Object valid=ctor.newInstance(1,token,used+2,rev,old,replacement);apply.invoke(valid,p.field_71135_a);
        check(ItemStack.func_77989_b(replacement,p.field_71071_by.func_70301_a(1)),"creative-authorized-single-use","changed");
        p.field_71071_by.func_70299_a(1,old.func_77946_l());apply.invoke(valid,p.field_71135_a);
        check(ItemStack.func_77989_b(old,p.field_71071_by.func_70301_a(1)),"creative-replay","unchanged");
        ItemStack denied=p.field_71071_by.func_70301_a(2).func_77946_l();
        p.field_71135_a.func_147344_a(new net.minecraft.network.play.client.CPacketCreativeInventoryAction(38,replacement));
        check(ItemStack.func_77989_b(denied,p.field_71071_by.func_70301_a(2)),"creative-raw-denied","unchanged");
        Object unknown=ctor.newInstance(1,token,used+3,rev,old,new ItemStack(Blocks.field_150348_b,3));apply.invoke(unknown,p.field_71135_a);
        check(ItemStack.func_77989_b(old,p.field_71071_by.func_70301_a(1)),"creative-bad-count","unchanged");
    }
    void creativeSetup()throws Exception{
        server(()->{
            EntityPlayerMP p=player();p.func_71033_a(GameType.CREATIVE);clean(p.field_71071_by);
            p.field_71071_by.func_70299_a(0,new ItemStack(Item.field_150901_e.func_82594_a(new ResourceLocation("minecraft:sapling")),32));
            p.field_71071_by.func_70299_a(1,new ItemStack(Blocks.field_150348_b,16));
            p.field_71071_by.func_70299_a(2,d(5));
            p.func_71120_a(p.field_71069_bz);
            basePos=p.func_180425_c().func_177982_a(2,0,0);
            p.field_70170_p.func_175656_a(basePos,Blocks.field_150348_b.func_176223_P());
            p.field_70170_p.func_175698_g(basePos.func_177984_a());
        });
        localMark(false);localMark(true);
        if(nfi()){
            localMark(1,true);localMark(2,true);
            Object policy=f(k("Policy"),"client").get(null);
            allow(policy,-1,"SWAP",1);allow(policy,0,"SWAP",1);allow(policy,1,"SWAP",1);allow(policy,2,"SWAP",2);
            allow(policy,-1,"LEFT",2);allow(policy,-1,"RIGHT",2);
        }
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
        hit.invoke(gui,menu.func_75139_a(match),match,0,ClickType.SWAP);
        hit.invoke(gui,menu.func_75139_a(match),match,1,ClickType.SWAP);
        if(nfi())hit.invoke(gui,menu.func_75139_a(match),match,2,ClickType.SWAP);
        hit.invoke(gui,menu.func_75139_a(match),match,3,ClickType.SWAP);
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
                check(one.func_77973_b()==Item.func_150898_a(Blocks.field_150486_ae)&&count(one)==64,"creative-locked-allowed-0","hotbar0="+one);
                check(two.func_77973_b()==Item.func_150898_a(Blocks.field_150486_ae)&&count(two)==64,"creative-locked-allowed-1","hotbar1="+two);
                check(!nfi()||count(player().field_71071_by.func_70301_a(2))==5,"creative-locked-denied-2","hotbar2="+player().field_71071_by.func_70301_a(2));
                check(player().field_71071_by.func_70301_a(3).func_77973_b()==Item.func_150898_a(Blocks.field_150486_ae),"creative-free-server","hotbar3="+player().field_71071_by.func_70301_a(3));
            });
            server(()->{try{forgedCreative();}catch(Exception e){throw new RuntimeException(e);}});
            mc.field_71439_g.func_71053_j();mc.func_147108_a(null);mc.field_71439_g.field_71071_by.field_70461_c=0;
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
                phase=1;t=0;mc.func_71371_a("R19-Isolated","R19-Isolated",new WorldSettings(18,GameType.SURVIVAL,false,false,WorldType.field_77138_c));
             }else if(phase==1&&mc.field_71439_g!=null&&mc.field_71441_e!=null&&++t==50&&nfi()){
                Field active=f(k("ClickGuard"),"active");Object n=active.get(null);
                Method set=n.getClass().getDeclaredMethod("set",int.class,boolean.class);set.setAccessible(true);set.invoke(n,0,true);
                if(Boolean.getBoolean("nfi.extra"))EndpointTrials.setup(this);
            }else if(phase==1&&mc.field_71439_g!=null&&t>130){
                phase=2;mc.func_147108_a(null);
                mc.func_71401_C().func_152344_a(()->run(mc.func_71401_C().func_184103_al().func_181057_v().get(0))).get(30,TimeUnit.SECONDS);
                wheelSetup();phase=7;t=0;
            }else if(phase==7){++t;wheelStep();}
            else if(phase==8){++t;networkArmorStep();}else if(phase==3){++t;creativeStep();}
            else if(phase==4 && mc.field_71462_r instanceof GuiMainMenu && ++t>45){
                phase=5;t=0;mc.func_71371_a("R19-Isolated","R19-Isolated",null);
            }else if(phase==5&&mc.field_71439_g!=null&&mc.field_71441_e!=null&&++t>70){
                server(()->check(player().field_70170_p.func_180495_p(basePos.func_177984_a()).func_177230_c()==Blocks.field_150486_ae,"creative-relog-world","same world after reconnect"));
                if(Boolean.getBoolean("nfi.extra")){
                    EndpointTrials.verify(this,mc.field_71439_g,"local-rejoin");
                    server(()->EndpointTrials.verify(this,player(),"server-rejoin"));
                }
                phase=6;System.out.println("R19 DONE "+mode+" pass="+ok+" fail="+bad);mc.func_71400_g();
            }
        }catch(Throwable e){phase=3;System.out.println("R19 FATAL "+e);e.printStackTrace();mc.func_71400_g();}
    }
}
