package io.github.moosasharwaan.appliedquartermaster.network;

import io.github.moosasharwaan.appliedquartermaster.AppliedQuartermaster;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Server to client: the tablet's Wireless Terminal page. The items stored on the network (most first, up to
 * {@link #MAX}), with their amounts and whether a pattern can craft them; items that are only craftable come
 * with an amount of 0. Also the crafting CPUs and the result of the last craft request.
 */
public record TerminalViewPayload(int containerId, List<Entry> entries, int types, List<Cpu> cpus, Component message,
                                  boolean messageBad) implements CustomPacketPayload {

    /** Most item types sent; the rest are left out (the count says how many there are). */
    public static final int MAX = 2000;

    public record Entry(ItemStack item, long amount, boolean craftable) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Entry::item,
                ByteBufCodecs.VAR_LONG, Entry::amount,
                ByteBufCodecs.BOOL, Entry::craftable,
                Entry::new);

        boolean same(Entry o) {
            return amount == o.amount && craftable == o.craftable && ItemStack.isSameItemSameComponents(item, o.item);
        }
    }

    /**
     * A crafting CPU. {@code job} is what it crafts (empty when idle; {@code jobName} names non-item jobs),
     * {@code progress} of {@code total} steps done, {@code elapsedMs} since it started.
     */
    public record Cpu(Component name, ItemStack job, Component jobName, long amount, long progress, long total, long elapsedMs) {
        static final StreamCodec<RegistryFriendlyByteBuf, Cpu> CODEC = new StreamCodec<>() {
            @Override
            public Cpu decode(RegistryFriendlyByteBuf buf) {
                return new Cpu(ComponentSerialization.STREAM_CODEC.decode(buf), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                        ComponentSerialization.STREAM_CODEC.decode(buf), buf.readVarLong(),
                        buf.readVarLong(), buf.readVarLong(), buf.readVarLong());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, Cpu cpu) {
                ComponentSerialization.STREAM_CODEC.encode(buf, cpu.name);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, cpu.job);
                ComponentSerialization.STREAM_CODEC.encode(buf, cpu.jobName);
                buf.writeVarLong(cpu.amount);
                buf.writeVarLong(cpu.progress);
                buf.writeVarLong(cpu.total);
                buf.writeVarLong(cpu.elapsedMs);
            }
        };

        public boolean busy() {
            return total > 0;
        }

        boolean same(Cpu o) {
            return name.equals(o.name) && jobName.equals(o.jobName) && amount == o.amount && progress == o.progress
                    && total == o.total && ItemStack.isSameItemSameComponents(job, o.job);
        }
    }

    public static final Type<TerminalViewPayload> TYPE = new Type<>(AppliedQuartermaster.id("terminal_view"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalViewPayload> STREAM_CODEC = StreamCodec.ofMember(
            TerminalViewPayload::write, TerminalViewPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(entries.size());
        for (var e : entries) {
            Entry.CODEC.encode(buf, e);
        }
        buf.writeVarInt(types);
        buf.writeVarInt(cpus.size());
        for (var c : cpus) {
            Cpu.CODEC.encode(buf, c);
        }
        ComponentSerialization.STREAM_CODEC.encode(buf, message);
        buf.writeBoolean(messageBad);
    }

    private static TerminalViewPayload read(RegistryFriendlyByteBuf buf) {
        int id = buf.readVarInt();
        int n = buf.readVarInt();
        var entries = new ArrayList<Entry>(n);
        for (int i = 0; i < n; i++) {
            entries.add(Entry.CODEC.decode(buf));
        }
        int types = buf.readVarInt();
        int c = buf.readVarInt();
        var cpus = new ArrayList<Cpu>(c);
        for (int i = 0; i < c; i++) {
            cpus.add(Cpu.CODEC.decode(buf));
        }
        return new TerminalViewPayload(id, entries, types, cpus, ComponentSerialization.STREAM_CODEC.decode(buf), buf.readBoolean());
    }

    public boolean sameAs(TerminalViewPayload o) {
        if (o == null || types != o.types || entries.size() != o.entries.size() || cpus.size() != o.cpus.size()
                || messageBad != o.messageBad || !Objects.equals(message, o.message)) {
            return false;
        }
        for (int i = 0; i < entries.size(); i++) {
            if (!entries.get(i).same(o.entries.get(i))) {
                return false;
            }
        }
        for (int i = 0; i < cpus.size(); i++) {
            if (!cpus.get(i).same(o.cpus.get(i))) {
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
