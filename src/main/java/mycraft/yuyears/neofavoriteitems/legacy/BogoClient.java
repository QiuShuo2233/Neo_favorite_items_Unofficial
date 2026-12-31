package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.function.Consumer;
import mycraft.yuyears.neofavoriteitems.domain.InteractionRules;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.*;
import net.minecraftforge.fml.common.network.simpleimpl.*;

/** Scoped slot masks inspired by beipuo/Nova d4ebd19. Bogo owns its persistent lock state. */
public final class BogoClient {
    private static final String BASE = "com.cleanroommc.bogosorter.common.";
    private static final long INVENTORY = (1L << 36) - 1;
    private BogoClient() {}

    static boolean smart(Favorites favorites) {
        return !Policy.client.strict() && favorites.bagBits == 0;
    }

    public static void send(SimpleNetworkWrapper channel, IMessage packet) {
        Nfi n = ClickGuard.active;
        if (n == null || Batch.paired() || Nfi.bypassHeld() || !n.favorites.any()) {
            channel.sendToServer(packet);
            return;
        }
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player != null) dispatch(packet, player.openContainer, n.favorites, channel::sendToServer);
    }

    private static Object field(Object packet, String name) throws ReflectiveOperationException {
        Field field = packet.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(packet);
    }

    static void dispatch(IMessage packet, Container menu, Favorites favorites, Consumer<IMessage> send) {
        String type = packet.getClass().getSimpleName();
        if (!type.equals("CSort") && !type.equals("CShortcut") && !type.equals("CHotbarSwap")) {
            send.accept(packet);
            return;
        }
        IMessage apply = null;
        IMessage restore = null;
        try {
            if (type.equals("CHotbarSwap")) {
                if (!smart(favorites) || InteractionRules.pairTouches(favorites.bits,
                        (Integer)field(packet,"hotbarIndex"), (Integer)field(packet,"swapIndex"))) return;
            } else {
                boolean sort = type.equals("CSort");
                int id = (Integer)field(packet, sort ? "hover" : "slotNumber");
                if (menu == null || id < 0 || id >= menu.inventorySlots.size()) return;
                Slot slot = menu.getSlot(id);
                boolean chest = menu.getClass() == ContainerChest.class;
                boolean external = chest && slot.inventory == ((ContainerChest)menu).getLowerChestInventory();
                if (!(sort && external)) {
                    if (!smart(favorites)) return;
                    // Only native player groups and vanilla chest transfers have verified lock semantics.
                    int index = ClickGuard.localIndex(slot);
                    if (!external && (index < 0 || index >= 36 || slot.getSlotIndex() != index ||
                            !(slot.inventory instanceof net.minecraft.entity.player.InventoryPlayer))) return;
                    if (!sort) {
                        String op = ((Enum<?>)field(packet,"type")).name();
                        if (!chest || (!op.equals("MOVE_ALL") && !op.equals("MOVE_ALL_SAME")) ||
                                favorites.locked(index)) return;
                    }
                    long mask = favorites.bits & INVENTORY;
                    if (sort) {
                        for (int i = 0; i < 36; i++)
                            if (Policy.client.allow(i, Policy.Action.SORT)) mask &= ~(1L << i);
                    }
                    if (mask != 0) {
                        Object cap = Class.forName(BASE+"lock.SlotLock").getMethod("getClientCap").invoke(null);
                        long old = (Long)Class.forName(BASE+"lock.LockSlotCapability")
                            .getMethod("getLockedSlots").invoke(cap);
                        if ((old | mask) != old) {
                            Constructor<? extends IMessage> ctor = Class.forName(BASE+"network.UpdateSlotLock")
                                .asSubclass(IMessage.class).getConstructor(long.class);
                            apply = ctor.newInstance(old | mask);
                            restore = ctor.newInstance(old);
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            Audit.log("BogoSorter 单端槽位解析失败 " + type, true, failure);
            return;
        }
        if (apply == null) {
            send.accept(packet);
            return;
        }
        send.accept(apply);
        try {
            send.accept(packet);
        } finally {
            send.accept(restore);
        }
    }

    public static void draw(int x, int y, int index) {
        Nfi n = ClickGuard.active;
        if (n == null || !n.options.hud || index < 9 || index >= 36 || !n.favorites.locked(index)) return;
        try (Markers markers = new Markers()) {
            markers.lock(x, y, n.options.style, Nfi.bypassHeld());
        }
    }
}
