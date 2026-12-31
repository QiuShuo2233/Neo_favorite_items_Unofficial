package mycraft.yuyears.neofavoriteitems.legacy;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * Per-slot guard for the vanilla Slot API, matching Nova's SlotMixin behavior.
 * The click guards still handle the clicked source slot; this class lets vanilla
 * quick-move skip a locked destination instead of cancelling the whole click.
 */
public final class SlotGuard {
    private static final boolean INSTALLED = hasField();
    private static final ThreadLocal<Boolean> INSIDE = new ThreadLocal<Boolean>();

    private SlotGuard() {}

    private static boolean hasField() {
        try {
            Slot.class.getDeclaredField("nfi20$slot");
            return true;
        } catch (ReflectiveOperationException | RuntimeException missing) {
            return false;
        }
    }

    public static boolean installed() {
        return INSTALLED;
    }

    public static boolean isItemValid(Slot slot, ItemStack stack) {
        return blocked(slot, null, stack);
    }

    public static boolean canTake(Slot slot, EntityPlayer player) {
        return blocked(slot, player, null);
    }

    public static boolean decrStackSize(Slot slot, int count) {
        return blocked(slot, null, null);
    }

    public static boolean putStack(Slot slot, ItemStack stack) {
        return blocked(slot, null, stack);
    }

    private static boolean blocked(Slot slot, EntityPlayer expected, ItemStack incoming) {
        // Policy.block may call Slot.isItemValid (for cursor merging). Do not
        // re-enter this guard for that validity probe; let the real slot answer.
        if (InventoryOperation.idle() || Boolean.TRUE.equals(INSIDE.get())) return false;
        INSIDE.set(Boolean.TRUE);
        try {
            InventoryPlayer inventory = PlayerSlots.backing(slot);
            if(inventory==null){
                if(!(slot instanceof net.minecraftforge.items.SlotItemHandler)&&!AccessorySlots.custom())return false;
                EntityPlayer actor=InventoryOperation.clickPlayer();
                if(actor==null || (expected!=null&&actor!=expected))return false;
                ClickType bulk=InventoryOperation.type(actor.inventory);
                if(bulk!=ClickType.QUICK_MOVE&&bulk!=ClickType.PICKUP_ALL)return false;
                int id=PlayerSlots.resolve(slot,actor.inventory);
                if(!AccessorySlots.accessory(id))return false;
                if(bulk==ClickType.QUICK_MOVE&&incoming!=null&&!incoming.isEmpty())
                    return InventoryHooks.skip(slot,incoming);
                return EndpointPolicy.denied(actor,id,bulk==ClickType.QUICK_MOVE?Policy.Action.SHIFT:Policy.Action.DOUBLE);
            }
            if (inventory.player == null || inventory.player.world == null) return false;
            if (expected != null && inventory.player != expected) return false;
            int index = PlayerSlots.resolve(slot, inventory);
            if (index < 0 || index >= 41) return false;
            // Only guard the current player's real bulk click. Server inventory changes,
            // sorting operations, sync packets and other players are outside this scope.
            ClickType type = InventoryOperation.type(inventory);
            if (type != ClickType.QUICK_MOVE && type != ClickType.PICKUP_ALL) return false;
            Policy policy = InventoryHooks.policy(inventory, index);
            if (policy == null) return false;
            if (type == ClickType.QUICK_MOVE && incoming != null && !incoming.isEmpty())
                return InventoryHooks.skip(slot, incoming);
            int button = InventoryOperation.button(inventory);
            boolean remote = policy == Policy.client ? Nfi.online() : serverRemote(inventory);
            NeoFavoriteItemsConfig rules = policy == Policy.client ? Nfi.rules() : Rules.local();
            return policy.block(rules, index, slot, type, button,
                inventory.getItemStack(), remote);
        } finally {
            INSIDE.remove();
        }
    }

    private static boolean serverRemote(InventoryPlayer inventory) {
        if (!(inventory.player instanceof EntityPlayerMP)) return false;
        ServerLocks locks = ServerLocks.state(((EntityPlayerMP)inventory.player).connection);
        return locks != null && locks.remote;
    }
}
