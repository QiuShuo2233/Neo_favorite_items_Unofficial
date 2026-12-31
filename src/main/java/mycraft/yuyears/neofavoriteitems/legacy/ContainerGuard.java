package mycraft.yuyears.neofavoriteitems.legacy;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** Shared decision for a real menu click after GUI-specific gestures have been dispatched. */
final class ContainerGuard {
    private ContainerGuard() {}

    static boolean blocks(EntityPlayer player, Container menu, Slot slot, int button, ClickType type,
                          Policy policy, NeoFavoriteItemsConfig rules, boolean remote,
                          boolean paired, boolean extensionLocks,
                          java.util.function.ToIntFunction<Slot> resolve,
                          java.util.function.IntPredicate protectedSlot) {
        // A double-click anchor is not necessarily a source. The collection loop
        // checks the actual candidates before removing anything.
        boolean perSlot = SlotGuard.installed();
        if (type == ClickType.PICKUP_ALL && ((perSlot && !extensionLocks) || Transfer.scopedCollect(menu))) return false;
        int source = resolve.applyAsInt(slot);
        ItemStack cursor = player.inventory.getItemStack();
        boolean locked = protectedSlot.test(source);
        if (locked && (PlayerSlots.socket(source) || policy.block(rules, source, slot, type, button, cursor, remote)))
            return true;
        if (type == ClickType.SWAP && button >= 0 && button < 9) {
            boolean partner = protectedSlot.test(button);
            if(partner && policy.block(rules, button, null, type, button, null, remote))return true;
            // Protected pairs must be whole native swaps, not partial moves followed by secondary adds/drops.
            return (locked||partner) && slot!=null && source!=button && !EndpointPolicy.entireSwap(player,slot,button);
        }
        if (type != ClickType.PICKUP_ALL && type != ClickType.QUICK_MOVE) return false;
        // Match the supplied slot-guard build: never infer a player destination
        // from item equality, container bytecode, tier or remote mod version.
        // Keep the preflight only for extra inventories or a missing Slot hook.
        if (perSlot && (!extensionLocks || type==ClickType.QUICK_MOVE && Transfer.scopedQuick(menu))) return false;
        ItemStack stack = type == ClickType.PICKUP_ALL ? cursor :
            slot == null ? ItemStack.EMPTY : slot.getStack();
        if (type == ClickType.QUICK_MOVE && paired && HandyView.mergeEnabled(menu)) return false;
        for (Slot candidate : menu.inventorySlots) {
            int index = resolve.applyAsInt(candidate);
            if (index < 0 || (perSlot && index < 41) || !protectedSlot.test(index)) continue;
            if (PlayerSlots.socket(index)) {
                if (HandyView.socketHit(candidate, stack, type)) return true;
                continue;
            }
            if (type == ClickType.QUICK_MOVE) {
                if (!policy.block(rules,index,candidate,type,button,stack,remote) &&
                    policy.accepts(index, candidate.getStack(), stack, rules)) continue;
            } else if (!policy.block(rules, index, candidate, type, button, stack, remote)) continue;
            if (Transfer.hits(menu, source, index, candidate, stack, type)) {
                Audit.log(type+" #"+source+" → #"+index+" · "+
                    (perSlot?"扩展槽":"槽位守卫未加载")+" · "+menu.getClass().getName(),false);
                return true;
            }
        }
        return false;
    }
}
