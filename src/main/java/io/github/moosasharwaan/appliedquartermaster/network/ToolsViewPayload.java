package io.github.moosasharwaan.appliedquartermaster.network;

import io.github.moosasharwaan.appliedquartermaster.AppliedQuartermaster;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Server to client: the Tools app's Loadouts view. {@code tools} are the tools on the network's Tool Racks and
 * Armories (the entry index is used to take one), {@code away} the tools that are out and have a home spot waiting.
 */
public record ToolsViewPayload(int containerId, List<ItemStack> tools, List<ItemStack> away) implements CustomPacketPayload {

    public static final Type<ToolsViewPayload> TYPE = new Type<>(AppliedQuartermaster.id("tools_view"));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> ITEMS =
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, ToolsViewPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ToolsViewPayload::containerId,
            ITEMS, ToolsViewPayload::tools,
            ITEMS, ToolsViewPayload::away,
            ToolsViewPayload::new);

    public boolean sameAs(ToolsViewPayload other) {
        return other != null && same(tools, other.tools) && same(away, other.away);
    }

    private static boolean same(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!ItemStack.matches(a.get(i), b.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
