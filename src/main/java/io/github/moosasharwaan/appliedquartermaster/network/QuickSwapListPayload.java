package io.github.moosasharwaan.appliedquartermaster.network;

import io.github.moosasharwaan.appliedquartermaster.AppliedQuartermaster;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Server to client: what the Quick swap ring shows (tools on the racks, and the tablet's loadouts). */
public record QuickSwapListPayload(List<ItemStack> tools, List<String> loadouts) implements CustomPacketPayload {

    public static final Type<QuickSwapListPayload> TYPE = new Type<>(AppliedQuartermaster.id("quick_swap_list"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QuickSwapListPayload> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), QuickSwapListPayload::tools,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), QuickSwapListPayload::loadouts,
            QuickSwapListPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
