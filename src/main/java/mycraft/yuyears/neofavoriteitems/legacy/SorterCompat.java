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

    public static boolean blockPick(InventoryPlayer inv, int index) {
        if (index < 0 || index >= 36) return true;
        int target = inv.getBestHotbarSlot();
        return target != index && hotbar(inv, index, target);
    }

    public static boolean blockCreativePick(InventoryPlayer inv, ItemStack item) {
        int source = inv.getSlotFor(item);
        if (source >= 0) return source >= 9 && blockPick(inv, source);
        int target = inv.getBestHotbarSlot();
        if (disallowed(inv, target, SWAP)) return true;
        // Creative pick parks a displaced item in the first free slot.
        int parking = inv.getFirstEmptyStack();
        return parking >= 0 && !inv.getStackInSlot(target).isEmpty() && disallowed(inv, parking, SWAP);
    }

    public static boolean offhand(EntityPlayer player, int index) {
        return index < 0 || index >= 36 || disallowed(player.inventory, index, OFF)
            || disallowed(player.inventory, 40, OFF);
    }

    private static boolean disallowed(InventoryPlayer inv, int i, Policy.Action action) {
        Policy p = InventoryHooks.policy(inv, i);
        if (p == null) return false;
        boolean remote = p == Policy.client ? Nfi.online() :
            ServerLocks.state(((EntityPlayerMP)inv.player).connection).remote;
        boolean protect = (p == Policy.client ? Nfi.rules() : Rules.local()).lockBehavior.preventSwap;
        return p.denies(i, action, protect, remote);
    }

    public static boolean dropoff(EntityPlayer player, ItemStack stack) {
        InventoryPlayer inv = player.inventory;
        for (int i = 0; i < 36; i++) {
            if (inv.getStackInSlot(i) != stack) continue;
            Policy p = InventoryHooks.policy(inv, i);
            return EndpointPolicy.denied(player,i,p,SHIFT);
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
        boolean scoped = false;
        for (int i = start; i < end; i++) {
            Slot slot = new SlotItemHandler(handler, i, 0, 0);
            Policy policy = policy(slot);
            if (policy != null) {
                if (!policy.allow(PlayerSlots.resolve(slot, PlayerSlots.backing(slot)), SORT)) continue;
                scoped = true;
            }
            map[count++] = i;
        }
        if (count == map.length && !scoped) return new Range(handler, start, end);
        return new Range(new HandyView(handler, java.util.Arrays.copyOf(map, count)), 0, count);
    }

    private static Policy policy(Slot slot) {
        InventoryPlayer inv = PlayerSlots.backing(slot);
        if (inv == null) return null;
        return InventoryHooks.policy(inv, PlayerSlots.resolve(slot, inv));
    }

    // Inventory Tweaks executes real mouse clicks. Only include a favorite when
    // both the sort rule and the independent click/deposit rules permit them.
    private static boolean freezeSlot(Slot slot) {
        Policy policy = policy(slot);
        if (policy == null) return false;
        InventoryPlayer inv = PlayerSlots.backing(slot);
        int index = PlayerSlots.resolve(slot, inv);
        return !policy.allow(index, SORT) || !policy.allow(index, STACK) ||
            !policy.allow(index, LEFT) || !policy.allow(index, RIGHT) ||
            policy == Policy.client && Nfi.mandatory(LEFT);
    }

    private static boolean locked(Map<?,?> refs, Object section, int index) {
        Object slots = refs.get(section);
        if (!(slots instanceof List) || index < 0 || index >= ((List<?>)slots).size()) return false;
        Object slot = ((List<?>)slots).get(index);
        return slot instanceof Slot && freezeSlot((Slot)slot);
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
                if (!(slots.get(i) instanceof Slot) || !freezeSlot((Slot)slots.get(i))) continue;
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