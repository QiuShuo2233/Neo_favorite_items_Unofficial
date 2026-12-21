package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.*;
import net.minecraftforge.items.*;
import java.util.Arrays;

/** A fixed view for native transfer calls and a dense view for native range sorts. */
public final class HandyView implements IItemHandlerModifiable {
    private final IItemHandler base;
    private final int[] map;
    static boolean mergeEnabled(Container c){
        if(!c.getClass().getName().equals("fi.dy.masa.enderutilities.inventory.container.ContainerHandyBag"))return false;
        try{return c.getClass().getField("nfi151$merge")!=null;}catch(Exception e){return false;}
    }
    public static Slot destination(Slot s,Container c){
        if(s==null||!mergeEnabled(c))return s;
        try{
            EntityPlayer p=(EntityPlayer)c.getClass().getField("player").get(c);
            return InventoryHooks.protectedSlot(p,c,s)?null:s;
        }catch(ReflectiveOperationException e){return null;}
    }
    static boolean installed(){
        try{return Class.forName("fi.dy.masa.enderutilities.item.ItemHandyBag").getField("nfi151$handy")!=null;}
        catch(Exception|LinkageError ex){return false;}
    }
    static boolean socketHit(Slot s,ItemStack stack,ClickType type){
        if(stack==null||stack.func_190926_b())return false;
        return type==ClickType.PICKUP_ALL?s.func_75216_d()&&ItemStack.func_179545_c(stack,s.func_75211_c()):
            !s.func_75216_d()&&s.func_75214_a(stack);
    }
    private static ServerLocks locks(EntityPlayer p){
        if(!(p instanceof EntityPlayerMP))return null;
        ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).field_71135_a);
        return f!=null&&f.guard()?f:null;
    }
    HandyView(IItemHandler handler, int[] indices) {
        base = handler;
        map = indices;
    }
    private HandyView(IItemHandler h,long mask,int start,int end,boolean dense,boolean inventory,EntityPlayer owner){
        base=h;
        Object activeBag=null;
        if(inventory)try{
            Container c=owner.field_71070_bA;
            Object inv=c.getClass().getField("inventoryItemModular").get(c);
            activeBag=inv.getClass().getMethod("getModularItemStack").invoke(inv);
        }catch(ReflectiveOperationException ignored){}
        int[] a=new int[h.getSlots()];int count=0;
        for(int i=start;i<end;i++){
            int logical=inventory&&i>=41?40:i;
            boolean locked=logical<63&&(mask&(1L<<logical))!=0;
            if(inventory&&!locked){
                ItemStack stack=h.getStackInSlot(i);
                locked=!stack.func_190926_b()&&(stack==activeBag||activeBag==null&&stack.func_77973_b().getClass().getName().equals("fi.dy.masa.enderutilities.item.ItemHandyBag"));
            }
            if(!locked)a[count++]=i;else if(!dense)a[count++]=-1;
        }
        map=Arrays.copyOf(a,count);
    }
    public static IItemHandlerModifiable bag(IItemHandlerModifiable h,EntityPlayer p){
        ServerLocks f=locks(p);long mask=f==null?0:f.bagLocks(p.field_71070_bA)&((1L<<55)-1);
        return mask==0?h:new HandyView(h,mask,0,h.getSlots(),false,false,p);
    }
    public static IItemHandler player(IItemHandler h,EntityPlayer p){
        ServerLocks f=locks(p);
        return f==null?h:new HandyView(h,f.bits,0,h.getSlots(),false,true,p);
    }
    public static void sort(IItemHandlerModifiable h,Object range,EntityPlayer p){
        try{
            Class<?> k=range.getClass();
            int start=k.getField("first").getInt(range),end=k.getField("lastExc").getInt(range);
            if(start<0||end>h.getSlots()||end<=start)return;
            ServerLocks f=locks(p);
            if(f!=null){
                boolean player=h!=p.field_71070_bA.getClass().getField("inventoryItemModular").get(p.field_71070_bA);
                long mask=player?f.bits:f.bagLocks(p.field_71070_bA);
                h=new HandyView(h,mask,start,end,true,player,p);
                if(h.getSlots()<2)return;
                range=k.getConstructor(int.class,int.class).newInstance(0,h.getSlots());
            }
            Class.forName("fi.dy.masa.enderutilities.util.InventoryUtils").getMethod("sortInventoryWithinRange",IItemHandlerModifiable.class,k).invoke(null,h,range);
        }catch(ReflectiveOperationException|RuntimeException ex){Audit.log("手提包整理失败 "+ex,true,ex);}
    }
    public int getSlots(){return map.length;}
    public int getSlotLimit(int i){return map[i]<0?0:base.getSlotLimit(map[i]);}
    public ItemStack getStackInSlot(int i){return map[i]<0?ItemStack.field_190927_a:base.getStackInSlot(map[i]);}
    public ItemStack insertItem(int i,ItemStack stack,boolean sim){return map[i]<0?stack:base.insertItem(map[i],stack,sim);}
    public ItemStack extractItem(int i,int count,boolean sim){return map[i]<0?ItemStack.field_190927_a:base.extractItem(map[i],count,sim);}
    public void setStackInSlot(int i,ItemStack stack){if(map[i]>=0)((IItemHandlerModifiable)base).setStackInSlot(map[i],stack);}
    public boolean isItemValid(int i,ItemStack stack){return map[i]>=0&&base.isItemValid(map[i],stack);}
}
