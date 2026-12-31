package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.*;

/** Retain the original object through vanilla dropAllItems, never recreate from a saved copy. */
public final class DeathGuard {
    private static final Map<InventoryPlayer,Long> retained=Collections.synchronizedMap(new WeakHashMap<InventoryPlayer,Long>());
    static boolean conflict;
    // Forge entity data keeps a mask (never a second stack) on a dead player across logout.
    private static net.minecraft.nbt.NBTTagCompound marker(EntityPlayer player){
        try{return (net.minecraft.nbt.NBTTagCompound)player.getClass().getMethod("getEntityData").invoke(player);}
        catch(ReflectiveOperationException|RuntimeException ex){return null;}
    }
    static void init(){
        for(net.minecraftforge.fml.common.ModContainer mod:Loader.instance().getModList()){
            String name=mod.getModId().toLowerCase(Locale.ROOT);
            if(name.contains("grave")||name.contains("tomb")||name.contains("corpse")||name.equals("tconstructinventory")||name.equals("inventorypets"))conflict=true;
        }
        if(conflict)System.err.println("[NFI] Death inventory integration present. Deferring drops to installed mods.");
    }
    public static boolean skip(boolean empty,InventoryPlayer inv,ItemStack s){
        if(empty||Vault.death!=2||conflict||!(inv.player instanceof EntityPlayerMP))return empty;
        EntityPlayerMP p=(EntityPlayerMP)inv.player;
        if(p.getHealth()>0||p.world.getGameRules().getBoolean("keepInventory"))return false;
        ServerLocks f=ServerLocks.state(p.connection);
        if(f==null)return false;
        for(int i=0;i<41;i++)if(f.locked(i)&&inv.getStackInSlot(i)==s){
            net.minecraft.nbt.NBTTagCompound mark=marker(p);
            if(mark==null)return false;
            long mask=retained.getOrDefault(inv,0L)|(1L<<i);
            mark.setLong("nfi15Retained",mask);retained.put(inv,mask);return true;
        }
        return false;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void clonePlayer(PlayerEvent.Clone e){
        if(!e.isWasDeath()||!(e.getEntityPlayer() instanceof EntityPlayerMP))return;
        EntityPlayer dst=e.getEntityPlayer();
        InventoryPlayer old=e.getOriginal().inventory, next=dst.inventory;
        Long kept=retained.remove(old);
        net.minecraft.nbt.NBTTagCompound mark=marker(e.getOriginal());
        if(mark!=null){
            if(kept==null)kept=mark.getLong("nfi15Retained");
            mark.removeTag("nfi15Retained");
        }
        if(kept==null||old==next)return;
        for(int i=0;i<41;i++)if((kept&(1L<<i))!=0){
            ItemStack s=old.getStackInSlot(i);
            if(s.isEmpty())continue;
            ItemStack there=next.getStackInSlot(i);
            old.setInventorySlotContents(i,ItemStack.EMPTY);
            if(there.isEmpty())next.setInventorySlotContents(i,s);
            else if(there!=s)dst.dropItem(s,false);
        }
    }
}
