package io.github.moosasharwaan.appliedquartermaster.tablet;

import io.github.moosasharwaan.appliedquartermaster.automation.FarmControllerBlockEntity;
import io.github.moosasharwaan.appliedquartermaster.automation.RedstonePlatePart;
import io.github.moosasharwaan.appliedquartermaster.devices.DeviceLocator;
import io.github.moosasharwaan.appliedquartermaster.devices.DeviceScanner;
import io.github.moosasharwaan.appliedquartermaster.network.AutomationViewPayload;
import io.github.moosasharwaan.appliedquartermaster.network.DevicesViewPayload;
import io.github.moosasharwaan.appliedquartermaster.network.NetworkStatsPayload;
import io.github.moosasharwaan.appliedquartermaster.network.TabletActionPayload;
import io.github.moosasharwaan.appliedquartermaster.network.TabletViewPayload;
import io.github.moosasharwaan.appliedquartermaster.registry.ModItems;
import io.github.moosasharwaan.appliedquartermaster.registry.ModMenus;
import io.github.moosasharwaan.appliedquartermaster.storage.StorageBlockEntity;
import io.github.moosasharwaan.appliedquartermaster.storage.StorageKind;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The tablet screen's menu. Pages: the home screen ({@link #PAGE_HOME}), Settings ({@link #PAGE_MODULES}), one page
 * per storage kind (Library, Armory, Tools, whose items live in blocks on the linked AE2 network and are sent to the
 * client with {@link TabletViewPayload}), Farms, and the Network app's Devices and Statistics views.
 * <p>
 * Buttons: {@code 0..3} open a module, {@code 100 + pin} pins an app, {@code 200 + page + 2} switches page.
 */
public class TabletMenu extends AbstractContainerMenu {

    /** The home screen with the app icons. */
    public static final int PAGE_HOME = -2;
    /** Settings: module slots, range upgrades and the battery. */
    public static final int PAGE_MODULES = -1;
    public static final int PAGE_AUTOMATION = StorageKind.values().length;
    public static final int PAGE_DEVICES = PAGE_AUTOMATION + 1;
    /** The Network app's Statistics view (not a separate app: it shares the Network icon and pin). */
    public static final int PAGE_STATS = PAGE_DEVICES + 1;
    /** The Network app's Map view (also part of the Network app). */
    public static final int PAGE_MAP = PAGE_STATS + 1;
    /** The Wireless Terminal app: the network's items in the tablet's own grid (AE2's screen is one click away). */
    public static final int PAGE_TERMINAL = PAGE_MAP + 1;

    public static final int BUTTON_OPEN = 0;
    public static final int BUTTON_PIN = 100;
    public static final int BUTTON_PAGE = 200;

    /** The menu button that switches to a page. */
    public static int pageButton(int page) {
        return BUTTON_PAGE + page + 2;
    }

    /** Default slot layout (the screen moves slots to fit the page). */
    public static final int MODULE_Y = 50;
    public static final int MODULE_X0 = 20;
    public static final int MODULE_STEP = 40;
    public static final int INVENTORY_Y = 104;

