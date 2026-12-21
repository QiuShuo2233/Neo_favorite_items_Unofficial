package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.*;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

/** Optional integrations. No references to sorter classes in common descriptors. */
public final class SorterCompat {
    public static boolean hotbar(IInventory target, int a, int b) {
        if (!(target instanceof InventoryPlayer)) return false;
        InventoryPlayer inv = (InventoryPlayer)target;
        return disallowed(inv, a, SWAP) || disallowed(inv, b, SWAP);
    }

    public static boolean offhand(EntityPlayer player, int index) {
        return index < 0 || index >= 36 || disallowed(player.field_71071_by, index, OFF)
            || disallowed(player.field_71071_by, 40, OFF);
    }

    private static boolean disallowed(InventoryPlayer inv, int i, Policy.Action action) {
        Policy p = InventoryHooks.policy(inv, i);
        if (p == null) return false;
        boolean remote = p == Policy.client ? Nfi.online() :
            ServerLocks.state(((EntityPlayerMP)inv.field_70458_d).field_71135_a).remote;
        boolean protect = (p == Policy.client ? Nfi.rules() : Rules.local()).lockBehavior.preventSwap;
        return p.denies(i, action, protect, remote);
    }

    public static boolean dropoff(EntityPlayer player, ItemStack stack) {
        InventoryPlayer inv = player.field_71071_by;
        for (int i = 0; i < 36; i++) {
            if (inv.func_70301_a(i) != stack) continue;
            Policy p = InventoryHooks.policy(inv, i);
            return p != null && !p.allow(i, SHIFT);
        }
        return false;
    }

    // Quark reads, clears and rewrites a range. Keep a stable mapping for all passes.
    public static final class Range {
        public final IItemHandler handler;
        public final int start, end;
        Range(IItemHandler handler, int start, int end) {
            this.handler = handler;
            this.start = start;
            this.end = end;
        }
    }
    public static Range range(IItemHandler handler, int start, int end) {
        if (start < 0 || end > handler.getSlots() || start >= end) return new Range(handler, start, end);
        int[] map = new int[end - start];
        int count = 0;
        for (int i = start; i < end; i++) {
            Slot slot = new SlotItemHandler(handler, i, 0, 0);
            if (policy(slot) == null) map[count++] = i;
        }
        if (count == map.length) return new Range(handler, start, end);
        return new Range(new HandyView(handler, java.util.Arrays.copyOf(map, count)), 0, count);
    }

    private static Policy policy(Slot slot) {
        InventoryPlayer inv = PlayerSlots.backing(slot);
        if (inv == null) return null;
        return InventoryHooks.policy(inv, PlayerSlots.resolve(slot, inv));
    }

    private static boolean locked(Map<?,?> refs, Object section, int index) {
        Object slots = refs.get(section);
        if (!(slots instanceof List) || index < 0 || index >= ((List<?>)slots).size()) return false;
        Object slot = ((List<?>)slots).get(index);
        return slot instanceof Slot && policy((Slot)slot) != null;
    }

    public static boolean blockMove(Map<?,?> refs, Object from, int src, Object to, int dst) {
        return locked(refs, from, src) || locked(refs, to, dst);
    }

    // Query the manager's own emptiness view. Mirrored managers simulate moves locally.
    public static int nextEmpty(int first, Object manager, Map<?,?> refs, Object section) {
        if (first < 0 || !locked(refs, section, first)) return first;
        try {
            java.lang.reflect.Method empty = manager.getClass().getMethod("isSlotEmpty", section.getClass(), int.class);
            int size = ((List<?>)refs.get(section)).size();
            for (int i = first + 1; i < size; i++)
                if (!locked(refs, section, i) && Boolean.TRUE.equals(empty.invoke(manager, section, i))) return i;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Audit.log("Inventory Tweaks 空槽识别失败", true, e);
        }
        return -1;
    }

    public static void freeze(Object sorter) {
        try {
            Class<?> type = sorter.getClass();
            Field group = type.getDeclaredField("containerMgr");
            Field flags = type.getDeclaredField("frozenSlots");
            Field priorities = type.getDeclaredField("lockPriorities");
            group.setAccessible(true);
            flags.setAccessible(true);
            priorities.setAccessible(true);
            Object manager = group.get(sorter);
            if (manager == null || flags.get(sorter) == null || priorities.get(sorter) == null) return;
            List<?> slots = (List<?>)manager.getClass().getMethod("getSlots").invoke(manager);
            boolean[] frozen = ((boolean[])flags.get(sorter)).clone();
            int[] locks = ((int[])priorities.get(sorter)).clone();
            for (int i = 0; i < Math.min(slots.size(), Math.min(frozen.length, locks.length)); i++) {
                if (!(slots.get(i) instanceof Slot) || policy((Slot)slots.get(i)) == null) continue;
                frozen[i] = true;
                locks[i] = Integer.MAX_VALUE;
            }
            flags.set(sorter, frozen);
            priorities.set(sorter, locks);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Audit.log("Inventory Tweaks 整理适配失败", true, e);
        }
    }
}