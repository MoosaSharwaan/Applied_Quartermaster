package io.github.moosasharwaan.appliedquartermaster.tablet;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import io.github.moosasharwaan.appliedquartermaster.registry.ModItems;
import io.github.moosasharwaan.appliedquartermaster.storage.StorageBlockEntity;
import io.github.moosasharwaan.appliedquartermaster.storage.StorageKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Tools that know where they live. A tool taken from an ME Armory or ME Tool Rack with the tablet leaves a home
 * spot behind; storing it, returning it, or swapping it out puts it back there. Loadouts fill hotbar slots with
 * tools from the racks and other items from ME storage, and send whatever was in those slots home first.
 */
public final class ToolHoming {

    /** The racks loadouts and quick swap take tools from. */
    public static final StorageKind[] RACKS = {StorageKind.TOOLS, StorageKind.ARMORY};

    public record Spot(StorageBlockEntity be, int slot) {
        public ItemStack stack() {
            return be.getItem(slot);
        }
    }

    private ToolHoming() {
    }

    /** Every filled slot of the active racks, Tool Racks first. */
    public static List<Spot> rackTools(IGrid grid) {
        var list = new ArrayList<Spot>();
        for (var kind : RACKS) {
            for (var be : TabletNetwork.blocks(grid, kind)) {
                for (int i = 0; i < StorageKind.SLOTS; i++) {
                    if (!be.getItem(i).isEmpty()) {
                        list.add(new Spot(be, i));
                    }
                }
            }
        }
        return list;
    }

    /** Home spots whose tool is out ("with you"). */
    public static List<Spot> homes(IGrid grid) {
        var list = new ArrayList<Spot>();
        for (var kind : RACKS) {
            for (var be : TabletNetwork.blocks(grid, kind)) {
                for (int i = 0; i < StorageKind.SLOTS; i++) {
                    if (!be.getHome(i).isEmpty()) {
                        list.add(new Spot(be, i));
                    }
                }
            }
        }
        return list;
    }

    /** A rack slot holding exactly this item, or failing that the same tool (any wear). */
    public static Spot find(IGrid grid, ItemStack wanted) {
        Spot similar = null;
        for (var spot : rackTools(grid)) {
            if (ItemStack.matches(spot.stack(), wanted)) {
                return spot;
            }
            if (similar == null && StorageBlockEntity.isSameTool(spot.stack(), wanted)) {
                similar = spot;
            }
        }
        return similar;
    }

    /** Takes a tool off its rack and remembers the spot as its home. */
    public static ItemStack take(Spot spot) {
        return spot.be().takeKeepingHome(spot.slot());
    }

    /**
     * Sends an item home: into its home spot, else a free spot of a rack that takes it, else ME storage.
     * Returns what could not be put away.
     */
    public static ItemStack sendHome(IGrid grid, ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (stack.getCount() == 1) {
            for (var kind : StorageKind.values()) {
                for (var be : TabletNetwork.blocks(grid, kind)) {
                    int slot = be.homeSlotFor(stack);
                    if (slot >= 0) {
                        be.setItem(slot, stack.copy());
                        return ItemStack.EMPTY;
                    }
                }
            }
            for (var kind : RACKS) {
                if (!kind.accepts(stack)) {
                    continue;
                }
                for (var be : TabletNetwork.blocks(grid, kind)) {
                    int slot = be.firstUnreservedSlot();
                    if (slot >= 0) {
                        be.setItem(slot, stack.copy());
                        return ItemStack.EMPTY;
                    }
                }
            }
        }
        return insert(grid, player, stack);
    }

    /** Puts items into ME storage; returns what did not fit. */
    public static ItemStack insert(IGrid grid, ServerPlayer player, ItemStack stack) {
        var key = AEItemKey.of(stack);
        if (key == null) {
            return stack;
        }
        long inserted = grid.getStorageService().getInventory().insert(key, stack.getCount(), Actionable.MODULATE,
                IActionSource.ofPlayer(player));
        return stack.copyWithCount(stack.getCount() - (int) inserted);
    }

    /** Takes up to {@code count} of an item from ME storage. */
    public static ItemStack extract(IGrid grid, ServerPlayer player, ItemStack template, int count) {
        var key = AEItemKey.of(template);
        if (key == null || count <= 0) {
            return ItemStack.EMPTY;
        }
        long got = grid.getStorageService().getInventory().extract(key, count, Actionable.MODULATE, IActionSource.ofPlayer(player));
        return got <= 0 ? ItemStack.EMPTY : key.toStack((int) got);
    }

    private static boolean isTablet(ItemStack stack) {
        return stack.is(ModItems.ME_TABLET.get());
    }

