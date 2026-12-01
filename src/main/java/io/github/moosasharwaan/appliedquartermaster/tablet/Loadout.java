package io.github.moosasharwaan.appliedquartermaster.tablet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.moosasharwaan.appliedquartermaster.registry.ModComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A saved hotbar: a name and what each of the 9 hotbar slots should hold (empty = leave that slot alone).
 * Loadouts are stored on the tablet.
 */
public record Loadout(String name, List<ItemStack> slots) {

    public static final int MAX = 6;
    public static final int HOTBAR = 9;

    public static final Codec<Loadout> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(Loadout::name),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("slots").forGetter(Loadout::slots)).apply(i, Loadout::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Loadout> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Loadout::name,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), Loadout::slots,
            Loadout::new);

    public static final Codec<List<Loadout>> LIST_CODEC = CODEC.listOf();
    public static final StreamCodec<RegistryFriendlyByteBuf, List<Loadout>> LIST_STREAM_CODEC =
            STREAM_CODEC.apply(ByteBufCodecs.list());

    public ItemStack slot(int i) {
        return i < slots.size() ? slots.get(i) : ItemStack.EMPTY;
    }

    /** "1-5" or "1-3, 9": the hotbar keys this loadout fills. */
    public String keys() {
        var sb = new StringBuilder();
        int i = 0;
        while (i < HOTBAR) {
            if (slot(i).isEmpty()) {
                i++;
                continue;
            }
            int j = i;
            while (j + 1 < HOTBAR && !slot(j + 1).isEmpty()) {
                j++;
            }
            if (!sb.isEmpty()) {
                sb.append(", ");
            }
            sb.append(i + 1);
            if (j > i) {
                sb.append('–').append(j + 1);
            }
            i = j + 1;
        }
        return sb.toString();
    }

    public static List<Loadout> read(ItemStack tablet) {
        return tablet.getOrDefault(ModComponents.TABLET_LOADOUTS, List.of());
    }

    public static void write(ItemStack tablet, List<Loadout> loadouts) {
        if (loadouts.isEmpty()) {
            tablet.remove(ModComponents.TABLET_LOADOUTS);
        } else {
            tablet.set(ModComponents.TABLET_LOADOUTS, List.copyOf(loadouts));
        }
    }

    /** A loadout of the player's hotbar as it is now (the tablet itself is left out). */
    public static Loadout ofHotbar(String name, net.minecraft.world.entity.player.Player player) {
        var list = new ArrayList<ItemStack>();
        for (int i = 0; i < HOTBAR; i++) {
            var stack = player.getInventory().getItem(i);
            list.add(stack.is(io.github.moosasharwaan.appliedquartermaster.registry.ModItems.ME_TABLET.get())
                    ? ItemStack.EMPTY : stack.copy());
        }
        return new Loadout(name, list);
    }
}
