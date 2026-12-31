package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.IInventory;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.SlotMoveBehavior;

/** Move metadata only after a successful player-inventory change. Index 41 is the cursor. */
public final class FavoriteMove {
    private static final int CURSOR = 41;
    private static final Map<EntityPlayer, Mark> carried = Collections.synchronizedMap(new WeakHashMap<EntityPlayer, Mark>());
    private static final class Mark {
        final int yes, no;
        final String memory;
        final ItemStack item;
        Mark(Policy policy, int index, ItemStack item) {
            yes = policy.yes[index];
            no = policy.no[index];
            memory = policy.memory[index];
            this.item = item;
        }
        void apply(Policy policy, int index) {
            policy.yes[index] = yes;
            policy.no[index] = no;
            policy.memory[index] = memory;
        }
    }

    private final ServerLocks server;
    private final Policy policy;
    private final long original;
    private int pairFirst = -1, pairSecond = -1;
    private final ItemStack[] before = new ItemStack[CURSOR + 1];
    private final Mark[] marks = new Mark[CURSOR + 1];

    static FavoriteMove before(EntityPlayer player, ClickType click) {
        if (click != ClickType.PICKUP && click != ClickType.SWAP && click != ClickType.QUICK_MOVE) return null;
        if (Rules.local().slotBehavior.moveBehavior != SlotMoveBehavior.FOLLOW_ITEM) {
            carried.remove(player);
            return null;
        }
        ServerLocks state = null;
        long bits;
        if (player instanceof EntityPlayerMP) {
            state = ServerLocks.state(((EntityPlayerMP)player).connection);
            if (state == null) return null;
            bits = state.bits;
        } else {
            if (!player.world.isRemote || Batch.paired() || ClickGuard.active == null) return null;
            bits = ClickGuard.active.favorites.bits;
        }
        if (bits == 0 && !carried.containsKey(player)) return null;
        return new FavoriteMove(player, state, bits);
    }

    private FavoriteMove(EntityPlayer player, ServerLocks server, long bits) {
        this.server = server;
        this.policy = server == null ? Policy.client : server.policy;
        original = bits;
        for (int i = 0; i <= CURSOR; i++) {
            before[i] = stack(player, i).copy();
            if (i < CURSOR && (bits & (1L << i)) != 0 && !before[i].isEmpty())
                marks[i] = new Mark(policy, i, before[i]);
        }
        Mark cursor = carried.get(player);
        if (cursor != null && same(cursor.item, before[CURSOR])) marks[CURSOR] = cursor;
    }

    private static ItemStack stack(EntityPlayer player, int index) {
        InventoryPlayer inv = player.inventory;
        return index == CURSOR ? inv.getItemStack() : inv.getStackInSlot(index);
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemHandlerHelper.canItemStacksStack(a, b);
    }

    // A partial removal keeps the original mark. Never guess among duplicate stacks.
    private int destination(EntityPlayer player, int source) {
        if (source == pairFirst) return pairSecond;
        if (source == pairSecond) return pairFirst;
        ItemStack item = before[source];
        if (same(item, stack(player, source))) return source;
        int found = -1;
        for (int i = 0; i <= CURSOR; i++) {
            ItemStack now = stack(player, i);
            if (!same(item, now)) continue;
            int prior = same(item, before[i]) ? before[i].getCount() : 0;
            if (now.getCount() - prior != item.getCount()) continue;
            if (found >= 0) return -1;
            found = i;
        }
        return found;
    }

    public static void bogo(NetHandlerPlayServer handler, int first, int second) {
        swapped(handler.player.inventory, first, second);
    }

    public static void offhand(EntityPlayer player, int first) {
        swapped(player.inventory, first, 40);
    }

    // Called only after both writes of a native pair swap have completed.
    public static void swapped(IInventory target, int first, int second) {
        if (!(target instanceof InventoryPlayer) || first == second || first < 0 || second < 0 ||
            first >= CURSOR || second >= CURSOR) return;
        EntityPlayer player = ((InventoryPlayer)target).player;
        FavoriteMove move = before(player, ClickType.SWAP);
        if (move == null) return;
        move.pairFirst = first;
        move.pairSecond = second;
        move.before[first] = stack(player, second).copy();
        move.before[second] = stack(player, first).copy();
        for (int index : new int[]{first, second}) {
            ItemStack prior = move.before[index];
            move.marks[index] = (move.original & (1L << index)) != 0 && !prior.isEmpty()
                ? new Mark(move.policy, index, prior) : null;
        }
        move.after(player);
    }

    void after(EntityPlayer player) {
        long bits = original;
        Mark[] moved = new Mark[CURSOR + 1];
        boolean changed = false;
        for (int i = 0; i <= CURSOR; i++) {
            if (marks[i] == null) continue;
            int target = destination(player, i);
            if (target == i || target < 0) {
                if (i == CURSOR && target == i) moved[i] = marks[i];
                continue;
            }
            if (i < CURSOR) {
                bits &= ~(1L << i);
                policy.reset(i);
            }
            moved[target] = marks[i];
            changed = true;
        }
        if (moved[CURSOR] == null) carried.remove(player);
        else carried.put(player, moved[CURSOR]);
        if (!changed) return;
        for (int i = 0; i < CURSOR; i++) {
            if (moved[i] == null || (bits & (1L << i)) != 0) continue;
            moved[i].apply(policy, i);
            bits |= 1L << i;
        }
        policy.version++;
        if (server != null) {
            EntityPlayerMP mp = (EntityPlayerMP)player;
            server.bits = bits;
            server.revision++;
            Vault.write(Vault.server(mp.connection), bits, policy);
            Entry.network.sendTo(server, mp);
        } else {
            ClickGuard.active.applyMovedBits(bits);
            ClickGuard.active.favorites.save();
        }
    }
}