    private final Inventory playerInventory;
    private final int tabletSlot;
    private final SimpleContainer modules = new SimpleContainer(TabletModules.SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            onModulesChanged(this);
        }
    };
    private final SimpleContainer upgrades = new SimpleContainer(TabletModules.UPGRADE_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            onUpgradesChanged();
        }
    };
    private boolean loading;

    /** Menu index of the first player inventory slot (after the module and upgrade slots). */
    public static final int FIRST_PLAYER_SLOT = TabletModules.SLOTS + TabletModules.UPGRADE_SLOTS;
    private int page;
    private final int initialViewSizes;

    // Server: what was last sent, and where each sent item lives.
    private record Ref(StorageBlockEntity be, int slot) {
    }

    private final List<Ref> refs = new ArrayList<>();
    private TabletViewPayload lastSent;

    // Server: Automation page.
    private final List<FarmControllerBlockEntity> farmRefs = new ArrayList<>();
    private final List<RedstonePlatePart> plateRefs = new ArrayList<>();
    private FarmControllerBlockEntity selectedFarm;
    private AutomationViewPayload lastAutomation;

    // Client: Automation page.
    private AutomationViewPayload automation;

    // Server: Devices page.
    private final List<appeng.api.stacks.AEItemKey> kindRefs = new ArrayList<>();
    private final List<DeviceScanner.Device> deviceRefs = new ArrayList<>();
    private appeng.api.stacks.AEItemKey selectedKind;
    private DevicesViewPayload lastDevices;

    // Client: Devices page.
    private DevicesViewPayload devices;

    // Server: Statistics view (refreshed about every 5 seconds while open).
    private NetworkStatsPayload lastStats;
    private int statsPeriod = 1;
    private long nextStats;

    // Server and client: Map view.
    private io.github.moosasharwaan.appliedquartermaster.network.NetworkMapPayload lastMap;
    private long nextMap;
    private io.github.moosasharwaan.appliedquartermaster.network.NetworkMapPayload map;

    // Server and client: the Tools app's Loadouts view.
    private final List<ToolHoming.Spot> toolRefs = new ArrayList<>();
    private io.github.moosasharwaan.appliedquartermaster.network.ToolsViewPayload lastTools;
    private io.github.moosasharwaan.appliedquartermaster.network.ToolsViewPayload tools;

    // Server and client: the Wireless Terminal page.
    private io.github.moosasharwaan.appliedquartermaster.network.TerminalViewPayload lastTerminal;
    private io.github.moosasharwaan.appliedquartermaster.network.TerminalViewPayload terminal;
    private long nextTerminal;
    private java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan> craftPlan;
    private net.minecraft.network.chat.Component terminalMessage = net.minecraft.network.chat.Component.empty();
    private boolean terminalBad;

    // Client: Statistics view.
    private NetworkStatsPayload stats;
    private int ticks;

    // Client: the latest view from the server.
    private int unlockMask;
    private int status = TabletNetwork.OK;
    private List<ItemStack> viewItems = List.of();
    private int viewFree;
    private int viewVersion;

    public TabletMenu(int id, Inventory inventory, int tabletSlot, int page) {
        this(id, inventory, tabletSlot, page, -1);
    }

    /**
     * @param viewSizes the tablet's packed view sizes, sent with the open request so the client screen starts with
     *                  the right size even before the tablet stack itself has synced; -1 to read the tablet.
     */
    public TabletMenu(int id, Inventory inventory, int tabletSlot, int page, int viewSizes) {
        super(ModMenus.TABLET.get(), id);
        this.initialViewSizes = viewSizes;
        this.playerInventory = inventory;
        this.tabletSlot = tabletSlot;
        this.page = page;

        loading = true;
        var stored = TabletModules.read(getTablet());
        for (int i = 0; i < TabletModules.SLOTS; i++) {
            modules.setItem(i, stored.get(i));
        }
        var storedUpgrades = TabletModules.readUpgrades(getTablet());
        for (int i = 0; i < TabletModules.UPGRADE_SLOTS; i++) {
            upgrades.setItem(i, storedUpgrades.get(i));
        }
        loading = false;

        for (int i = 0; i < TabletModules.SLOTS; i++) {
            addSlot(new ModuleSlot(modules, i, moduleSlotX(i), MODULE_Y));
        }
        for (int i = 0; i < TabletModules.UPGRADE_SLOTS; i++) {
            addSlot(new UpgradeSlot(upgrades, i, 200 + i * 20, MODULE_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new PlayerSlot(inventory, col + (row + 1) * 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new PlayerSlot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
    }

    /** X of the 16px item area of a module slot. */
    /** Pages that show the player's inventory (Pockets): the storage apps and Settings. */
    public static boolean hasPockets(int page) {
        return page == PAGE_MODULES || page == PAGE_TERMINAL || (page >= 0 && page < StorageKind.values().length);
    }

    public static int moduleSlotX(int i) {
        return MODULE_X0 + i * MODULE_STEP;
    }

    public ItemStack getTablet() {
        return TabletSlots.get(playerInventory.player, tabletSlot);
    }

    public int getTabletSlot() {
        return tabletSlot;
    }

    public ItemStack getModule(int i) {
        return modules.getItem(i);
    }

    public int getAlertMask() {
        return TabletModules.getAlerts(getTablet());
    }

    public int getDefaultTab() {
        return TabletModules.getDefault(getTablet());
    }

    public int getInitialViewSize(StorageKind kind) {
        if (initialViewSizes < 0) {
            return TabletModules.getViewSize(getTablet(), kind);
        }
        return Math.min(2, (initialViewSizes >> (kind.ordinal() * 2)) & 3);
    }

    public int getPage() {
        return page;
    }

    public StorageKind getPageKind() {
        return StorageKind.byIndex(page);
    }

    /** Client: switch page right away (the server is told with a button click). */
    public void setPageClient(int page) {
        this.page = page;
        this.viewItems = List.of();
        this.viewFree = 0;
        this.viewVersion++;
    }

    public boolean isUnlocked(StorageKind kind) {
        return isPageUnlocked(kind.ordinal());
    }

    public boolean isPageUnlocked(int page) {
        return page >= 0 && (unlockMask & (1 << page)) != 0;
    }

    public int getStatus() {
        return status;
    }

    public List<ItemStack> getViewItems() {
        return viewItems;
    }

    public int getViewFree() {
        return viewFree;
    }

    /** Increases whenever new view data arrives, so the screen knows to rebuild its grid. */
    public int getViewVersion() {
        return viewVersion;
    }

    public AutomationViewPayload getAutomation() {
        return automation;
    }

    public DevicesViewPayload getDevices() {
        return devices;
    }

    public NetworkStatsPayload getStats() {
        return stats;
    }

    public io.github.moosasharwaan.appliedquartermaster.network.NetworkMapPayload getMap() {
        return map;
    }

    public io.github.moosasharwaan.appliedquartermaster.network.ToolsViewPayload getTools() {
        return tools;
    }

    public void receiveTools(io.github.moosasharwaan.appliedquartermaster.network.ToolsViewPayload payload) {
        this.tools = payload;
        this.viewVersion++;
    }

    public io.github.moosasharwaan.appliedquartermaster.network.TerminalViewPayload getTerminal() {
        return terminal;
    }

    public void receiveTerminal(io.github.moosasharwaan.appliedquartermaster.network.TerminalViewPayload payload) {
        this.terminal = payload;
        this.viewVersion++;
    }

    public List<Loadout> getLoadouts() {
        return Loadout.read(getTablet());
    }

    public void receiveMap(io.github.moosasharwaan.appliedquartermaster.network.NetworkMapPayload payload) {
        this.map = payload;
        this.viewVersion++;
    }

    public void receiveStats(NetworkStatsPayload payload) {
        this.stats = payload;
        this.viewVersion++;
    }

    public void receiveDevices(DevicesViewPayload payload) {
        this.devices = payload;
        this.viewVersion++;
    }

    public void receiveAutomation(AutomationViewPayload payload) {
        this.automation = payload;
        this.viewVersion++;
    }

    public void receiveView(TabletViewPayload payload) {
        this.unlockMask = payload.unlockMask();
        this.status = payload.status();
        if (payload.page() == page) {
            this.viewItems = payload.items();
            this.viewFree = payload.free();
        }
        this.viewVersion++;
    }

    // ------------------------------------------------------------------ modules

    private void onModulesChanged(Container container) {
        if (loading || playerInventory.player.level().isClientSide()) {
            return;
        }
        var tablet = getTablet();
        if (!tablet.is(ModItems.ME_TABLET.get())) {
            return;
        }
        var list = TabletModules.read(tablet);
        for (int i = 0; i < TabletModules.SLOTS; i++) {
            list.set(i, modules.getItem(i).copy());
        }
        TabletModules.write(tablet, list);
        lastSent = null;
    }

    public ItemStack getUpgrade(int i) {
        return upgrades.getItem(i);
    }

    private void onUpgradesChanged() {
        if (loading || playerInventory.player.level().isClientSide()) {
            return;
        }
        var tablet = getTablet();
        if (!tablet.is(ModItems.ME_TABLET.get())) {
            return;
        }
        var list = TabletModules.readUpgrades(tablet);
        for (int i = 0; i < TabletModules.UPGRADE_SLOTS; i++) {
            list.set(i, upgrades.getItem(i).copy());
        }
        TabletModules.writeUpgrades(tablet, list);
        lastSent = null;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (id >= BUTTON_PAGE && id <= pageButton(PAGE_TERMINAL)) {
            page = id - BUTTON_PAGE - 2;
            lastSent = null;
            lastAutomation = null;
            lastDevices = null;
            lastStats = null;
            lastMap = null;
            lastTools = null;
            lastTerminal = null;
            return true;
        }
        if (id >= BUTTON_PIN && id < BUTTON_PAGE) {
            TabletModules.togglePin(getTablet(), id - BUTTON_PIN);
            return true;
        }
        if (id >= BUTTON_OPEN && id < BUTTON_OPEN + TabletModules.SLOTS) {
            onModulesChanged(modules);
            return TabletItem.openModule(serverPlayer, tabletSlot, id - BUTTON_OPEN);
        }
        return false;
    }

    // ------------------------------------------------------------------ server view sync

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (playerInventory.player instanceof ServerPlayer player && (lastSent == null || ++ticks >= refreshInterval)) {
            ticks = 0;
            long start = System.nanoTime();
            sendView(player);
            long took = System.nanoTime() - start;
            // Refresh 4 times a second, but back off on very large networks so the tablet never costs much.
            refreshInterval = took > 2_000_000 ? 20 : took > 500_000 ? 10 : 5;
            perfNanos += took;
            perfCalls++;
            perfMaxNanos = Math.max(perfMaxNanos, took);
        }
    }

    private int refreshInterval = 5;

    // Time spent refreshing open tablets, for the development benchmark.
    private static long perfNanos;
    private static long perfCalls;
    private static long perfMaxNanos;

    public static void resetPerf() {
        perfNanos = 0;
        perfCalls = 0;
        perfMaxNanos = 0;
    }

    public static long perfNanos() {
        return perfNanos;
    }

    public static long perfCalls() {
        return perfCalls;
    }

    public static long perfMaxNanos() {
        return perfMaxNanos;
    }

    private void sendView(ServerPlayer player) {
        var network = TabletNetwork.find(player, getTablet());
        int mask = 0;
        refs.clear();
        var items = new ArrayList<ItemStack>();
        int free = 0;
        if (network.grid() != null) {
            for (var kind : StorageKind.values()) {
                if (TabletNetwork.present(network.grid(), kind)) {
                    mask |= 1 << kind.ordinal();
                }
            }
            if (TabletNetwork.farmsPresent(network.grid())) {
                mask |= 1 << PAGE_AUTOMATION;
            }
            // The Network app is there whenever the tablet reaches a network.
            mask |= 1 << PAGE_DEVICES;
            var kind = getPageKind();
            if (kind != null) {
                for (var be : TabletNetwork.blocks(network.grid(), kind)) {
                    for (int slot = 0; slot < StorageKind.SLOTS; slot++) {
                        var stack = be.getItem(slot);
                        if (stack.isEmpty()) {
                            free++;
                        } else {
                            refs.add(new Ref(be, slot));
                            items.add(stack.copy());
                        }
                    }
                }
            }
        }
        var payload = new TabletViewPayload(containerId, page, mask, network.status(), items, free);
        if (!same(payload, lastSent)) {
            lastSent = payload;
            PacketDistributor.sendToPlayer(player, payload);
        }
        if (page == PAGE_AUTOMATION) {
            var view = buildAutomation(network.grid());
            if (!view.sameAs(lastAutomation)) {
                lastAutomation = view;
                PacketDistributor.sendToPlayer(player, view);
            }
        }
        if (network.grid() != null) {
            // Start remembering this network's stock (for Falling stock) the first time a tablet reaches it.
            io.github.moosasharwaan.appliedquartermaster.devices.StockHistory.track(network.grid(), player.level().getServer().getTickCount());
        }
        // Statistics and alerts: on every page, for the home screen's gauges and the bell.
        if (network.grid() != null) {
            long now = player.level().getServer().getTickCount();
            if (lastStats == null || now >= nextStats) {
                nextStats = now + 100;
                var view = io.github.moosasharwaan.appliedquartermaster.devices.NetworkStats.build(containerId,
                        network.grid(), statsPeriod, now, TabletModules.getAlerts(getTablet()));
                if (!io.github.moosasharwaan.appliedquartermaster.devices.NetworkStats.same(view, lastStats)) {
                    lastStats = view;
                    PacketDistributor.sendToPlayer(player, view);
                }
            }
        }
        if (page == PAGE_MAP && network.grid() != null) {
            long now = player.level().getServer().getTickCount();
            if (lastMap == null || now >= nextMap) {
                nextMap = now + 100;
                var view = io.github.moosasharwaan.appliedquartermaster.devices.NetworkMap.build(containerId, network.grid(), player);
                if (!view.sameAs(lastMap)) {
                    lastMap = view;
                    PacketDistributor.sendToPlayer(player, view);
                }
            }
        }
        if (page == PAGE_TERMINAL && network.grid() != null) {
            long now = player.level().getServer().getTickCount();
            if (craftPlan != null && craftPlan.isDone()) {
                try {
                    var bad = new boolean[1];
                    terminalMessage = TerminalService.submit(network.grid(), player, craftPlan.get(), bad);
                    terminalBad = bad[0];
                } catch (Exception e) {
                    terminalMessage = net.minecraft.network.chat.Component.translatable("gui.appliedquartermaster.terminal.craft_failed");
                    terminalBad = true;
                }
                craftPlan = null;
                lastTerminal = null;
            }
            if (lastTerminal == null || now >= nextTerminal) {
                // Every 2 seconds (sooner after a click): a full pass over the network's items.
                nextTerminal = now + 40;
                var view = TerminalService.build(containerId, network.grid(), terminalMessage, terminalBad);
                if (!view.sameAs(lastTerminal)) {
                    lastTerminal = view;
                    PacketDistributor.sendToPlayer(player, view);
                }
            }
        }
        if (page == StorageKind.TOOLS.ordinal()) {
            var view = buildTools(network.grid());
            if (!view.sameAs(lastTools)) {
                lastTools = view;
                PacketDistributor.sendToPlayer(player, view);
            }
        }
        if (page == PAGE_DEVICES) {
            var view = buildDevices(network.grid());
            if (!view.sameAs(lastDevices)) {
                lastDevices = view;
                PacketDistributor.sendToPlayer(player, view);
            }
        }
    }

    private io.github.moosasharwaan.appliedquartermaster.network.ToolsViewPayload buildTools(appeng.api.networking.IGrid grid) {
        toolRefs.clear();
        var items = new ArrayList<ItemStack>();
        var away = new ArrayList<ItemStack>();
        if (grid != null) {
            for (var spot : ToolHoming.rackTools(grid)) {
                toolRefs.add(spot);
                items.add(spot.stack().copy());
            }
            for (var home : ToolHoming.homes(grid)) {
                away.add(home.be().getHome(home.slot()).copy());
            }
        }
        return new io.github.moosasharwaan.appliedquartermaster.network.ToolsViewPayload(containerId, items, away);
    }

    private void handleTerminalAction(ServerPlayer player, TabletActionPayload action) {
        var grid = TabletNetwork.find(player, getTablet()).grid();
        if (grid == null || page != PAGE_TERMINAL) {
            return;
        }
        switch (action.action()) {
            case TabletActionPayload.TERM_TAKE -> TerminalService.take(grid, player, action.expected(), Math.max(1, action.arg()));
            case TabletActionPayload.TERM_STORE -> {
                var carried = getCarried();
                if (!carried.isEmpty()) {
                    setCarried(TerminalService.store(grid, player, carried));
                }
            }
            case TabletActionPayload.TERM_CRAFT -> {
                if (craftPlan != null) {
                    break;
                }
                craftPlan = TerminalService.plan(grid, player, action.expected(), Math.max(1, action.arg()));
                if (craftPlan != null) {
                    terminalMessage = net.minecraft.network.chat.Component.translatable(
                            "gui.appliedquartermaster.terminal.planning", action.arg(), action.expected().getHoverName());
                    terminalBad = false;
                } else {
                    terminalMessage = net.minecraft.network.chat.Component.translatable("gui.appliedquartermaster.terminal.no_pattern");
                    terminalBad = true;
                }
            }
            default -> {
            }
        }
    }

    /** Loadouts, Return all and taking a tool from the Loadouts view. */
    private void handleToolsAction(ServerPlayer player, TabletActionPayload action) {
        var tablet = getTablet();
        var loadouts = new ArrayList<>(Loadout.read(tablet));
        int entry = action.entry();
        boolean valid = entry >= 0 && entry < loadouts.size();
        var grid = TabletNetwork.find(player, tablet).grid();
        switch (action.action()) {
            case TabletActionPayload.LOADOUT_NEW -> {
                if (loadouts.size() < Loadout.MAX) {
                    String name = action.text().isBlank() ? "Loadout " + (loadouts.size() + 1) : action.text().trim();
                    loadouts.add(Loadout.ofHotbar(name, player));
                    Loadout.write(tablet, loadouts);
                }
            }
            case TabletActionPayload.LOADOUT_SAVE -> {
                if (valid) {
                    loadouts.set(entry, Loadout.ofHotbar(loadouts.get(entry).name(), player));
                    Loadout.write(tablet, loadouts);
                }
            }
            case TabletActionPayload.LOADOUT_DELETE -> {
                if (valid) {
                    loadouts.remove(entry);
                    Loadout.write(tablet, loadouts);
                }
            }
            case TabletActionPayload.LOADOUT_RENAME -> {
                if (valid && !action.text().isBlank()) {
                    loadouts.set(entry, new Loadout(action.text().trim(), loadouts.get(entry).slots()));
                    Loadout.write(tablet, loadouts);
                }
            }
            case TabletActionPayload.LOADOUT_EQUIP -> {
                if (valid && grid != null) {
                    int missing = ToolHoming.equip(grid, player, loadouts.get(entry));
                    player.sendOverlayMessage(missing == 0
                            ? net.minecraft.network.chat.Component.translatable("gui.appliedquartermaster.tools.equipped", loadouts.get(entry).name())
                            : net.minecraft.network.chat.Component.translatable("gui.appliedquartermaster.tools.equipped_missing",
                                    loadouts.get(entry).name(), missing));
                }
            }
            case TabletActionPayload.RETURN_ALL -> {
                if (grid != null) {
                    int returned = ToolHoming.returnAll(grid, player);
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                            "gui.appliedquartermaster.tools.returned", returned));
                }
            }
            case TabletActionPayload.RACK_TAKE -> {
                if (entry >= 0 && entry < toolRefs.size()) {
                    var spot = toolRefs.get(entry);
                    if (spot.be().isActive() && !spot.be().isRemoved() && ItemStack.matches(spot.stack(), action.expected())) {
                        var tool = ToolHoming.take(spot);
                        if (!player.getInventory().add(tool) || !tool.isEmpty()) {
                            // No room: put it straight back.
                            spot.be().setItem(spot.slot(), tool);
                        }
                    }
                }
            }
            default -> {
            }
        }
        lastTools = null;
        lastSent = null;
    }

    private DevicesViewPayload buildDevices(appeng.api.networking.IGrid grid) {
        if (grid == null) {
            kindRefs.clear();
            deviceRefs.clear();
            return DevicesViewPayload.empty(containerId);
        }
        var all = DeviceScanner.devices(grid);
        var summary = DeviceScanner.summary(grid, all.size());
        if (selectedKind != null) {
            var entries = DeviceScanner.devicesOf(all, selectedKind, deviceRefs);
            if (!entries.isEmpty()) {
                return new DevicesViewPayload(containerId, true, DeviceScanner.name(selectedKind),
                        DeviceScanner.icon(selectedKind), summary, entries);
            }
            selectedKind = null;
        }
        deviceRefs.clear();
        return new DevicesViewPayload(containerId, false, "", ItemStack.EMPTY, summary, DeviceScanner.kinds(all, kindRefs));
    }

    private void handleDevicesAction(ServerPlayer player, TabletActionPayload action) {
        int entry = action.entry();
        switch (action.action()) {
            case TabletActionPayload.DEVICE_OPEN -> {
                if (selectedKind == null && entry >= 0 && entry < kindRefs.size()) {
                    selectedKind = kindRefs.get(entry);
                }
            }
            case TabletActionPayload.DEVICE_BACK -> selectedKind = null;
            case TabletActionPayload.DEVICE_LOCATE -> {
                if (selectedKind != null && entry >= 0 && entry < deviceRefs.size()) {
                    DeviceLocator.locate(player, deviceRefs.get(entry));
                }
            }
            default -> {
            }
        }
        lastDevices = null;
    }

    private AutomationViewPayload buildAutomation(appeng.api.networking.IGrid grid) {
        farmRefs.clear();
        plateRefs.clear();
        var entries = new ArrayList<AutomationViewPayload.Entry>();
        if (grid == null) {
            selectedFarm = null;
            return new AutomationViewPayload(containerId, false, "", ItemStack.EMPTY, false, entries);
        }
        var farms = TabletNetwork.farms(grid);
        if (selectedFarm != null && (selectedFarm.isRemoved() || !farms.contains(selectedFarm))) {
            selectedFarm = null;
        }
        if (selectedFarm == null) {
            for (var farm : farms) {
                farmRefs.add(farm);
                var plates = farm.getPlates();
                int on = 0;
                for (var plate : plates) {
                    if (plate.isOn()) {
                        on++;
                    }
                }
                var icon = farm.getIcon();
                entries.add(new AutomationViewPayload.Entry(icon.isEmpty() ? new ItemStack(ModItems.ME_FARM_CONTROLLER.get()) : icon,
                        !icon.isEmpty(), farm.getDisplayName().getString(),
                        farm.isOnline() ? 1 : AutomationViewPayload.OFFLINE, on, plates.size(), 0));
            }
            return new AutomationViewPayload(containerId, false, "", ItemStack.EMPTY, false, entries);
        }
        boolean online = selectedFarm.isOnline();
        for (var plate : selectedFarm.getPlates()) {
            plateRefs.add(plate);
            var icon = plate.getIcon();
            int state = !online || !plate.isOnline() ? AutomationViewPayload.OFFLINE
                    : plate.isOn() ? AutomationViewPayload.ON : AutomationViewPayload.OFF;
            entries.add(new AutomationViewPayload.Entry(icon.isEmpty() ? new ItemStack(ModItems.ME_REDSTONE_PLATE.get()) : icon,
                    !icon.isEmpty(), plate.getLabel().getString(), state, plate.isOn() ? 1 : 0, 1, plate.getStrength()));
        }
        var farmIcon = selectedFarm.getIcon();
        return new AutomationViewPayload(containerId, true, selectedFarm.getDisplayName().getString(),
                farmIcon.isEmpty() ? new ItemStack(ModItems.ME_FARM_CONTROLLER.get()) : farmIcon, online, entries);
    }

    private void handleAutomationAction(ServerPlayer player, TabletActionPayload action) {
        int entry = action.entry();
        var plate = selectedFarm != null && entry >= 0 && entry < plateRefs.size() ? plateRefs.get(entry) : null;
        var farm = selectedFarm == null && entry >= 0 && entry < farmRefs.size() ? farmRefs.get(entry) : null;
        if (entry == -1) {
            farm = selectedFarm;
        }
        switch (action.action()) {
            case TabletActionPayload.OPEN_FARM -> {
                if (farm != null) {
                    selectedFarm = farm;
                }
            }
            case TabletActionPayload.BACK -> selectedFarm = null;
            case TabletActionPayload.TOGGLE -> {
                if (plate != null) {
                    plate.setOn(!plate.isOn());
                }
            }
            case TabletActionPayload.STRENGTH -> {
                if (plate != null) {
                    plate.setStrength(plate.getStrength() + action.arg());
                }
            }
            case TabletActionPayload.SET_STRENGTH -> {
                if (plate != null) {
                    plate.setStrength(action.arg());
                }
            }
            case TabletActionPayload.ALL_ON, TabletActionPayload.ALL_OFF -> {
                var target = farm != null ? farm : selectedFarm;
                if (target != null) {
                    target.setAll(action.action() == TabletActionPayload.ALL_ON);
                }
            }
            case TabletActionPayload.SET_ICON -> {
                // An item dragged from JEI comes with the action; otherwise use the item on the cursor.
                var icon = action.expected().isEmpty() ? getCarried() : action.expected();
                if (plate != null) {
                    plate.setIcon(icon);
                } else if (farm != null) {
                    farm.setIcon(icon);
                }
            }
            case TabletActionPayload.RENAME -> {
                if (plate != null) {
                    plate.setLabel(action.text());
                } else if (farm != null) {
                    farm.setName(action.text());
                }
            }
            default -> {
            }
        }
        lastAutomation = null;
    }

    private static boolean same(TabletViewPayload a, TabletViewPayload b) {
        if (b == null || a.page() != b.page() || a.unlockMask() != b.unlockMask() || a.status() != b.status()
                || a.free() != b.free() || a.items().size() != b.items().size()) {
            return false;
        }
        for (int i = 0; i < a.items().size(); i++) {
            if (!ItemStack.matches(a.items().get(i), b.items().get(i))) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ server actions

    public void handleAction(ServerPlayer player, TabletActionPayload action) {
        if (action.action() == TabletActionPayload.ALERT_TOGGLE) {
            TabletModules.toggleAlert(getTablet(), action.arg());
            lastStats = null;
            ticks = refreshInterval;
            broadcastChanges();
            return;
        }
        if (action.action() == TabletActionPayload.MAP_LOCATE) {
            var network = TabletNetwork.find(player, getTablet());
            if (network.grid() != null && lastMap != null) {
                var pos = new net.minecraft.core.BlockPos(lastMap.originX() + action.entry(), lastMap.originY() + action.arg(),
                        lastMap.originZ() + Integer.parseInt(action.text().isEmpty() ? "0" : action.text()));
                var device = io.github.moosasharwaan.appliedquartermaster.devices.NetworkMap.at(network.grid(), player, pos);
                if (device != null) {
                    DeviceLocator.locate(player, device);
                }
            }
            return;
        }
        if (action.action() == TabletActionPayload.STATS_PERIOD) {
            statsPeriod = Math.max(0, Math.min(2, action.arg()));
            lastStats = null;
            ticks = refreshInterval;
            broadcastChanges();
            return;
        }
        if (page == PAGE_DEVICES && action.action() >= TabletActionPayload.DEVICE_OPEN) {
            handleDevicesAction(player, action);
            ticks = refreshInterval; // show the result of a click straight away
            broadcastChanges();
            return;
        }
        if (action.action() >= TabletActionPayload.TERM_TAKE && action.action() <= TabletActionPayload.TERM_CRAFT) {
            handleTerminalAction(player, action);
            lastTerminal = null;
            ticks = refreshInterval;
            broadcastChanges();
            return;
        }
        if (action.action() >= TabletActionPayload.LOADOUT_NEW && action.action() <= TabletActionPayload.RACK_TAKE) {
            handleToolsAction(player, action);
            ticks = refreshInterval;
            broadcastChanges();
            return;
        }
        if (page == PAGE_AUTOMATION && action.action() >= TabletActionPayload.OPEN_FARM) {
            handleAutomationAction(player, action);
            ticks = refreshInterval; // show the result of a click straight away
            broadcastChanges();
            return;
        }
        var kind = getPageKind();
        if (action.action() == TabletActionPayload.SET_VIEW) {
            var target = StorageKind.byIndex(action.entry());
            if (target != null) {
                TabletModules.setViewSize(getTablet(), target, action.arg());
            }
            return;
        }
        if (kind == null) {
            return;
        }
        switch (action.action()) {
            case TabletActionPayload.STORE -> {
                var carried = getCarried();
                if (kind.accepts(carried)) {
                    setCarried(storeIntoNetwork(player, kind, carried));
                }
            }
            case TabletActionPayload.PICKUP, TabletActionPayload.TAKE, TabletActionPayload.READ -> {
                var ref = findRef(action.entry(), action.expected());
                if (ref == null) {
                    break;
                }
                var stored = ref.be().getItem(ref.slot());
                if (action.action() == TabletActionPayload.TAKE) {
                    var copy = stored.copy();
                    if (player.getInventory().add(copy) && copy.isEmpty()) {
                        ref.be().takeKeepingHome(ref.slot());
                    } else if (copy.getCount() != stored.getCount()) {
                        ref.be().setItem(ref.slot(), copy);
                    }
                } else if (action.action() == TabletActionPayload.PICKUP) {
                    var carried = getCarried();
                    if (carried.isEmpty()) {
                        setCarried(ref.be().takeKeepingHome(ref.slot()));
                    } else if (carried.getCount() == 1 && kind.accepts(carried)) {
                        ref.be().setItem(ref.slot(), carried);
                        setCarried(stored);
                    }
                } else {
                    readBook(player, ref);
                }
            }
            default -> {
            }
        }
        lastSent = null;
        broadcastChanges();
    }

    private Ref findRef(int entry, ItemStack expected) {
        if (entry < 0 || entry >= refs.size()) {
            return null;
        }
        var ref = refs.get(entry);
        if (ref.be().isRemoved() || !ref.be().isActive()) {
            return null;
        }
        var stored = ref.be().getItem(ref.slot());
        return ItemStack.matches(stored, expected) ? ref : null;
    }

    /** Puts items into free spots of active blocks of this kind, one per spot. Returns what didn't fit. */
    private ItemStack storeIntoNetwork(ServerPlayer player, StorageKind kind, ItemStack stack) {
        var network = TabletNetwork.find(player, getTablet());
        if (network.grid() == null || stack.isEmpty() || !kind.accepts(stack)) {
            return stack;
        }
        var remaining = stack.copy();
        // A tool with a home spot goes back there first.
        if (remaining.getCount() == 1) {
            for (var be : TabletNetwork.blocks(network.grid(), kind)) {
                int home = be.homeSlotFor(remaining);
                if (home >= 0) {
                    be.setItem(home, remaining);
                    return ItemStack.EMPTY;
                }
            }
        }
        for (var be : TabletNetwork.blocks(network.grid(), kind)) {
            int slot;
            while (!remaining.isEmpty() && (slot = be.firstFreeSlot()) >= 0) {
                be.setItem(slot, remaining.split(1));
            }
            if (remaining.isEmpty()) {
                break;
            }
        }
        return remaining;
    }

    /**
     * Opens a guide book that has no client-side reader by using it, as if right-clicked, from the main hand.
     * The tablet goes back into the hand straight after.
     */
    private void readBook(ServerPlayer player, Ref ref) {
        var book = ref.be().getItem(ref.slot());
        if (book.isEmpty() || book.has(DataComponents.WRITTEN_BOOK_CONTENT) || book.has(DataComponents.WRITABLE_BOOK_CONTENT)) {
            return;
        }
        var inventory = player.getInventory();
        int hand = inventory.getSelectedSlot();
        var previous = inventory.getItem(hand);
        inventory.setItem(hand, book.copy());
        try {
            book.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        } finally {
            var after = inventory.getItem(hand);
            inventory.setItem(hand, previous);
            if (!after.isEmpty() && after.is(book.getItem())) {
                ref.be().setItem(ref.slot(), after);
            }
        }
    }

    // ------------------------------------------------------------------ slots

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        // Number keys must not swap the tablet out of its slot while it is open.
        if (input == ContainerInput.SWAP && button == tabletSlot) {
            return;
        }
        super.clicked(slotId, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        var stack = slot.getItem();
        int moduleEnd = FIRST_PLAYER_SLOT;
        var kind = getPageKind();
        if (index >= moduleEnd && page == PAGE_TERMINAL) {
            // Wireless Terminal: shift-click from the inventory stores the stack in ME storage.
            if (player instanceof ServerPlayer serverPlayer) {
                var grid = TabletNetwork.find(serverPlayer, getTablet()).grid();
                if (grid != null && !stack.is(ModItems.ME_TABLET.get())) {
                    slot.setByPlayer(TerminalService.store(grid, serverPlayer, stack));
                    lastTerminal = null;
                }
            }
            return ItemStack.EMPTY;
        }
        if (index >= moduleEnd && kind != null) {
            // Storage page: shift-click from the inventory stores the item on the network.
            if (player instanceof ServerPlayer serverPlayer && kind.accepts(stack)) {
                var rest = storeIntoNetwork(serverPlayer, kind, stack);
                slot.setByPlayer(rest);
                lastSent = null;
            }
            return ItemStack.EMPTY;
        }
        var original = stack.copy();
        if (index < moduleEnd) {
            if (!moveItemStackTo(stack, moduleEnd, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (TabletModules.isModule(stack)) {
            if (!moveItemStackTo(stack, 0, TabletModules.SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else if (TabletModules.isUpgrade(stack)) {
            if (!moveItemStackTo(stack, TabletModules.SLOTS, FIRST_PLAYER_SLOT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return getTablet().is(ModItems.ME_TABLET.get());
    }

    private class ModuleSlot extends Slot {
        ModuleSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return page == PAGE_MODULES && TabletModules.isModule(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return page == PAGE_MODULES;
        }

        @Override
        public boolean isActive() {
            return page == PAGE_MODULES;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private class UpgradeSlot extends Slot {
        UpgradeSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return page == PAGE_MODULES && TabletModules.isUpgrade(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return page == PAGE_MODULES;
        }

        @Override
        public boolean isActive() {
            return page == PAGE_MODULES;
        }

        @Override
        public int getMaxStackSize() {
            return 4;
        }
    }

    private class PlayerSlot extends Slot {
        PlayerSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return getContainerSlot() != tabletSlot && super.mayPickup(player);
        }

        /** The inventory ("Pockets") only shows on the storage apps and Settings. */
        @Override
        public boolean isActive() {
            return hasPockets(page);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() != tabletSlot && super.mayPlace(stack);
        }
    }
}
