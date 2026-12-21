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
        this.inventory = player.field_71071_by;
        this.type = type;
        this.button = button;
        this.source = id < 0 || id >= menu.field_75151_b.size() ? -1 :
            PlayerSlots.resolve(menu.func_75139_a(id), inventory);
    }

    public static ItemStack click(Container menu, int id, int button, ClickType type, EntityPlayer player) {
        InventoryOperation previous = CURRENT.get();
        InventoryOperation current = new InventoryOperation(player, menu, id, button, type);
        FavoriteMove move = previous == null ? FavoriteMove.before(player, type) : null;
        CURRENT.set(current);
        ItemStack result;
        try {
            result = menu.func_184996_a(id, button, type, player);
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
        if (move != null) move.after(player);
        return result;
    }

    // Only the endpoints already checked by the click guards inherit permission.
    // Other players and unrelated slots still use their own automation policy.
    static Policy.Action action(InventoryPlayer inv, int index) {
        InventoryOperation op = CURRENT.get();
        if (op == null || op.inventory != inv) return null;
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

    public interface PlayerView { InventoryPlayer nfi152$owner(); }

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
        if (action == SHIFT || action == DOUBLE || action == DRAG)
            return !policy.allow(index, action);
        return false;
    }

    static boolean blockInsert(InventoryPlayer inv, int index, ItemStack stack, Policy policy) {
        Policy.Action action = action(inv, index);
        if (action == null) return !InventoryHooks.accepts(inv, index, stack, true);
        if (action == SHIFT)
            return !policy.allow(index, SHIFT) || !InventoryHooks.accepts(inv, index, stack, false);
        if (action == DRAG || action == DOUBLE) return !policy.allow(index, action);
        return false;
    }

    static boolean blockWrite(InventoryPlayer inv, int index, ItemStack next) {
        Policy policy = InventoryHooks.policy(inv, index);
        if (policy == null || next == null) return false;
        // Authoritative server packets also update client wrappers.
        if (policy == Policy.client && action(inv, index) == null) return false;
        ItemStack old = inv.func_70301_a(index);
        if (old == next || ItemStack.func_77989_b(old, next)) return false;
        boolean same = !old.func_190926_b() && !next.func_190926_b() &&
            net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(old, next);
        boolean removing = !old.func_190926_b() && (!same || next.func_190916_E() < old.func_190916_E());
        boolean adding = !next.func_190926_b() && (!same || next.func_190916_E() > old.func_190916_E());
        return removing && blockExtract(inv, index, policy) || adding && blockInsert(inv, index, next, policy);
    }
}