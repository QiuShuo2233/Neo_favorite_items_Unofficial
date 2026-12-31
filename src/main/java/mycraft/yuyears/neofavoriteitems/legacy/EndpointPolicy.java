package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.inventory.Slot;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;
/** Resolve policy against the actual owner and logical endpoint, not the item name or GUI slot. */
final class EndpointPolicy {
    static Policy at(EntityPlayer player,int i){
        if(i<41)return InventoryHooks.policy(player.inventory,i);
        if(!AccessorySlots.accessory(i))return null;
        if(player instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)player).connection);
            return f!=null&&f.guard()&&f.locked(i)?f.policy:null;
        }
        return player.world!=null&&player.world.isRemote?ClickGuard.local(player.inventory,i):null;
    }
    static NeoFavoriteItemsConfig rules(EntityPlayer p){return p instanceof EntityPlayerMP?Rules.local():Nfi.rules();}
    static boolean remote(EntityPlayer p){
        if(p instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).connection);
            return f!=null&&f.remote;
        }
        return Nfi.online();
    }
    static boolean denied(EntityPlayer p,int index,Policy pol,Policy.Action action){
        return pol!=null&&pol.denies(index,action,Rules.enforced(rules(p).lockBehavior,action),remote(p));
    }
    static boolean denied(EntityPlayer p,int index,Policy.Action action){return denied(p,index,at(p,index),action);}
    static boolean source(EntityPlayer p,EnumHand hand){
        if(hand==null)return true;
        int i=hand==EnumHand.OFF_HAND?40:p.inventory.currentItem;
        Policy pol=at(p,i);
        return !denied(p,i,pol,RIGHT)&&!denied(p,i,pol,USE);
    }
    static boolean equip(EntityPlayer p,int i,ItemStack old,ItemStack incoming,Policy.Action action){
        Policy pol=at(p,i);
        if(pol==null)return true;
        if(denied(p,i,pol,action))return false;
        // Occupied equipment may be replaced only when its native consumer allows it.
        return !old.isEmpty() || pol.accepts(i,old,incoming,rules(p));
    }
    static boolean entireSwap(EntityPlayer p,Slot slot,int hotbar){
        if(slot==null||hotbar<0||hotbar>=9)return false;
        ItemStack a=slot.getStack(),b=p.inventory.getStackInSlot(hotbar);
        if(!a.isEmpty()&&(!slot.canTakeStack(p)||a.getCount()>Math.min(a.getMaxStackSize(),p.inventory.getInventoryStackLimit())))return false;
        if(b.isEmpty())return true;
        if(!slot.isItemValid(b))return false;
        int limit=slot.getItemStackLimit(b);
        return b.getCount()<=Math.min(b.getMaxStackSize(),limit);
    }
}