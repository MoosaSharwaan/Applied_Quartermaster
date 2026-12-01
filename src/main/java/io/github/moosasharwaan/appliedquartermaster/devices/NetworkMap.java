package io.github.moosasharwaan.appliedquartermaster.devices;

import appeng.api.networking.IGrid;
import appeng.api.stacks.AEItemKey;
import io.github.moosasharwaan.appliedquartermaster.network.NetworkMapPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;

/**
 * Builds the Network app's Map: the network's blocks in the player's dimension, one entry per block position
 * (a cable bus with parts shows its first part, else its cable). Uses the device scan the Devices view already caches.
 */
public final class NetworkMap {

    /** At most this many blocks are sent; the rest (farthest from the middle) are left out and counted. */
    public static final int MAX_BLOCKS = 4000;

    private NetworkMap() {
    }

    public static NetworkMapPayload build(int containerId, IGrid grid, ServerPlayer player) {
        String dimension = player.level().dimension().identifier().toString();
        var byPos = new HashMap<Long, DeviceScanner.Device>();
        var cables = new HashMap<Long, Boolean>();
        for (var device : DeviceScanner.devices(grid)) {
            if (!dimension.equals(device.dimension()) || device.pos() == null) {
                continue;
            }
            long key = device.pos().asLong();
            boolean cable = isCable(device.kind());
            var existing = byPos.get(key);
            if (existing == null || (cables.get(key) && !cable)) {
                byPos.put(key, device);
                cables.put(key, cable);
            }
        }
        if (byPos.isEmpty()) {
            var p = player.blockPosition();
            return new NetworkMapPayload(containerId, p.getX(), p.getY(), p.getZ(), java.util.List.of(), java.util.List.of(),
                    java.util.List.of(), 0);
        }
        long sx = 0, sy = 0, sz = 0;
        for (var d : byPos.values()) {
            sx += d.pos().getX();
            sy += d.pos().getY();
            sz += d.pos().getZ();
        }
        int n = byPos.size();
        var origin = new BlockPos((int) (sx / n), (int) (sy / n), (int) (sz / n));
        var devices = new ArrayList<>(byPos.values());
        int hidden = 0;
        if (devices.size() > MAX_BLOCKS) {
            devices.sort(java.util.Comparator.comparingDouble(d -> d.pos().distSqr(origin)));
            hidden = devices.size() - MAX_BLOCKS;
            devices = new ArrayList<>(devices.subList(0, MAX_BLOCKS));
        }
        var iconIndex = new IdentityHashMap<AEItemKey, Integer>();
        var icons = new ArrayList<ItemStack>();
        var names = new ArrayList<String>();
        var blocks = new ArrayList<NetworkMapPayload.Block>(devices.size());
        for (var d : devices) {
            int index = iconIndex.computeIfAbsent(d.kind(), k -> {
                icons.add(k.toStack());
                names.add(d.name());
                return icons.size() - 1;
            });
            blocks.add(new NetworkMapPayload.Block(d.pos().getX() - origin.getX(), d.pos().getY() - origin.getY(),
                    d.pos().getZ() - origin.getZ(), index, DeviceScanner.state(d.node()), cables.get(d.pos().asLong())));
        }
        return new NetworkMapPayload(containerId, origin.getX(), origin.getY(), origin.getZ(), icons, names, blocks, hidden);
    }

    private static boolean isCable(AEItemKey kind) {
        String path = kind.getId().getPath();
        return path.endsWith("_cable") || path.contains("cable_");
    }

    /** The device at a block position, for the Map's Locate. */
    public static DeviceScanner.Device at(IGrid grid, ServerPlayer player, BlockPos pos) {
        String dimension = player.level().dimension().identifier().toString();
        DeviceScanner.Device found = null;
        for (var device : DeviceScanner.devices(grid)) {
            if (pos.equals(device.pos()) && dimension.equals(device.dimension())) {
                if (found == null || isCable(found.kind())) {
                    found = device;
                }
            }
        }
        return found;
    }
}
