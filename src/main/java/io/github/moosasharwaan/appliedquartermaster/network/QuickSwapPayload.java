package io.github.moosasharwaan.appliedquartermaster.network;

import io.github.moosasharwaan.appliedquartermaster.AppliedQuartermaster;
import io.github.moosasharwaan.appliedquartermaster.tablet.Loadout;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletNetwork;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletSlots;
import io.github.moosasharwaan.appliedquartermaster.tablet.ToolHoming;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;

/**
 * Client to server, from the Quick swap key: {@link #LIST} asks for the tools on the racks (answered with
 * {@link QuickSwapListPayload}), {@link #TAKE} puts one in the main hand, {@link #EQUIP} equips a loadout.
 */
public record QuickSwapPayload(int action, int index, ItemStack stack) implements CustomPacketPayload {

    public static final int LIST = 0;
    public static final int TAKE = 1;
    public static final int EQUIP = 2;
    /** How many tools the ring shows at most. */
    public static final int MAX_TOOLS = 12;

    public static final Type<QuickSwapPayload> TYPE = new Type<>(AppliedQuartermaster.id("quick_swap"));

    public static final StreamCodec<RegistryFriendlyByteBuf, QuickSwapPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, QuickSwapPayload::action,
            ByteBufCodecs.VAR_INT, QuickSwapPayload::index,
            ItemStack.OPTIONAL_STREAM_CODEC, QuickSwapPayload::stack,
            QuickSwapPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(QuickSwapPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        int slot = TabletSlots.find(player);
        if (slot == Integer.MIN_VALUE) {
            player.sendOverlayMessage(Component.translatable("gui.appliedquartermaster.tablet.not_carried"));
            return;
        }
        var tablet = TabletSlots.get(player, slot);
        var network = TabletNetwork.find(player, tablet);
        if (network.grid() == null) {
            player.sendOverlayMessage(Component.translatable(switch (network.status()) {
                case TabletNetwork.NO_TERMINAL -> "gui.appliedquartermaster.tablet.no_terminal";
                case TabletNetwork.NOT_LINKED -> "gui.appliedquartermaster.tablet.not_linked";
                default -> "gui.appliedquartermaster.tablet.out_of_range";
            }));
            return;
        }
        var grid = network.grid();
        switch (payload.action()) {
            case LIST -> {
                var tools = new ArrayList<ItemStack>();
                for (var spot : ToolHoming.rackTools(grid)) {
                    if (tools.size() >= MAX_TOOLS) {
                        break;
                    }
                    tools.add(spot.stack().copy());
                }
                var names = new ArrayList<String>();
                for (var loadout : Loadout.read(tablet)) {
                    names.add(loadout.name());
                }
                PacketDistributor.sendToPlayer(player, new QuickSwapListPayload(tools, names));
            }
            case TAKE -> {
                if (!ToolHoming.swapIntoHand(grid, player, payload.stack())) {
                    player.sendOverlayMessage(Component.translatable("gui.appliedquartermaster.quick_swap.failed"));
                }
            }
            case EQUIP -> {
                var loadouts = Loadout.read(tablet);
                if (payload.index() >= 0 && payload.index() < loadouts.size()) {
                    var loadout = loadouts.get(payload.index());
                    int missing = ToolHoming.equip(grid, player, loadout);
                    player.sendOverlayMessage(missing == 0
                            ? Component.translatable("gui.appliedquartermaster.tools.equipped", loadout.name())
                            : Component.translatable("gui.appliedquartermaster.tools.equipped_missing", loadout.name(), missing));
                }
            }
            default -> {
            }
        }
    }
}
