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
    static int resolve(Slot s,InventoryPlayer inv){
        if(s==null)return -1;
        int i=s.getSlotIndex();if(i<0)return -1;
        if(i<41&&owns(s,inv,i))return i;
        if(!(s instanceof SlotItemHandler))return -1;
        try{
            IItemHandler h=((SlotItemHandler)s).getItemHandler();
            if(s.getClass().getName().startsWith("baubles.common.container.SlotBauble")&&i<22&&h!=null&&i<h.getSlots()){
                Object own=Class.forName("baubles.api.BaublesApi").getMethod("getBaublesHandler",net.minecraft.entity.player.EntityPlayer.class).invoke(null,inv.field_70458_d);
                if(h==own)return 96+i;
            }
            for(int depth=0;depth<16&&h!=null&&i>=0&&i<h.getSlots();depth++){
                if(h instanceof InvWrapper)return ((InvWrapper)h).getInv()==inv&&i<41?i:-1;
                if(h instanceof RangedWrapper&&BASE!=null&&MIN!=null){
                    i+=MIN.getInt(h);h=(IItemHandler)BASE.get(h);
                }else if(h instanceof CombinedInvWrapper&&CHILDREN!=null){
                    IItemHandler[] parts=(IItemHandler[])CHILDREN.get(h);
                    h=null;for(IItemHandler part:parts){if(i<part.getSlots()){h=part;break;}i-=part.getSlots();}
                }else break;
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        return -1;
    }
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
        if(s.field_75224_c==inv)return true;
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