    /**
     * Fills the hotbar from a loadout. Each slot the loadout names: if it already holds that item it is left alone;
     * otherwise the item is found (elsewhere in the inventory, on a rack, or in ME storage), what was in the slot is
     * sent home, and the item goes in. Returns how many slots could not be filled.
     */
    public static int equip(IGrid grid, ServerPlayer player, Loadout loadout) {
        var inventory = player.getInventory();
        int missing = 0;
        for (int i = 0; i < Loadout.HOTBAR; i++) {
            var wanted = loadout.slot(i);
            var current = inventory.getItem(i);
            if (wanted.isEmpty() || isTablet(current)) {
                continue;
            }
            if (wanted.getMaxStackSize() == 1 ? StorageBlockEntity.isSameTool(current, wanted)
                    : ItemStack.isSameItemSameComponents(current, wanted)) {
                // Top up stackables (torches, food) to the saved amount from ME storage.
                if (wanted.getMaxStackSize() > 1 && current.getCount() < wanted.getCount()) {
                    var more = extract(grid, player, wanted, wanted.getCount() - current.getCount());
                    current.grow(more.getCount());
                }
                continue;
            }
            var item = findItem(grid, player, wanted, i);
            if (item.isEmpty()) {
                missing++;
                continue;
            }
            inventory.setItem(i, item);
            if (!current.isEmpty()) {
                var rest = sendHome(grid, player, current);
                if (!rest.isEmpty() && !inventory.add(rest)) {
                    player.drop(rest, false);
                }
            }
        }
        inventory.setChanged();
        return missing;
    }

    /** Finds a loadout item: elsewhere in the inventory (not the hotbar), on a rack, or in ME storage. */
    private static ItemStack findItem(IGrid grid, ServerPlayer player, ItemStack wanted, int hotbarSlot) {
        var inventory = player.getInventory();
        boolean tool = wanted.getMaxStackSize() == 1;
        for (int j = Loadout.HOTBAR; j < 36; j++) {
            var other = inventory.getItem(j);
            if (tool ? StorageBlockEntity.isSameTool(other, wanted) : ItemStack.isSameItemSameComponents(other, wanted)) {
                return inventory.removeItem(j, tool ? 1 : wanted.getCount());
            }
        }
        if (tool) {
            var spot = find(grid, wanted);
            if (spot != null) {
                return take(spot);
            }
        }
        return extract(grid, player, wanted, tool ? 1 : wanted.getCount());
    }

    /** Puts every carried tool that has a home spot back in it. Returns how many went home. */
    public static int returnAll(IGrid grid, ServerPlayer player) {
        var homes = homes(grid);
        if (homes.isEmpty()) {
            return 0;
        }
        var inventory = player.getInventory();
        int returned = 0;
        for (int j = 0; j < inventory.getContainerSize(); j++) {
            var stack = inventory.getItem(j);
            if (stack.isEmpty() || stack.getCount() != 1 || isTablet(stack)) {
                continue;
            }
            for (var home : homes) {
                if (home.be().getItem(home.slot()).isEmpty()
                        && StorageBlockEntity.isSameTool(home.be().getHome(home.slot()), stack)) {
                    home.be().setItem(home.slot(), stack.copy());
                    inventory.setItem(j, ItemStack.EMPTY);
                    returned++;
                    break;
                }
            }
        }
        inventory.setChanged();
        return returned;
    }

    /**
     * Quick swap: puts a rack tool in the main hand. The held item goes home (or into the inventory); the tablet
     * itself is never swapped out. Returns false when nothing changed.
     */
    public static boolean swapIntoHand(IGrid grid, ServerPlayer player, ItemStack wanted) {
        var spot = find(grid, wanted);
        if (spot == null) {
            return false;
        }
        var inventory = player.getInventory();
        int hand = inventory.getSelectedSlot();
        var held = inventory.getItem(hand);
        int target = hand;
        if (isTablet(held)) {
            // Keep the tablet: use a free hotbar slot instead, and select it.
            target = -1;
            for (int i = 0; i < Loadout.HOTBAR; i++) {
                if (inventory.getItem(i).isEmpty()) {
                    target = i;
                    break;
                }
            }
            if (target < 0) {
                return false;
            }
            held = ItemStack.EMPTY;
        }
        var tool = take(spot);
        inventory.setItem(target, tool);
        if (!held.isEmpty()) {
            var rest = sendHome(grid, player, held);
            if (!rest.isEmpty() && !inventory.add(rest)) {
                player.drop(rest, false);
            }
        }
        if (target != hand) {
            inventory.setSelectedSlot(target);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(target));
        }
        inventory.setChanged();
        return true;
    }
}
