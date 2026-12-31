package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.wrapper.InvWrapper;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

/** Keep the original click while a container delegates to nested inventory handlers. */
public final class InventoryOperation {
    private static final ThreadLocal<InventoryOperation> CURRENT = new ThreadLocal<>();
    private final InventoryPlayer inventory;
    private final ClickType type;
    private final int source, button;

    private InventoryOperation(EntityPlayer player, Container menu, int id, int button, ClickType type) {
        this.inventory = player.inventory;
        this.type = type;
        this.button = button;
        this.source = id < 0 || id >= menu.inventorySlots.size() ? -1 :
            PlayerSlots.resolve(menu.getSlot(id), inventory);
    }

    private InventoryOperation(InventoryPlayer inv, int slot) {
        inventory = inv;
        source = slot;
        type = null;
        button = -1;
    }

    static ItemStack sorted(net.minecraftforge.items.IItemHandler handler, int slot,
                            java.util.function.Supplier<ItemStack> operation) {
        net.minecraftforge.items.SlotItemHandler view = new net.minecraftforge.items.SlotItemHandler(handler, slot, 0, 0);
        InventoryPlayer inv = PlayerSlots.backing(view);
        if (inv == null) return operation.get();
        int index = PlayerSlots.resolve(view, inv);
        if (index < 0) return operation.get();
        InventoryOperation previous = CURRENT.get();
        CURRENT.set(new InventoryOperation(inv, index));
        try {
            return operation.get();
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    public static ItemStack click(Container menu, int id, int button, ClickType type, EntityPlayer player) {
        InventoryOperation previous = CURRENT.get();
        InventoryOperation current = new InventoryOperation(player, menu, id, button, type);
        FavoriteMove move = previous == null ? FavoriteMove.before(player, type) : null;
        CURRENT.set(current);
        ItemStack result;
        try {
            result = menu.slotClick(id, button, type, player);
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
        if (move != null) move.after(player);
        if(player instanceof EntityPlayerMP && player.capabilities.isCreativeMode && menu==player.inventoryContainer
            && (type==ClickType.SWAP || type==ClickType.THROW))
            ServerLocks.syncCreative((EntityPlayerMP)player,current.source,button,type);
        return result;
    }

    // Only the endpoints already checked by the click guards inherit permission.
    // Other players and unrelated slots still use their own automation policy.
    static EntityPlayer clickPlayer(){
        InventoryOperation op=CURRENT.get();
        return op!=null && op.type!=null ? op.inventory.player : null;
    }

    static boolean idle() { return CURRENT.get() == null; }

    static boolean active(InventoryPlayer inv) {
        InventoryOperation op = CURRENT.get();
        return op != null && op.inventory == inv;
    }

    static ClickType type(InventoryPlayer inv) {
        InventoryOperation op = CURRENT.get();
        return op != null && op.inventory == inv ? op.type : null;
    }

    static int button(InventoryPlayer inv) {
        InventoryOperation op = CURRENT.get();
        return op != null && op.inventory == inv ? op.button : -1;
    }

    static Policy.Action action(InventoryPlayer inv, int index) {
        InventoryOperation op = CURRENT.get();
        if (op == null || op.inventory != inv) return null;
        if (op.type == null) return index == op.source ? SORT : null;
        if (op.type == ClickType.QUICK_MOVE) return SHIFT;
        if (op.type == ClickType.PICKUP_ALL) return DOUBLE;
        if (op.type == ClickType.QUICK_CRAFT) return DRAG;
        if (op.type == ClickType.SWAP && index == op.button) return SWAP;
        if (op.source != index) return null;
        switch (op.type) {
            case SWAP: return SWAP;
            case THROW: return op.button == 1 ? THROW : DROP;
            case PICKUP: return op.button == 1 ? RIGHT : LEFT;
            default: return null;
        }
    }

    public interface PlayerView {
        InventoryPlayer nfi152$owner();
        boolean nfiRecipeView();
        void nfiRecipeView(boolean recipe);
    }

    static InventoryPlayer owner(Object wrapper) {
        if (wrapper instanceof PlayerView) return ((PlayerView)wrapper).nfi152$owner();
        if (wrapper instanceof InvWrapper) {
            Object inv = ((InvWrapper)wrapper).getInv();
            if (inv instanceof InventoryPlayer) return (InventoryPlayer)inv;
        }
        return null;
    }

    static boolean blockExtract(InventoryPlayer inv, int index, Policy policy) {
        Policy.Action action = action(inv, index);
        if (action == null) return policy.tier > 0 && !policy.allow(index, EXTRACT);
        if (action == SORT || action == SHIFT || action == DOUBLE || action == DRAG)
            return EndpointPolicy.denied(inv.player,index,policy,action);
        return false;
    }

    static boolean blockInsert(InventoryPlayer inv, int index, ItemStack stack, Policy policy) {
        Policy.Action action = action(inv, index);
        if (action == null) return !InventoryHooks.accepts(inv, index, stack, true);
        if (action == SHIFT)
            return EndpointPolicy.denied(inv.player,index,policy,SHIFT) || !InventoryHooks.accepts(inv, index, stack, false);
        if (action == SORT || action == DRAG || action == DOUBLE) return EndpointPolicy.denied(inv.player,index,policy,action);
        return false;
    }

    static boolean blockWrite(InventoryPlayer inv, int index, ItemStack next) {
        Policy policy = InventoryHooks.policy(inv, index);
        if (policy == null || next == null) return false;
        // Authoritative server packets also update client wrappers.
        if (policy == Policy.client && action(inv, index) == null) return false;
        ItemStack old = inv.getStackInSlot(index);
        if (old == next || ItemStack.areItemStacksEqual(old, next)) return false;
        boolean same = !old.isEmpty() && !next.isEmpty() &&
            net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(old, next);
        boolean removing = !old.isEmpty() && (!same || next.getCount() < old.getCount());
        boolean adding = !next.isEmpty() && (!same || next.getCount() > old.getCount());
        return removing && blockExtract(inv, index, policy) || adding && blockInsert(inv, index, next, policy);
    }
}