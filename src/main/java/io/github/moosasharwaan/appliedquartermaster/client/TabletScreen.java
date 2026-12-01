package io.github.moosasharwaan.appliedquartermaster.client;

import io.github.moosasharwaan.appliedquartermaster.AppliedQuartermaster;
import io.github.moosasharwaan.appliedquartermaster.network.DevicesViewPayload;
import io.github.moosasharwaan.appliedquartermaster.network.NetworkMapPayload;
import io.github.moosasharwaan.appliedquartermaster.network.NetworkStatsPayload;
import io.github.moosasharwaan.appliedquartermaster.network.TabletActionPayload;
import io.github.moosasharwaan.appliedquartermaster.registry.ModItems;
import io.github.moosasharwaan.appliedquartermaster.storage.StorageKind;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletMenu;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletModules;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletNetwork;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The opened ME Tablet, drawn as a tablet device in AE2's Wireless Terminal colours.
 * <ul>
 * <li>Casing with a power light, camera and home button; a purple status bar with signal, game time and battery.</li>
 * <li>Home screen: clock and app icons (terminal modules, Network, Farms, Library, Armory, Tools, Settings).</li>
 * <li>Every app: an app bar (back, title, search, tools) and a dock at the bottom to switch apps in one click.</li>
 * <li>Storage apps and Settings show the player's inventory as a "Pockets" pane on the right.</li>
 * </ul>
 */
public class TabletScreen extends AbstractContainerScreen<TabletMenu> {

    // ---------------------------------------------------------------- palette (sky stone and fluix, dark)
    private static final int CASE_OUTLINE = 0xFF0C0B12;
    private static final int FRAME = 0xFF0C0B12;
    private static final int FACE = 0xFF262531;
    private static final int BUTTON = 0xFF3A3948;
    private static final int BUTTON_HOVER = 0xFF45435A;
    private static final int LIGHT = 0xFF55546A;
    private static final int SHADOW = 0xFF1C1B25;
    private static final int SHADOW_2 = 0xFF3A3948;
    private static final int SLOT = 0xFF1C1B25;
    private static final int SLOT_DARK = 0xFF0C0B12;
    private static final int RAISED = 0xFF302F3D;
    private static final int POCKETS = 0xFF22212C;
    private static final int STRIP = 0xFF22212C;
    private static final int PURPLE = 0xFF4B3F7A;
    private static final int PURPLE_LIGHT = 0xFFA37CFF;
    private static final int PURPLE_DARK = 0xFF2B2245;
    private static final int SELECT = 0xFF3A3456;
    private static final int TEXT = 0xFFEEF3FF;
    private static final int TEXT_STRONG = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB8BDD6;
    private static final int TEXT_ON_PURPLE = 0xFFFFFFFF;
    private static final int GREEN_TEXT = 0xFF8FE3AC;
    private static final int RED_TEXT = 0xFFFF9A90;
    private static final int AMBER = 0xFFFFB547;
    private static final int AMBER_TEXT = 0xFFFFC978;
    private static final int LIGHT_GREEN = 0xFF5FD38A;
    private static final int LIGHT_RED = 0xFFFF5D5D;
    private static final int FAULT_RED = 0xFFD8392F;
    private static final int OFF_GREY = 0xFF8D8AA6;
    private static final int SIGNAL_ON = 0xFF5FD38A;
    private static final int SIGNAL_OFF = 0xFF55546A;
    private static final int SWITCH_ON = 0xFF2F6B45;
    private static final int STORAGE_CYAN = 0xFF7FD8FF;
    private static final int ENERGY_YELLOW = 0xFFFFD35A;
    private static final int GOLD = 0xFFD9B44A;
    private static final int GOLD_DARK = 0xFF8A5E12;
    private static final int HOVER = 0x30FFFFFF;
    private static final int HINT = 0xFF7FD7FF;
    /** AE2's smooth sky stone, tiled as the tablet's frame. */
    private static final net.minecraft.resources.Identifier SKY_STONE =
            net.minecraft.resources.Identifier.fromNamespaceAndPath("ae2", "textures/block/smooth_sky_stone_block.png");

    // ---------------------------------------------------------------- geometry (GUI pixels)
    private static final int BEZEL_X = 6;
    private static final int BEZEL_Y = 6;
    private static final int STATUS_H = 14;
    private static final int APPBAR_H = 20;
    private static final int DOCK_H = 24;
    private static final int SCROLL_W = 8;
    private static final int TOOL = 14;
    private static final int SEARCH_W = 76;

    /** View sizes: 0-2 storage Large/Medium/Small, 3 device kinds, 4 device rows, 5 farm cards, 6 plate rows. */
    private static final int S_DEVICE_KINDS = 3;
    private static final int S_DEVICE_ROWS = 4;
    private static final int S_FARMS = 5;
    private static final int S_PLATES = 6;
    private static final int[] CELL_W = {58, 36, 18, 58, 0, 140, 0};
    private static final int[] CELL_H = {60, 36, 18, 52, 20, 40, 24};
    private static final int[] SCALE = {3, 2, 1, 2, 1, 1, 1};
    private static final String[] SIZE_KEYS = {"large", "medium", "small"};

    private static final int SORT_STORAGE = 0;
    private static final int SORT_AZ = 1;
    private static final int SORT_ZA = 2;
    private static final float SMALL = 0.75f;

    /** An app: a terminal module (module >= 0), or a page (Network, Farms, Library, Armory, Tools, Settings). */
    private record App(int module, int page) {
        int pinValue() {
            return module >= 0 ? module : TabletModules.PIN_STORAGE + page;
        }

        boolean pinnable() {
            return module >= 0 || (page >= 0 && page < TabletModules.PAGES);
        }
    }

    /** One grid cell: a stored item / entry (entry index into the server list) or a free spot (entry -1). */
    private record Cell(int entry, ItemStack stack) {
    }

    private int cw = 460;
    private int ch = 260;
    private int rows;
    private int scroll;
    private int sort = SORT_STORAGE;
    private boolean showFree = true;
    private final int[] viewSize = new int[StorageKind.values().length];
    private final List<Cell> cells = new ArrayList<>();
    private int builtVersion = -1;
    private String builtSearch = "";
    /** Network devices: show only kinds / devices that have a problem. */
    private boolean problemsOnly;
    private boolean builtProblems;
    private int builtSize = -1;
    private EditBox search;
    private EditBox rename;
    /** What the rename box renames: an entry index, -1 for the open farm. */
    private int renameEntry = Integer.MIN_VALUE;

