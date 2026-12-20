package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
final class Transfer {
    private static final boolean MERGE=hasMerge();
    static boolean aePlayer(Slot s){
        if(s==null)return false;
        String name=s.getClass().getName();
        return name.equals("appeng.container.slot.SlotPlayerInv")||name.equals("appeng.container.slot.SlotPlayerHotBar");
    }
    static boolean hasMerge(){
        try{Container.class.getDeclaredField("nfi15$merge");return true;}catch(Exception e){return false;}
    }
    static boolean collectable(Container c){
        if(!MERGE)return false;
        try{return c.getClass().getMethod("func_184996_a",int.class,int.class,ClickType.class,net.minecraft.entity.player.EntityPlayer.class).getDeclaringClass()==Container.class;}
        catch(ReflectiveOperationException e){return false;}
    }
    static boolean filtered(Container c,Slot slot,Policy p){
        return MERGE&&slot.field_75224_c instanceof net.minecraft.entity.player.InventoryPlayer
            &&(c.getClass()==ContainerPlayer.class||c.getClass()==ContainerChest.class||c.getClass()==ContainerShulkerBox.class||c.getClass()==ContainerHopper.class||c.getClass()==ContainerDispenser.class||c.getClass()==ContainerFurnace.class||c.getClass()==ContainerWorkbench.class||c.getClass()==ContainerBrewingStand.class);
    }
    static boolean hits(Container c,int src,int target,Slot dst,ItemStack stack,ClickType type){
            if(type==ClickType.QUICK_MOVE){
                if(c instanceof ContainerPlayer){
                    // Vanilla shifts between the hotbar and the main rows, or equips armor.
                    if(src>=0 && src<36 && target<36 && (src<9)==(target<9))return false;
                    if(target>=36 && !dst.func_75214_a(stack))return false;
                }else{
                    if(src>=0 && (src<41)==(target<41))return false;
                    if(target>=36 && target<41)return false;
                }
            }
            ItemStack there=dst.func_75211_c();
            if(there.func_190926_b()){
                if(type==ClickType.QUICK_MOVE)return true;
            }else if((stack.func_190926_b() || ItemStack.func_179545_c(there,stack)) &&
                (type==ClickType.PICKUP_ALL || there.func_190916_E()<dst.func_178170_b(there)))return true;
        return false;
    }
}
