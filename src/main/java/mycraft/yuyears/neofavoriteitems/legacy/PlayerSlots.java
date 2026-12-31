package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.*;
import net.minecraft.inventory.Slot;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.*;

final class PlayerSlots {
    private static Field range(String n){
        try{Field f=RangedWrapper.class.getDeclaredField(n);f.setAccessible(true);return f;}catch(Exception e){return null;}
    }
    private static final Field MIN=range("minSlot"),BASE=range("compose");
    private static final class Baubles {
        static final Method GET=find();
        static Method find(){
            try{return Class.forName("baubles.api.BaublesApi").getMethod("getBaublesHandler",net.minecraft.entity.player.EntityPlayer.class);}
            catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return null;}
        }
    }
    static IItemHandler baublesInventory(net.minecraft.entity.player.EntityPlayer p){
        try{return p==null||Baubles.GET==null?null:(IItemHandler)Baubles.GET.invoke(null,p);}
        catch(ReflectiveOperationException|RuntimeException|LinkageError e){return null;}
    }
    static boolean baublesOwner(Object h,net.minecraft.entity.player.EntityPlayer p){
        if(h==null || p==null || Baubles.GET==null)return false;
        try{return h==Baubles.GET.invoke(null,p);}catch(ReflectiveOperationException|RuntimeException|LinkageError e){return false;}
    }
    static int resolve(Slot s,InventoryPlayer inv){
        if(s==null||inv==null)return -1;
        int i=s.getSlotIndex();if(i<0)return -1;
        if(i<41&&owns(s,inv,i))return i;
        if(!(s instanceof SlotItemHandler))return AccessorySlots.custom()?AccessorySlots.resolve(inv.player,s.inventory,i):-1;
        try{
            IItemHandler h=((SlotItemHandler)s).getItemHandler();
            return unwrap(h,i,inv,null);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        return -1;
    }
    // Resolve the actual backing inventory when the merge loop has only a Slot.
    // The effective index is resolved separately, including ranged/combined offsets.
    static InventoryPlayer backing(Slot s){
        if(s.inventory instanceof InventoryPlayer)return (InventoryPlayer)s.inventory;
        if(!(s instanceof SlotItemHandler))return null;
        try{
            IItemHandler h=((SlotItemHandler)s).getItemHandler();
            if(h instanceof PlayerMainInvWrapper)return ((PlayerMainInvWrapper)h).getInventoryPlayer();
            if(!(h instanceof RangedWrapper||h instanceof InvWrapper||h instanceof CombinedInvWrapper))return null;
            InventoryPlayer[] out=new InventoryPlayer[1];
            unwrap(h,s.getSlotIndex(),null,out);
            return out[0];
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return null;}
    }
    private static int unwrap(IItemHandler h,int i,InventoryPlayer inv,InventoryPlayer[] out)throws IllegalAccessException{
        for(int depth=0;depth<16&&h!=null&&i>=0&&i<h.getSlots();depth++){
            if(inv!=null && AccessorySlots.custom() && (h instanceof InvWrapper || h instanceof RangedWrapper || h instanceof CombinedInvWrapper)){
                int custom=AccessorySlots.resolve(inv.player,h,i);
                if(custom>=0)return custom;
            }
            if(h instanceof InvWrapper){
                Object base=((InvWrapper)h).getInv();
                if(out!=null&&base instanceof InventoryPlayer&&i<41)out[0]=(InventoryPlayer)base;
                return base==inv&&i<41?i:inv!=null&&AccessorySlots.custom()?AccessorySlots.resolve(inv.player,base,i):-1;
            }
            if(h instanceof RangedWrapper&&BASE!=null&&MIN!=null){
                i+=MIN.getInt(h);h=(IItemHandler)BASE.get(h);
            }else if(h instanceof CombinedInvWrapper&&CHILDREN!=null){
                IItemHandler[] parts=(IItemHandler[])CHILDREN.get(h);
                h=null;for(IItemHandler part:parts){if(i<part.getSlots()){h=part;break;}i-=part.getSlots();}
            }else {
                // Check the leaf after range offsets and combined-handler dispatch.
                // A matching index or stack in another player's capability proves nothing.
                return inv==null?-1:AccessorySlots.resolve(inv.player,h,i);
            }
        }
        return -1;
    }
    /** Strict standard Forge handler chain for a side-effect-free empty-slot probe.
     * Unknown subclasses retain their own native simulation contract. */
    static final class ProbeView {
        final InventoryPlayer inv; final int index; final boolean armor;
        ProbeView(InventoryPlayer v,int i,boolean a){inv=v;index=i;armor=a;}
    }
    static ProbeView probeView(IItemHandler h,int i){
        boolean armor=false;
        try{
            for(int depth=0;depth<16&&h!=null&&i>=0&&i<h.getSlots();depth++){
                Class<?> type=h.getClass();
                if(type==InvWrapper.class){
                    Object base=((InvWrapper)h).getInv();
                    return base!=null&&base.getClass()==InventoryPlayer.class&&i<41?new ProbeView((InventoryPlayer)base,i,armor):null;
                }
                if(type==PlayerArmorInvWrapper.class)armor=true;
                if((type==RangedWrapper.class||type==PlayerMainInvWrapper.class||type==PlayerArmorInvWrapper.class||type==PlayerOffhandInvWrapper.class)
                    &&BASE!=null&&MIN!=null){
                    i+=MIN.getInt(h);h=(IItemHandler)BASE.get(h);
                }else if((type==CombinedInvWrapper.class||type==PlayerInvWrapper.class)&&CHILDREN!=null){
                    IItemHandler[] parts=(IItemHandler[])CHILDREN.get(h);
                    h=null;for(IItemHandler part:parts){if(i<part.getSlots()){h=part;break;}i-=part.getSlots();}
                }else return null;
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        return null;
    }
    static boolean socket(int i){return i>=118 && i<122;}
    static long bit(int i){return i>=0&&i<41?1L<<i:i>=96&&i<118?1L<<(i-55):0;}
    private static final Field CHILDREN=children();
    private static Field children(){
        try{
            Field f=CombinedInvWrapper.class.getDeclaredField("itemHandler");
            f.setAccessible(true);
            return f;
        }catch(ReflectiveOperationException|RuntimeException ex){return null;}
    }
    private static final ClassValue<Method> AE=new ClassValue<Method>(){
        protected Method computeValue(Class<?> c){
            for(Class<?> k=c;k!=null;k=k.getSuperclass()){
                String n=k.getName();
                if(n.equals("appeng.container.slot.SlotPlayerInv")||n.equals("appeng.container.slot.SlotPlayerHotBar"))
                    try{return k.getMethod("getItemHandler");}
                    catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return null;}
            }
            return null;
        }
    };
    // Only accept known, 1:1 inventory views backed by the local player's inventory.
    static boolean owns(Slot s,InventoryPlayer inv,int i){
        if(s.inventory==inv)return true;
        if(s.getClass()==Slot.class)return false;
        try{
            Object h;
            if(s instanceof SlotItemHandler)h=((SlotItemHandler)s).getItemHandler();
            else{
                Method getter=AE.get(s.getClass());
                if(getter==null)return false;
                h=getter.invoke(s);
            }
            if(h instanceof PlayerInvWrapper && CHILDREN!=null){
                IItemHandler[] parts=(IItemHandler[])CHILDREN.get(h);
                return parts.length>0 && parts[0] instanceof PlayerMainInvWrapper &&
                    ((PlayerMainInvWrapper)parts[0]).getInventoryPlayer()==inv && i<41;
            }
            if(h instanceof PlayerMainInvWrapper)return i<36 && ((PlayerMainInvWrapper)h).getInventoryPlayer()==inv;
            return h!=null && h.getClass()==InvWrapper.class && ((InvWrapper)h).getInv()==inv;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){return false;}
    }
}
