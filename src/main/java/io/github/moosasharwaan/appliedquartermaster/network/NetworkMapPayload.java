package io.github.moosasharwaan.appliedquartermaster.network;

import io.github.moosasharwaan.appliedquartermaster.AppliedQuartermaster;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: the Network app's Map view. Every block of the network in the player's dimension, as positions
 * relative to {@code origin}, with an index into {@code icons} (the item each block is drawn with) and its state.
 */
public record NetworkMapPayload(int containerId, int originX, int originY, int originZ, List<ItemStack> icons,
                                List<String> names, List<Block> blocks, int hidden) implements CustomPacketPayload {

    /** One block: offset from the origin, icon index, device state ({@link DevicesViewPayload#ACTIVE} etc.), cable flag. */
    public record Block(int dx, int dy, int dz, int icon, int state, boolean cable) {
    }

    public static final Type<NetworkMapPayload> TYPE = new Type<>(AppliedQuartermaster.id("network_map"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NetworkMapPayload> STREAM_CODEC = StreamCodec.ofMember(
            NetworkMapPayload::write, NetworkMapPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(originX);
        buf.writeVarInt(originY);
        buf.writeVarInt(originZ);
        buf.writeVarInt(icons.size());
        for (int i = 0; i < icons.size(); i++) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, icons.get(i));
            buf.writeUtf(names.get(i), 128);
        }
        buf.writeVarInt(blocks.size());
        for (var b : blocks) {
            buf.writeVarInt(b.dx());
            buf.writeVarInt(b.dy());
            buf.writeVarInt(b.dz());
            buf.writeVarInt(b.icon());
            buf.writeByte(b.state() | (b.cable() ? 0x80 : 0));
        }
        buf.writeVarInt(hidden);
    }

    private static NetworkMapPayload read(RegistryFriendlyByteBuf buf) {
        int id = buf.readVarInt();
        int ox = buf.readVarInt();
        int oy = buf.readVarInt();
        int oz = buf.readVarInt();
        int n = buf.readVarInt();
        var icons = new ArrayList<ItemStack>(n);
        var names = new ArrayList<String>(n);
        for (int i = 0; i < n; i++) {
            icons.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
            names.add(buf.readUtf(128));
        }
        int m = buf.readVarInt();
        var blocks = new ArrayList<Block>(m);
        for (int i = 0; i < m; i++) {
            int dx = buf.readVarInt();
            int dy = buf.readVarInt();
            int dz = buf.readVarInt();
            int icon = buf.readVarInt();
            int flags = buf.readByte() & 0xFF;
            blocks.add(new Block(dx, dy, dz, icon, flags & 0x7F, (flags & 0x80) != 0));
        }
        return new NetworkMapPayload(id, ox, oy, oz, icons, names, blocks, buf.readVarInt());
    }

    /** Same content (so nothing needs sending). */
    public boolean sameAs(NetworkMapPayload o) {
        return o != null && o.originX == originX && o.originY == originY && o.originZ == originZ
                && o.names.equals(names) && o.blocks.equals(blocks) && o.hidden == hidden;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