    public TabletScreen(TabletMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 520, 330);
        for (var kind : StorageKind.values()) {
            viewSize[kind.ordinal()] = menu.getInitialViewSize(kind);
        }
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, 0, 0, SEARCH_W - 6, 10, Component.translatable("gui.appliedquartermaster.tablet.search"));
        search.setBordered(false);
        search.setMaxLength(50);
        search.setTextColor(0xFFFFFFFF);
        search.setHint(Component.translatable("gui.appliedquartermaster.tablet.search").withColor(0xFFA9AEC8));
        search.setResponder(text -> scroll = 0);
        addRenderableWidget(search);
        rename = new EditBox(font, 0, 0, 150, 12, Component.translatable("gui.appliedquartermaster.automation.rename"));
        rename.setMaxLength(40);
        rename.visible = false;
        addRenderableWidget(rename);
        relayout();
    }

    // ---------------------------------------------------------------- page state

    private int page() {
        return menu.getPage();
    }

    private StorageKind kind() {
        return menu.getPageKind();
    }

    private boolean isHome() {
        return page() == TabletMenu.PAGE_HOME;
    }

    private boolean isSettings() {
        return page() == TabletMenu.PAGE_MODULES;
    }

    private boolean isFarms() {
        return page() == TabletMenu.PAGE_AUTOMATION;
    }

    private boolean isDevices() {
        return page() == TabletMenu.PAGE_DEVICES;
    }

    private boolean isStats() {
        return page() == TabletMenu.PAGE_STATS;
    }

    private boolean isMap() {
        return page() == TabletMenu.PAGE_MAP;
    }

    private boolean isTerminal() {
        return page() == TabletMenu.PAGE_TERMINAL;
    }

    private boolean hasSearch() {
        return hasGrid() || isTerminal();
    }

    private boolean isNetwork() {
        return isDevices() || isStats() || isMap();
    }

    private boolean inDeviceList() {
        var view = menu.getDevices();
        return isDevices() && view != null && view.inType();
    }

    private boolean inFarm() {
        var view = menu.getAutomation();
        return isFarms() && view != null && view.inFarm();
    }

    /** The Tools app opens on Loadouts; Rack is the plain grid of the Tool Racks. Remembered while the game runs. */
    private static boolean toolsLoadouts = true;

    private boolean isLoadouts() {
        return kind() == StorageKind.TOOLS && toolsLoadouts;
    }

    /** Pages that show a grid or list of cells. */
    private boolean hasGrid() {
        return (kind() != null && !isLoadouts()) || isFarms() || isDevices();
    }

    private boolean hasPockets() {
        return TabletMenu.hasPockets(page());
    }

    private int size() {
        if (isFarms()) {
            return inFarm() ? S_PLATES : S_FARMS;
        }
        if (isDevices()) {
            return inDeviceList() ? S_DEVICE_ROWS : S_DEVICE_KINDS;
        }
        var kind = kind();
        return kind == null ? 0 : viewSize[kind.ordinal()];
    }

    private String statusMessage() {
        return switch (menu.getStatus()) {
            case TabletNetwork.NO_TERMINAL -> "gui.appliedquartermaster.tablet.no_terminal";
            case TabletNetwork.NOT_LINKED -> "gui.appliedquartermaster.tablet.not_linked";
            case TabletNetwork.OUT_OF_RANGE -> "gui.appliedquartermaster.tablet.out_of_range";
            default -> null;
        };
    }

    // ---------------------------------------------------------------- layout

    private int sx() {
        return BEZEL_X;
    }

    private int sy() {
        return BEZEL_Y;
    }

    private int sw() {
        return cw - 2 * BEZEL_X;
    }

    private int sh() {
        return ch - 2 * BEZEL_Y;
    }

    private int appbarY() {
        return sy() + STATUS_H;
    }

    private int bodyY() {
        return appbarY() + APPBAR_H;
    }

    private int bodyH() {
        return sh() - STATUS_H - APPBAR_H - DOCK_H - (hasPockets() ? pocketsH() : 0);
    }

    /** Pockets: a strip above the dock with the hotbar; "Show all" opens the whole inventory. */
    private static final int POCKETS_STRIP = 22;
    private boolean pocketsExpanded;

    private int pocketsH() {
        return pocketsExpanded ? POCKETS_STRIP + 3 * 18 + 2 : POCKETS_STRIP;
    }

    private int pocketsY() {
        return dockY() - 2 - pocketsH();
    }

    private int pocketsX() {
        return sx() + 52;
    }

    private int pocketsToggleW() {
        return font.width(Component.translatable(pocketsExpanded ? "gui.appliedquartermaster.pockets.hide"
                : "gui.appliedquartermaster.pockets.show_all")) + 10;
    }

    private int pocketsToggleX() {
        return sx() + sw() - 5 - pocketsToggleW();
    }

    private int contentX() {
        return sx() + 5;
    }

    private int contentW() {
        return sx() + sw() - 5 - contentX();
    }

    private int gridX() {
        return contentX();
    }

    private int gridY() {
        return bodyY() + 2;
    }

    private int gridW() {
        return contentW() - SCROLL_W - 3;
    }

    private int cols(int s) {
        if (s == S_DEVICE_ROWS || s == S_PLATES) {
            return 1;
        }
        return Math.max(1, gridW() / CELL_W[s]);
    }

    private int cellW(int s) {
        if (s == 2) {
            return 18;
        }
        return gridW() / cols(s);
    }

    private int gridH() {
        return rows * CELL_H[size()];
    }

    /** Sizes the tablet for the window, then moves the slots to match the page. */
    private void relayout() {
        cw = Math.max(360, Math.min(520, width - 12));
        ch = Math.max(220, Math.min(330, height - 6));
        // imageWidth/imageHeight are fixed at construction in 26.1; the casing uses cw/ch instead.
        leftPos = (width - cw) / 2;
        topPos = Math.max(0, (height - ch) / 2);
        rows = hasGrid() ? Math.max(1, (bodyH() - 4) / CELL_H[size()]) : 0;
        builtSize = size();

        // Settings: module boxes and range upgrade slots.
        for (int i = 0; i < TabletModules.SLOTS; i++) {
            var slot = menu.slots.get(i);
            slot.x = moduleBoxX(i) + 8;
            slot.y = moduleBoxY() + 8;
        }
        for (int i = 0; i < TabletModules.UPGRADE_SLOTS; i++) {
            var slot = menu.slots.get(TabletModules.SLOTS + i);
            slot.x = contentX() + 5 + i * 20;
            slot.y = upgradesY() + 1;
        }
        // Pockets: the hotbar in a strip above the dock; the rest of the inventory only when expanded.
        int px = pocketsX();
        int top = pocketsY() + 3;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                var slot = menu.slots.get(TabletMenu.FIRST_PLAYER_SLOT + row * 9 + col);
                slot.x = pocketsExpanded ? px + col * 18 : -10000;
                slot.y = top + row * 18;
            }
        }
        for (int col = 0; col < 9; col++) {
            var slot = menu.slots.get(TabletMenu.FIRST_PLAYER_SLOT + 27 + col);
            slot.x = px + col * 18;
            slot.y = pocketsExpanded ? top + 3 * 18 + 2 : top;
        }
        if (search != null) {
            search.visible = hasSearch();
            search.setX(leftPos + searchX() + 4);
            search.setY(topPos + appbarY() + 6);
            if (!search.visible) {
                search.setFocused(false);
            }
        }
        cancelRename();
        builtVersion = -1;
        clampScroll();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        relayout();
    }

    // ---------------------------------------------------------------- apps

    /** Apps for the home screen: terminal modules, then Network, Farms, Library, Armory, Tools and Settings. */
    private List<App> homeApps() {
        var list = new ArrayList<App>();
        for (int i = 0; i < TabletModules.SLOTS; i++) {
            if (!menu.getModule(i).isEmpty()) {
                list.add(new App(i, TabletMenu.PAGE_HOME));
            }
        }
        list.add(new App(-1, TabletMenu.PAGE_DEVICES));
        list.add(new App(-1, TabletMenu.PAGE_AUTOMATION));
        for (var kind : StorageKind.values()) {
            list.add(new App(-1, kind.ordinal()));
        }
        list.add(new App(-1, TabletMenu.PAGE_MODULES));
        return list;
    }

    /** Apps for the dock: the same apps in the same order as the home screen, so each number key always opens the same app. */
    private List<App> dockApps() {
        return homeApps();
    }

    private boolean isOpen(App app) {
        if (app.module() >= 0) {
            return isTerminal() && terminalModule() == app.module();
        }
        return page() == app.page() || (app.page() == TabletMenu.PAGE_DEVICES && (isStats() || isMap()));
    }

    private boolean isLocked(App app) {
        return app.module() < 0 && app.page() >= 0 && !menu.isPageUnlocked(app.page());
    }

    private static ItemStack pageIcon(int page) {
        ItemLike item = page == 0 ? ModItems.ME_LIBRARY.get()
                : page == 1 ? ModItems.ME_ARMORY.get()
                : page == 2 ? ModItems.ME_TOOL_RACK.get()
                : page == TabletMenu.PAGE_AUTOMATION ? ModItems.ME_FARM_CONTROLLER.get()
                : appeng.core.definitions.AEBlocks.CONTROLLER.asItem();
        return new ItemStack(item);
    }

    private static Component pageTitle(int page) {
        var kind = StorageKind.byIndex(page);
        if (kind != null) {
            return kind.title();
        }
        return Component.translatable(page == TabletMenu.PAGE_AUTOMATION ? "gui.appliedquartermaster.tab.automation"
                : page == TabletMenu.PAGE_MODULES ? "gui.appliedquartermaster.tab.settings"
                : page == TabletMenu.PAGE_HOME ? "gui.appliedquartermaster.tab.home"
                : "gui.appliedquartermaster.tab.network");
    }

    private ItemStack appIcon(App app) {
        return app.module() >= 0 ? menu.getModule(app.module()) : pageIcon(app.page());
    }

    private Component appName(App app) {
        return app.module() >= 0 ? menu.getModule(app.module()).getHoverName() : pageTitle(app.page());
    }

    /** The terminal module the Wireless Terminal page belongs to. */
    private int terminalModule = -1;

    /** AE2's Wireless (Crafting) Terminal opens in the tablet's own grid; other terminals open their own screen. */
    private boolean opensInTablet(int module) {
        var stack = menu.getModule(module);
        return stack.is(appeng.core.definitions.AEItems.WIRELESS_TERMINAL.asItem())
                || stack.is(appeng.core.definitions.AEItems.WIRELESS_CRAFTING_TERMINAL.asItem());
    }

    private int terminalModule() {
        if (terminalModule >= 0 && !menu.getModule(terminalModule).isEmpty()) {
            return terminalModule;
        }
        for (int i = 0; i < TabletModules.SLOTS; i++) {
            if (!menu.getModule(i).isEmpty() && opensInTablet(i)) {
                return i;
            }
        }
        return -1;
    }

    private void openApp(App app) {
        if (app.module() >= 0 && opensInTablet(app.module())) {
            terminalModule = app.module();
            switchPage(TabletMenu.PAGE_TERMINAL);
        } else if (app.module() >= 0) {
            press(TabletMenu.BUTTON_OPEN + app.module());
        } else {
            switchPage(app.page());
        }
    }

    private void switchPage(int page) {
        if (page() == page) {
            return;
        }
        menu.setPageClient(page);
        press(TabletMenu.pageButton(page));
        scroll = 0;
        if (search != null) {
            search.setValue("");
        }
        relayout();
    }

    // ---------------------------------------------------------------- grid contents

    private void rebuildCells() {
        if (builtSize != size()) {
            // The device list and plate list use other layouts than their overviews.
            scroll = 0;
            relayout();
        }
        String text = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (builtVersion == menu.getViewVersion() && text.equals(builtSearch) && builtProblems == problemsOnly) {
            return;
        }
        builtVersion = menu.getViewVersion();
        builtSearch = text;
        builtProblems = problemsOnly;
        cells.clear();
        if (isDevices()) {
            var view = menu.getDevices();
            if (view != null) {
                var list = new ArrayList<Cell>();
                for (int i = 0; i < view.entries().size(); i++) {
                    var e = view.entries().get(i);
                    if (problemsOnly && (view.inType() ? e.state() == DevicesViewPayload.ACTIVE : e.active() >= e.count())) {
                        continue;
                    }
                    String key = view.inType() ? e.pos().getX() + ", " + e.pos().getY() + ", " + e.pos().getZ() : e.name();
                    if (text.isEmpty() || key.toLowerCase(Locale.ROOT).contains(text)
                            || e.name().toLowerCase(Locale.ROOT).contains(text)) {
                        list.add(new Cell(i, e.icon()));
                    }
                }
                if (sort != SORT_STORAGE && !view.inType()) {
                    Comparator<Cell> byName = Comparator.comparing(c -> view.entries().get(c.entry()).name().toLowerCase(Locale.ROOT));
                    list.sort(sort == SORT_AZ ? byName : byName.reversed());
                } else if (sort != SORT_STORAGE) {
                    // In the list, "sort" puts problems first (A-Z) or last (Z-A).
                    Comparator<Cell> byState = Comparator.comparingInt(c -> -view.entries().get(c.entry()).state());
                    list.sort(sort == SORT_AZ ? byState : byState.reversed());
                }
                cells.addAll(list);
            }
            clampScroll();
            return;
        }
        if (isFarms()) {
            var view = menu.getAutomation();
            if (view != null) {
                var list = new ArrayList<Cell>();
                for (int i = 0; i < view.entries().size(); i++) {
                    var e = view.entries().get(i);
                    if (text.isEmpty() || e.name().toLowerCase(Locale.ROOT).contains(text)) {
                        list.add(new Cell(i, e.icon()));
                    }
                }
                if (sort != SORT_STORAGE) {
                    Comparator<Cell> byName = Comparator.comparing(c -> view.entries().get(c.entry()).name().toLowerCase(Locale.ROOT));
                    list.sort(sort == SORT_AZ ? byName : byName.reversed());
                }
                cells.addAll(list);
            }
            clampScroll();
            return;
        }
        if (kind() == null) {
            return;
        }
        var items = menu.getViewItems();
        var stored = new ArrayList<Cell>();
        for (int i = 0; i < items.size(); i++) {
            var stack = items.get(i);
            if (text.isEmpty() || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(text)) {
                stored.add(new Cell(i, stack));
            }
        }
        if (sort != SORT_STORAGE) {
            Comparator<Cell> byName = Comparator.comparing(c -> c.stack().getHoverName().getString().toLowerCase(Locale.ROOT));
            stored.sort(sort == SORT_AZ ? byName : byName.reversed());
        }
        cells.addAll(stored);
        if (showFree && text.isEmpty()) {
            for (int i = 0; i < menu.getViewFree(); i++) {
                cells.add(new Cell(-1, ItemStack.EMPTY));
            }
        }
        clampScroll();
    }

    private int totalRows() {
        int c = cols(size());
        return (cells.size() + c - 1) / c;
    }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(scroll, totalRows() - rows));
    }

    /** Index into {@link #cells} under the mouse (screen-relative coordinates), or -1. */
    private int cellAt(int mx, int my) {
        if (!hasGrid() || statusMessage() != null) {
            return -1;
        }
        int s = size();
        int gx = mx - gridX();
        int gy = my - gridY();
        if (gx < 0 || gy < 0 || gx >= cols(s) * cellW(s) || gy >= rows * CELL_H[s]) {
            return -1;
        }
        int index = (scroll + gy / CELL_H[s]) * cols(s) + gx / cellW(s);
        return index < cells.size() ? index : -1;
    }

    private boolean inGrid(int mx, int my) {
        return hasGrid() && inside(mx, my, gridX(), gridY(), gridW(), gridH());
    }

    // ---------------------------------------------------------------- drawing: frame

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        rebuildCells();
        int x = leftPos;
        int y = topPos;
        int mx = mouseX - x;
        int my = mouseY - y;

        drawCasing(g, x, y, mx, my);
        drawStatusBar(g, x, y, mx, my);
        if (isHome()) {
            drawHome(g, x, y, mx, my);
        } else {
            drawAppBar(g, x, y, mx, my);
            if (hasPockets()) {
                drawPockets(g, x, y, mx, my);
            }
            String message = statusMessage();
            if (isSettings()) {
                drawSettings(g, x, y, mx, my);
            } else if (message != null) {
                drawNoNetwork(g, x, y, mx, my, message);
            } else if (isStats()) {
                drawStats(g, x, y, mx, my);
            } else if (isMap()) {
                drawMap(g, x, y, mx, my);
            } else if (isDevices()) {
                drawDevices(g, x, y, mx, my);
            } else if (isFarms()) {
                drawFarms(g, x, y, mx, my);
            } else if (isTerminal()) {
                drawTerminal(g, x, y, mx, my);
            } else if (isLoadouts() && menu.isUnlocked(StorageKind.TOOLS)) {
                drawLoadouts(g, x, y, mx, my);
            } else {
                drawStorage(g, x, y, mx, my);
            }
        }
        drawDock(g, x, y, mx, my);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        if (alertsOpen) {
            // Above the slots and items of the page.
            g.nextStratum();
            drawAlerts(g, leftPos, topPos, mouseX - leftPos, mouseY - topPos);
        }
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        int mx = mouseX - leftPos;
        int my = mouseY - topPos;
        var tooltip = alertsOpen ? null : tooltipAt(mx, my);
        if (tooltip != null) {
            g.setComponentTooltipForNextFrame(font, tooltip, mouseX, mouseY);
        }
    }

    /** The frame: AE2's sky stone around a dark panel, outlined like any Minecraft window. */
    private void drawCasing(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.fill(x, y, x + cw, y + ch, CASE_OUTLINE);
        for (int ty = 1; ty < ch - 1; ty += 16) {
            for (int tx = 1; tx < cw - 1; tx += 16) {
                int w = Math.min(16, cw - 1 - tx);
                int h = Math.min(16, ch - 1 - ty);
                g.blit(RenderPipelines.GUI_TEXTURED, SKY_STONE, x + tx, y + ty, 0f, 0f, w, h, 16, 16);
            }
        }
        g.fill(x + sx() - 1, y + sy() - 1, x + sx() + sw() + 1, y + sy() + sh() + 1, CASE_OUTLINE);
        g.fill(x + sx(), y + sy(), x + sx() + sw(), y + sy() + sh(), FACE);
    }

    // ---------------------------------------------------------------- status strip and alerts

    private static final int BELL_W = 14;
    private boolean alertsOpen;

    /** Opens or closes the alerts list (also used by the development self-test). */
    void showAlerts(boolean open) {
        alertsOpen = open && menu.getStatus() == TabletNetwork.OK;
    }

    private List<NetworkStatsPayload.Alert> alerts() {
        var stats = menu.getStats();
        return stats == null || menu.getStatus() != TabletNetwork.OK ? List.of() : stats.alerts();
    }

    /** Left edge of the bell in the status strip (screen-relative). */
    private int bellX() {
        String clock = clockText(true);
        double level = batteryLevel();
        String pct = level < 0 ? "-" : Math.round(level * 100) + "%";
        int right = sx() + sw() - 4 - 13 - 3 - (int) (font.width(pct) * SMALL) - 8 - (int) (font.width(clock) * SMALL) - 8;
        return right - BELL_W - 8;
    }

    private int bellY() {
        return sy() + 1;
    }

    private void drawStatusBar(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int bx = x + sx();
        int by = y + sy();
        g.fill(bx, by, bx + sw(), by + STATUS_H, STRIP);
        g.fill(bx, by + STATUS_H - 1, bx + sw(), by + STATUS_H, SHADOW_2);
        boolean ok = menu.getStatus() == TabletNetwork.OK;
        for (int i = 0; i < 4; i++) {
            int h = 2 + i * 2;
            g.fill(bx + 5 + i * 3, by + 11 - h, bx + 7 + i * 3, by + 11, ok && i < 3 ? SIGNAL_ON : SIGNAL_OFF);
        }
        var left = Component.translatable(ok ? "gui.appliedquartermaster.status.connected" : "gui.appliedquartermaster.status.no_network");
        small(g, left.getString(), bx + 20, by + 5, ok ? TEXT : RED_TEXT);
        // Battery, then the clock, then the bell (right to left).
        double level = batteryLevel();
        int ix = bx + sw() - 4 - 13;
        g.fill(ix, by + 4, ix + 11, by + 10, TEXT_DIM);
        g.fill(ix + 1, by + 5, ix + 10, by + 9, STRIP);
        g.fill(ix + 11, by + 5, ix + 12, by + 9, TEXT_DIM);
        if (level > 0) {
            int w = (int) Math.round(9 * level);
            g.fill(ix + 1, by + 5, ix + 1 + w, by + 9, level > 0.15 ? LIGHT_GREEN : LIGHT_RED);
        }
        String pct = level < 0 ? "-" : Math.round(level * 100) + "%";
        int pw = (int) (font.width(pct) * SMALL);
        small(g, pct, ix - 3 - pw, by + 5, TEXT_DIM);
        String clock = clockText(true);
        int cwid = (int) (font.width(clock) * SMALL);
        small(g, clock, ix - 3 - pw - 8 - cwid, by + 5, TEXT_DIM);
        if (ok) {
            int bellX = bellX();
            boolean hover = inside(mx, my, bellX, bellY(), BELL_W, STATUS_H - 2);
            raised(g, x + bellX, y + bellY(), BELL_W, STATUS_H - 2, alertsOpen ? PURPLE : hover ? BUTTON_HOVER : BUTTON);
            pixels(g, BELL_ICON, x + bellX + 3, y + bellY() + 2, TEXT);
            int count = alerts().size();
            if (count > 0) {
                String n = String.valueOf(Math.min(9, count));
                int bw = font.width(n) + 4;
                int badgeX = x + bellX + BELL_W - 4;
                g.fill(badgeX - 1, y + bellY() - 2, badgeX + bw + 1, y + bellY() + 8, CASE_OUTLINE);
                g.fill(badgeX, y + bellY() - 1, badgeX + bw, y + bellY() + 7, FAULT_RED);
                small(g, n, badgeX + 2, y + bellY() + 1, TEXT_STRONG);
            }
        }
    }

    private static final int POP_W = 210;
    private static final int POP_ROW = 22;

    private int popX() {
        return Math.max(sx() + 4, Math.min(sx() + sw() - 4 - POP_W, bellX() + BELL_W - POP_W + 20));
    }

    private int popY() {
        return sy() + STATUS_H + 2;
    }

    private int popH() {
        return 16 + Math.max(1, Math.min(6, alerts().size())) * POP_ROW + 4;
    }

    /** The open alerts list, under the bell. Drawn last, above everything else. */
    private void drawAlerts(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var list = alerts();
        int px = x + popX();
        int py = y + popY();
        int h = popH();
        g.fill(px - 1, py - 1, px + POP_W + 1, py + h + 1, CASE_OUTLINE);
        g.fill(px, py, px + POP_W, py + h, RAISED);
        g.fill(px + 2, py + h + 1, px + POP_W + 2, py + h + 3, 0x66000000);
        g.text(font, Component.translatable("gui.appliedquartermaster.alert.title"), px + 6, py + 4, TEXT_STRONG, false);
        if (list.isEmpty()) {
            statusIcon(g, px + 6, py + 19, 0);
            small(g, Component.translatable("gui.appliedquartermaster.alert.none").getString(), px + 17, py + 20, TEXT_DIM);
            return;
        }
        for (int i = 0; i < Math.min(6, list.size()); i++) {
            var a = list.get(i);
            int ry = py + 16 + i * POP_ROW;
            boolean hover = inside(mx, my, popX(), popY() + 16 + i * POP_ROW, POP_W, POP_ROW);
            if (hover) {
                g.fill(px + 2, ry, px + POP_W - 2, ry + POP_ROW - 1, SELECT);
            }
            if (i > 0) {
                g.fill(px + 4, ry - 1, px + POP_W - 4, ry, SHADOW_2);
            }
            if (!a.icon().isEmpty()) {
                g.item(a.icon(), px + 4, ry + 3);
                statusIcon(g, px + 15, ry + 13, a.level() == NetworkStatsPayload.FAULT ? 2 : 3);
            } else {
                statusIcon(g, px + 8, ry + 7, a.level() == NetworkStatsPayload.FAULT ? 2 : 3);
            }
            Object[] args = a.args().toArray();
            String title = Component.translatable(a.key(), args).getString();
            String detail = Component.translatable(a.key() + ".detail", args).getString();
            g.text(font, shortName(title, POP_W - 30), px + 24, ry + 3, a.level() == NetworkStatsPayload.FAULT ? RED_TEXT : AMBER_TEXT, false);
            smallClipped(g, detail, px + 24, ry + 13, POP_W - 30, TEXT_DIM);
        }
    }

    /** Index of the alert row under the mouse, -2 inside the list but not on a row, -1 outside. */
    private int alertAt(int mx, int my) {
        if (!inside(mx, my, popX(), popY(), POP_W, popH())) {
            return -1;
        }
        int row = (my - popY() - 16) / POP_ROW;
        return my >= popY() + 16 && row < Math.min(6, alerts().size()) ? row : -2;
    }

    /** "Day 14 · 07:40" from the overworld clock (morning starts at 06:00). */
    private String clockText(boolean withDay) {
        if (minecraft == null || minecraft.level == null) {
            return "";
        }
        long time = minecraft.level.getOverworldClockTime();
        long day = time / 24000 + 1;
        long tod = (time + 6000) % 24000;
        String hm = String.format(Locale.ROOT, "%02d:%02d", tod / 1000, (tod % 1000) * 60 / 1000);
        return withDay ? Component.translatable("gui.appliedquartermaster.status.day", day).getString() + " · " + hm : hm;
    }

    // ---------------------------------------------------------------- drawing: app bar, dock, pockets

    private int backX() {
        return sx() + 4;
    }

    private int toolY() {
        return appbarY() + 3;
    }

    /** Right edge of the app bar's controls; tools sit from the right, the search box to their left. */
    private int toolsRight() {
        return sx() + sw() - 4;
    }

    private int toolCount() {
        if (kind() != null) {
            return isLoadouts() ? 0 : 3;
        }
        if (isTerminal()) {
            return 1;
        }
        return isFarms() && inFarm() ? 0 : hasGrid() ? 1 : 0;
    }

    private int toolX(int i) {
        return toolsRight() - (toolCount() - i) * (TOOL + 2) + 2;
    }

    private int searchX() {
        return toolsRight() - toolCount() * (TOOL + 2) - SEARCH_W - (toolCount() > 0 ? 2 : 0);
    }

    private int titleX() {
        return backX() + TOOL + 4;
    }

    private void drawAppBar(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int by = y + appbarY();
        // Back.
        button(g, x + backX(), y + toolY(), TOOL, TOOL, inside(mx, my, backX(), toolY(), TOOL, TOOL), false);
        pixels(g, BACK_ICON, x + backX() + 4, y + toolY() + 3, TEXT);
        // Icon and title.
        ItemStack icon;
        String title;
        String count = "";
        if (inDeviceList()) {
            var view = menu.getDevices();
            icon = view.titleIcon();
            title = view.title();
            count = Component.translatable("gui.appliedquartermaster.devices.on_network", view.entries().size()).getString();
        } else if (inFarm()) {
            var view = menu.getAutomation();
            icon = view.titleIcon();
            title = view.title();
        } else if (isTerminal() && terminalModule() >= 0) {
            icon = menu.getModule(terminalModule());
            title = icon.getHoverName().getString();
            count = headerCount();
        } else {
            icon = isSettings() ? ItemStack.EMPTY : pageIcon(isNetwork() ? TabletMenu.PAGE_DEVICES : page());
            title = pageTitle(isNetwork() ? TabletMenu.PAGE_DEVICES : page()).getString();
            count = headerCount();
        }
        int tx = x + titleX();
        if (isSettings()) {
            pixels(g, GEAR, tx + 4, by + 6, TEXT);
        } else {
            g.item(icon, tx, by + 2);
        }
        int textX = tx + 19;
        int maxTitle = (segmentLabels() != null ? 52 : 150);
        g.text(font, shortName(title, maxTitle), textX, by + 6, TEXT_STRONG, false);
        int after = textX + Math.min(font.width(title), maxTitle) + 6;

        if (segmentLabels() != null) {
            // Devices | Map | Statistics, or Loadouts | Rack.
            String[] labels = segmentLabels();
            int[] widths = new int[labels.length];
            int total = 0;
            for (int i = 0; i < labels.length; i++) {
                widths[i] = font.width(labels[i]) + 10;
                total += widths[i];
            }
            int selected = isTerminal() ? termSort : kind() == StorageKind.TOOLS ? (toolsLoadouts ? 0 : 1) : isDevices() ? 0 : isMap() ? 1 : 2;
            if (isTerminal()) {
                // Amount | Name | Mod, then a separate Craftable filter chip.
                int sortW = widths[0] + widths[1] + widths[2];
                segmented(g, x + after, y + toolY(), new String[] {labels[0], labels[1], labels[2]},
                        new int[] {widths[0], widths[1], widths[2]}, selected, mx - after, my - toolY());
                int fx = after + sortW + 4;
                segmented(g, x + fx, y + toolY(), new String[] {labels[3]}, new int[] {widths[3]},
                        termCraftableOnly ? 0 : -1, mx - fx, my - toolY());
                after += total + 12;
            } else {
                segmented(g, x + after, y + toolY(), labels, widths, selected, mx - after, my - toolY());
                after += total + 8;
            }
        } else if (inFarm()) {
            var view = menu.getAutomation();
            boolean online = view.farmOnline();
            dot(g, after + x + 4, by + 10, 6, online);
            small(g, Component.translatable(online ? "gui.appliedquartermaster.info.farm_online_short"
                    : "gui.appliedquartermaster.info.farm_offline_short").getString(), x + after + 10, by + 7, online ? GREEN_TEXT : RED_TEXT);
            // All on / All off.
            String on = Component.translatable("gui.appliedquartermaster.automation.all_on").getString();
            String off = Component.translatable("gui.appliedquartermaster.automation.all_off").getString();
            int woff = font.width(off) + 10;
            int won = font.width(on) + 10;
            int offX = (hasGrid() ? searchX() - 4 : toolsRight()) - woff;
            int onX = offX - 3 - won;
            textButton(g, x + onX, y + toolY(), won, on, inside(mx, my, onX, toolY(), won, TOOL));
            textButton(g, x + offX, y + toolY(), woff, off, inside(mx, my, offX, toolY(), woff, TOOL));
        }
        int problems = deviceProblems();
        if (isDevices() && (problems > 0 || problemsOnly)) {
            String label = problemsChipLabel(problems);
            int w = font.width(label) + 14;
            int limit = (hasGrid() ? searchX() : toolsRight()) - 6;
            if (after + w < limit) {
                boolean hover = inside(mx, my, after, toolY(), w, TOOL);
                g.fill(x + after, y + toolY(), x + after + w, y + toolY() + TOOL, CASE_OUTLINE);
                g.fill(x + after + 1, y + toolY() + 1, x + after + w - 1, y + toolY() + TOOL - 1, problemsOnly ? PURPLE : hover ? 0xFF4A2A2A : 0xFF3A2626);
                statusIcon(g, x + after + 3, y + toolY() + 4, problemsOnly ? 0 : 2);
                g.text(font, label, x + after + 12, y + toolY() + 3, problemsOnly ? TEXT : RED_TEXT, false);
                chipX = after;
                chipW = w;
                count = "";
            }
        } else {
            chipW = 0;
        }
        if (!count.isEmpty()) {
            int limit = (hasGrid() ? searchX() : toolsRight()) - 6;
            int w = (int) (font.width(count) * SMALL);
            if (x + after + w < x + limit) {
                small(g, count, x + after, by + 7, TEXT_DIM);
            }
        }
        if (isStats()) {
            String hint = Component.translatable("gui.appliedquartermaster.stats.updates").getString();
            small(g, hint, x + toolsRight() - (int) (font.width(hint) * SMALL), by + 7, TEXT_DIM);
        }

        // Search box and tools.
        if (hasSearch()) {
            inset(g, x + searchX(), y + toolY(), SEARCH_W, TOOL, SHADOW_2);
        }
        for (int i = 0; i < toolCount(); i++) {
            int bx = toolX(i);
            button(g, x + bx, y + toolY(), TOOL, TOOL, inside(mx, my, bx, toolY(), TOOL, TOOL), i == 1 && !showFree);
            if (isTerminal()) {
                pixels(g, OPEN_ICON, x + bx + 3, y + toolY() + 3, TEXT);
                continue;
            }
            String[] art = i == 0 ? SORT_ICONS[sort] : i == 1 ? (showFree ? FILTER_OFF : FILTER_ON) : SIZE_ICONS[size()];
            pixels(g, art, x + bx + 1, y + toolY() + 1, TEXT);
        }
        g.fill(x + sx(), by + APPBAR_H - 1, x + sx() + sw(), by + APPBAR_H, SHADOW_2);
    }

    private int chipX;
    private int chipW;

    private int deviceProblems() {
        var view = menu.getDevices();
        if (!isDevices() || view == null) {
            return 0;
        }
        int n = 0;
        for (var e : view.entries()) {
            n += view.inType() ? (e.state() == DevicesViewPayload.ACTIVE ? 0 : 1) : e.count() - e.active();
        }
        return n;
    }

    private String problemsChipLabel(int problems) {
        return problemsOnly ? Component.translatable("gui.appliedquartermaster.devices.show_all").getString()
                : Component.translatable("gui.appliedquartermaster.devices.show_problems", problems).getString();
    }

    private String headerCount() {
        if (statusMessage() != null) {
            return "";
        }
        if (isTerminal()) {
            var view = menu.getTerminal();
            return view == null ? "" : Component.translatable("gui.appliedquartermaster.terminal.types", view.types()).getString();
        }
        if (isLoadouts()) {
            var view = menu.getTools();
            return view == null ? "" : Component.translatable("gui.appliedquartermaster.tools.on_rack_count",
                    view.tools().size(), view.away().size()).getString();
        }
        if (kind() != null) {
            return menu.getViewItems().size() + " / " + (menu.getViewItems().size() + menu.getViewFree());
        }
        if (isDevices() && menu.getDevices() != null) {
            int devices = 0;
            int problems = 0;
            for (var e : menu.getDevices().entries()) {
                devices += e.count();
                problems += e.count() - e.active();
            }
            return Component.translatable(problems == 0 ? "gui.appliedquartermaster.network.summary"
                    : "gui.appliedquartermaster.network.summary_problems", devices, problems).getString();
        }
        if (isFarms() && menu.getAutomation() != null && !inFarm()) {
            int plates = 0;
            int offline = 0;
            for (var e : menu.getAutomation().entries()) {
                plates += e.total();
                if (e.state() == 0) {
                    offline++;
                }
            }
            return Component.translatable("gui.appliedquartermaster.automation.summary",
                    menu.getAutomation().entries().size(), plates, offline).getString();
        }
        return "";
    }

    private int dockY() {
        return sy() + sh() - DOCK_H + 2;
    }

    private int dockX(int count) {
        int w = (count + 1) * 22 + 6;
        return sx() + (sw() - w) / 2;
    }

    /** The app bar along the bottom: Home, then every app with its number key. The same on every page. */
    private void drawDock(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var apps = dockApps();
        int dx = dockX(apps.size());
        int dy = dockY();
        g.fill(x + sx(), y + dy - 2, x + sx() + sw(), y + sy() + sh(), STRIP);
        g.fill(x + sx(), y + dy - 2, x + sx() + sw(), y + dy - 1, SHADOW_2);
        int pinned = menu.getDefaultTab();
        for (int i = -1; i < apps.size(); i++) {
            int ix = dx + 4 + (i + 1) * 22;
            boolean hover = inside(mx, my, ix, dy + 1, 20, 18);
            boolean current = i < 0 ? isHome() : isOpen(apps.get(i));
            int face = current ? PURPLE : hover ? BUTTON_HOVER : RAISED;
            g.fill(x + ix, y + dy + 1, x + ix + 20, y + dy + 19, face);
            if (current) {
                g.outline(x + ix, y + dy + 1, 20, 18, PURPLE_LIGHT);
            }
            if (i < 0) {
                pixels(g, HOME_ICON, x + ix + 7, y + dy + 6, TEXT);
                continue;
            }
            var app = apps.get(i);
            if (app.page() == TabletMenu.PAGE_MODULES && app.module() < 0) {
                pixels(g, GEAR, x + ix + 6, y + dy + 6, TEXT);
            } else {
                g.item(appIcon(app), x + ix + 2, y + dy + 2);
            }
            if (isLocked(app)) {
                g.fill(x + ix, y + dy + 1, x + ix + 20, y + dy + 19, 0x99262531);
            }
            if (app.pinValue() == pinned && app.pinnable()) {
                g.fill(x + ix + 2, y + dy + 17, x + ix + 18, y + dy + 19, PURPLE_LIGHT);
            }
            if (app.module() < 0 && app.page() == TabletMenu.PAGE_DEVICES) {
                int faults = faultCount();
                if (faults > 0) {
                    String n = String.valueOf(Math.min(9, faults));
                    g.fill(x + ix + 14, y + dy - 1, x + ix + 22, y + dy + 7, CASE_OUTLINE);
                    g.fill(x + ix + 15, y + dy, x + ix + 21, y + dy + 6, FAULT_RED);
                    small(g, n, x + ix + 16, y + dy + 1, TEXT_STRONG);
                }
            }
        }
    }

    /** Devices without a channel or power, from the alerts. */
    private int faultCount() {
        int n = 0;
        for (var a : alerts()) {
            if (a.level() == NetworkStatsPayload.FAULT && a.target() == TabletMenu.PAGE_DEVICES) {
                n++;
            }
        }
        return n;
    }

    /** Which dock entry is under the mouse: -1 home, an app index, or {@link Integer#MIN_VALUE}. */
    private int dockAt(int mx, int my) {
        var apps = dockApps();
        int dx = dockX(apps.size());
        for (int i = -1; i < apps.size(); i++) {
            if (inside(mx, my, dx + 4 + (i + 1) * 22, dockY() + 1, 20, 18)) {
                return i;
            }
        }
        return Integer.MIN_VALUE;
    }

    private void drawPockets(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int py = y + pocketsY();
        g.fill(x + sx(), py, x + sx() + sw(), py + pocketsH(), POCKETS);
        g.fill(x + sx(), py, x + sx() + sw(), py + 1, SHADOW_2);
        g.text(font, Component.translatable("gui.appliedquartermaster.pockets"), x + sx() + 6, py + pocketsH() - 15, TEXT, false);
        int tablet = menu.getTabletSlot();
        for (int i = 0; i < 36; i++) {
            var slot = menu.slots.get(TabletMenu.FIRST_PLAYER_SLOT + i);
            if (slot.x < -1000) {
                continue;
            }
            boolean locked = slot.getContainerSlot() == tablet;
            inset(g, x + slot.x - 1, y + slot.y - 1, 18, 18, locked ? SELECT : SLOT);
            if (locked) {
                g.outline(x + slot.x - 1, y + slot.y - 1, 18, 18, PURPLE_LIGHT);
            }
        }
        int tx = pocketsToggleX();
        int ty = pocketsY() + pocketsH() - 18;
        String label = Component.translatable(pocketsExpanded ? "gui.appliedquartermaster.pockets.hide"
                : "gui.appliedquartermaster.pockets.show_all").getString();
        textButton(g, x + tx, y + ty, pocketsToggleW(), label, inside(mx, my, tx, ty, pocketsToggleW(), TOOL));
        int hx = pocketsX() + 9 * 18 + 6;
        String hint = Component.translatable(isTerminal() ? "gui.appliedquartermaster.terminal.pockets_hint"
                : kind() != null ? "gui.appliedquartermaster.pockets.hint_store"
                : "gui.appliedquartermaster.pockets.hint_settings").getString();
        smallWrapped(g, hint, x + hx, py + pocketsH() - 16, tx - hx - 6, 2, TEXT_DIM);
    }

    // ---------------------------------------------------------------- drawing: home

    private static final int TILE = 36;
    private static final int TILE_STEP = 50;
    private static final int GAUGE_H = 24;

    private int gaugesY() {
        return sy() + STATUS_H + 6;
    }

    private int gaugeW() {
        return (sw() - 12 - 2 * 4) / 3;
    }

    private int gaugeX(int i) {
        return sx() + 6 + i * (gaugeW() + 4);
    }

    private int homeTilesY() {
        int top = gaugesY() + GAUGE_H + 8;
        int bottom = dockY() - 14;
        int perRow = Math.max(1, (sw() - 16) / TILE_STEP);
        int rowsNeeded = (homeApps().size() + perRow - 1) / perRow;
        int total = rowsNeeded * (TILE + 16) - 4;
        return top + Math.max(0, (bottom - top - total) / 2);
    }

    private int homeTileX(int index, int count) {
        int perRow = Math.max(1, (sw() - 16) / TILE_STEP);
        int inRow = Math.min(perRow, count - (index / perRow) * perRow);
        int rowW = inRow * TILE_STEP;
        return sx() + (sw() - rowW) / 2 + (index % perRow) * TILE_STEP + (TILE_STEP - TILE) / 2;
    }

    private int homeTileY(int index) {
        int perRow = Math.max(1, (sw() - 16) / TILE_STEP);
        return homeTilesY() + (index / perRow) * (TILE + 16);
    }

    /** Home: three gauges (storage, energy, crafting), the apps with their number keys, and the keys to know. */
    private void drawHome(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var stats = menu.getStatus() == TabletNetwork.OK ? menu.getStats() : null;
        String message = statusMessage();
        if (message != null) {
            int gx = x + sx() + 6;
            int gy = y + gaugesY();
            g.fill(gx, gy, gx + sw() - 12, gy + GAUGE_H, RAISED);
            statusIcon(g, gx + 6, gy + 8, 2);
            smallWrapped(g, Component.translatable(message).getString(), gx + 17, gy + 5, sw() - 40, 2, TEXT);
        } else {
            for (int i = 0; i < 3; i++) {
                int gx = gaugeX(i);
                boolean hover = inside(mx, my, gx, gaugesY(), gaugeW(), GAUGE_H);
                g.fill(x + gx, y + gaugesY(), x + gx + gaugeW(), y + gaugesY() + GAUGE_H, hover ? BUTTON_HOVER : RAISED);
                if (hover) {
                    g.outline(x + gx, y + gaugesY(), gaugeW(), GAUGE_H, PURPLE_LIGHT);
                }
                String label;
                String value;
                double fill;
                int color;
                if (i == 0) {
                    label = Component.translatable("gui.appliedquartermaster.home.storage").getString();
                    fill = stats == null || stats.storage().totalBytes() <= 0 ? 0 : stats.storage().usedBytes() / (double) stats.storage().totalBytes();
                    value = stats == null ? "-" : Component.translatable("gui.appliedquartermaster.home.used", Math.round(fill * 100)).getString();
                    color = STORAGE_CYAN;
                } else if (i == 1) {
                    label = Component.translatable("gui.appliedquartermaster.home.energy").getString();
                    fill = stats == null || stats.energy().max() <= 0 ? 0 : stats.energy().stored() / stats.energy().max();
                    value = stats == null ? "-" : Math.round(fill * 100) + "%";
                    color = ENERGY_YELLOW;
                } else {
                    label = Component.translatable("gui.appliedquartermaster.home.crafting").getString();
                    int cpus = stats == null ? 0 : stats.grid().cpus();
                    int busy = stats == null ? 0 : stats.grid().busyCpus();
                    fill = cpus == 0 ? 0 : busy / (double) cpus;
                    value = stats == null ? "-" : cpus == 0 ? Component.translatable("gui.appliedquartermaster.home.no_cpus").getString()
                            : busy == 0 ? Component.translatable("gui.appliedquartermaster.home.idle").getString()
                            : Component.translatable("gui.appliedquartermaster.home.busy", busy, cpus).getString();
                    color = PURPLE_LIGHT;
                }
                small(g, label, x + gx + 5, y + gaugesY() + 5, TEXT_DIM);
                int vw = font.width(value);
                g.text(font, value, x + gx + gaugeW() - 5 - vw, y + gaugesY() + 4, TEXT, false);
                g.fill(x + gx + 5, y + gaugesY() + 16, x + gx + gaugeW() - 5, y + gaugesY() + 19, SLOT);
                int fw = (int) Math.round((gaugeW() - 10) * Math.max(0, Math.min(1, fill)));
                g.fill(x + gx + 5, y + gaugesY() + 16, x + gx + 5 + fw, y + gaugesY() + 19, color);
            }
        }

        var apps = homeApps();
        int pinned = menu.getDefaultTab();
        for (int i = 0; i < apps.size(); i++) {
            var app = apps.get(i);
            int tx = homeTileX(i, apps.size());
            int ty = homeTileY(i);
            boolean hover = inside(mx, my, tx, ty, TILE, TILE);
            boolean locked = isLocked(app);
            raised(g, x + tx, y + ty, TILE, TILE, hover ? BUTTON_HOVER : BUTTON);
            if (hover) {
                g.outline(x + tx, y + ty, TILE, TILE, PURPLE_LIGHT);
            }
            if (app.page() == TabletMenu.PAGE_MODULES && app.module() < 0) {
                g.pose().pushMatrix();
                g.pose().translate(x + tx + 10, y + ty + 10);
                g.pose().scale(2, 2);
                pixels(g, GEAR, 0, 0, TEXT_DIM);
                g.pose().popMatrix();
            } else {
                g.pose().pushMatrix();
                g.pose().translate(x + tx + 6, y + ty + 6);
                g.pose().scale(1.5f, 1.5f);
                g.item(appIcon(app), 0, 0);
                g.pose().popMatrix();
            }
            if (locked) {
                g.fill(x + tx, y + ty, x + tx + TILE, y + ty + TILE, 0x99262531);
            }
            if (i < 9) {
                small(g, String.valueOf(i + 1), x + tx + 2, y + ty + 2, TEXT_DIM);
            }
            if (app.pinValue() == pinned && app.pinnable()) {
                g.fill(x + tx + 2, y + ty + TILE - 3, x + tx + TILE - 2, y + ty + TILE - 1, PURPLE_LIGHT);
            }
            if (app.module() < 0 && app.page() == TabletMenu.PAGE_DEVICES && faultCount() > 0) {
                String n = String.valueOf(Math.min(9, faultCount()));
                g.fill(x + tx + TILE - 7, y + ty - 3, x + tx + TILE + 3, y + ty + 7, CASE_OUTLINE);
                g.fill(x + tx + TILE - 6, y + ty - 2, x + tx + TILE + 2, y + ty + 6, FAULT_RED);
                small(g, n, x + tx + TILE - 4, y + ty, TEXT_STRONG);
            }
            smallLines(g, appName(app).getString(), x + tx + TILE / 2, y + ty + TILE + 3, TILE_STEP - 4, 1,
                    locked ? TEXT_DIM : TEXT);
        }
        String keys = Component.translatable("gui.appliedquartermaster.home.keys", Math.min(9, apps.size())).getString();
        small(g, keys, x + sx() + (sw() - (int) (font.width(keys) * SMALL)) / 2, y + dockY() - 11, TEXT_DIM);
    }

    private int homeAppAt(int mx, int my) {
        var apps = homeApps();
        for (int i = 0; i < apps.size(); i++) {
            if (inside(mx, my, homeTileX(i, apps.size()), homeTileY(i), TILE, TILE)) {
                return i;
            }
        }
        return -1;
    }

    private int homeGaugeAt(int mx, int my) {
        if (statusMessage() != null) {
            return -1;
        }
        for (int i = 0; i < 3; i++) {
            if (inside(mx, my, gaugeX(i), gaugesY(), gaugeW(), GAUGE_H)) {
                return i;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- drawing: settings

    private int moduleBoxX(int i) {
        return contentX() + 4 + i * 44;
    }

    private int moduleBoxY() {
        return bodyY() + 16;
    }

    private int upgradesY() {
        return moduleBoxY() + 32 + 30;
    }

    private void drawSettings(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int pinned = menu.getDefaultTab();
        g.text(font, Component.translatable("gui.appliedquartermaster.settings.terminals"), x + contentX() + 2, y + bodyY() + 4, TEXT_STRONG, false);
        for (int i = 0; i < TabletModules.SLOTS; i++) {
            int bx = x + moduleBoxX(i);
            int by = y + moduleBoxY();
            boolean isPinned = i == pinned;
            inset(g, bx, by, 32, 32, isPinned ? SELECT : SLOT);
            if (isPinned) {
                g.outline(bx - 1, by - 1, 34, 34, GOLD);
            }
            inset(g, bx + 7, by + 7, 18, 18, SLOT);
            var module = menu.getModule(i);
            if (module.isEmpty()) {
                smallLines(g, Component.translatable("gui.appliedquartermaster.tablet.empty_slot").getString(), bx + 16, by + 35, 42, 1, TEXT_DIM);
            } else {
                pin(g, bx + 25, by + 2, isPinned);
                smallLines(g, module.getHoverName().getString(), bx + 16, by + 35, 42, 2, isPinned ? GOLD_DARK : TEXT);
            }
        }
        // Range upgrades.
        int uy = upgradesY();
        g.text(font, Component.translatable("gui.appliedquartermaster.tablet.upgrades"), x + contentX() + 2, y + uy - 11, TEXT_STRONG, false);
        for (int i = 0; i < TabletModules.UPGRADE_SLOTS; i++) {
            var slot = menu.slots.get(TabletModules.SLOTS + i);
            inset(g, x + slot.x - 1, y + slot.y - 1, 18, 18, SLOT);
        }
        small(g, rangeText(), x + contentX() + 50, y + uy + 6, TEXT_DIM);
        // Battery.
        int bx = contentX() + 110;
        g.text(font, Component.translatable("gui.appliedquartermaster.tablet.battery"), x + bx, y + uy - 11, TEXT_STRONG, false);
        double level = batteryLevel();
        inset(g, x + bx, y + uy + 3, 64, 10, SHADOW_2);
        if (level > 0) {
            int w = (int) Math.round(62 * level);
            g.fill(x + bx + 1, y + uy + 4, x + bx + 1 + w, y + uy + 12, level > 0.5 ? LIGHT_GREEN : level > 0.15 ? GOLD : LIGHT_RED);
        }
        small(g, level < 0 ? "-" : Math.round(level * 100) + "%", x + bx + 68, y + uy + 5, TEXT);
        drawAlertSettings(g, x, y, mx, my);
        // Open key.
        int ky = uy + 26;
        if (ky + 20 < bodyY() + bodyH()) {
            g.text(font, Component.translatable("gui.appliedquartermaster.settings.open_key"), x + contentX() + 2, y + ky, TEXT_STRONG, false);
            var key = TabletKeys.OPEN_TABLET.isUnbound()
                    ? Component.translatable("gui.appliedquartermaster.settings.key_unset").getString()
                    : TabletKeys.OPEN_TABLET.getTranslatedKeyMessage().getString();
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.settings.key_hint", key).getString(),
                    x + contentX() + 2, y + ky + 11, Math.min(contentW() - 4, 180), 3, TEXT_DIM);
        }
    }

    private static final String[] ALERT_KEYS = {"devices", "stock", "energy", "cells", "farms"};

    private int alertsX() {
        return contentX() + 186;
    }

    private int alertRowY(int i) {
        return bodyY() + 16 + i * 14;
    }

    private void drawAlertSettings(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int ax = alertsX();
        int aw = contentX() + contentW() - ax;
        if (aw < 110) {
            return;
        }
        g.text(font, Component.translatable("gui.appliedquartermaster.settings.alerts"), x + ax, y + bodyY() + 4, TEXT_STRONG, false);
        int mask = menu.getAlertMask();
        for (int i = 0; i < TabletModules.ALERT_KINDS; i++) {
            int ry = alertRowY(i);
            boolean on = TabletModules.alertOn(mask, i);
            smallClipped(g, Component.translatable("gui.appliedquartermaster.settings.alert." + ALERT_KEYS[i]).getString(),
                    x + ax, y + ry + 3, aw - 30, on ? TEXT : TEXT_DIM);
            drawSwitch(g, x + ax + aw - 24, y + ry, on, false);
        }
    }

    /** The alert switch under the mouse, or -1. */
    private int alertSwitchAt(int mx, int my) {
        int ax = alertsX();
        int aw = contentX() + contentW() - ax;
        if (aw < 110) {
            return -1;
        }
        for (int i = 0; i < TabletModules.ALERT_KINDS; i++) {
            if (inside(mx, my, ax, alertRowY(i), aw, 12)) {
                return i;
            }
        }
        return -1;
    }

    private boolean onModulePin(int mx, int my, int module) {
        return inside(mx, my, moduleBoxX(module) + 23, moduleBoxY(), 10, 10);
    }

    // ---------------------------------------------------------------- drawing: no network

    private int noNetButtonsY() {
        return bodyY() + bodyH() / 2 + 30;
    }

    private void drawNoNetwork(GuiGraphicsExtractor g, int x, int y, int mx, int my, String message) {
        int cx = x + contentX() + contentW() / 2;
        int top = y + bodyY() + bodyH() / 2 - 52;
        inset(g, cx - 18, top, 36, 36, SLOT);
        g.pose().pushMatrix();
        g.pose().translate(cx - 12, top + 6);
        g.pose().scale(1.5f, 1.5f);
        g.item(new ItemStack(appeng.core.definitions.AEBlocks.WIRELESS_ACCESS_POINT.asItem()), 0, 0);
        g.pose().popMatrix();
        dot(g, cx + 17, top + 35, 10, false);
        var title = Component.translatable(message + ".title");
        g.text(font, title, cx - font.width(title) / 2, top + 42, TEXT_STRONG, false);
        var lines = font.split(Component.translatable(message), Math.min(260, contentW() - 20));
        int ly = top + 54;
        for (var line : lines) {
            g.text(font, line, cx - font.width(line) / 2, ly, TEXT_DIM, false);
            ly += 10;
        }
        String settings = Component.translatable("gui.appliedquartermaster.tab.settings").getString();
        int w = font.width(settings) + 14;
        int bx = contentX() + contentW() / 2 - w / 2;
        primaryButton(g, x + bx, y + Math.max(noNetButtonsY(), ly - y + 4), w, settings,
                inside(mx, my, bx, Math.max(noNetButtonsY(), ly - y + 4), w, TOOL));
    }

    // ---------------------------------------------------------------- drawing: storage apps

    private void drawGridWell(GuiGraphicsExtractor g, int x, int y) {
        int barX = gridX() + gridW() + 3;
        inset(g, x + barX, y + gridY() - 1, SCROLL_W, gridH() + 2, SHADOW_2);
        int total = totalRows();
        int knobH = Math.max(10, total <= rows ? gridH() : gridH() * rows / total);
        int knobY = total <= rows ? 0 : (gridH() - knobH) * scroll / (total - rows);
        raised(g, x + barX + 1, y + gridY() + knobY, SCROLL_W - 2, knobH, total <= rows ? SLOT : FACE);
    }

    private void drawStorage(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var kind = kind();
        if (!menu.isUnlocked(kind)) {
            centeredMessage(g, x, y, Component.translatable("gui.appliedquartermaster.tablet.no_block." + kind.id()));
            return;
        }
        drawGridWell(g, x, y);
        int s = size();
        int cols = cols(s);
        int cw = cellW(s);
        int hovered = cellAt(mx, my);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int index = (scroll + r) * cols + c;
                if (index >= cells.size()) {
                    break;
                }
                var cell = cells.get(index);
                int cx = x + gridX() + c * cw;
                int cy = y + gridY() + r * CELL_H[s];
                int iconSize = 16 * SCALE[s];
                int ix = cx + (cw - iconSize) / 2;
                int iy = cy + (s == 0 ? 2 : (CELL_H[s] - iconSize) / 2);
                if (cell.entry() < 0) {
                    freeSpot(g, ix, iy, iconSize);
                    continue;
                }
                if (s < 2) {
                    inset(g, cx + 1, cy + 1, cw - 2, CELL_H[s] - 2, index == hovered ? SELECT : SLOT);
                } else if (index == hovered) {
                    g.fill(cx, cy, cx + 18, cy + 18, HOVER);
                }
                g.pose().pushMatrix();
                g.pose().translate(ix, iy);
                g.pose().scale(SCALE[s], SCALE[s]);
                g.item(cell.stack(), 0, 0);
                g.itemDecorations(font, cell.stack(), 0, 0);
                g.pose().popMatrix();
                if (s == 0) {
                    smallLines(g, cell.stack().getHoverName().getString(), cx + cw / 2, iy + iconSize + 1, cw - 4, 1, TEXT);
                }
            }
        }
    }

    // ---------------------------------------------------------------- drawing: Wireless Terminal

    private static final int TERM_CELL = 20;
    private static final int TERM_SIDE = 150;
    private static final int[] AMOUNT_STEPS = {1, 4, 8, 16, 32, 64, 128, 256, 512, 1024};
    private int termSort;
    private boolean termCraftableOnly;
    private int termScroll;
    private int termBuilt = -1;
    private String termBuiltSearch = "";
    private final List<Integer> termCells = new ArrayList<>();
    /** The selected item (kept by item, so it survives refreshes and re-sorting). */
    private ItemStack termSelected = ItemStack.EMPTY;
    private int termAmount = 1;

    private int termSideX() {
        return contentX() + contentW() - TERM_SIDE;
    }

    private int termGridX() {
        return contentX();
    }

    private int termGridY() {
        return bodyY() + 3;
    }

    private int termCols() {
        return Math.max(1, (termSideX() - 6 - SCROLL_W - termGridX()) / TERM_CELL);
    }

    private int termRows() {
        return Math.max(1, (bodyH() - 6) / TERM_CELL);
    }

    private int termTakeY() {
        return termGridY() + 40;
    }

    private int termCraftY() {
        return termTakeY() + TOOL + 4;
    }

    private void rebuildTerminal() {
        var view = menu.getTerminal();
        String text = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        int version = menu.getViewVersion() * 31 + termSort * 7 + (termCraftableOnly ? 1 : 0);
        if (view == null || (termBuilt == version && text.equals(termBuiltSearch))) {
            return;
        }
        termBuilt = version;
        termBuiltSearch = text;
        termCells.clear();
        boolean modSearch = text.startsWith("@");
        String needle = modSearch ? text.substring(1) : text;
        for (int i = 0; i < view.entries().size(); i++) {
            var e = view.entries().get(i);
            if (termCraftableOnly && !e.craftable()) {
                continue;
            }
            if (!needle.isEmpty()) {
                var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.item().getItem());
                String hay = modSearch ? id.getNamespace() : e.item().getHoverName().getString().toLowerCase(Locale.ROOT);
                if (!hay.contains(needle)) {
                    continue;
                }
            }
            termCells.add(i);
        }
        if (termSort != 0) {
            Comparator<Integer> byName = Comparator.comparing(i -> view.entries().get(i).item().getHoverName().getString().toLowerCase(Locale.ROOT));
            if (termSort == 2) {
                Comparator<Integer> byMod = Comparator.comparing(i ->
                        net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(view.entries().get(i).item().getItem()).getNamespace());
                termCells.sort(byMod.thenComparing(byName));
            } else {
                termCells.sort(byName);
            }
        }
    }

    private int termTotalRows() {
        return (termCells.size() + termCols() - 1) / termCols();
    }

    private void termScrollTo(int my) {
        int total = termTotalRows() - termRows();
        if (total > 0) {
            double f = (my - termGridY()) / (double) (termRows() * TERM_CELL);
            termScroll = (int) Math.round(Math.max(0, Math.min(1, f)) * total);
        }
    }

    /** Index into the payload's entries under the mouse, or -1. */
    private int termEntryAt(int mx, int my) {
        if (!inside(mx, my, termGridX(), termGridY(), termCols() * TERM_CELL, termRows() * TERM_CELL)) {
            return -1;
        }
        int index = (termScroll + (my - termGridY()) / TERM_CELL) * termCols() + (mx - termGridX()) / TERM_CELL;
        return index < termCells.size() ? termCells.get(index) : -1;
    }

    private io.github.moosasharwaan.appliedquartermaster.network.TerminalViewPayload.Entry selectedEntry() {
        var view = menu.getTerminal();
        if (view == null || termSelected.isEmpty()) {
            return null;
        }
        for (var e : view.entries()) {
            if (ItemStack.isSameItemSameComponents(e.item(), termSelected)) {
                return e;
            }
        }
        return null;
    }

    private void tiny(GuiGraphicsExtractor g, String text, int right, int y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(right - font.width(text) * 0.5f, y);
        g.pose().scale(0.5f, 0.5f);
        g.text(font, text, 0, 0, color, true);
        g.pose().popMatrix();
    }

    private void drawTerminal(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var view = menu.getTerminal();
        if (view == null) {
            centeredMessage(g, x, y, Component.translatable("gui.appliedquartermaster.terminal.loading"));
            return;
        }
        rebuildTerminal();
        int cols = termCols();
        int rows = termRows();
        termScroll = Math.max(0, Math.min(termScroll, termTotalRows() - rows));
        int gx = x + termGridX();
        int gy = y + termGridY();
        // Grid and scroll bar.
        inset(g, gx - 1, gy - 1, cols * TERM_CELL + 2, rows * TERM_CELL + 2, SHADOW_2);
        int barX = gx + cols * TERM_CELL + 3;
        inset(g, barX, gy - 1, SCROLL_W, rows * TERM_CELL + 2, SHADOW_2);
        int total = termTotalRows();
        int barH = rows * TERM_CELL;
        int knobH = Math.max(10, total <= rows ? barH : barH * rows / total);
        int knobY = total <= rows ? 0 : (barH - knobH) * termScroll / (total - rows);
        raised(g, barX + 1, gy + knobY, SCROLL_W - 2, knobH, total <= rows ? SLOT : FACE);
        int hover = termEntryAt(mx, my);
        var selected = selectedEntry();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int index = (termScroll + r) * cols + c;
                int cx = gx + c * TERM_CELL;
                int cy = gy + r * TERM_CELL;
                g.fill(cx + 1, cy + 1, cx + TERM_CELL - 1, cy + TERM_CELL - 1, SLOT);
                if (index >= termCells.size()) {
                    continue;
                }
                var e = view.entries().get(termCells.get(index));
                boolean isSelected = selected != null && e == selected;
                if (isSelected) {
                    g.fill(cx + 1, cy + 1, cx + TERM_CELL - 1, cy + TERM_CELL - 1, SELECT);
                    g.outline(cx, cy, TERM_CELL, TERM_CELL, PURPLE_LIGHT);
                } else if (termCells.get(index) == hover) {
                    g.fill(cx + 1, cy + 1, cx + TERM_CELL - 1, cy + TERM_CELL - 1, BUTTON_HOVER);
                }
                g.item(e.item(), cx + 2, cy + 2);
                if (e.amount() == 0) {
                    tiny(g, Component.translatable("gui.appliedquartermaster.terminal.craft").getString(), cx + TERM_CELL - 1,
                            cy + TERM_CELL - 5, PURPLE_LIGHT);
                } else if (e.amount() > 1) {
                    tiny(g, formatCount(e.amount()), cx + TERM_CELL - 1, cy + TERM_CELL - 5, TEXT_STRONG);
                }
            }
        }
        if (termCells.isEmpty()) {
            smallWrapped(g, Component.translatable(view.entries().isEmpty() ? "gui.appliedquartermaster.terminal.empty"
                    : "gui.appliedquartermaster.terminal.no_match").getString(), gx + 6, gy + 6, cols * TERM_CELL - 12, 4, TEXT_DIM);
        }

        // Side panel: the selected item, then crafting.
        int sx = x + termSideX();
        int sy = gy;
        g.fill(sx, sy - 1, sx + TERM_SIDE, y + bodyY() + bodyH() - 2, RAISED);
        if (selected != null) {
            g.item(selected.item(), sx + 4, sy + 3);
            smallWrapped(g, selected.item().getHoverName().getString(), sx + 24, sy + 3, TERM_SIDE - 28, 2, TEXT);
            String stored = selected.amount() == 0 ? Component.translatable("gui.appliedquartermaster.terminal.none_stored").getString()
                    : Component.translatable("gui.appliedquartermaster.terminal.stored", String.format(Locale.ROOT, "%,d", selected.amount())).getString();
            small(g, stored, sx + 24, sy + 19, selected.amount() == 0 ? AMBER_TEXT : GREEN_TEXT);
            var mod = net.neoforged.fml.ModList.get().getModContainerById(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(selected.item().getItem()).getNamespace())
                    .map(m -> m.getModInfo().getDisplayName()).orElse("Minecraft");
            smallClipped(g, mod, sx + 24, sy + 27, TERM_SIDE - 28, TEXT_DIM);
            int bw = (TERM_SIDE - 11) / 2;
            boolean canTake = selected.amount() > 0;
            textButton(g, sx + 4, y + termTakeY(), bw, Component.translatable("gui.appliedquartermaster.terminal.take_1").getString(),
                    canTake && inside(mx, my, termSideX() + 4, termTakeY(), bw, TOOL));
            textButton(g, sx + 7 + bw, y + termTakeY(), bw, Component.translatable("gui.appliedquartermaster.terminal.take_stack",
                    selected.item().getMaxStackSize()).getString(), canTake && inside(mx, my, termSideX() + 7 + bw, termTakeY(), bw, TOOL));
            if (!canTake) {
                g.fill(sx + 4, y + termTakeY(), sx + TERM_SIDE - 4, y + termTakeY() + TOOL, 0x99262531);
            }
            int cy = y + termCraftY();
            if (selected.craftable()) {
                textButton(g, sx + 4, cy, 14, "−", inside(mx, my, termSideX() + 4, termCraftY(), 14, TOOL));
                inset(g, sx + 19, cy, 34, TOOL, SLOT);
                String amount = String.valueOf(termAmount);
                g.text(font, amount, sx + 36 - font.width(amount) / 2, cy + 3, TEXT, false);
                textButton(g, sx + 54, cy, 14, "+", inside(mx, my, termSideX() + 54, termCraftY(), 14, TOOL));
                primaryButton(g, sx + 71, cy, TERM_SIDE - 75, Component.translatable("gui.appliedquartermaster.terminal.craft").getString(),
                        inside(mx, my, termSideX() + 71, termCraftY(), TERM_SIDE - 75, TOOL));
            } else {
                small(g, Component.translatable("gui.appliedquartermaster.terminal.no_pattern_short").getString(), sx + 4, cy + 4, TEXT_DIM);
            }
        } else {
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.terminal.pick").getString(), sx + 4, sy + 4,
                    TERM_SIDE - 8, 4, TEXT_DIM);
        }
        int my0 = y + termCraftY() + TOOL + 4;
        if (!view.message().getString().isEmpty()) {
            smallWrapped(g, view.message().getString(), sx + 4, my0, TERM_SIDE - 8, 3, view.messageBad() ? RED_TEXT : GREEN_TEXT);
        }
        // Crafting CPUs.
        int cpuY = my0 + 22;
        g.fill(sx + 4, cpuY - 3, sx + TERM_SIDE - 4, cpuY - 2, SHADOW_2);
        g.text(font, Component.translatable("gui.appliedquartermaster.terminal.crafting"), sx + 4, cpuY, TEXT, false);
        cpuY += 11;
        if (view.cpus().isEmpty()) {
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.home.no_cpus").getString(), sx + 4, cpuY, TERM_SIDE - 8, 2, TEXT_DIM);
        }
        int bottom = y + bodyY() + bodyH() - 4;
        for (var cpu : view.cpus()) {
            if (cpuY + 10 > bottom) {
                break;
            }
            if (!cpu.busy()) {
                small(g, cpu.name().getString(), sx + 4, cpuY, TEXT_DIM);
                statusIcon(g, sx + TERM_SIDE - 40, cpuY - 1, 0);
                smallRight(g, Component.translatable("gui.appliedquartermaster.home.idle").getString(), sx + TERM_SIDE - 4, cpuY, TEXT_DIM);
                cpuY += 10;
                continue;
            }
            String job = cpu.amount() + " " + (cpu.job().isEmpty() ? cpu.jobName().getString() : cpu.job().getHoverName().getString());
            int pct = (int) Math.min(100, cpu.progress() * 100 / cpu.total());
            smallClipped(g, job, sx + 4, cpuY, TERM_SIDE - 30, TEXT);
            smallRight(g, pct + "%", sx + TERM_SIDE - 4, cpuY, TEXT_DIM);
            int barY = cpuY + 8;
            g.fill(sx + 4, barY, sx + TERM_SIDE - 4, barY + 3, SLOT);
            g.fill(sx + 4, barY, sx + 4 + (TERM_SIDE - 8) * pct / 100, barY + 3, PURPLE_LIGHT);
            String left = cpu.name().getString();
            if (cpu.progress() > 0 && cpu.progress() < cpu.total()) {
                long msLeft = cpu.elapsedMs() * (cpu.total() - cpu.progress()) / cpu.progress();
                left = Component.translatable("gui.appliedquartermaster.terminal.time_left", cpu.name(), formatSeconds(msLeft / 1000)).getString();
            }
            small(g, left, sx + 4, barY + 5, TEXT_DIM);
            cpuY += 24;
        }
    }

    private static String formatSeconds(long seconds) {
        if (seconds < 60) {
            return Math.max(1, seconds) + " s";
        }
        if (seconds < 3600) {
            return (seconds / 60) + " min";
        }
        return (seconds / 3600) + " h";
    }

    private List<Component> terminalTooltip(int mx, int my) {
        var view = menu.getTerminal();
        if (view == null) {
            return null;
        }
        int entry = termEntryAt(mx, my);
        if (entry >= 0) {
            var e = view.entries().get(entry);
            var lines = new ArrayList<Component>(getTooltipFromContainerItem(e.item()));
            lines.add(Component.translatable(e.amount() == 0 ? "gui.appliedquartermaster.terminal.none_stored"
                    : "gui.appliedquartermaster.terminal.stored", String.format(Locale.ROOT, "%,d", e.amount())).withColor(0xFFAAAAAA));
            lines.add(Component.translatable("gui.appliedquartermaster.terminal.hint_select").withColor(HINT));
            if (e.amount() > 0) {
                lines.add(Component.translatable("gui.appliedquartermaster.terminal.hint_take").withColor(HINT));
            }
            return lines;
        }
        var selected = selectedEntry();
        if (selected != null && selected.craftable() && inside(mx, my, termSideX() + 19, termCraftY(), 34, TOOL)) {
            return List.of(Component.translatable("gui.appliedquartermaster.terminal.amount_hint"));
        }
        return null;
    }

    private boolean terminalClicked(int mx, int my, int button, boolean shift, boolean carrying) {
        var view = menu.getTerminal();
        if (view == null) {
            return false;
        }
        int entry = termEntryAt(mx, my);
        if (carrying && inside(mx, my, termGridX(), termGridY(), termCols() * TERM_CELL, termRows() * TERM_CELL)) {
            send(TabletActionPayload.TERM_STORE, -1, ItemStack.EMPTY, 0);
            playClick();
            return true;
        }
        if (entry >= 0) {
            var e = view.entries().get(entry);
            if (!ItemStack.isSameItemSameComponents(termSelected, e.item())) {
                termAmount = 1;
            }
            termSelected = e.item().copy();
            if (e.amount() > 0 && (shift || button == 1)) {
                send(TabletActionPayload.TERM_TAKE, -1, e.item(), shift ? e.item().getMaxStackSize() : 1);
            }
            playClick();
            return true;
        }
        var selected = selectedEntry();
        if (selected == null || carrying) {
            return false;
        }
        int bw = (TERM_SIDE - 11) / 2;
        if (selected.amount() > 0 && inside(mx, my, termSideX() + 4, termTakeY(), bw, TOOL)) {
            send(TabletActionPayload.TERM_TAKE, -1, selected.item(), 1);
            playClick();
            return true;
        }
        if (selected.amount() > 0 && inside(mx, my, termSideX() + 7 + bw, termTakeY(), bw, TOOL)) {
            send(TabletActionPayload.TERM_TAKE, -1, selected.item(), selected.item().getMaxStackSize());
            playClick();
            return true;
        }
        if (selected.craftable()) {
            if (inside(mx, my, termSideX() + 4, termCraftY(), 14, TOOL) || inside(mx, my, termSideX() + 54, termCraftY(), 14, TOOL)) {
                boolean up = mx >= termSideX() + 54;
                int next = termAmount;
                if (up) {
                    for (int step : AMOUNT_STEPS) {
                        if (step > termAmount) {
                            next = step;
                            break;
                        }
                    }
                } else {
                    next = 1;
                    for (int step : AMOUNT_STEPS) {
                        if (step < termAmount) {
                            next = step;
                        }
                    }
                }
                termAmount = next;
                playClick();
                return true;
            }
            if (inside(mx, my, termSideX() + 71, termCraftY(), TERM_SIDE - 75, TOOL)) {
                send(TabletActionPayload.TERM_CRAFT, -1, selected.item(), termAmount);
                playClick();
                return true;
            }
        }
        return false;
    }

    /** For the self-test: select an item. */
    void selectTerminalItem(ItemStack stack) {
        termSelected = stack.copy();
        termAmount = 2;
    }

    /** For the self-test: select the n-th item shown. */
    void selectTerminalItem(int n) {
        rebuildTerminal();
        var view = menu.getTerminal();
        if (view != null && n < termCells.size()) {
            termSelected = view.entries().get(termCells.get(n)).item().copy();
        }
    }

    // ---------------------------------------------------------------- drawing: Tools (loadouts)

    /** Rename box entries at or below this are loadouts ({@code RENAME_LOADOUT - index}). */
    private static final int RENAME_LOADOUT = -1000;
    private static final int LO_W = 140;
    private static final int LO_CARD_H = 28;
    private static final int RACK_CELL = 26;
    private static final int STRIP_H = 38;
    private int selectedLoadout;
    private int rackScroll;

    private int stripY() {
        return bodyY() + bodyH() - STRIP_H - 1;
    }

    private int loTop() {
        return bodyY() + 14;
    }

    private int loCardY(int i) {
        return loTop() + i * (LO_CARD_H + 3);
    }

    private int loNewY() {
        int n = Math.min(menu.getLoadouts().size(), io.github.moosasharwaan.appliedquartermaster.tablet.Loadout.MAX);
        return loCardY(n);
    }

    private boolean canAddLoadout() {
        return menu.getLoadouts().size() < io.github.moosasharwaan.appliedquartermaster.tablet.Loadout.MAX;
    }

    private int rackX() {
        return contentX() + LO_W + 8;
    }

    private int rackW() {
        return contentX() + contentW() - rackX();
    }

    private int rackCols() {
        return Math.max(1, rackW() / RACK_CELL);
    }

    private int rackRows() {
        return Math.max(1, (stripY() - 4 - loTop()) / RACK_CELL);
    }

    /** Rack cells: the tools on the racks, then the empty spots of tools that are with you. Index or -1. */
    private int rackCellAt(int mx, int my) {
        var view = menu.getTools();
        if (view == null || !inside(mx, my, rackX(), loTop(), rackCols() * RACK_CELL, rackRows() * RACK_CELL)) {
            return -1;
        }
        int index = (rackScroll + (my - loTop()) / RACK_CELL) * rackCols() + (mx - rackX()) / RACK_CELL;
        return index < view.tools().size() + view.away().size() ? index : -1;
    }

    private int loadoutAt(int mx, int my) {
        var list = menu.getLoadouts();
        for (int i = 0; i < list.size(); i++) {
            if (inside(mx, my, contentX(), loCardY(i), LO_W, LO_CARD_H)) {
                return i;
            }
        }
        return -1;
    }

    private io.github.moosasharwaan.appliedquartermaster.tablet.Loadout selected() {
        var list = menu.getLoadouts();
        if (list.isEmpty()) {
            return null;
        }
        selectedLoadout = Math.max(0, Math.min(selectedLoadout, list.size() - 1));
        return list.get(selectedLoadout);
    }

    /** The strip's buttons: 0 Equip, 1 Save hotbar, 2 Return all, 3 Delete. */
    private int[] stripButton(int i) {
        int w = 80;
        int right = contentX() + contentW() - 4;
        int bx = right - (i % 2 == 0 ? 2 * w + 3 : w);
        int by = stripY() + 4 + (i / 2) * (TOOL + 2);
        return new int[] {bx, by, w};
    }

    private int stripButtonAt(int mx, int my) {
        boolean hasLoadout = selected() != null;
        for (int i = 0; i < 4; i++) {
            if (!hasLoadout && i != 2) {
                continue;
            }
            int[] b = stripButton(hasLoadout ? i : 3);
            if (inside(mx, my, b[0], b[1], b[2], TOOL)) {
                return i;
            }
        }
        return -1;
    }

    private int stripSlotX(int i) {
        return contentX() + 106 + i * 18;
    }

    private int stripSlotAt(int mx, int my) {
        for (int i = 0; i < 9; i++) {
            if (inside(mx, my, stripSlotX(i), stripY() + 10, 18, 18)) {
                return i;
            }
        }
        return -1;
    }

    private void drawLoadouts(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var loadouts = menu.getLoadouts();
        var current = selected();
        // Left: the loadouts.
        g.text(font, Component.translatable("gui.appliedquartermaster.tools.loadouts"), x + contentX(), y + bodyY() + 3, TEXT, false);
        int hoverCard = loadoutAt(mx, my);
        for (int i = 0; i < loadouts.size(); i++) {
            var lo = loadouts.get(i);
            int cx = x + contentX();
            int cy = y + loCardY(i);
            boolean sel = i == selectedLoadout;
            g.fill(cx, cy, cx + LO_W, cy + LO_CARD_H, sel ? PURPLE_LIGHT : CASE_OUTLINE);
            g.fill(cx + 1, cy + 1, cx + LO_W - 1, cy + LO_CARD_H - 1, sel ? SELECT : i == hoverCard ? BUTTON_HOVER : RAISED);
            g.text(font, shortName(lo.name(), 84), cx + 4, cy + 3, TEXT, false);
            String keys = lo.keys().isEmpty() ? "" : Component.translatable("gui.appliedquartermaster.tools.keys", lo.keys()).getString();
            smallRight(g, keys, cx + LO_W - 4, cy + 4, TEXT_DIM);
            for (int k = 0; k < 9; k++) {
                var stack = lo.slot(k);
                int ix = cx + 4 + k * 14;
                int iy = cy + 14;
                if (stack.isEmpty()) {
                    g.fill(ix + 5, iy + 5, ix + 7, iy + 7, SHADOW_2);
                    continue;
                }
                g.pose().pushMatrix();
                g.pose().translate(ix, iy);
                g.pose().scale(0.75f, 0.75f);
                g.item(stack, 0, 0);
                g.pose().popMatrix();
            }
        }
        if (canAddLoadout()) {
            String label = Component.translatable("gui.appliedquartermaster.tools.new_loadout").getString();
            textButton(g, x + contentX(), y + loNewY(), LO_W, label, inside(mx, my, contentX(), loNewY(), LO_W, TOOL));
        }
        if (loadouts.isEmpty()) {
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.tools.no_loadouts").getString(),
                    x + contentX() + 2, y + loNewY() + TOOL + 5, LO_W - 4, 6, TEXT_DIM);
        }

        // Right: on the rack.
        var view = menu.getTools();
        g.text(font, Component.translatable("gui.appliedquartermaster.tools.on_rack"), x + rackX(), y + bodyY() + 3, TEXT, false);
        if (view != null) {
            int total = view.tools().size() + view.away().size();
            int cols = rackCols();
            int visible = rackRows() * cols;
            rackScroll = Math.max(0, Math.min(rackScroll, (total + cols - 1) / cols - rackRows()));
            int hover = rackCellAt(mx, my);
            for (int i = 0; i < visible; i++) {
                int index = rackScroll * cols + i;
                if (index >= total) {
                    break;
                }
                int cx = x + rackX() + (i % cols) * RACK_CELL;
                int cy = y + loTop() + (i / cols) * RACK_CELL;
                int s = RACK_CELL - 2;
                boolean away = index >= view.tools().size();
                var stack = away ? view.away().get(index - view.tools().size()) : view.tools().get(index);
                if (away) {
                    dashed(g, cx, cy, s, s, LIGHT);
                } else {
                    boolean inLoadout = current != null && inLoadout(current, stack);
                    inset(g, cx, cy, s, s, index == hover ? SELECT : SLOT);
                    if (inLoadout) {
                        g.outline(cx, cy, s, s, PURPLE_LIGHT);
                    }
                }
                g.item(stack, cx + (s - 16) / 2, cy + (s - 16) / 2);
                if (away) {
                    g.fill(cx + 1, cy + 1, cx + s - 1, cy + s - 1, 0xB0262531);
                } else {
                    g.itemDecorations(font, stack, cx + (s - 16) / 2, cy + (s - 16) / 2);
                }
            }
            if (total == 0) {
                smallWrapped(g, Component.translatable("gui.appliedquartermaster.tools.rack_empty").getString(),
                        x + rackX(), y + loTop() + 4, rackW() - 4, 4, TEXT_DIM);
            }
        }

        // Bottom strip: the selected loadout.
        int sy = y + stripY();
        g.fill(x + contentX(), sy, x + contentX() + contentW(), sy + STRIP_H, POCKETS);
        if (current != null) {
            g.text(font, shortName(current.name(), 98), x + contentX() + 4, sy + 4, TEXT, false);
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.tools.goes_home").getString(),
                    x + contentX() + 4, sy + 16, 98, 3, TEXT_DIM);
            var inventory = minecraft.player.getInventory();
            for (int i = 0; i < 9; i++) {
                int sx = x + stripSlotX(i);
                var want = current.slot(i);
                inset(g, sx, sy + 10, 18, 18, want.isEmpty() ? SLOT : SELECT);
                if (!want.isEmpty()) {
                    g.outline(sx, sy + 10, 18, 18, PURPLE_LIGHT);
                }
                small(g, String.valueOf(i + 1), sx + 1, sy + 3, TEXT_DIM);
                if (!want.isEmpty()) {
                    g.item(want, sx + 1, sy + 11);
                    // Already in place: a small tick.
                    var have = inventory.getItem(i);
                    if (!have.isEmpty() && io.github.moosasharwaan.appliedquartermaster.storage.StorageBlockEntity.isSameTool(have, want)
                            || ItemStack.isSameItemSameComponents(have, want)) {
                        statusIcon(g, sx + 11, sy + 10, 1);
                    }
                }
            }
            String[] labels = {
                    Component.translatable("gui.appliedquartermaster.tools.equip", current.name()).getString(),
                    Component.translatable("gui.appliedquartermaster.tools.save_hotbar").getString(),
                    Component.translatable("gui.appliedquartermaster.tools.return_all").getString(),
                    Component.translatable("gui.appliedquartermaster.tools.delete").getString()};
            for (int i = 0; i < 4; i++) {
                int[] b = stripButton(i);
                boolean hover = inside(mx, my, b[0], b[1], b[2], TOOL);
                String label = labels[i];
                if (font.width(label) > b[2] - 6) {
                    label = font.plainSubstrByWidth(label, b[2] - 10) + "…";
                }
                if (i == 0) {
                    primaryButton(g, x + b[0], y + b[1], b[2], label, hover);
                } else {
                    textButton(g, x + b[0], y + b[1], b[2], label, hover);
                }
            }
        } else {
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.tools.strip_empty").getString(),
                    x + contentX() + 4, sy + 6, contentW() - 110, 3, TEXT_DIM);
            int[] b = stripButton(3);
            textButton(g, x + b[0], y + b[1], b[2], Component.translatable("gui.appliedquartermaster.tools.return_all").getString(),
                    inside(mx, my, b[0], b[1], b[2], TOOL));
        }
    }

    private static boolean inLoadout(io.github.moosasharwaan.appliedquartermaster.tablet.Loadout lo, ItemStack stack) {
        for (int i = 0; i < 9; i++) {
            if (io.github.moosasharwaan.appliedquartermaster.storage.StorageBlockEntity.isSameTool(lo.slot(i), stack)) {
                return true;
            }
        }
        return false;
    }

    /** A dashed outline: an empty spot that is kept for a tool. */
    private static void dashed(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        for (int i = 0; i < w; i += 4) {
            g.fill(x + i, y, x + Math.min(w, i + 2), y + 1, color);
            g.fill(x + i, y + h - 1, x + Math.min(w, i + 2), y + h, color);
        }
        for (int i = 0; i < h; i += 4) {
            g.fill(x, y + i, x + 1, y + Math.min(h, i + 2), color);
            g.fill(x + w - 1, y + i, x + w, y + Math.min(h, i + 2), color);
        }
    }

    private List<Component> loadoutsTooltip(int mx, int my) {
        var view = menu.getTools();
        int cell = rackCellAt(mx, my);
        if (cell >= 0 && view != null) {
            if (cell >= view.tools().size()) {
                var stack = view.away().get(cell - view.tools().size());
                return List.of(stack.getHoverName(),
                        Component.translatable("gui.appliedquartermaster.tools.with_you").withColor(0xFFAAAAAA),
                        Component.translatable("gui.appliedquartermaster.tools.with_you_hint").withColor(HINT));
            }
            var lines = new ArrayList<Component>(getTooltipFromContainerItem(view.tools().get(cell)));
            lines.add(Component.translatable("gui.appliedquartermaster.tools.hint_take").withColor(HINT));
            return lines;
        }
        int card = loadoutAt(mx, my);
        if (card >= 0) {
            var lo = menu.getLoadouts().get(card);
            var lines = new ArrayList<Component>();
            lines.add(Component.literal(lo.name()));
            for (int i = 0; i < 9; i++) {
                if (!lo.slot(i).isEmpty()) {
                    lines.add(Component.literal((i + 1) + "  ").append(lo.slot(i).getHoverName()).withColor(0xFFAAAAAA));
                }
            }
            lines.add(Component.translatable("gui.appliedquartermaster.tools.hint_card").withColor(HINT));
            return lines;
        }
        var current = selected();
        int slot = current == null ? -1 : stripSlotAt(mx, my);
        if (slot >= 0 && !current.slot(slot).isEmpty()) {
            return getTooltipFromContainerItem(current.slot(slot));
        }
        int button = stripButtonAt(mx, my);
        if (button >= 0) {
            return List.of(Component.translatable("gui.appliedquartermaster.tools.button_tooltip." + button));
        }
        if (canAddLoadout() && inside(mx, my, contentX(), loNewY(), LO_W, TOOL)) {
            return List.of(Component.translatable("gui.appliedquartermaster.tools.new_loadout_tooltip"));
        }
        return null;
    }

    private boolean loadoutsClicked(int mx, int my, int button) {
        var view = menu.getTools();
        int cell = rackCellAt(mx, my);
        if (cell >= 0 && view != null) {
            if (cell < view.tools().size()) {
                send(TabletActionPayload.RACK_TAKE, cell, view.tools().get(cell), 0);
                playClick();
            }
            return true;
        }
        int card = loadoutAt(mx, my);
        if (card >= 0) {
            selectedLoadout = card;
            if (button == 1) {
                startRename(RENAME_LOADOUT - card, menu.getLoadouts().get(card).name());
            }
            playClick();
            return true;
        }
        if (canAddLoadout() && inside(mx, my, contentX(), loNewY(), LO_W, TOOL)) {
            String name = Component.translatable("gui.appliedquartermaster.tools.default_name", menu.getLoadouts().size() + 1).getString();
            send(TabletActionPayload.LOADOUT_NEW, -1, ItemStack.EMPTY, 0, name);
            selectedLoadout = menu.getLoadouts().size();
            playClick();
            return true;
        }
        int strip = stripButtonAt(mx, my);
        if (strip >= 0) {
            switch (strip) {
                case 0 -> send(TabletActionPayload.LOADOUT_EQUIP, selectedLoadout, ItemStack.EMPTY, 0);
                case 1 -> send(TabletActionPayload.LOADOUT_SAVE, selectedLoadout, ItemStack.EMPTY, 0);
                case 2 -> send(TabletActionPayload.RETURN_ALL, -1, ItemStack.EMPTY, 0);
                default -> {
                    send(TabletActionPayload.LOADOUT_DELETE, selectedLoadout, ItemStack.EMPTY, 0);
                    selectedLoadout = Math.max(0, selectedLoadout - 1);
                }
            }
            playClick();
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- drawing: Network (devices)

    private static String formatAe(double value) {
        if (value >= 1e15) {
            return String.format(Locale.ROOT, "%.1fP", value / 1e15);
        }
        if (value >= 1e12) {
            return String.format(Locale.ROOT, "%.1fT", value / 1e12);
        }
        if (value >= 1_000_000_000) {
            return String.format(Locale.ROOT, "%.1fG", value / 1_000_000_000);
        }
        if (value >= 1_000_000) {
            return String.format(Locale.ROOT, "%.1fM", value / 1_000_000);
        }
        if (value >= 10_000) {
            return String.format(Locale.ROOT, "%.1fk", value / 1_000);
        }
        return String.format(Locale.ROOT, value >= 100 ? "%.0f" : "%.1f", value);
    }

    private static String stateKey(int state) {
        return switch (state) {
            case DevicesViewPayload.ACTIVE -> "active";
            case DevicesViewPayload.NO_CHANNEL -> "no_channel";
            case DevicesViewPayload.BOOTING -> "booting";
            default -> "no_power";
        };
    }

    private void drawDevices(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var view = menu.getDevices();
        if (view == null) {
            return;
        }
        drawGridWell(g, x, y);
        boolean list = view.inType();
        int s = size();
        int cw = cellW(s);
        int hovered = cellAt(mx, my);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols(s); c++) {
                int index = (scroll + r) * cols(s) + c;
                if (index >= cells.size()) {
                    break;
                }
                var e = view.entries().get(cells.get(index).entry());
                int cx = x + gridX() + c * cw;
                int cy = y + gridY() + r * CELL_H[s];
                if (list) {
                    drawDeviceRow(g, e, cx, cy, cw, index == hovered);
                } else {
                    drawDeviceKind(g, e, cx, cy, cw, index == hovered);
                }
            }
        }
    }

    private void drawDeviceKind(GuiGraphicsExtractor g, DevicesViewPayload.Entry e, int cx, int cy, int cw, boolean hover) {
        boolean ok = e.active() == e.count();
        inset(g, cx + 1, cy + 1, cw - 2, CELL_H[S_DEVICE_KINDS] - 2, hover ? SELECT : SLOT);
        if (!ok) {
            g.outline(cx + 1, cy + 1, cw - 2, CELL_H[S_DEVICE_KINDS] - 2, 0xFF8A3A33);
        }
        int ix = cx + (cw - 32) / 2;
        int iy = cy + 4;
        g.pose().pushMatrix();
        g.pose().translate(ix, iy);
        g.pose().scale(2, 2);
        g.item(e.icon(), 0, 0);
        g.pose().popMatrix();
        dot(g, cx + cw - 7.5f, cy + 7.5f, 6, ok);
        smallLines(g, e.name(), cx + cw / 2, iy + 34, cw - 4, 1, TEXT);
        int offline = e.count() - e.active();
        var sub = offline == 0
                ? Component.translatable("gui.appliedquartermaster.devices.count", e.count())
                : Component.translatable("gui.appliedquartermaster.devices.count_offline", e.count(), offline);
        smallLines(g, sub.getString(), cx + cw / 2, iy + 41, cw - 4, 1, offline == 0 ? GREEN_TEXT : RED_TEXT);
    }

    private void drawDeviceRow(GuiGraphicsExtractor g, DevicesViewPayload.Entry e, int cx, int cy, int cw, boolean hover) {
        boolean ok = e.state() == DevicesViewPayload.ACTIVE;
        raised(g, cx, cy + 1, cw, CELL_H[S_DEVICE_ROWS] - 2, hover ? SELECT : RAISED);
        if (!ok) {
            g.outline(cx, cy + 1, cw, CELL_H[S_DEVICE_ROWS] - 2, 0xFF8A3A33);
        }
        g.item(e.icon(), cx + 3, cy + 2);
        var pos = e.pos();
        String where = pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        g.text(font, where, cx + 24, cy + 6, TEXT, false);
        if (!e.dimension().isEmpty() && !e.dimension().equals("minecraft:overworld")) {
            String dim = e.dimension().contains(":") ? e.dimension().substring(e.dimension().indexOf(':') + 1) : e.dimension();
            small(g, dim, cx + 28 + font.width(where), cy + 7, TEXT_DIM);
        }
        String locate = Component.translatable(elsewhere(e) ? "gui.appliedquartermaster.devices.copy_button"
                : "gui.appliedquartermaster.devices.locate_button").getString();
        int lw = font.width(locate) + 10;
        textButton(g, cx + cw - lw - 3, cy + 3, lw, locate, hover);
        String right = (e.channels() > 0 ? e.channels() + " ch · " : "") + formatAe(e.power()) + " AE/t";
        int rightX = cx + cw - lw - 8 - (int) (font.width(right) * SMALL);
        small(g, right, rightX, cy + 7, TEXT_DIM);
        var state = Component.translatable("gui.appliedquartermaster.devices.state." + stateKey(e.state()));
        int chipX = Math.min(cx + Math.max(120, cw / 2 - 20), rightX - font.width(state) - 18);
        dot(g, chipX + 3, cy + 10, 6, ok);
        g.text(font, state, chipX + 9, cy + 6, ok ? GREEN_TEXT : RED_TEXT, false);
    }

    /** True for a device in another dimension than the player: no beam can show there, so its position is copied. */
    private boolean elsewhere(DevicesViewPayload.Entry e) {
        if (minecraft == null || minecraft.level == null || e.dimension().isEmpty()) {
            return false;
        }
        return !e.dimension().equals(minecraft.level.dimension().identifier().toString());
    }

    private List<Component> deviceTooltip(DevicesViewPayload view, DevicesViewPayload.Entry e) {
        var lines = new ArrayList<Component>();
        lines.add(Component.literal(e.name()));
        if (view.inType()) {
            lines.add(Component.translatable("gui.appliedquartermaster.devices.position",
                    e.pos().getX(), e.pos().getY(), e.pos().getZ(), e.dimension()).withColor(0xFFAAAAAA));
            lines.add(Component.translatable("gui.appliedquartermaster.devices.state." + stateKey(e.state())).withColor(0xFFAAAAAA));
            lines.add(Component.translatable("gui.appliedquartermaster.devices.usage", e.channels(), formatAe(e.power())).withColor(0xFFAAAAAA));
            lines.add(Component.translatable("gui.appliedquartermaster.devices.hint_locate").withColor(HINT));
        } else {
            lines.add(Component.translatable("gui.appliedquartermaster.devices.kind_detail", e.count(), e.active(),
                    e.channels(), formatAe(e.power())).withColor(0xFFAAAAAA));
            lines.add(Component.translatable("gui.appliedquartermaster.devices.hint_open").withColor(HINT));
        }
        return lines;
    }

    // ---------------------------------------------------------------- drawing: Network (statistics)

    private static String formatCount(long value) {
        if (value >= 1_000_000_000L) {
            return String.format(Locale.ROOT, "%.1fG", value / 1e9);
        }
        if (value >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.1fM", value / 1e6);
        }
        if (value >= 10_000L) {
            return String.format(Locale.ROOT, "%.1fk", value / 1e3);
        }
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static String formatMinutes(long minutes) {
        if (minutes <= 0) {
            return Component.translatable("gui.appliedquartermaster.stats.empty_now").getString();
        }
        if (minutes < 60) {
            return "~" + minutes + " min";
        }
        if (minutes < 60 * 24) {
            return String.format(Locale.ROOT, "~%.1f h", minutes / 60.0);
        }
        return Component.translatable("gui.appliedquartermaster.stats.over_day").getString();
    }

    private static final String[] PERIOD_KEYS = {"10m", "1h", "1d"};

    private int periodX(int i) {
        int right = contentX() + contentW() - 4;
        return right - (3 - i) * 24;
    }

    private int statsPanelsY() {
        return bodyY() + 48;
    }

    private void drawStats(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var stats = menu.getStats();
        if (stats == null) {
            centeredMessage(g, x, y, Component.translatable("gui.appliedquartermaster.stats.loading"));
            return;
        }
        var st = stats.storage();
        int cardsY = bodyY() + 3;
        int gap = 4;
        int cardW = (contentW() - 3 * gap) / 4;
        // Storage used
        statCard(g, x + contentX(), y + cardsY, cardW,
                Component.translatable("gui.appliedquartermaster.stats.storage").getString(),
                st.totalBytes() > 0 ? formatCount(st.usedBytes()) + " / " + formatCount(st.totalBytes()) : "-",
                st.totalBytes() > 0 ? st.usedBytes() / (double) st.totalBytes() : -1, PURPLE,
                Component.translatable("gui.appliedquartermaster.stats.storage_hint",
                        formatCount(Math.max(0, st.totalBytes() - st.usedBytes())), st.freeCellSlots()).getString());
        // Item types
        statCard(g, x + contentX() + (cardW + gap), y + cardsY, cardW,
                Component.translatable("gui.appliedquartermaster.stats.types").getString(),
                st.totalTypes() > 0 ? st.usedTypes() + " / " + st.totalTypes() : String.valueOf(st.itemTypes()),
                st.totalTypes() > 0 ? st.usedTypes() / (double) st.totalTypes() : -1, PURPLE,
                Component.translatable("gui.appliedquartermaster.stats.types_hint", Math.max(0, st.totalTypes() - st.usedTypes())).getString());
        // Items stored
        statCard(g, x + contentX() + 2 * (cardW + gap), y + cardsY, cardW,
                Component.translatable("gui.appliedquartermaster.stats.items").getString(),
                String.format(Locale.ROOT, "%,d", st.items()), -1, PURPLE,
                Component.translatable("gui.appliedquartermaster.stats.items_hint", formatCount(Math.round(st.fluidBuckets())),
                        st.cells(), st.drives() + st.chests()).getString());
        // Energy
        var en = stats.energy();
        var grid = stats.grid();
        statCard(g, x + contentX() + 3 * (cardW + gap), y + cardsY, cardW,
                Component.translatable("gui.appliedquartermaster.stats.energy").getString(),
                formatAe(en.stored()) + " AE",
                en.max() > 0 ? en.stored() / en.max() : -1, SWITCH_ON,
                Component.translatable(grid.controller() == DevicesViewPayload.CONTROLLER_ONLINE
                        ? "gui.appliedquartermaster.stats.controller_online" : "gui.appliedquartermaster.stats.controller_off",
                        grid.channels()).getString());

        // Items by mod
        int py = statsPanelsY();
        int ph = bodyY() + bodyH() - py - 3;
        int modW = Math.min(170, contentW() * 2 / 5);
        int px = contentX();
        raised(g, x + px, y + py, modW, ph, RAISED);
        g.text(font, Component.translatable("gui.appliedquartermaster.stats.by_mod"), x + px + 5, y + py + 4, TEXT_STRONG, false);
        long top = 1;
        for (var m : stats.mods()) {
            top = Math.max(top, m.items());
        }
        int ry = py + 16;
        for (var m : stats.mods()) {
            if (ry + 8 > py + ph - 2) {
                break;
            }
            String name = m.name().startsWith("#")
                    ? Component.translatable("gui.appliedquartermaster.stats.other_mods", m.name().substring(1)).getString()
                    : m.name();
            smallClipped(g, name, x + px + 5, y + ry, 52, TEXT);
            int barX = px + 60;
            int barW = modW - 60 - 56;
            g.fill(x + barX, y + ry, x + barX + barW, y + ry + 5, SLOT);
            g.fill(x + barX, y + ry, x + barX + Math.max(1, (int) (barW * m.items() / (double) top)), y + ry + 5,
                    m.name().startsWith("#") ? SHADOW : PURPLE_LIGHT);
            String count = formatCount(m.items());
            small(g, count, x + px + modW - 26 - (int) (font.width(count) * SMALL), y + ry, TEXT);
            String share = st.items() > 0 ? Math.round(m.items() * 100.0 / st.items()) + "%" : "";
            small(g, share, x + px + modW - 5 - (int) (font.width(share) * SMALL), y + ry, TEXT_DIM);
            ry += 10;
        }
        if (stats.mods().isEmpty()) {
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.stats.no_items").getString(), x + px + 5, y + py + 16, modW - 10, 3, TEXT_DIM);
        }

        // Falling stock
        int fx = px + modW + 4;
        int fw = contentX() + contentW() - fx;
        raised(g, x + fx, y + py, fw, ph, RAISED);
        g.text(font, Component.translatable("gui.appliedquartermaster.stats.falling"), x + fx + 5, y + py + 4, TEXT_STRONG, false);
        for (int i = 0; i < 3; i++) {
            int bx = periodX(i);
            boolean on = stats.period() == i;
            boolean hover = inside(mx, my, bx, py + 3, 22, 11);
            g.fill(x + bx, y + py + 3, x + bx + 22, y + py + 14, on ? PURPLE : hover ? SELECT : SLOT);
            String label = Component.translatable("gui.appliedquartermaster.stats.period." + PERIOD_KEYS[i]).getString();
            small(g, label, x + bx + 11 - (int) (font.width(label) * SMALL / 2), y + py + 6, on ? 0xFFFFFFFF : TEXT);
        }
        if (!stats.hasHistory()) {
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.stats.collecting").getString(),
                    x + fx + 5, y + py + 18, fw - 10, 4, TEXT_DIM);
            return;
        }
        long periodTicks = io.github.moosasharwaan.appliedquartermaster.devices.NetworkStats.PERIODS[stats.period()];
        String span = stats.spanTicks() + 600 < periodTicks
                ? Component.translatable("gui.appliedquartermaster.stats.span", Math.max(1, stats.spanTicks() / 1200)).getString()
                : "";
        // Column headings
        int colName = fx + 15;
        int colChange = fx + fw - 132;
        int colPct = fx + fw - 100;
        int colLeft = fx + fw - 64;
        int colEmpty = fx + fw - 5;
        int hy = py + 17;
        small(g, span.isEmpty() ? Component.translatable("gui.appliedquartermaster.stats.col_item").getString() : span, x + colName, y + hy, TEXT_DIM);
        smallRight(g, Component.translatable("gui.appliedquartermaster.stats.col_change").getString(), x + colPct - 4, y + hy, TEXT_DIM);
        smallRight(g, Component.translatable("gui.appliedquartermaster.stats.col_left").getString(), x + colLeft + 18, y + hy, TEXT_DIM);
        smallRight(g, Component.translatable("gui.appliedquartermaster.stats.col_empty").getString(), x + colEmpty, y + hy, TEXT_DIM);
        if (stats.falling().isEmpty()) {
            smallWrapped(g, Component.translatable("gui.appliedquartermaster.stats.nothing_falling").getString(),
                    x + fx + 5, y + hy + 12, fw - 10, 3, TEXT_DIM);
            return;
        }
        int rowY = hy + 9;
        for (var f : stats.falling()) {
            if (rowY + 10 > py + ph - 2) {
                break;
            }
            boolean soon = f.minutesToEmpty() < 120;
            g.fill(x + fx + 3, y + rowY - 1, x + fx + fw - 3, y + rowY + 9, soon ? 0xFF3A2A22 : SLOT);
            pixels(g, DOWN_ICON, x + fx + 4, y + rowY + 3, RED_TEXT);
            g.pose().pushMatrix();
            g.pose().translate(x + fx + 11, y + rowY);
            g.pose().scale(0.5f, 0.5f);
            g.item(f.icon(), 0, 0);
            g.pose().popMatrix();
            smallClipped(g, f.name(), x + colName + 5, y + rowY + 1, colChange - colName - 26, TEXT);
            smallRight(g, "-" + formatCount(f.before() - f.now()), x + colPct - 4, y + rowY + 1, RED_TEXT);
            String pct = f.before() > 0 ? "-" + Math.round((f.before() - f.now()) * 100.0 / f.before()) + "%" : "";
            smallRight(g, pct, x + colLeft - 10, y + rowY + 1, RED_TEXT);
            smallRight(g, formatCount(f.now()), x + colLeft + 18, y + rowY + 1, TEXT);
            smallRight(g, formatMinutes(f.minutesToEmpty()), x + colEmpty, y + rowY + 1, soon ? RED_TEXT : TEXT);
            rowY += 11;
        }
    }

    private void statCard(GuiGraphicsExtractor g, int x, int y, int w, String label, String value, double fill, int barColor, String hint) {
        raised(g, x, y, w, 42, RAISED);
        small(g, label, x + 4, y + 3, TEXT_DIM);
        g.text(font, shortName(value, w - 8), x + 4, y + 11, TEXT_STRONG, false);
        if (fill >= 0) {
            inset(g, x + 4, y + 22, w - 8, 6, SHADOW_2);
            g.fill(x + 5, y + 23, x + 5 + (int) Math.round((w - 10) * Math.min(1, fill)), y + 27, barColor);
        }
        smallClipped(g, hint, x + 4, y + 32, w - 8, TEXT_DIM);
    }

    // ---------------------------------------------------------------- drawing: Network map

    private int mapRot;
    private float mapZoom = -1;
    private float mapPanX;
    private float mapPanY;
    private NetworkMapPayload builtMapFor;
    private final List<int[]> mapOrder = new ArrayList<>();

    private int mapX() {
        return contentX();
    }

    private int mapY() {
        return bodyY() + 2;
    }

    private int mapW() {
        return contentW();
    }

    private int mapH() {
        return bodyH() - 4;
    }

    /** Rotated ground position (a, b) of a block for the current view direction. */
    private int[] rotated(NetworkMapPayload.Block b) {
        return switch (mapRot & 3) {
            case 1 -> new int[] {b.dz(), -b.dx()};
            case 2 -> new int[] {-b.dx(), -b.dz()};
            case 3 -> new int[] {-b.dz(), b.dx()};
            default -> new int[] {b.dx(), b.dz()};
        };
    }

    private float tileW() {
        return 6.5f * mapZoom;
    }

    private float tileH() {
        return 7.5f * mapZoom;
    }

    /** Screen-relative centre of a block. */
    private float[] project(NetworkMapPayload.Block b) {
        int[] r = rotated(b);
        float cx = mapX() + mapW() / 2f + mapPanX + (r[0] - r[1]) * tileW();
        float cy = mapY() + mapH() / 2f + mapPanY + (r[0] + r[1]) * tileW() / 2f - b.dy() * tileH();
        return new float[] {cx, cy};
    }

    /** Sorts blocks back to front, and picks a zoom that fits the whole network the first time. */
    private void prepareMap(NetworkMapPayload map) {
        if (map == builtMapFor && mapOrder.size() == map.blocks().size()) {
            return;
        }
        builtMapFor = map;
        if (mapZoom < 0 && !map.blocks().isEmpty()) {
            float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            for (var b : map.blocks()) {
                int[] r = rotated(b);
                float px = (r[0] - r[1]) * 6.5f;
                float py = (r[0] + r[1]) * 3.25f - b.dy() * 7.5f;
                minX = Math.min(minX, px);
                maxX = Math.max(maxX, px);
                minY = Math.min(minY, py);
                maxY = Math.max(maxY, py);
            }
            float fit = Math.min((mapW() - 30) / Math.max(1f, maxX - minX + 16), (mapH() - 30) / Math.max(1f, maxY - minY + 16));
            mapZoom = Math.max(0.35f, Math.min(4f, fit));
            mapPanX = -(minX + maxX) / 2f * mapZoom;
            mapPanY = -(minY + maxY) / 2f * mapZoom;
        }
        sortMap(map);
    }

    private void sortMap(NetworkMapPayload map) {
        mapOrder.clear();
        for (int i = 0; i < map.blocks().size(); i++) {
            var b = map.blocks().get(i);
            int[] r = rotated(b);
            mapOrder.add(new int[] {i, r[0] + r[1], b.dy()});
        }
        mapOrder.sort((p, q) -> p[1] != q[1] ? Integer.compare(p[1], q[1]) : Integer.compare(p[2], q[2]));
    }

    private void drawMap(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int vx = x + mapX();
        int vy = y + mapY();
        g.fill(vx, vy, vx + mapW(), vy + mapH(), SLOT);
        var map = menu.getMap();
        if (map == null) {
            centeredMessage(g, x, y, Component.translatable("gui.appliedquartermaster.map.loading"));
            return;
        }
        if (map.blocks().isEmpty()) {
            centeredMessage(g, x, y, Component.translatable("gui.appliedquartermaster.map.empty"));
            return;
        }
        prepareMap(map);
        int hover = mapBlockAt(mx, my);
        g.enableScissor(vx, vy, vx + mapW(), vy + mapH());
        // Faint ground grid under the network.
        float k = mapZoom;
        for (var o : mapOrder) {
            var b = map.blocks().get(o[0]);
            float[] p = project(b);
            float scale = b.cable() ? k * 0.55f : k;
            g.pose().pushMatrix();
            g.pose().translate(x + p[0] - 8 * scale, y + p[1] - 8 * scale);
            g.pose().scale(scale, scale);
            g.item(map.icons().get(b.icon()), 0, 0);
            g.pose().popMatrix();
            if (!b.cable() && b.state() != DevicesViewPayload.ACTIVE && b.state() != DevicesViewPayload.BOOTING) {
                statusIcon(g, x + (int) (p[0] + 4 * k), y + (int) (p[1] - 9 * k), 2);
            }
        }
        if (hover >= 0) {
            float[] p = project(map.blocks().get(hover));
            int s = Math.max(6, (int) (8 * k));
            g.outline(x + (int) p[0] - s, y + (int) p[1] - s, 2 * s, 2 * s, PURPLE_LIGHT);
        }
        g.disableScissor();
        // Controls: turn left, turn right, zoom out, zoom in.
        String[] labels = {"<", ">", "-", "+"};
        for (int i = 0; i < 4; i++) {
            int bx = mapX() + 4 + i * 16;
            int by = mapY() + mapH() - 18;
            textButton(g, x + bx, y + by, 14, labels[i], inside(mx, my, bx, by, 14, TOOL));
        }
        String hint = Component.translatable("gui.appliedquartermaster.map.hint").getString();
        small(g, hint, x + mapX() + mapW() - 4 - (int) (font.width(hint) * SMALL), y + mapY() + mapH() - 10, TEXT_DIM);
        if (map.hidden() > 0) {
            small(g, Component.translatable("gui.appliedquartermaster.map.hidden", map.hidden()).getString(), x + mapX() + 4, y + mapY() + 4, AMBER_TEXT);
        }
    }

    /** Index of the block under the mouse (nearest first), or -1. */
    private int mapBlockAt(int mx, int my) {
        var map = menu.getMap();
        if (!isMap() || map == null || map.blocks().isEmpty() || mapOrder.size() != map.blocks().size()
                || !inside(mx, my, mapX(), mapY(), mapW(), mapH() - 20)) {
            return -1;
        }
        float r = Math.max(4, 6.5f * mapZoom);
        for (int i = mapOrder.size() - 1; i >= 0; i--) {
            var b = map.blocks().get(mapOrder.get(i)[0]);
            float[] p = project(b);
            float rr = b.cable() ? r * 0.55f : r;
            if (Math.abs(mx - p[0]) <= rr && Math.abs(my - p[1]) <= rr * 1.15f) {
                return mapOrder.get(i)[0];
            }
        }
        return -1;
    }

    private int mapControlAt(int mx, int my) {
        for (int i = 0; i < 4; i++) {
            if (inside(mx, my, mapX() + 4 + i * 16, mapY() + mapH() - 18, 14, TOOL)) {
                return i;
            }
        }
        return -1;
    }

    private void mapControl(int control) {
        var map = menu.getMap();
        if (control == 0 || control == 1) {
            mapRot = (mapRot + (control == 0 ? 3 : 1)) & 3;
            mapPanX = 0;
            mapPanY = 0;
            mapZoom = -1;
            builtMapFor = null;
            if (map != null) {
                prepareMap(map);
            }
        } else {
            zoomMap(control == 3 ? 1.25f : 0.8f);
        }
    }

    private void zoomMap(float factor) {
        float old = mapZoom;
        mapZoom = Math.max(0.25f, Math.min(4f, mapZoom * factor));
        mapPanX *= mapZoom / old;
        mapPanY *= mapZoom / old;
    }

    private List<Component> mapTooltip(int index) {
        var map = menu.getMap();
        var b = map.blocks().get(index);
        var lines = new ArrayList<Component>();
        lines.add(Component.literal(map.names().get(b.icon())));
        lines.add(Component.literal((map.originX() + b.dx()) + ", " + (map.originY() + b.dy()) + ", " + (map.originZ() + b.dz()))
                .withColor(0xFFAAAAAA));
        if (!b.cable()) {
            lines.add(Component.translatable("gui.appliedquartermaster.devices.state." + stateKey(b.state())).withColor(
                    b.state() == DevicesViewPayload.ACTIVE ? GREEN_TEXT : RED_TEXT));
        }
        lines.add(Component.translatable("gui.appliedquartermaster.map.click_locate").withColor(HINT));
        return lines;
    }

    // ---------------------------------------------------------------- drawing: Farms

    private void drawFarms(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var view = menu.getAutomation();
        if (!menu.isPageUnlocked(TabletMenu.PAGE_AUTOMATION)) {
            centeredMessage(g, x, y, Component.translatable("gui.appliedquartermaster.tablet.no_block.automation"));
            return;
        }
        if (view == null) {
            return;
        }
        if (view.entries().isEmpty()) {
            centeredMessage(g, x, y, Component.translatable(view.inFarm() ? "gui.appliedquartermaster.automation.no_plates"
                    : "gui.appliedquartermaster.tablet.no_block.automation"));
            return;
        }
        drawGridWell(g, x, y);
        int s = size();
        int cw = cellW(s);
        int hovered = cellAt(mx, my);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols(s); c++) {
                int index = (scroll + r) * cols(s) + c;
                if (index >= cells.size()) {
                    break;
                }
                var e = view.entries().get(cells.get(index).entry());
                int cx = x + gridX() + c * cw;
                int cy = y + gridY() + r * CELL_H[s];
                if (view.inFarm()) {
                    drawPlateRow(g, e, cx, cy, cw, index == hovered, mx - (cx - x), my - (cy - y));
                } else {
                    drawFarmCard(g, e, cx, cy, cw, index == hovered);
                }
            }
        }
    }

    private void drawFarmCard(GuiGraphicsExtractor g, io.github.moosasharwaan.appliedquartermaster.network.AutomationViewPayload.Entry e,
                              int cx, int cy, int cw, boolean hover) {
        int h = CELL_H[S_FARMS] - 3;
        boolean offline = e.state() == 0;
        g.fill(cx + 1, cy + 1, cx + cw - 2, cy + 1 + h, hover ? SELECT : RAISED);
        if (offline) {
            g.outline(cx + 1, cy + 1, cw - 3, h, 0xFF8A3A33);
        }
        g.pose().pushMatrix();
        g.pose().translate(cx + 5, cy + 4);
        g.pose().scale(1.5f, 1.5f);
        g.item(e.icon(), 0, 0);
        g.pose().popMatrix();
        g.text(font, shortName(e.name(), cw - 70), cx + 33, cy + 5, TEXT, false);
        String plates = Component.translatable("gui.appliedquartermaster.automation.plates_on", e.total(), e.on()).getString();
        small(g, plates, cx + 33, cy + 16, TEXT_DIM);
        boolean allOn = e.total() > 0 && e.on() == e.total();
        drawSwitch(g, cx + cw - 30, cy + 7, e.on() > 0, offline);
        boolean good = !offline && e.on() > 0;
        statusIcon(g, cx + 5, cy + 28, offline ? 2 : good ? 1 : 0);
        String status = offline ? Component.translatable("gui.appliedquartermaster.automation.offline").getString()
                : allOn ? Component.translatable("gui.appliedquartermaster.automation.running").getString()
                : e.on() == 0 ? Component.translatable("gui.appliedquartermaster.automation.all_off_state").getString()
                : Component.translatable("gui.appliedquartermaster.automation.some_on", e.on(), e.total()).getString();
        smallClipped(g, status, cx + 15, cy + 29, cw - 20, offline ? RED_TEXT : good ? GREEN_TEXT : TEXT_DIM);
    }

    /** Plate row layout (x offsets inside the row). */
    private static final int PLATE_SWITCH_X = 150;
    private static final int PLATE_SEG_X = 230;

    private void drawPlateRow(GuiGraphicsExtractor g, io.github.moosasharwaan.appliedquartermaster.network.AutomationViewPayload.Entry e,
                              int cx, int cy, int cw, boolean hover, int rmx, int rmy) {
        int h = CELL_H[S_PLATES] - 2;
        raised(g, cx, cy + 1, cw, h, hover ? SELECT : RAISED);
        if (!e.customIcon()) {
            var face = AppliedQuartermaster.id("textures/part/redstone_plate_face_"
                    + (e.state() == 2 ? "on" : e.state() == 1 ? "off" : "offline") + ".png");
            g.blit(RenderPipelines.GUI_TEXTURED, face, cx + 4, cy + 4, 0f, 0f, 16, 16, 16, 16);
        } else {
            g.item(e.icon(), cx + 4, cy + 4);
        }
        g.text(font, shortName(e.name(), PLATE_SWITCH_X - 34), cx + 24, cy + 4, TEXT, false);
        boolean offline = e.state() == 0;
        small(g, Component.translatable(offline ? "gui.appliedquartermaster.automation.offline"
                : e.state() == 2 ? "gui.appliedquartermaster.automation.on" : "gui.appliedquartermaster.automation.off").getString(),
                cx + 24, cy + 14, offline ? RED_TEXT : e.state() == 2 ? GREEN_TEXT : TEXT_DIM);
        drawSwitch(g, cx + PLATE_SWITCH_X, cy + 6, e.state() == 2 || (offline && e.on() > 0), offline);
        small(g, Component.translatable("gui.appliedquartermaster.automation.strength").getString(), cx + PLATE_SWITCH_X + 30, cy + 9, TEXT_DIM);
        int segX = cx + Math.min(PLATE_SEG_X, cw - 90);
        for (int i = 0; i < 15; i++) {
            boolean filled = i < e.strength();
            boolean segHover = inside(rmx, rmy, segX - cx + i * 4, 4, 4, 14);
            g.fill(segX + i * 4, cy + 6, segX + i * 4 + 3, cy + 18, filled ? (e.state() == 2 ? LIGHT_RED : 0xFF7A3A3A) : segHover ? SELECT : SHADOW_2);
        }
        String strength = String.valueOf(e.strength());
        small(g, strength, segX + 64, cy + 9, TEXT);
        // Rename
        int rx = cx + cw - 18;
        button(g, rx, cy + 4, 14, 14, inside(rmx, rmy, cw - 18, 4, 14, 14), false);
        pixels(g, PENCIL_ICON, rx + 3, cy + 7, TEXT);
    }

    private int plateSegX(int cw) {
        return Math.min(PLATE_SEG_X, cw - 90);
    }

    private void drawSwitch(GuiGraphicsExtractor g, int x, int y, boolean on, boolean disabled) {
        int w = 22;
        int h = 11;
        inset(g, x, y, w, h, disabled ? SLOT : on ? SWITCH_ON : SHADOW_2);
        int kx = on ? x + w - 10 : x + 2;
        g.fill(kx, y + 2, kx + 8, y + h - 2, disabled ? LIGHT : on ? 0xFFFFFFFF : OFF_GREY);
        g.fill(kx + 7, y + 2, kx + 8, y + h - 2, SHADOW);
    }

    // ---------------------------------------------------------------- small drawing helpers

    private void centeredMessage(GuiGraphicsExtractor g, int x, int y, Component message) {
        var lines = font.split(message, Math.min(280, contentW() - 30));
        int ly = y + bodyY() + bodyH() / 2 - lines.size() * 5;
        int cx = x + contentX() + contentW() / 2;
        for (var line : lines) {
            g.text(font, line, cx - font.width(line) / 2, ly, TEXT, false);
            ly += 10;
        }
    }

    private void small(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(SMALL, SMALL);
        g.text(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    private void smallRight(GuiGraphicsExtractor g, String text, int right, int y, int color) {
        small(g, text, right - (int) Math.ceil(font.width(text) * SMALL), y, color);
    }

    private void smallClipped(GuiGraphicsExtractor g, String text, int x, int y, int width, int color) {
        int scaled = (int) (width / SMALL);
        if (font.width(text) > scaled) {
            text = font.plainSubstrByWidth(text, scaled - font.width("…")) + "…";
        }
        small(g, text, x, y, color);
    }

    private void smallWrapped(GuiGraphicsExtractor g, String text, int x, int y, int width, int maxLines, int color) {
        var lines = font.split(Component.literal(text), (int) (width / SMALL));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(SMALL, SMALL);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            g.text(font, lines.get(i), 0, i * 9, color, false);
        }
        g.pose().popMatrix();
    }

    /** Centered text at 3/4 size, wrapped to at most {@code maxLines} lines (the last one cut with an ellipsis). */
    private void smallLines(GuiGraphicsExtractor g, String text, int centerX, int y, int width, int maxLines, int color) {
        int scaledWidth = (int) (width / SMALL);
        var lines = new ArrayList<String>();
        var line = new StringBuilder();
        for (var word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.width(candidate) <= scaledWidth || line.isEmpty()) {
                line.setLength(0);
                line.append(candidate);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        g.pose().pushMatrix();
        g.pose().translate(centerX, y);
        g.pose().scale(SMALL, SMALL);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            String l = lines.get(i);
            boolean last = i == maxLines - 1 && lines.size() > maxLines;
            if (font.width(l) > scaledWidth || last) {
                l = font.plainSubstrByWidth(l, scaledWidth - font.width("…")) + "…";
            }
            g.text(font, l, -font.width(l) / 2, i * 9, color, false);
        }
        g.pose().popMatrix();
    }

    private static void freeSpot(GuiGraphicsExtractor g, int x, int y, int size) {
        int pad = size >= 32 ? 6 : size >= 24 ? 3 : 0;
        int x0 = x + pad;
        int y0 = y + pad;
        int s = size - pad * 2;
        g.fill(x0, y0, x0 + s, y0 + s, 0xFF22212C);
        g.fill(x0, y0, x0 + s, y0 + 1, SHADOW_2);
        g.fill(x0, y0, x0 + 1, y0 + s, SHADOW_2);
        g.fill(x0 + 1, y0 + s - 1, x0 + s, y0 + s, 0xFF302F3D);
        g.fill(x0 + s - 1, y0 + 1, x0 + s, y0 + s, 0xFF302F3D);
    }

    /** A status light, centred on the point: a green tick when ok, a red "!" otherwise (shape, not only colour). */
    private static void dot(GuiGraphicsExtractor g, float centerX, float centerY, float diameter, boolean ok) {
        statusIcon(g, Math.round(centerX) - 3, Math.round(centerY) - 3, ok ? 1 : 2);
    }

    /** 7x7 status icon at x, y: 0 off (hollow grey), 1 ok (green tick), 2 fault (red "!"), 3 warning (amber arrow). */
    private static void statusIcon(GuiGraphicsExtractor g, int x, int y, int kind) {
        switch (kind) {
            case 1 -> {
                g.fill(x, y, x + 7, y + 7, LIGHT_GREEN);
                pixels(g, TICK_ICON, x, y, FACE);
            }
            case 2 -> {
                g.fill(x, y, x + 7, y + 7, FAULT_RED);
                g.fill(x + 3, y + 1, x + 4, y + 4, 0xFFFFFFFF);
                g.fill(x + 3, y + 5, x + 4, y + 6, 0xFFFFFFFF);
            }
            case 3 -> {
                g.fill(x, y, x + 7, y + 7, AMBER);
                pixels(g, DOWN_ICON, x + 1, y + 2, FACE);
            }
            default -> {
                g.fill(x, y, x + 7, y + 7, OFF_GREY);
                g.fill(x + 2, y + 2, x + 5, y + 5, FACE);
            }
        }
    }

    private Component shortName(String name, int width) {
        if (font.width(name) <= width) {
            return Component.literal(name);
        }
        return Component.literal(font.plainSubstrByWidth(name, width - font.width("…")) + "…");
    }

    /** AE2-style raised button (light top-left, slate bottom-right); pressed draws it sunken and purple. */
    private static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, boolean pressed) {
        if (pressed) {
            inset(g, x, y, w, h, SELECT);
            return;
        }
        raised(g, x, y, w, h, hover ? BUTTON_HOVER : BUTTON);
    }

    private void textButton(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean hover) {
        button(g, x, y, w, TOOL, hover, false);
        g.text(font, label, x + (w - font.width(label)) / 2, y + 3, TEXT, false);
    }

    private void primaryButton(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean hover) {
        g.fill(x, y, x + w, y + TOOL, PURPLE_DARK);
        g.fill(x, y, x + w - 1, y + TOOL - 1, PURPLE_LIGHT);
        g.fill(x + 1, y + 1, x + w - 1, y + TOOL - 1, hover ? 0xFF5A4A92 : PURPLE);
        g.text(font, label, x + (w - font.width(label)) / 2, y + 3, 0xFFFFFFFF, false);
    }

    /** Two-or-more-way switch; {@code rmx}/{@code rmy} are the mouse relative to its top-left. */
    private void segmented(GuiGraphicsExtractor g, int x, int y, String[] labels, int[] widths, int selected, int rmx, int rmy) {
        int total = 2;
        for (int w : widths) {
            total += w;
        }
        inset(g, x, y, total, TOOL, SLOT);
        int ox = 1;
        for (int i = 0; i < labels.length; i++) {
            boolean on = i == selected;
            boolean hover = inside(rmx, rmy, ox, 0, widths[i], TOOL);
            if (on || hover) {
                g.fill(x + ox, y + 1, x + ox + widths[i], y + TOOL - 1, on ? PURPLE : SELECT);
            }
            g.text(font, labels[i], x + ox + (widths[i] - font.width(labels[i])) / 2, y + 3, on ? 0xFFFFFFFF : TEXT, false);
            ox += widths[i];
        }
    }

    /** Which part of the Devices | Statistics switch is under the mouse: 0, 1 or -1. */
    private String[] networkTabs() {
        return new String[] {Component.translatable("gui.appliedquartermaster.network.devices").getString(),
                Component.translatable("gui.appliedquartermaster.network.map").getString(),
                Component.translatable("gui.appliedquartermaster.network.statistics").getString()};
    }

    /** The app bar's view switch, or null when the page has none. */
    private String[] segmentLabels() {
        if (isNetwork() && !inDeviceList()) {
            return networkTabs();
        }
        if (isTerminal()) {
            return new String[] {Component.translatable("gui.appliedquartermaster.terminal.sort.amount").getString(),
                    Component.translatable("gui.appliedquartermaster.terminal.sort.name").getString(),
                    Component.translatable("gui.appliedquartermaster.terminal.sort.mod").getString(),
                    Component.translatable("gui.appliedquartermaster.terminal.craftable").getString()};
        }
        if (kind() == StorageKind.TOOLS) {
            return new String[] {Component.translatable("gui.appliedquartermaster.tools.loadouts").getString(),
                    Component.translatable("gui.appliedquartermaster.tools.rack").getString()};
        }
        return null;
    }

    private int segmentAt(int mx, int my) {
        var labels = segmentLabels();
        if (labels == null) {
            return -1;
        }
        String title = isTerminal() && terminalModule() >= 0 ? menu.getModule(terminalModule()).getHoverName().getString()
                : pageTitle(isNetwork() ? TabletMenu.PAGE_DEVICES : page()).getString();
        int ox = titleX() + 19 + Math.min(font.width(title), 52) + 6 + 1;
        for (int i = 0; i < labels.length; i++) {
            int w = font.width(labels[i]) + 10;
            if (isTerminal() && i == 3) {
                ox += 4;
            }
            if (inside(mx, my, ox, toolY(), w, TOOL)) {
                return i;
            }
            ox += w;
        }
        return -1;
    }

    /** Raised box in AE2's colours: slate outline, light top-left edge, shadow bottom-right. */
    private static void raised(GuiGraphicsExtractor g, int x, int y, int w, int h, int face) {
        g.fill(x, y, x + w, y + h, face);
        g.fill(x, y, x + w - 1, y + 1, LIGHT);
        g.fill(x, y, x + 1, y + h - 1, LIGHT);
        g.fill(x + 1, y + h - 1, x + w, y + h, SLOT_DARK);
        g.fill(x + w - 1, y + 1, x + w, y + h, SLOT_DARK);
    }

    /** Sunken box (slots, free spots, wells). */
    private static void inset(GuiGraphicsExtractor g, int x, int y, int w, int h, int face) {
        g.fill(x, y, x + w, y + h, face);
        g.fill(x, y, x + w - 1, y + 1, SLOT_DARK);
        g.fill(x, y, x + 1, y + h - 1, SLOT_DARK);
        g.fill(x + 1, y + h - 1, x + w, y + h, LIGHT);
        g.fill(x + w - 1, y + 1, x + w, y + h, LIGHT);
    }

    /** Gold pin marking the pinned app (grey when not pinned). */
    private static void pin(GuiGraphicsExtractor g, int x, int y, boolean on) {
        int head = on ? GOLD : 0xFF9A9A9A;
        int dark = on ? GOLD_DARK : 0xFF5A5A5A;
        g.fill(x + 1, y, x + 6, y + 4, dark);
        g.fill(x + 2, y + 1, x + 5, y + 3, head);
        g.fill(x, y + 4, x + 7, y + 5, dark);
        g.fill(x + 3, y + 5, x + 4, y + 8, dark);
    }

    private static void pixels(GuiGraphicsExtractor g, String[] art, int x, int y, int color) {
        for (int row = 0; row < art.length; row++) {
            for (int col = 0; col < art[row].length(); col++) {
                if (art[row].charAt(col) == '#') {
                    g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
                }
            }
        }
    }

    /** Charge of the first terminal module (0..1), or -1 without one. */
    private double batteryLevel() {
        for (int i = 0; i < TabletModules.SLOTS; i++) {
            var module = menu.getModule(i);
            if (module.getItem() instanceof appeng.items.tools.powered.powersink.AEBasePoweredItem powered) {
                double max = powered.getAEMaxPower(module);
                return max <= 0 ? 0 : Math.min(1, powered.getAECurrentPower(module) / max);
            }
        }
        return -1;
    }

    private String rangeText() {
        var tablet = menu.getTablet();
        if (TabletModules.worksAcrossDimensions(tablet)) {
            return Component.translatable("gui.appliedquartermaster.tablet.range_any_dimension").getString();
        }
        if (TabletModules.hasInfiniteRange(tablet)) {
            return Component.translatable("gui.appliedquartermaster.tablet.range_infinite").getString();
        }
        return Component.translatable("gui.appliedquartermaster.tablet.range", 1 + TabletModules.boosters(tablet)).getString();
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // All labels are drawn with the page in extractBackground.
    }

    // ---------------------------------------------------------------- tooltips


    private List<Component> appTooltip(App app) {
        int pinned = menu.getDefaultTab();
        var lines = new ArrayList<Component>();
        lines.add(appName(app));
        if (isLocked(app)) {
            lines.add(Component.translatable("gui.appliedquartermaster.tablet.no_block."
                    + (app.page() == TabletMenu.PAGE_AUTOMATION ? "automation" : StorageKind.byIndex(app.page()).id())).withColor(0xFFAAAAAA));
        }
        lines.add(Component.translatable("gui.appliedquartermaster.tablet.tab_open").withColor(HINT));
        if (app.pinnable()) {
            lines.add(Component.translatable(app.pinValue() == pinned
                    ? "gui.appliedquartermaster.tablet.unpin" : "gui.appliedquartermaster.tablet.tab_pin").withColor(HINT));
        }
        return lines;
    }

    private List<Component> tooltipAt(int mx, int my) {
        int dock = dockAt(mx, my);
        if (dock == -1) {
            return List.of(Component.translatable("gui.appliedquartermaster.tab.home"));
        }
        if (dock >= 0) {
            return appTooltip(dockApps().get(dock));
        }
        if (menu.getStatus() == TabletNetwork.OK && inside(mx, my, bellX(), bellY(), BELL_W, STATUS_H - 2)) {
            return List.of(Component.translatable("gui.appliedquartermaster.alert.bell", alerts().size()));
        }
        if (isHome()) {
            int gauge = homeGaugeAt(mx, my);
            if (gauge >= 0) {
                return List.of(Component.translatable("gui.appliedquartermaster.home.open_stats"));
            }
            int app = homeAppAt(mx, my);
            return app >= 0 ? appTooltip(homeApps().get(app)) : null;
        }
        if (inside(mx, my, backX(), toolY(), TOOL, TOOL)) {
            return List.of(Component.translatable(inDeviceList() ? "gui.appliedquartermaster.devices.back"
                    : inFarm() ? "gui.appliedquartermaster.automation.back" : "gui.appliedquartermaster.tablet.back_home"));
        }
        for (int i = 0; i < toolCount(); i++) {
            if (inside(mx, my, toolX(i), toolY(), TOOL, TOOL)) {
                if (i == 0) {
                    if (inDeviceList()) {
                        return List.of(Component.translatable("gui.appliedquartermaster.devices.sort."
                                + (sort == SORT_STORAGE ? "position" : sort == SORT_AZ ? "problems_first" : "problems_last")));
                    }
                    return List.of(Component.translatable("gui.appliedquartermaster.tablet.sort."
                            + (sort == SORT_STORAGE ? "storage" : sort == SORT_AZ ? "az" : "za")));
                }
                return List.of(Component.translatable(i == 1 ? "gui.appliedquartermaster.tablet.free." + (showFree ? "shown" : "hidden")
                        : "gui.appliedquartermaster.tablet.size." + SIZE_KEYS[size()]));
            }
        }
        if (inFarm() && inside(mx, my, titleX(), toolY(), 150, TOOL)) {
            return List.of(Component.literal(menu.getAutomation().title()),
                    Component.translatable("gui.appliedquartermaster.automation.hint_rename").withColor(HINT),
                    Component.translatable("gui.appliedquartermaster.automation.hint_icon").withColor(HINT));
        }
        if (isSettings()) {
            if (inside(mx, my, contentX() + 110, upgradesY() + 3, 64, 10)) {
                return List.of(Component.translatable("gui.appliedquartermaster.tablet.battery_tooltip"));
            }
            var first = menu.slots.get(TabletModules.SLOTS);
            if (menu.getCarried().isEmpty() && inside(mx, my, first.x - 1, first.y - 1, 38, 18)
                    && menu.slots.get(TabletModules.SLOTS + Math.min(1, (mx - first.x + 1) / 20)).getItem().isEmpty()) {
                return List.of(Component.translatable("gui.appliedquartermaster.tablet.upgrades_tooltip"));
            }
            int pinned = menu.getDefaultTab();
            for (int i = 0; i < TabletModules.SLOTS; i++) {
                if (!menu.getModule(i).isEmpty() && onModulePin(mx, my, i)) {
                    return List.of(Component.translatable(i == pinned
                            ? "gui.appliedquartermaster.tablet.unpin" : "gui.appliedquartermaster.tablet.pin"));
                }
            }
            return null;
        }
        if (isLoadouts() && statusMessage() == null) {
            return loadoutsTooltip(mx, my);
        }
        if (isTerminal() && statusMessage() == null) {
            if (toolCount() == 1 && inside(mx, my, toolX(0), toolY(), TOOL, TOOL)) {
                return List.of(Component.translatable("gui.appliedquartermaster.terminal.open_ae2"));
            }
            return terminalTooltip(mx, my);
        }
        if (isMap()) {
            int control = mapControlAt(mx, my);
            if (control >= 0) {
                return List.of(Component.translatable("gui.appliedquartermaster.map.control." + control));
            }
            int block = mapBlockAt(mx, my);
            return block >= 0 ? mapTooltip(block) : null;
        }
        if (isStats()) {
            for (int i = 0; i < 3; i++) {
                if (inside(mx, my, periodX(i), statsPanelsY() + 3, 22, 11)) {
                    return List.of(Component.translatable("gui.appliedquartermaster.stats.period_tooltip." + PERIOD_KEYS[i]));
                }
            }
            return null;
        }
        int cell = cellAt(mx, my);
        if (cell < 0) {
            return null;
        }
        if (isDevices()) {
            var view = menu.getDevices();
            return view == null ? null : deviceTooltip(view, view.entries().get(cells.get(cell).entry()));
        }
        if (isFarms()) {
            var view = menu.getAutomation();
            if (view == null) {
                return null;
            }
            var e = view.entries().get(cells.get(cell).entry());
            var lines = new ArrayList<Component>();
            lines.add(Component.literal(e.name()));
            if (view.inFarm()) {
                lines.add(Component.translatable(e.state() == 0 ? "gui.appliedquartermaster.automation.offline_hint"
                        : e.state() == 2 ? "gui.appliedquartermaster.automation.on_strength" : "gui.appliedquartermaster.automation.off_strength",
                        e.strength()).withColor(0xFFAAAAAA));
                lines.add(Component.translatable("gui.appliedquartermaster.automation.hint_switch").withColor(HINT));
                lines.add(Component.translatable("gui.appliedquartermaster.automation.hint_strength_bar").withColor(HINT));
            } else {
                lines.add(Component.translatable(e.state() == 0 ? "gui.appliedquartermaster.automation.offline_hint"
                        : "gui.appliedquartermaster.automation.some_on", e.on(), e.total()).withColor(0xFFAAAAAA));
                lines.add(Component.translatable("gui.appliedquartermaster.automation.hint_open").withColor(HINT));
            }
            lines.add(Component.translatable("gui.appliedquartermaster.automation.hint_rename").withColor(HINT));
            lines.add(Component.translatable("gui.appliedquartermaster.automation.hint_icon").withColor(HINT));
            return lines;
        }
        var c = cells.get(cell);
        if (c.entry() < 0) {
            return null;
        }
        var lines = new ArrayList<Component>(getTooltipFromContainerItem(c.stack()));
        if (kind() == StorageKind.LIBRARY) {
            lines.add(Component.translatable("gui.appliedquartermaster.tablet.hint_read").withColor(HINT));
            lines.add(Component.translatable("gui.appliedquartermaster.tablet.hint_pickup_right").withColor(HINT));
        } else {
            lines.add(Component.translatable("gui.appliedquartermaster.tablet.hint_pickup").withColor(HINT));
        }
        lines.add(Component.translatable("gui.appliedquartermaster.tablet.hint_take").withColor(HINT));
        return lines;
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int mx = (int) event.x() - leftPos;
        int my = (int) event.y() - topPos;
        int button = event.button();
        boolean carrying = !menu.getCarried().isEmpty();
        boolean shift = event.hasShiftDown();

        if (search != null && search.visible && search.isMouseOver(event.x(), event.y())) {
            if (button == 1) {
                search.setValue("");
            }
            search.setFocused(true);
            setFocused(search);
            return true;
        } else if (search != null) {
            search.setFocused(false);
        }
        if (rename.visible) {
            if (rename.isMouseOver(event.x(), event.y())) {
                return super.mouseClicked(event, doubleClick);
            }
            confirmRename();
        }

        // The alerts list, the bell, and the dock.
        boolean wasOpen = alertsOpen;
        if (alertsOpen) {
            int row = alertAt(mx, my);
            alertsOpen = false;
            if (row >= 0) {
                var alert = alerts().get(row);
                switchPage(alert.target());
                playClick();
                return true;
            }
            if (row == -2) {
                return true;
            }
            if (!inside(mx, my, bellX(), bellY(), BELL_W, STATUS_H - 2)) {
                return true;
            }
        }
        if (!carrying) {
            if (menu.getStatus() == TabletNetwork.OK && inside(mx, my, bellX(), bellY(), BELL_W, STATUS_H - 2)) {
                alertsOpen = !wasOpen;
                playClick();
                return true;
            }
            int dock = dockAt(mx, my);
            if (dock == -1) {
                switchPage(TabletMenu.PAGE_HOME);
                playClick();
                return true;
            }
            if (dock >= 0) {
                var app = dockApps().get(dock);
                if (button == 1 && app.pinnable()) {
                    press(TabletMenu.BUTTON_PIN + app.pinValue());
                } else if (button == 0) {
                    openApp(app);
                }
                playClick();
                return true;
            }
        }

        if (hasPockets() && !isHome() && inside(mx, my, pocketsToggleX(), pocketsY() + pocketsH() - 18, pocketsToggleW(), TOOL)) {
            pocketsExpanded = !pocketsExpanded;
            relayout();
            playClick();
            return true;
        }
        if (isHome()) {
            if (homeGaugeAt(mx, my) >= 0 && !carrying) {
                switchPage(TabletMenu.PAGE_STATS);
                playClick();
                return true;
            }
            int index = homeAppAt(mx, my);
            if (index >= 0 && !carrying) {
                var app = homeApps().get(index);
                if (button == 1 && app.pinnable()) {
                    press(TabletMenu.BUTTON_PIN + app.pinValue());
                } else if (button == 0) {
                    openApp(app);
                }
                playClick();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        // App bar: back.
        if (inside(mx, my, backX(), toolY(), TOOL, TOOL)) {
            if (inDeviceList()) {
                send(TabletActionPayload.DEVICE_BACK, -1, ItemStack.EMPTY, 0);
            } else if (inFarm()) {
                send(TabletActionPayload.BACK, -1, ItemStack.EMPTY, 0);
            } else {
                switchPage(TabletMenu.PAGE_HOME);
            }
            scroll = 0;
            playClick();
            return true;
        }
        if (isMap()) {
            int control = mapControlAt(mx, my);
            if (control >= 0) {
                mapControl(control);
                playClick();
                return true;
            }
            int block = mapBlockAt(mx, my);
            if (block >= 0 && button == 0) {
                var b = menu.getMap().blocks().get(block);
                send(TabletActionPayload.MAP_LOCATE, b.dx(), ItemStack.EMPTY, b.dy(), String.valueOf(b.dz()));
                playClick();
                return true;
            }
        }
        if (isDevices() && chipW > 0 && inside(mx, my, chipX, toolY(), chipW, TOOL)) {
            problemsOnly = !problemsOnly;
            scroll = 0;
            playClick();
            return true;
        }
        int segment = segmentAt(mx, my);
        if (segment >= 0 && isTerminal()) {
            if (segment == 3) {
                termCraftableOnly = !termCraftableOnly;
            } else {
                termSort = segment;
            }
            termBuilt = -1;
            playClick();
            return true;
        }
        if (segment >= 0 && kind() == StorageKind.TOOLS) {
            toolsLoadouts = segment == 0;
            scroll = 0;
            relayout();
            playClick();
            return true;
        }
        if (segment >= 0) {
            switchPage(segment == 0 ? TabletMenu.PAGE_DEVICES : segment == 1 ? TabletMenu.PAGE_MAP : TabletMenu.PAGE_STATS);
            playClick();
            return true;
        }
        if (isTerminal() && inside(mx, my, toolX(0), toolY(), TOOL, TOOL)) {
            if (terminalModule() >= 0) {
                press(TabletMenu.BUTTON_OPEN + terminalModule());
                playClick();
            }
            return true;
        }
        for (int i = 0; i < toolCount(); i++) {
            if (inside(mx, my, toolX(i), toolY(), TOOL, TOOL)) {
                if (i == 0) {
                    sort = (sort + (button == 1 ? 2 : 1)) % 3;
                } else if (i == 1) {
                    showFree = !showFree;
                } else if (kind() != null) {
                    int next = (size() + (button == 1 ? 2 : 1)) % 3;
                    viewSize[kind().ordinal()] = next;
                    send(TabletActionPayload.SET_VIEW, kind().ordinal(), ItemStack.EMPTY, next);
                    scroll = 0;
                    relayout();
                }
                builtVersion = -1;
                playClick();
                return true;
            }
        }

        if (isSettings()) {
            int alert = alertSwitchAt(mx, my);
            if (alert >= 0 && !carrying) {
                send(TabletActionPayload.ALERT_TOGGLE, -1, ItemStack.EMPTY, alert);
                playClick();
                return true;
            }
            for (int i = 0; i < TabletModules.SLOTS; i++) {
                if (!carrying && !menu.getModule(i).isEmpty() && onModulePin(mx, my, i)) {
                    press(TabletMenu.BUTTON_PIN + i);
                    playClick();
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (statusMessage() != null) {
            String settings = Component.translatable("gui.appliedquartermaster.tab.settings").getString();
            int w = font.width(settings) + 14;
            int bx = contentX() + contentW() / 2 - w / 2;
            if (inside(mx, my, bx, noNetButtonsY() - 20, w, 60)) {
                switchPage(TabletMenu.PAGE_MODULES);
                playClick();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (isStats()) {
            for (int i = 0; i < 3; i++) {
                if (inside(mx, my, periodX(i), statsPanelsY() + 3, 22, 11)) {
                    send(TabletActionPayload.STATS_PERIOD, -1, ItemStack.EMPTY, i);
                    playClick();
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }

        if (isLoadouts() && !carrying && loadoutsClicked(mx, my, button)) {
            return true;
        }
        if (isTerminal() && statusMessage() == null && terminalClicked(mx, my, button, shift, carrying)) {
            return true;
        }

        // Scroll bar.
        if (hasGrid() && inside(mx, my, gridX() + gridW() + 3, gridY(), SCROLL_W, gridH())) {
            scrollTo(my);
            return true;
        }
        if (isFarms()) {
            if (farmsClicked(mx, my, button, shift, carrying)) {
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (isDevices()) {
            var view = menu.getDevices();
            int index = cellAt(mx, my);
            if (view != null && index >= 0 && view.inType() && elsewhere(view.entries().get(cells.get(index).entry()))) {
                var pos = view.entries().get(cells.get(index).entry()).pos();
                minecraft.keyboardHandler.setClipboard(pos.getX() + " " + pos.getY() + " " + pos.getZ());
                if (minecraft.player != null) {
                    minecraft.player.sendOverlayMessage(Component.translatable("gui.appliedquartermaster.devices.copied",
                            pos.getX() + " " + pos.getY() + " " + pos.getZ()));
                }
                playClick();
                return true;
            }
            if (view != null && index >= 0) {
                send(view.inType() ? TabletActionPayload.DEVICE_LOCATE : TabletActionPayload.DEVICE_OPEN,
                        cells.get(index).entry(), ItemStack.EMPTY, 0);
                if (!view.inType()) {
                    scroll = 0;
                }
                playClick();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        // Storage grid.
        var kind = kind();
        if (kind != null && inGrid(mx, my)) {
            int index = cellAt(mx, my);
            var cell = index >= 0 ? cells.get(index) : null;
            if (cell == null || cell.entry() < 0) {
                if (carrying) {
                    send(TabletActionPayload.STORE, -1, ItemStack.EMPTY, 0);
                }
                return true;
            }
            if (shift) {
                send(TabletActionPayload.TAKE, cell.entry(), cell.stack(), 0);
            } else if (kind == StorageKind.LIBRARY && !carrying && button == 0) {
                read(cell);
            } else {
                send(TabletActionPayload.PICKUP, cell.entry(), cell.stack(), 0);
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean farmsClicked(int mx, int my, int button, boolean shift, boolean carrying) {
        var view = menu.getAutomation();
        if (view != null && view.inFarm()) {
            String on = Component.translatable("gui.appliedquartermaster.automation.all_on").getString();
            String off = Component.translatable("gui.appliedquartermaster.automation.all_off").getString();
            int woff = font.width(off) + 10;
            int won = font.width(on) + 10;
            int offX = (hasGrid() ? searchX() - 4 : toolsRight()) - woff;
            int onX = offX - 3 - won;
            if (inside(mx, my, onX, toolY(), won, TOOL) || inside(mx, my, offX, toolY(), woff, TOOL)) {
                send(mx < offX ? TabletActionPayload.ALL_ON : TabletActionPayload.ALL_OFF, -1, ItemStack.EMPTY, 0);
                playClick();
                return true;
            }
            if (inside(mx, my, titleX(), toolY(), 150, TOOL)) {
                if (carrying || (shift && button == 1)) {
                    send(TabletActionPayload.SET_ICON, -1, ItemStack.EMPTY, 0);
                } else if (button == 1) {
                    startRename(-1, view.title());
                }
                return true;
            }
        }
        if (view == null || !inGrid(mx, my)) {
            return false;
        }
        int index = cellAt(mx, my);
        if (index < 0) {
            return true;
        }
        int entry = cells.get(index).entry();
        var e = view.entries().get(entry);
        int s = size();
        int cw = cellW(s);
        int col = (mx - gridX()) / cw;
        int rmx = mx - gridX() - col * cw;
        int rmy = my - gridY() - ((my - gridY()) / CELL_H[s]) * CELL_H[s];
        if (carrying || (shift && button == 1)) {
            // Holding an item: use it as the icon (the item is not used up). Sneak-right-click clears the icon.
            send(TabletActionPayload.SET_ICON, entry, ItemStack.EMPTY, 0);
        } else if (button == 1) {
            startRename(entry, e.name());
        } else if (view.inFarm()) {
            int segX = plateSegX(cw);
            if (inside(rmx, rmy, cw - 18, 4, 14, 14)) {
                startRename(entry, e.name());
            } else if (inside(rmx, rmy, segX, 2, 60, 18)) {
                int strength = Math.max(1, Math.min(15, (rmx - segX) / 4 + 1));
                send(TabletActionPayload.SET_STRENGTH, entry, ItemStack.EMPTY, strength);
            } else {
                send(TabletActionPayload.TOGGLE, entry, ItemStack.EMPTY, 0);
            }
        } else if (inside(rmx, rmy, cw - 30, 6, 24, 13)) {
            // The farm card's switch: all on, or all off when any is on.
            send(TabletActionPayload.OPEN_FARM, entry, ItemStack.EMPTY, 0);
            send(e.on() > 0 ? TabletActionPayload.ALL_OFF : TabletActionPayload.ALL_ON, -1, ItemStack.EMPTY, 0);
            send(TabletActionPayload.BACK, -1, ItemStack.EMPTY, 0);
        } else {
            send(TabletActionPayload.OPEN_FARM, entry, ItemStack.EMPTY, 0);
            scroll = 0;
        }
        playClick();
        return true;
    }

    /** A farm or plate (entry, or -1 for the open farm's title) that can take an icon dragged from JEI. */
    public record IconTarget(int entry, Rect2i area) {
    }

    /** Screen areas outside the tablet that JEI should keep clear: none, everything is inside the casing. */
    public List<Rect2i> getExtraAreas() {
        return List.of();
    }

    public List<IconTarget> getIconTargets() {
        var view = menu.getAutomation();
        var list = new ArrayList<IconTarget>();
        if (!isFarms() || view == null) {
            return list;
        }
        int s = size();
        int cw = cellW(s);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols(s); c++) {
                int index = (scroll + r) * cols(s) + c;
                if (index >= cells.size()) {
                    break;
                }
                list.add(new IconTarget(cells.get(index).entry(), new Rect2i(
                        leftPos + gridX() + c * cw, topPos + gridY() + r * CELL_H[s], cw, CELL_H[s])));
            }
        }
        if (view.inFarm()) {
            list.add(new IconTarget(-1, new Rect2i(leftPos + titleX(), topPos + toolY(), 150, TOOL)));
        }
        return list;
    }

    /** Sets a farm or plate icon to the given item (from JEI); the item is not used up. */
    public void setIconFromItem(int entry, ItemStack stack) {
        send(TabletActionPayload.SET_ICON, entry, stack.copyWithCount(1), 0);
    }

    private void startRename(int entry, String current) {
        renameEntry = entry;
        rename.setValue(current);
        rename.visible = true;
        if (entry == -1 || !hasGrid()) {
            rename.setX(leftPos + titleX() + 18);
            rename.setY(topPos + toolY() + 1);
            rename.setWidth(140);
        } else {
            rename.setX(leftPos + contentX());
            rename.setY(topPos + toolY() + 1);
            rename.setWidth(Math.max(80, searchX() - contentX() - 6));
        }
        rename.setFocused(true);
        setFocused(rename);
    }

    private void confirmRename() {
        if (renameEntry <= RENAME_LOADOUT && renameEntry != Integer.MIN_VALUE) {
            send(TabletActionPayload.LOADOUT_RENAME, RENAME_LOADOUT - renameEntry, ItemStack.EMPTY, 0, rename.getValue());
        } else if (renameEntry != Integer.MIN_VALUE) {
            send(TabletActionPayload.RENAME, renameEntry, ItemStack.EMPTY, 0, rename.getValue());
        }
        cancelRename();
    }

    private void cancelRename() {
        renameEntry = Integer.MIN_VALUE;
        if (rename != null) {
            rename.visible = false;
            rename.setFocused(false);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        int mx = (int) event.x() - leftPos;
        int my = (int) event.y() - topPos;
        if (hasGrid() && inside(mx, my, gridX() + gridW() + 1, gridY() - 4, SCROLL_W + 4, gridH() + 8)) {
            scrollTo(my);
            return true;
        }
        if (isTerminal() && inside(mx, my, termGridX() + termCols() * TERM_CELL + 2, termGridY(), SCROLL_W + 2, termRows() * TERM_CELL)) {
            termScrollTo(my);
            return true;
        }
        if (isMap() && inside(mx, my, mapX(), mapY(), mapW(), mapH())) {
            mapPanX += (float) dx;
            mapPanY += (float) dy;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    private void scrollTo(int my) {
        int total = totalRows();
        if (total <= rows) {
            return;
        }
        float f = (my - gridY()) / (float) Math.max(1, gridH());
        scroll = Math.round(f * (total - rows));
        clampScroll();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int mx = (int) x - leftPos;
        int my = (int) y - topPos;
        if (inFarm() && cellAt(mx, my) >= 0) {
            // Scroll over a plate: change its signal strength.
            int entry = cells.get(cellAt(mx, my)).entry();
            send(TabletActionPayload.STRENGTH, entry, ItemStack.EMPTY, scrollY > 0 ? 1 : -1);
            return true;
        }
        if (isTerminal() && inside(mx, my, termGridX(), termGridY(), termCols() * TERM_CELL, termRows() * TERM_CELL)) {
            termScroll -= (int) Math.signum(scrollY);
            return true;
        }
        if (isTerminal() && inside(mx, my, termSideX(), termCraftY(), TERM_SIDE, TOOL)) {
            termAmount = (int) Math.max(1, Math.min(9999, termAmount + Math.signum(scrollY)));
            return true;
        }
        if (isLoadouts() && inside(mx, my, rackX(), loTop(), rackW(), rackRows() * RACK_CELL)) {
            rackScroll -= (int) Math.signum(scrollY);
            return true;
        }
        if (isMap() && inside(mx, my, mapX(), mapY(), mapW(), mapH())) {
            zoomMap(scrollY > 0 ? 1.15f : 1 / 1.15f);
            return true;
        }
        if (inGrid(mx, my)) {
            scroll -= (int) Math.signum(scrollY);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (rename != null && rename.visible) {
            if (event.isEscape()) {
                cancelRename();
            } else if (event.key() == 257 || event.key() == 335) {
                confirmRename();
            } else {
                rename.keyPressed(event);
            }
            return true;
        }
        if (search != null && search.isFocused() && search.visible && !event.isEscape()) {
            search.keyPressed(event);
            return true;
        }
        if (alertsOpen && event.isEscape()) {
            alertsOpen = false;
            return true;
        }
        // 1-9 open the apps, as numbered on the home screen and the dock (unless the mouse is over a slot,
        // where they keep swapping with the hotbar as usual).
        int key = event.key();
        if (hoveredSlot == null && key >= 49 && key <= 57 && menu.getCarried().isEmpty()) {
            var apps = dockApps();
            int index = key - 49;
            if (index < apps.size()) {
                var app = apps.get(index);
                if (!isLocked(app)) {
                    openApp(app);
                    playClick();
                }
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int xo, int yo) {
        double rx = mx - xo;
        double ry = my - yo;
        return rx < 0 || ry < 0 || rx >= cw || ry >= ch;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (builtVersion != menu.getViewVersion()) {
            clampScroll();
        }
    }

    /** Opens a stored book: written books are read right here; other guide books are opened like a right-click. */
    private void read(Cell cell) {
        var stack = cell.stack();
        if (stack.has(DataComponents.WRITTEN_BOOK_CONTENT) || stack.has(DataComponents.WRITABLE_BOOK_CONTENT)) {
            var access = BookViewScreen.BookAccess.fromItem(stack);
            if (access != null && minecraft != null) {
                minecraft.setScreen(new BookViewScreen(access));
            }
            return;
        }
        // Some guide books open on the client (GuideME, AE2's guide), others on the server (Patchouli, Modonomicon).
        if (minecraft != null && minecraft.player != null && minecraft.level != null) {
            var player = minecraft.player;
            var inventory = player.getInventory();
            int hand = inventory.getSelectedSlot();
            var previous = inventory.getItem(hand);
            inventory.setItem(hand, stack.copy());
            try {
                stack.getItem().use(minecraft.level, player, InteractionHand.MAIN_HAND);
            } catch (RuntimeException ignored) {
                // Fall back to the server below.
            } finally {
                inventory.setItem(hand, previous);
            }
            if (minecraft.screen != this) {
                return;
            }
        }
        send(TabletActionPayload.READ, cell.entry(), stack, 0);
    }

    private void send(int action, int entry, ItemStack expected, int arg) {
        send(action, entry, expected, arg, "");
    }

    private void send(int action, int entry, ItemStack expected, int arg, String text) {
        ClientPacketDistributor.sendToServer(new TabletActionPayload(menu.containerId, action, entry, expected.copy(), arg, text));
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    private void playClick() {
        if (minecraft != null) {
            net.minecraft.client.gui.components.AbstractWidget.playButtonClickSound(minecraft.getSoundManager());
        }
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    // ---------------------------------------------------------------- pixel icons

    private static final String[] GEAR = {
            "...##...",
            ".#.##.#.",
            "..####..",
            "###..###",
            "###..###",
            "..####..",
            ".#.##.#.",
            "...##...",
    };
    /** "Open AE2's terminal": a window with an arrow out of it. */
    private static final String[] OPEN_ICON = {
            "....####",
            ".....###",
            "#...#.##",
            "#..#...#",
            "#.#.....",
            "#.......",
            "#.......",
            "#######.",
    };
    private static final String[] BACK_ICON = {
            "...##...",
            "..##....",
            ".##.....",
            "##......",
            ".##.....",
            "..##....",
            "...##...",
            "........",
    };
    private static final String[] HOME_ICON = {
            "###.###.",
            "###.###.",
            "###.###.",
            "........",
            "###.###.",
            "###.###.",
            "###.###.",
            "........",
            "........",
            "........",
    };
    private static final String[] TICK_ICON = {
            ".......",
            ".....#.",
            "....#..",
            ".#.#...",
            "..#....",
            ".......",
            ".......",
    };
    private static final String[] BELL_ICON = {
            "...##...",
            "..####..",
            ".######.",
            ".######.",
            ".######.",
            "########",
            "...##...",
    };
    private static final String[] DOWN_ICON = {
            "#####",
            ".###.",
            "..#..",
    };
    private static final String[] PENCIL_ICON = {
            "......#.",
            ".....###",
            "....###.",
            "...###..",
            "..###...",
            ".###....",
            "##......",
            "........",
    };

    // 12x12 toolbar icons: sort (storage order, A-Z, Z-A), free-spot filter, view size (Large, Medium, Small).
    private static final String[][] SORT_ICONS = {
            {"............", ".####.####..", ".#..#.#..#..", ".####.####..", "............", ".####.####..",
                    ".#..#.#..#..", ".####.####..", "............", "............", "............", "............"},
            {".##.....###.", "#..#......#.", "####.....#..", "#..#....#...", "#..#....###.", "............",
                    ".....#......", ".....#......", "...#####....", "....###.....", ".....#......", "............"},
            {"###......##.", "..#.....#..#", ".#......####", "#.......#..#", "###.....#..#", "............",
                    ".....#......", ".....#......", "...#####....", "....###.....", ".....#......", "............"},
    };
    private static final String[] FILTER_OFF = {"############", "#..........#", ".#........#.", "..#......#..", "...#....#...",
            "....#..#....", "....#..#....", "....#..#....", "....#..#....", "....#..#....", ".....##.....", "............"};
    private static final String[] FILTER_ON = {"############", "############", ".##########.", "..########..", "...######...",
            "....####....", "....####....", "....####....", "....####....", "....####....", ".....##.....", "............"};
    private static final String[][] SIZE_ICONS = {
            {"#####.#####.", "#...#.#...#.", "#...#.#...#.", "#...#.#...#.", "#####.#####.", "............",
                    "#####.#####.", "#...#.#...#.", "#...#.#...#.", "#...#.#...#.", "#####.#####.", "............"},
            {"###.###.###.", "#.#.#.#.#.#.", "###.###.###.", "............", "###.###.###.", "#.#.#.#.#.#.",
                    "###.###.###.", "............", "###.###.###.", "#.#.#.#.#.#.", "###.###.###.", "............"},
            {"##.##.##.##.", "##.##.##.##.", "............", "##.##.##.##.", "##.##.##.##.", "............",
                    "##.##.##.##.", "##.##.##.##.", "............", "##.##.##.##.", "##.##.##.##.", "............"},
    };
}
