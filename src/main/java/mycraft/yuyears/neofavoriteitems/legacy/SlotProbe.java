package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.InventoryPlayer;

import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;

/** Forge's SlotItemHandler asks whether an item would fit in an EMPTY slot by
 * temporarily clearing it, simulating insertion and restoring. A lock is not
 * a reason to refuse restoration. Known player views never need to write at all. */
public final class SlotProbe {
    // The compile-only vanilla API omits Forge's Item patch. Resolve once.
    private static final java.lang.reflect.Method ARMOR=armorPredicate();
    private static java.lang.reflect.Method armorPredicate(){
        try{return net.minecraft.item.Item.class.getMethod("isValidArmor",ItemStack.class,
            net.minecraft.inventory.EntityEquipmentSlot.class,net.minecraft.entity.Entity.class);}
        catch(ReflectiveOperationException|LinkageError|SecurityException e){return null;}
    }
    private static final ThreadLocal<Frame> CURRENT=new ThreadLocal<>();
    private static final int CLEAR=1,SIMULATE=2,RESTORE=3;
    private static final class Frame {
        final ItemStack old,request,snapshot;
        InventoryPlayer owner;int index=-1,phase;
        boolean blocked,cleared;
        Frame(ItemStack o,ItemStack r){old=o;request=r;snapshot=o.copy();}
    }
    public static ItemStack simulate(IItemHandlerModifiable h,int i,ItemStack input,boolean simulate){
        if(!simulate)return h.insertItem(i,input,false);
        if(input.isEmpty())return ItemStack.EMPTY;
        PlayerSlots.ProbeView view=PlayerSlots.probeView(h,i);
        if(view!=null&&(!view.armor||ARMOR!=null)){
            if(view.armor){
                net.minecraft.inventory.EntityEquipmentSlot armor=null;
                for(net.minecraft.inventory.EntityEquipmentSlot slot:net.minecraft.inventory.EntityEquipmentSlot.values())
                    if(slot.getSlotType()==net.minecraft.inventory.EntityEquipmentSlot.Type.ARMOR &&
                       slot.getIndex()==view.index-36){armor=slot;break;}
                try{
                    if(armor==null||!Boolean.TRUE.equals(ARMOR.invoke(input.getItem(),input,armor,view.inv.player)))return input;
                }catch(ReflectiveOperationException failure){Audit.log("Armor predicate failed",false);return input;}
            }
            // Exactly Forge InvWrapper's empty-slot branch; armor retains
            // its native, scoped player-specific equip predicate.
            if(!h.isItemValid(i,input))return input;
            int room=Math.min(input.getMaxStackSize(),h.getSlotLimit(i));
            if(room<=0)return input;
            if(input.getCount()<=room)return ItemStack.EMPTY;
            ItemStack remainder=input.copy();remainder.shrink(room);return remainder;
        }
        // Unknown handlers keep their native simulate callback. A delegated
        // write to a known protected inventory is only released for the exact
        // previously observed object / real endpoint, never for an equal item.
        Frame f=new Frame(h.getStackInSlot(i),input),prev=CURRENT.get();
        CURRENT.set(f);
        ItemStack remainder;
        try{
            f.phase=CLEAR;if(!f.old.isEmpty())h.setStackInSlot(i,ItemStack.EMPTY);
            if(f.blocked||!h.getStackInSlot(i).isEmpty()){f.blocked=true;return input;}
            f.phase=SIMULATE;remainder=h.insertItem(i,input,true);
            if(remainder==f.old)remainder=remainder.copy();
        }finally{
            try{
                f.phase=RESTORE;
                // If a guarded unknown alias refused its initial clear, do
                // not send a redundant setter through it.
                if(!ItemStack.areItemStacksEqual(h.getStackInSlot(i),f.snapshot)){
                    if(ItemStack.areItemStacksEqual(f.old,f.snapshot))h.setStackInSlot(i,f.old);
                    else {f.blocked=true;h.setStackInSlot(i,f.snapshot);}
                }
                if(!ItemStack.areItemStacksEqual(h.getStackInSlot(i),f.snapshot)){
                    f.blocked=true;
                    Audit.log("Handler failed to restore its simulated slot",false);
                }
            }finally{
                try{
                    // Only repair a proven, still vacant player endpoint cleared by this frame.
                    // Never overwrite a third party's replacement or a different slot.
                    if(f.cleared && !f.snapshot.isEmpty() && f.owner.getStackInSlot(f.index).isEmpty()){
                        f.owner.setInventorySlotContents(f.index,f.snapshot);
                        f.blocked=true;
                        Audit.log("Recovered player stack after failed probe restoration",false);
                    }
                }finally{if(prev==null)CURRENT.remove();else CURRENT.set(prev);}
            }
        }
        return f.blocked?input:remainder;
    }
    public static boolean valid(boolean valid,net.minecraftforge.items.SlotItemHandler slot,ItemStack input){
        return InventoryHooks.actualCandidate(slot,input,valid);
    }
    public static int capacity(int nativeLimit,net.minecraftforge.items.SlotItemHandler slot,ItemStack input){
        return nativeLimit>0&&!InventoryHooks.actualCandidate(slot,input,true)?0:nativeLimit;
    }
    // -1 allows an exact probe operation; +1 safely refuses an unproven one.
    // 0 leaves the ordinary independent permission check unchanged.
    static int write(InventoryPlayer inv,int index,ItemStack stack){
        Frame f=CURRENT.get();
        if(f==null||stack==null||InventoryHooks.policy(inv,index)==null)return 0;
        if(f.phase==CLEAR&&stack.isEmpty()){
            if(!f.cleared&&!f.old.isEmpty()&&inv.getStackInSlot(index)==f.old){
                f.owner=inv;f.index=index;f.cleared=true;return -1;
            }
            f.blocked=true;Audit.log("Unproven protected handler capacity probe",false);return 1;
        }
        if(f.phase==RESTORE&&f.owner==inv&&f.index==index&&(stack==f.old||stack==f.snapshot))return -1;
        if(f.phase==SIMULATE||f.phase==RESTORE||f.phase==CLEAR){f.blocked=true;return 1;}
        return 0;
    }
    static boolean allowsSimulation(InventoryPlayer inv,int index,ItemStack in,boolean simulate){
        Frame f=CURRENT.get();
        return f!=null&&simulate&&f.phase==SIMULATE&&f.owner==inv&&f.index==index&&
            ItemStack.areItemStacksEqual(in,f.request);
    }
}