package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
final class Transfer {
    // A marker on Container alone never proves an overriding slotClick uses its collection loop.
    private static final ClassValue<Boolean> VANILLA_COLLECT=new ClassValue<Boolean>(){
        protected Boolean computeValue(Class<?> type){
            for(java.lang.reflect.Method m:type.getMethods()){
                if((m.getName().equals("slotClick")||m.getName().equals("func_184996_a")) &&
                    java.util.Arrays.equals(m.getParameterTypes(),new Class<?>[]{int.class,int.class,ClickType.class,net.minecraft.entity.player.EntityPlayer.class}))
                    return m.getDeclaringClass()==Container.class && hasMerge();
            }
            return false;
        }
    };
    static boolean scopedCollect(Container c){try{return VANILLA_COLLECT.get(c.getClass());}catch(LinkageError|RuntimeException unknown){return false;}}
    private static final ClassValue<Boolean> KNOWN_QUICK=new ClassValue<Boolean>(){
        protected Boolean computeValue(Class<?> t){
            if(!hasMerge()||!VANILLA_COLLECT.get(t))return false;
            for(Class<?> base=t;base!=null;base=base.getSuperclass())for(java.lang.reflect.Method m:base.getDeclaredMethods())
                if((m.getName().equals("mergeItemStack")||m.getName().equals("func_75135_a"))&&base!=Container.class)return false;
            for(java.lang.reflect.Method m:t.getMethods()){
                if(!(m.getName().equals("transferStackInSlot")||m.getName().equals("func_82846_b")) ||
                    !java.util.Arrays.equals(m.getParameterTypes(),new Class<?>[]{net.minecraft.entity.player.EntityPlayer.class,int.class}))continue;
                Class<?> owner=m.getDeclaringClass();
                if(owner==ContainerChest.class||owner==ContainerPlayer.class)return true;
                try{return owner.getDeclaredField("nfi18$equip")!=null;}catch(NoSuchFieldException e){return false;}
            }
            return false;
        }
    };
    static boolean scopedQuick(Container c){try{return KNOWN_QUICK.get(c.getClass());}catch(LinkageError|RuntimeException unknown){return false;}}
    static boolean aePlayer(Slot s){
        if(s==null)return false;
        String name=s.getClass().getName();
        return name.equals("appeng.container.slot.SlotPlayerInv")||name.equals("appeng.container.slot.SlotPlayerHotBar");
    }
    static boolean hasMerge(){
        try{Container.class.getDeclaredField("nfi15$merge");return true;}catch(Exception e){return false;}
    }
    private static final ClassValue<Boolean> AE_DESTINATIONS=new ClassValue<Boolean>(){
        protected Boolean computeValue(Class<?> type){
            try{return type.getField("nfi152$destinations")!=null;}
            catch(ReflectiveOperationException|LinkageError e){return false;}
        }
    };
    static boolean aeDestinations(Container c){return AE_DESTINATIONS.get(c.getClass());}
    static boolean hits(Container c,int src,int target,Slot dst,ItemStack stack,ClickType type){
            if(type==ClickType.QUICK_MOVE){
                if(c instanceof ContainerPlayer){
                    // Vanilla shifts between the hotbar and the main rows, or equips armor.
                    if(src>=0 && src<36 && target<36 && (src<9)==(target<9))return false;
                    if(target>=36 && !dst.isItemValid(stack))return false;
                }else{
                    if(src>=0 && (src<41)==(target<41))return false;
                    if(target>=36 && target<41)return false;
                }
            }
            ItemStack there=dst.getStack();
            // Forge SlotItemHandler probes capacity by clearing, simulating insertion
            // and restoring. Our own write guard can make that probe report zero.
            // Only use the read-only upper bound for uncertain player destinations.
            if(type==ClickType.QUICK_MOVE && dst instanceof net.minecraftforge.items.SlotItemHandler
                    && target>=0 && target<36 && PlayerSlots.backing(dst)!=null){
                if(stack.isEmpty())return false;
                int limit=Math.min(stack.getMaxStackSize(),dst.getSlotStackLimit());
                return there.isEmpty() ? limit>0 : there.getCount()<limit &&
                        net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(there,stack);
            }
            if(there.isEmpty()){
                if(type==ClickType.QUICK_MOVE)return !stack.isEmpty() && dst.isItemValid(stack) && dst.getItemStackLimit(stack)>0;
            }else if((stack.isEmpty() || net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(there,stack)) &&
                (type==ClickType.PICKUP_ALL || there.getCount()<Math.min(there.getMaxStackSize(),dst.getItemStackLimit(there))))return true;
        return false;
    }
}
