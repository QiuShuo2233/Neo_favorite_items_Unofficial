package mycraft.yuyears.neofavoriteitems.bootstrap;

import java.util.*;

/** One registration per target. Optional mod classes are never linked at startup. */
final class HookRegistry {
    private static final Map<String, HookAdapter> targets = new LinkedHashMap<>();

    private static void add(String target, int expected, HookAdapter.Patch patch, String... flags) {
        HookAdapter hook = new HookAdapter(target, expected, patch, flags);
        if (targets.put(target, hook) != null) throw new IllegalStateException(target);
    }

    static {
        add("net.minecraft.entity.item.EntityItem", 1, (m,t) -> CoreHooks.ground(m));
        add("net.minecraft.entity.player.InventoryPlayer", 10, (m,t) -> CoreHooks.inventory(m));
        add("net.minecraft.inventory.Container", 2, (m,t) -> CoreHooks.merge(m) || CoreHooks.collect(m), "nfi15$merge");
        add("net.minecraft.inventory.Slot", 4, CoreHooks::slot, "nfi20$slot");
        add("net.minecraftforge.items.SlotItemHandler", 2, (m,t) -> CoreHooks.slotProbe(m));
        add("net.minecraft.item.ItemArmor", 1, (m,t) -> CoreHooks.armor(m));
        add("net.minecraft.item.ItemElytra", 1, (m,t) -> CoreHooks.armor(m));
        add("baubles.common.container.ContainerPlayerExpanded", 1, (m,t) -> CoreHooks.equipTransfer(m), "nfi18$equip");
        add("baubles.common.items.ItemRing", 1, (m,t) -> CoreHooks.equipConsumer(m));
        add("slimeknights.mantle.inventory.BaseContainer", 2, (m,t) -> CoreHooks.splitMerge(m), "nfi18$splitMerge");

        add("net.minecraft.client.multiplayer.PlayerControllerMP", 2, CoreHooks::controller);
        add("net.minecraft.client.gui.inventory.GuiContainerCreative", 1, CoreHooks::gui);
        add("net.minecraft.network.NetHandlerPlayServer", 4, CoreHooks::packets);
        add("net.minecraftforge.items.wrapper.InvWrapper", 3, StorageHooks::wrapper);
        add("mezz.jei.transfer.BasicRecipeTransferHandler", 1, RecipeHooks::client);
        add("mezz.jei.transfer.PlayerRecipeTransferHandler", 1, RecipeHooks::client);
        add("ae2.container.me.items.ContainerCraftingTerm", 1, RecipeHooks::terminal);
        add("ae2.integration.modules.hei.CraftingRecipeTransferHandler", 2, RecipeHooks::terminal);
        add("ae2.core.network.serverbound.FillCraftingGridFromRecipePacket", 3, RecipeHooks::terminal);
        add("ae2.integration.modules.hei.StandardRecipeTransferHandler", 2, (m,t)->RecipeHooks.availability(m,t)||RecipeHooks.partial(m));
        add("ae2.integration.modules.itemlists.transfer.RecipeTransferSources", 1, RecipeHooks::playerSource);
        add("mezz.jei.transfer.BasicRecipeTransferHandlerServer", 1, RecipeHooks::server);
        add("ae2.util.inv.PlayerInternalInventory", 1, StorageHooks::playerView);
        add("ae2.api.inventories.InternalInventory", 2, StorageHooks::wrapper);
        add("ae2.container.AEBaseContainer", 2, (m,t) -> StorageHooks.supergiant(m), "nfi151$region", "nfi152$destinations");
        add("ae2.client.gui.AEBaseGui", 1, CoreHooks::gui);
        add("appeng.container.AEBaseContainer", 1, StorageHooks::uel, "nfi151$region");
        add("appeng.client.gui.AEBaseGui", 1, CoreHooks::gui);
        add("net.blay09.mods.farmingforblockheads.container.ContainerMarket", 1, StorageHooks::market);
        add("forestry.storage.PickupHandlerStorage", 1, (m,t) -> StorageHooks.forestry(m));
        add("fi.dy.masa.enderutilities.inventory.container.base.ContainerEnderUtilities", 1,
            (m,t) -> StorageHooks.euMerge(m), "nfi151$merge");
        add("fi.dy.masa.enderutilities.item.ItemHandyBag", 1, StorageHooks::bag, "nfi151$handy");
        add("fi.dy.masa.enderutilities.gui.client.base.GuiEnderUtilities", 1, CoreHooks::gui);

        String bogo = "com.cleanroommc.bogosorter.";
        add(bogo + "ShortcutHandler", 3, (m,t) -> BogoHooks.shortcut(m));
        add(bogo + "common.HotbarSwap", 1, (m,t) -> BogoHooks.extraHud(m));
        add(bogo + "common.network.NetworkHandler", 1, BogoHooks::network);
        add(bogo + "common.network.CHotbarSwap", 1, BogoHooks::bogoHotbarSwap);
        add(bogo + "common.refill.RefillHandler", 1, BogoHooks::bogo);
        add(bogo + "common.sort.SortHandler", 1, BogoHooks::bogo);

        add("yalter.mousetweaks.Main", 2, SorterHooks::mouse);
        add("vazkii.quark.base.handler.SortingHandler", 1, (m,t) -> SorterHooks.quarkRange(m));
        add("vazkii.quark.base.handler.DropoffHandler$Dropoff", 1, SorterHooks::quarkDropoff);
        add("vazkii.quark.management.feature.FToSwitchItems", 1, (m,t) -> SorterHooks.quarkSwap(m,true));
        add("vazkii.quark.base.network.message.MessageChangeHotbar", 1, (m,t) -> SorterHooks.quarkSwap(m,false));
        add("invtweaks.InvTweaksHandlerSorting", 1, SorterHooks::sort);
        add("invtweaks.container.DirectContainerManager", 3, SorterHooks::invTweaks);
        add("invtweaks.container.MirroredContainerManager", 3, SorterHooks::invTweaks);
    }

    static HookAdapter get(String target) { return targets.get(target); }
    static Collection<HookAdapter> all() { return Collections.unmodifiableCollection(targets.values()); }
}
