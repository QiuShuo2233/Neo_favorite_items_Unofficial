package mycraft.yuyears.neofavoriteitems.legacy;

import baubles.api.*;
import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.*;

/** Integrated server tests against the installed capability and actual mod items. */
final class EndpointTrials {
    static final Map<EntityPlayer,ItemStackHandler> left=Collections.synchronizedMap(new WeakHashMap<>());
    static final Map<EntityPlayer,InventoryBasic> right=Collections.synchronizedMap(new WeakHashMap<>());
    static ItemStackHandler left(EntityPlayer p){return left.computeIfAbsent(p,k->new ItemStackHandler(48));}
    static InventoryBasic right(EntityPlayer p){return right.computeIfAbsent(p,k->new InventoryBasic("independent",false,48));}
    static int id(Round19Trial t,EntityPlayer p,Slot view)throws Exception{
        var resolve=t.k("PlayerSlots").getDeclaredMethod("resolve",Slot.class,InventoryPlayer.class);
        resolve.setAccessible(true);return (int)resolve.invoke(null,view,p.field_71071_by);
    }
    static void setup(Round19Trial t)throws Exception{
        AccessorySlots.register("trial:new_layer",EndpointTrials::left);
        AccessorySlots.register("trial:outside",EndpointTrials::right);
        var p=t.mc.field_71439_g;
        int a=id(t,p,new SlotItemHandler(left(p),31,0,0));
        int b=id(t,p,new Slot(right(p),31,0,0));
        t.check(a>=128&&b>=128&&a!=b,"extra-distinct-owners","same index");
        t.localMark(a,true);
        t.localMark(id(t,p,new Slot(right(p),32,0,0)),true);
        // Reserve additional Baubles indices before the isolated server grows the handler.
        for(int i:new int[]{22,23,39})t.localMark(128+i,true);
        verify(t,p,"local-mark");
    }
    static void verify(Round19Trial t,EntityPlayer p,String label){
        t.check(AccessorySlots.isLocked(p,left(p),31)&&!AccessorySlots.isLocked(p,right(p),31)&&
            AccessorySlots.isLocked(p,right(p),32)&&!AccessorySlots.isLocked(p,left(p),32),
            "extra-"+label,"independent handlers");
    }
    static void extension(Round19Trial t,EntityPlayerMP p)throws Exception{
        verify(t,p,"server-received");
        t.clean(p.field_71071_by);t.locks(p,0);
        var h=(baubles.api.cap.BaublesContainer)BaublesApi.getBaublesHandler(p);
        int previous=h.getSlots();
        try{
            h.setSize(40);
            var nested=new CombinedInvWrapper(new ItemStackHandler(3),new RangedWrapper(h,21,40));
            for(int i=21;i<40;i++){
                int actual=id(t,p,new SlotItemHandler(nested,3+i-21,0,0));
                boolean locked=i==22||i==23||i==39;
                t.check(actual==(i<22?96+i:128+i)&&AccessorySlots.isLocked(p,h,i)==locked,
                    "dynamic-bauble-"+i,"id="+actual+" locked="+locked);
            }
            var candidate=Arrays.stream(t.k("UseGuard").getMethods()).filter(m->m.getName().equals("baubleCandidate")&&m.getParameterCount()==6).findFirst().get();
            p.func_184611_a(EnumHand.MAIN_HAND,t.d(1));
            for(int i:new int[]{22,23,24,39})
                t.check((boolean)candidate.invoke(null,true,h,i,t.d(1),p,EnumHand.MAIN_HAND)==(i==24),
                    "expanded-wear-"+i,"native candidate");
        }finally{h.setSize(previous);}
        var owner=left(p);
        t.check(!AccessorySlots.canEquip(p,EnumHand.MAIN_HAND,owner,31,t.d(1))&&
            AccessorySlots.canEquip(p,EnumHand.MAIN_HAND,owner,32,t.d(1))&&
            !AccessorySlots.canEquip(p,EnumHand.MAIN_HAND,new ItemStackHandler(48),31,t.d(1)),
            "third-party-use","owned,alternate,foreign");
        t.check(!AccessorySlots.canQuickMove(p,owner,31,t.d(1),true)&&
            !AccessorySlots.canQuickMove(p,owner,31,t.d(1),false)&&
            AccessorySlots.canQuickMove(p,owner,32,t.d(1),true),"third-party-shift","both endpoints");
        var rules=t.k("Rules").getDeclaredMethod("local");rules.setAccessible(true);
        var conf=rules.invoke(null);
        var general=conf.getClass().getField("general").get(conf);
        var empty=general.getClass().getField("allowItemsIntoLockedEmptySlots");
        boolean old=empty.getBoolean(general);
        try{
            empty.setBoolean(general,true);
            t.check(!AccessorySlots.canEquip(p,EnumHand.MAIN_HAND,owner,31,t.d(1)),"extra-empty-not-right","denied");
            t.allow(t.serverPolicy(),-1,"RIGHT",1);
            t.check(AccessorySlots.canEquip(p,EnumHand.MAIN_HAND,owner,31,t.d(1)),"extra-right-allowed","allowed");
            t.allow(t.serverPolicy(),-1,"SHIFT",1);
            t.check(AccessorySlots.canQuickMove(p,owner,31,t.d(1),true),"extra-shift-allowed","allowed");
            var behavior=conf.getClass().getField("lockBehavior").get(conf);
            var force=behavior.getClass().getField("preventQuickMove");
            boolean before=force.getBoolean(behavior);
            var remote=t.f(t.state.getClass(),"remote");
            try{
                remote.setBoolean(t.state,true);force.setBoolean(behavior,true);
                t.check(!AccessorySlots.canQuickMove(p,owner,31,t.d(1),true),"extra-remote-force","denied");
            }finally{force.setBoolean(behavior,before);remote.setBoolean(t.state,false);}
        }finally{empty.setBoolean(general,old);}
        t.locks(p,0);t.clean(p.field_71071_by);
        owner.setStackInSlot(31,t.d(7));owner.setStackInSlot(32,t.d(5));
        Container oldMenu=p.field_71070_bA;
        var c=new Container(){
            {func_75146_a(new SlotItemHandler(owner,31,0,0));func_75146_a(new SlotItemHandler(owner,32,18,0));}
            public boolean func_75145_c(EntityPlayer who){return who==p;}
        };
        p.field_71070_bA=c;
        try{
            t.click(p,c,0,ClickType.PICKUP);
            t.check(t.count(owner.getStackInSlot(31))==7&&t.count(p.field_71071_by.func_70445_o())==0,"extra-menu-deny","7 remains");
            t.click(p,c,1,ClickType.PICKUP);
            t.check(t.count(owner.getStackInSlot(32))==0&&t.count(p.field_71071_by.func_70445_o())==5,"extra-menu-allow","5 carried");
        }finally{p.field_71070_bA=oldMenu;t.clean(p.field_71071_by);}
    }
    static void run(Round19Trial t,EntityPlayerMP p)throws Exception{
        AccessoryStorageTrial.main(new String[0]);
        extension(t,p);
        var v=p.field_71071_by;
        var h=BaublesApi.getBaublesHandler(p);
        var empty=ItemStack.field_190927_a;
        var resolve=t.k("PlayerSlots").getDeclaredMethod("resolve",Slot.class,InventoryPlayer.class);
        resolve.setAccessible(true);
        var nested=new CombinedInvWrapper(new ItemStackHandler(2),new RangedWrapper(h,0,h.getSlots()));
        for(int i=0;i<h.getSlots();i++){
            int index=(int)resolve.invoke(null,new SlotItemHandler(nested,i+2,0,0),v);
            t.check(index==96+i,"wrapped-"+i,"logical="+index);
        }
        for(int i:new int[]{0,1,h.getSlots()+2}){
            int index=(int)resolve.invoke(null,new SlotItemHandler(nested,i,0,0),v);
            t.check(index==-1,"foreign-or-boundary-"+i,"logical="+index);
        }
        t.clean(v);v.field_70461_c=0;
        var methods=t.k("UseGuard").getMethods();
        var filter=Arrays.stream(methods).filter(m->m.getName().equals("baubleTransfer")).findFirst().get();
        var menu=p.field_71069_bz;
        v.func_70299_a(0,t.d(1));
        for(BaubleType type:BaubleType.values()){
            int[] nativeSlots=type.getValidSlots().clone();
            for(int choice=-1;choice<nativeSlots.length;choice++){
                long mask=0;
                for(int i=0;i<nativeSlots.length;i++)if(i!=choice)mask|=1L<<(41+nativeSlots[i]);
                t.locks(p,mask);
                int[] got=(int[])filter.invoke(null,nativeSlots.clone(),p,menu,36);
                int[] expect=choice<0?new int[0]:new int[]{nativeSlots[choice]};
                t.check(Arrays.equals(got,expect),"candidates-"+type+"-"+choice,Arrays.toString(got));
            }
        }
        Map<BaubleType,Item> real=new EnumMap<>(BaubleType.class);
        for(Item item:Item.field_150901_e){
            if(!(item instanceof IBauble b)||!item.getClass().getName().startsWith("vazkii.botania."))continue;
            if(!item.getClass().getMethod("func_77659_a",World.class,EntityPlayer.class,EnumHand.class)
                .getDeclaringClass().getName().endsWith(".ItemBauble"))continue;
            var stack=new ItemStack(item);
            var type=b.getBaubleType(stack);
            if(type!=null&&b.canEquip(stack,p)&&type.getValidSlots().length>0 &&
               h.isItemValidForSlot(type.getValidSlots()[0],stack,p))real.putIfAbsent(type,item);
        }
        t.check(real.size()>=4,"non-ring-real-items",real.keySet().toString());
        for(var e:real.entrySet()){
            var item=e.getValue();
            int[] ids=e.getKey().getValidSlots();
            long all=0;for(int i:ids)all|=1L<<(41+i);
            for(int route=0;route<3;route++)for(int mode=0;mode<4;mode++){
                t.clean(v);p.field_71070_bA=menu;
                for(int i=0;i<h.getSlots();i++)h.setStackInSlot(i,empty);
                int src=route==1?40:0;
                t.locks(p,mode==1?all:mode>=2?1L<<src:0L);
                if(mode==3&&route!=2){t.allow(t.serverPolicy(),src,"RIGHT",1);t.allow(t.serverPolicy(),src,"USE",2);}
                EnumHand hand=route==1?EnumHand.OFF_HAND:EnumHand.MAIN_HAND;
                p.func_184611_a(hand,new ItemStack(item));
                if(route==2){
                    var c=new baubles.common.container.ContainerPlayerExpanded(v,false,p);p.field_71070_bA=c;
                    int id=-1;
                    for(int i=0;i<c.field_75151_b.size();i++)
                        if(c.func_75139_a(i).field_75224_c==v&&c.func_75139_a(i).getSlotIndex()==0){id=i;break;}
                    if(id<0)throw new AssertionError("missing player hotbar");
                    t.click(p,c,id,ClickType.QUICK_MOVE);
                }else item.func_77659_a(p.field_70170_p,p,hand);
                int worn=0,held=t.count(p.func_184586_b(hand));
                for(int i=0;i<h.getSlots();i++)worn+=t.count(h.getStackInSlot(i));
                boolean ok=mode==0?worn==1&&held==0&&h.getStackInSlot(ids[0]).func_77973_b()==item:
                    worn==0&&held==1&&p.func_184586_b(hand).func_77973_b()==item;
                t.check(ok,"actual-"+e.getKey()+"-"+route+"-"+mode,item.getClass().getSimpleName()+" worn="+worn+" held="+held);
            }
        }
        for(int i=0;i<h.getSlots();i++)h.setStackInSlot(i,empty);
        p.field_71070_bA=menu;t.clean(v);t.locks(p,3);
        var wrapper=new PlayerMainInvWrapper(v);
        for(int mode=0;mode<5;mode++){
            final int n=mode;
            var saved=t.d(7);saved.func_151001_c("original");v.func_70299_a(0,saved.func_77946_l());v.func_70299_a(1,t.d(5));
            var alias=new RangedWrapper(wrapper,0,2){
                public void setStackInSlot(int i,ItemStack s){
                    if(!s.func_190926_b()){
                        if(n==2)return;
                        if(n==3)throw new IllegalStateException("restore fixture");
                    }
                    super.setStackInSlot(i,s);
                }
                public ItemStack insertItem(int i,ItemStack s,boolean sim){
                    if(sim){
                        new SlotItemHandler(new RangedWrapper(wrapper,1,2),0,0,0).func_75214_a(t.d(2));
                        if(n==1)throw new IllegalStateException("simulate fixture");
                        if(n==4)wrapper.setStackInSlot(1,empty);
                    }
                    return super.insertItem(i,s,sim);
                }
            };
            boolean valid=false,threw=false;
            try{valid=new SlotItemHandler(alias,0,0,0).func_75214_a(t.d(3));}
            catch(IllegalStateException err){if(!err.getMessage().endsWith("fixture"))throw err;threw=true;}
            var current=t.f(t.k("SlotProbe"),"CURRENT");
            t.check(ItemStack.func_77989_b(saved,v.func_70301_a(0))&&t.count(v.func_70301_a(1))==5&&
                ((ThreadLocal<?>)current.get(null)).get()==null&&threw==(n==1||n==3)&&valid==(n==0),
                "nested-player-"+mode,"valid="+valid+" threw="+threw);
        }
        t.clean(v);
    }
}
