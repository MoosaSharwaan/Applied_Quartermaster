package io.github.moosasharwaan.appliedquartermaster.tablet;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import io.github.moosasharwaan.appliedquartermaster.network.TerminalViewPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Future;

/** The tablet's Wireless Terminal page on the server: what the network stores, taking, storing and crafting. */
public final class TerminalService {

    /** Crafting CPUs shown on the page. */
    public static final int MAX_CPUS = 4;

    private TerminalService() {
    }

    public static TerminalViewPayload build(int containerId, IGrid grid, Component message, boolean bad) {
        var storage = grid.getStorageService().getCachedInventory();
        var crafting = grid.getCraftingService();
        var craftable = new HashSet<AEKey>(crafting.getCraftables(key -> key instanceof AEItemKey));
        record Found(AEItemKey key, long amount) {
        }
        var found = new ArrayList<Found>();
        for (var entry : storage) {
            if (entry.getKey() instanceof AEItemKey item && entry.getLongValue() > 0) {
                found.add(new Found(item, entry.getLongValue()));
            }
        }
        var stored = new HashSet<AEKey>();
        for (var f : found) {
            stored.add(f.key());
        }
        for (var key : craftable) {
            if (!stored.contains(key) && key instanceof AEItemKey item) {
                found.add(new Found(item, 0));
            }
        }
        int types = found.size();
        // Most first; ties in registry order (cheap: no strings).
        found.sort(Comparator.comparingLong(Found::amount).reversed()
                .thenComparingInt(f -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(f.key().getItem())));
        var entries = new ArrayList<TerminalViewPayload.Entry>();
        for (var f : found) {
            if (entries.size() >= TerminalViewPayload.MAX) {
                break;
            }
            entries.add(new TerminalViewPayload.Entry(f.key().toStack(), f.amount(), craftable.contains(f.key())));
        }
        var cpus = new ArrayList<TerminalViewPayload.Cpu>();
        int n = 0;
        for (var cpu : crafting.getCpus()) {
            if (cpus.size() >= MAX_CPUS) {
                break;
            }
            n++;
            Component name = cpu.getName() != null ? cpu.getName()
                    : Component.translatable("gui.appliedquartermaster.terminal.cpu", n);
            var status = cpu.getJobStatus();
            if (status == null) {
                cpus.add(new TerminalViewPayload.Cpu(name, ItemStack.EMPTY, Component.empty(), 0, 0, 0, 0));
                continue;
            }
            var what = status.crafting().what();
            var icon = what instanceof AEItemKey item ? item.toStack() : ItemStack.EMPTY;
            cpus.add(new TerminalViewPayload.Cpu(name, icon,
                    what.getDisplayName(), status.crafting().amount(), status.progress(),
                    Math.max(1, status.totalItems()), status.elapsedTimeNanos() / 1_000_000));
        }
        return new TerminalViewPayload(containerId, entries, types, cpus, message, bad);
    }

    /** Takes up to {@code count} (at most a stack) of an item into the inventory. Returns how many were taken. */
    public static int take(IGrid grid, ServerPlayer player, ItemStack wanted, int count) {
        var key = AEItemKey.of(wanted);
        if (key == null) {
            return 0;
        }
        int want = Math.min(count, key.getMaxStackSize());
        var source = IActionSource.ofPlayer(player);
        var inventory = grid.getStorageService().getInventory();
        long got = inventory.extract(key, want, Actionable.MODULATE, source);
        if (got <= 0) {
            return 0;
        }
        var stack = key.toStack((int) got);
        player.getInventory().add(stack);
        if (!stack.isEmpty()) {
            // No room for all of it: put the rest back.
            long back = inventory.insert(key, stack.getCount(), Actionable.MODULATE, source);
            if (back < stack.getCount()) {
                player.drop(stack.copyWithCount(stack.getCount() - (int) back), false);
            }
        }
        return (int) got - stack.getCount();
    }

    /** Stores a stack in ME storage. Returns what did not fit. */
    public static ItemStack store(IGrid grid, ServerPlayer player, ItemStack stack) {
        return ToolHoming.insert(grid, player, stack);
    }

    /** Starts working out how to craft {@code amount} of an item, or returns null when it has no pattern. */
    public static @Nullable Future<ICraftingPlan> plan(IGrid grid, ServerPlayer player, ItemStack wanted, long amount) {
        var key = AEItemKey.of(wanted);
        if (key == null || amount <= 0 || !grid.getCraftingService().isCraftable(key)) {
            return null;
        }
        // AE2 only looks at patterns when the requester names a node on the grid: use the grid's own.
        var node = grid.getPivot();
        ICraftingSimulationRequester requester = new ICraftingSimulationRequester() {
            @Override
            public IActionSource getActionSource() {
                return IActionSource.ofPlayer(player);
            }

            @Override
            public appeng.api.networking.IGridNode getGridNode() {
                return node;
            }
        };
        return grid.getCraftingService().beginCraftingCalculation(player.level(), requester, key, amount,
                CalculationStrategy.REPORT_MISSING_ITEMS);
    }

    /**
     * Starts a finished plan on any free CPU. Returns the message to show, and whether it is bad news.
     */
    public static Component submit(IGrid grid, ServerPlayer player, ICraftingPlan plan, boolean[] bad) {
        var output = plan.finalOutput();
        var what = output.what().getDisplayName();
        if (plan.simulation()) {
            bad[0] = true;
            var missing = Component.empty();
            int shown = 0;
            for (var entry : plan.missingItems()) {
                if (shown == 2) {
                    missing.append(", …");
                    break;
                }
                if (shown > 0) {
                    missing.append(", ");
                }
                missing.append(Component.literal(entry.getLongValue() + " ")).append(entry.getKey().getDisplayName());
                shown++;
            }
            return Component.translatable("gui.appliedquartermaster.terminal.missing", missing);
        }
        var result = grid.getCraftingService().submitJob(plan, null, null, false, IActionSource.ofPlayer(player));
        if (result.successful()) {
            bad[0] = false;
            return Component.translatable("gui.appliedquartermaster.terminal.crafting_started", output.amount(), what);
        }
        bad[0] = true;
        return Component.translatable("gui.appliedquartermaster.terminal.no_cpu");
    }
}
