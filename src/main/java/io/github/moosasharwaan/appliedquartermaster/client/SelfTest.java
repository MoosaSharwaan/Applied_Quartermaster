package io.github.moosasharwaan.appliedquartermaster.client;

import appeng.api.config.Actionable;
import appeng.api.ids.AEComponents;
import appeng.core.definitions.AEBlocks;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import io.github.moosasharwaan.appliedquartermaster.automation.FarmControllerBlockEntity;
import io.github.moosasharwaan.appliedquartermaster.network.TabletActionPayload;
import net.minecraft.world.level.block.Blocks;
import appeng.items.tools.powered.WirelessTerminalItem;
import io.github.moosasharwaan.appliedquartermaster.AppliedQuartermaster;
import io.github.moosasharwaan.appliedquartermaster.block.FacingMachineBlock;
import io.github.moosasharwaan.appliedquartermaster.network.ReturnToTabletPayload;
import io.github.moosasharwaan.appliedquartermaster.registry.ModBlocks;
import io.github.moosasharwaan.appliedquartermaster.registry.ModItems;
import io.github.moosasharwaan.appliedquartermaster.storage.StorageBlockEntity;
import io.github.moosasharwaan.appliedquartermaster.storage.StorageKind;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletItem;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletMenu;
import io.github.moosasharwaan.appliedquartermaster.tablet.TabletModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Development self-test, only active with {@code -Dappliedquartermaster.selftest=true} (the {@code runSelftest}
 * Gradle task). It builds a small AE2 network in a singleplayer world, opens every tablet page and saves
 * screenshots, then quits. It does nothing in normal play.
 */
@EventBusSubscriber(modid = AppliedQuartermaster.MOD_ID, value = Dist.CLIENT)
public final class SelfTest {

    private static final boolean ENABLED = Boolean.getBoolean("appliedquartermaster.selftest");

    private record Step(int delay, Runnable action) {
    }

    private static final List<Step> STEPS = new ArrayList<>();
    private static int ticks;
    private static int step = -1;
    private static int wait;
    private static int tabletSlot;
    private static BlockPos origin;

    private SelfTest() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof net.neoforged.neoforge.client.gui.LoadingErrorScreen warnings) {
            // Another mod's load warning (not an error): press "Proceed" so the test world still opens.
            try {
                var field = net.neoforged.neoforge.client.gui.LoadingErrorScreen.class.getDeclaredField("nextScreenTask");
                field.setAccessible(true);
                AppliedQuartermaster.LOGGER.info("SELFTEST skipping mod load warnings screen");
                ((Runnable) field.get(warnings)).run();
            } catch (ReflectiveOperationException e) {
                AppliedQuartermaster.LOGGER.error("SELFTEST could not skip the warnings screen", e);
            }
            return;
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        if (mc.screen != null) {
            mouseAway(mc);
        }
        if (step == -1) {
            if (ticks < 60) {
                return;
            }
            plan();
            step = 0;
            wait = 0;
        }
        if (step >= STEPS.size()) {
            return;
        }
        // Advancement and recipe toasts would cover the screenshots.
        Minecraft.getInstance().getToastManager().clear();
        if (wait > 0) {
            wait--;
            return;
        }
        var current = STEPS.get(step++);
        try {
            current.action().run();
        } catch (RuntimeException e) {
            AppliedQuartermaster.LOGGER.error("SELFTEST step {} failed", step - 1, e);
        }
        wait = step < STEPS.size() ? STEPS.get(step).delay() : 0;
    }

    private static void plan() {
        STEPS.clear();
        if (SelfTestPerf.ENABLED) {
            // Benchmark only: build the tablet, then the server-side benchmark runs and quits the game.
            STEPS.add(new Step(0, () -> server(SelfTest::build)));
            STEPS.add(new Step(40, () -> server(p -> SelfTestPerf.start(p, tabletSlot))));
            return;
        }
        STEPS.add(new Step(0, () -> server(SelfTest::build)));
        STEPS.add(new Step(10, () -> server(SelfTest::buildFarm)));
        STEPS.add(new Step(80, () -> {
            var player = Minecraft.getInstance().player;
            player.setYRot(-90f);
            player.setXRot(15f);
        }));
        STEPS.add(new Step(40, () -> shot("01_world")));
        // Overview of the whole test base for the README, without the HUD.
        STEPS.add(new Step(5, () -> server(p -> p.connection.teleport(origin.getX() - 3.2, origin.getY() + 1.2,
                origin.getZ() + 4.6, -128f, 24f))));
        STEPS.add(new Step(10, () -> Minecraft.getInstance().options.hideGui = true));
        STEPS.add(new Step(30, () -> shot("00_overview")));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().options.hideGui = false));
        STEPS.add(new Step(5, () -> server(p -> p.connection.teleport(origin.getX() - 3 + 0.5, origin.getY(),
                origin.getZ() + 0.5, -90f, 15f))));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().player.setXRot(55f)));
        STEPS.add(new Step(10, () -> shot("01b_tablet_in_hand")));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().player.setXRot(10f)));
        STEPS.add(new Step(10, () -> shot("01c_tablet_in_hand_level")));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT)));
        STEPS.add(new Step(15, () -> shot("01d_tablet_third_person")));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK)));
        STEPS.add(new Step(15, () -> shot("01e_tablet_third_person_back")));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON)));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_HOME))));
        STEPS.add(new Step(30, () -> shot("01f_home")));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_MODULES))));
        STEPS.add(new Step(30, () -> shot("02_modules")));
        for (var kind : StorageKind.values()) {
            STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, kind.ordinal()))));
            STEPS.add(new Step(30, () -> shot("03_" + kind.id() + "_large")));
        }
        STEPS.add(new Step(5, () -> server(p -> {
            TabletModules.setViewSize(p.getInventory().getItem(tabletSlot), StorageKind.ARMORY, 1);
            TabletItem.openTablet(p, tabletSlot, StorageKind.ARMORY.ordinal());
        })));
        STEPS.add(new Step(30, () -> shot("04_armory_medium")));
        STEPS.add(new Step(5, () -> server(p -> {
            TabletModules.setViewSize(p.getInventory().getItem(tabletSlot), StorageKind.ARMORY, 2);
            TabletItem.openTablet(p, tabletSlot, StorageKind.ARMORY.ordinal());
        })));
        STEPS.add(new Step(30, () -> shot("05_armory_small")));
        STEPS.add(new Step(5, () -> server(p -> {
            TabletModules.setViewSize(p.getInventory().getItem(tabletSlot), StorageKind.ARMORY, 0);
            TabletItem.openTablet(p, tabletSlot, StorageKind.ARMORY.ordinal());
        })));
        STEPS.add(new Step(20, () -> server(SelfTest::interact)));
        STEPS.add(new Step(30, () -> shot("05b_armory_after_take_and_store")));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_AUTOMATION))));
        STEPS.add(new Step(30, () -> shot("05c_automation_farms")));
        STEPS.add(new Step(5, () -> server(p -> automation(p, TabletActionPayload.OPEN_FARM, 0))));
        STEPS.add(new Step(30, () -> shot("05d_automation_plates")));
        STEPS.add(new Step(5, () -> server(p -> automation(p, TabletActionPayload.TOGGLE, 0))));
        STEPS.add(new Step(30, () -> shot("05e_automation_plate_on")));
        STEPS.add(new Step(5, () -> server(SelfTest::reportFarm)));
        STEPS.add(new Step(5, () -> server(ServerPlayer::closeContainer)));
        STEPS.add(new Step(5, () -> {
            var player = Minecraft.getInstance().player;
            player.setYRot(-140f);
            player.setXRot(18f);
        }));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().options.hideGui = true));
        STEPS.add(new Step(30, () -> shot("05f_world_farm")));
        STEPS.add(new Step(5, () -> Minecraft.getInstance().options.hideGui = false));
        // Devices page: overview, the list of ME Libraries, then locate one.
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_DEVICES))));
        STEPS.add(new Step(30, () -> shot("05g_devices_overview")));
        STEPS.add(new Step(5, () -> server(p -> openDeviceKind(p, "ME Library"))));
        STEPS.add(new Step(30, () -> shot("05h_devices_list")));
        STEPS.add(new Step(5, () -> server(p -> automation(p, TabletActionPayload.DEVICE_LOCATE, 0))));
        STEPS.add(new Step(10, () -> server(ServerPlayer::closeContainer)));
        STEPS.add(new Step(5, () -> {
            var player = Minecraft.getInstance().player;
            player.setYRot(-75f);
            player.setXRot(-5f);
        }));
        STEPS.add(new Step(20, () -> shot("05i_devices_locate_beam")));
        // Network statistics: a drive with a cell and items, a fake snapshot from 11 minutes ago, then use some up.
        STEPS.add(new Step(5, () -> server(SelfTest::buildStats)));
        STEPS.add(new Step(20, () -> server(SelfTest::storeStock)));
        STEPS.add(new Step(10, () -> server(SelfTest::consumeStock)));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_STATS))));
        STEPS.add(new Step(10, () -> server(p -> action(p, TabletActionPayload.STATS_PERIOD, 0, 0))));
        STEPS.add(new Step(40, () -> shot("05j_statistics")));
        STEPS.add(new Step(5, () -> server(p -> action(p, TabletActionPayload.STATS_PERIOD, 0, 2))));
        STEPS.add(new Step(30, () -> shot("05k_statistics_day")));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_MAP))));
        STEPS.add(new Step(120, () -> shot("05n_network_map")));
        // Tools: two loadouts, then equip one, then return everything home.
        STEPS.add(new Step(5, () -> server(SelfTest::makeLoadouts)));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, StorageKind.TOOLS.ordinal()))));
        STEPS.add(new Step(30, () -> shot("05o_tools_loadouts")));
        STEPS.add(new Step(5, () -> server(p -> action(p, TabletActionPayload.LOADOUT_EQUIP, 0, 0))));
        STEPS.add(new Step(5, () -> server(p -> AppliedQuartermaster.LOGGER.info("SELFTEST equip: hotbar {}", hotbar(p)))));
        STEPS.add(new Step(30, () -> shot("05p_tools_equipped")));
        STEPS.add(new Step(5, () -> server(p -> action(p, TabletActionPayload.RETURN_ALL, -1, 0))));
        STEPS.add(new Step(5, () -> server(p -> AppliedQuartermaster.LOGGER.info("SELFTEST return all: hotbar {}", hotbar(p)))));
        STEPS.add(new Step(20, () -> shot("05q_tools_returned")));
        STEPS.add(new Step(5, () -> server(ServerPlayer::closeContainer)));
        STEPS.add(new Step(10, () -> {
            var tools = new java.util.ArrayList<ItemStack>();
            tools.add(new ItemStack(Items.NETHERITE_PICKAXE));
            tools.add(new ItemStack(Items.IRON_AXE));
            tools.add(new ItemStack(Items.DIAMOND_SWORD));
            tools.add(new ItemStack(Items.BOW));
            tools.add(new ItemStack(Items.TRIDENT));
            tools.add(new ItemStack(Items.MACE));
            tools.add(new ItemStack(Items.SHIELD));
            tools.add(new ItemStack(AEItems.NETWORK_TOOL));
            Minecraft.getInstance().setScreen(new QuickSwapScreen(tools, java.util.List.of("Mining", "Combat"), true));
        }));
        STEPS.add(new Step(5, () -> {
            if (Minecraft.getInstance().screen instanceof QuickSwapScreen screen) {
                screen.pointAt(1);
            }
        }));
        STEPS.add(new Step(15, () -> shot("05r_quick_swap")));
        STEPS.add(new Step(5, () -> {
            Minecraft.getInstance().setScreen(null);
            server(p -> {
                p.getInventory().setSelectedSlot(tabletSlot == 0 ? 1 : 0);
                var grid = io.github.moosasharwaan.appliedquartermaster.tablet.TabletNetwork.find(p,
                        p.getInventory().getItem(tabletSlot)).grid();
                boolean ok = grid != null && io.github.moosasharwaan.appliedquartermaster.tablet.ToolHoming.swapIntoHand(grid, p,
                        new ItemStack(Items.IRON_AXE));
                AppliedQuartermaster.LOGGER.info("SELFTEST quick swap: ok={} hand={}", ok, p.getMainHandItem());
                p.getInventory().setSelectedSlot(tabletSlot);
            });
        }));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_HOME))));
        STEPS.add(new Step(40, () -> shot("05l_home_with_alerts")));
        STEPS.add(new Step(5, () -> {
            if (Minecraft.getInstance().screen instanceof TabletScreen screen) {
                screen.showAlerts(true);
            }
        }));
        STEPS.add(new Step(10, () -> shot("05m_alerts_open")));
        STEPS.add(new Step(5, () -> {
            if (Minecraft.getInstance().screen instanceof TabletScreen screen) {
                screen.showAlerts(false);
            }
        }));
        // The Wireless Terminal app in the tablet's own grid: pick an item, take a stack of it.
        STEPS.add(new Step(5, () -> server(SelfTest::buildCrafting)));
        STEPS.add(new Step(60, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_TERMINAL))));
        STEPS.add(new Step(40, () -> {
            if (Minecraft.getInstance().screen instanceof TabletScreen screen) {
                screen.selectTerminalItem(0);
            }
        }));
        STEPS.add(new Step(10, () -> shot("06a_tablet_terminal")));
        STEPS.add(new Step(5, () -> server(p -> {
            if (p.containerMenu instanceof TabletMenu menu) {
                int before = p.getInventory().countItem(Items.COBBLESTONE);
                menu.handleAction(p, new TabletActionPayload(menu.containerId, TabletActionPayload.TERM_TAKE, -1,
                        new ItemStack(Items.COBBLESTONE), 64));
                AppliedQuartermaster.LOGGER.info("SELFTEST terminal take: cobblestone {} -> {}", before,
                        p.getInventory().countItem(Items.COBBLESTONE));
                menu.handleAction(p, new TabletActionPayload(menu.containerId, TabletActionPayload.TERM_CRAFT, -1,
                        new ItemStack(Items.IRON_BLOCK), 2));
            }
        })));
        STEPS.add(new Step(5, () -> server(p -> {
            var grid = io.github.moosasharwaan.appliedquartermaster.tablet.TabletNetwork.find(p,
                    p.getInventory().getItem(tabletSlot)).grid();
            if (grid == null) {
                return;
            }
            var block = appeng.api.stacks.AEItemKey.of(Items.IRON_BLOCK);
            var ingot = appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT);
            AppliedQuartermaster.LOGGER.info("SELFTEST crafting: patterns for iron block {}, ingots stored {}, cpus {}",
                    grid.getCraftingService().getCraftingFor(block).size(),
                    grid.getStorageService().getCachedInventory().get(ingot), grid.getCraftingService().getCpus().size());
            testPlan = io.github.moosasharwaan.appliedquartermaster.tablet.TerminalService.plan(grid, p,
                    new ItemStack(Items.IRON_BLOCK), 2);
        })));
        STEPS.add(new Step(40, () -> server(p -> {
            try {
                if (testPlan == null || !testPlan.isDone()) {
                    AppliedQuartermaster.LOGGER.error("SELFTEST crafting plan not done: {}", testPlan);
                    return;
                }
                var plan = testPlan.get();
                AppliedQuartermaster.LOGGER.info("SELFTEST crafting plan: simulation={} used={} missing={} emitted={} patterns={}",
                        plan.simulation(), plan.usedItems(), plan.missingItems(), plan.emittedItems(), plan.patternTimes().size());
            } catch (Exception e) {
                AppliedQuartermaster.LOGGER.error("SELFTEST crafting plan failed", e);
            }
        })));
        STEPS.add(new Step(10, () -> {
            if (Minecraft.getInstance().screen instanceof TabletScreen screen) {
                screen.selectTerminalItem(new ItemStack(Items.IRON_BLOCK));
            }
        }));
        STEPS.add(new Step(50, () -> shot("06b_tablet_terminal_crafting")));
        STEPS.add(new Step(5, () -> server(p -> TabletItem.openModule(p, tabletSlot, 0))));
        STEPS.add(new Step(40, () -> shot("06_terminal_from_tablet")));
        STEPS.add(new Step(5, () -> ClientPacketDistributor.sendToServer(new ReturnToTabletPayload())));
        STEPS.add(new Step(30, () -> shot("07_back_to_tablet")));
        STEPS.add(new Step(5, () -> server(p -> {
            var be = p.level().getBlockEntity(origin.south());
            if (be instanceof StorageBlockEntity) {
                p.closeContainer();
                io.github.moosasharwaan.appliedquartermaster.block.StorageMachine.open(p.level(), origin.south(), p);
            }
        })));
        STEPS.add(new Step(30, () -> shot("08_library_block_screen")));
        STEPS.add(new Step(5, () -> server(ServerPlayer::closeContainer)));
        STEPS.add(new Step(10, () -> server(SelfTest::report)));
        // Out of range: take the access point away, open the tablet, then put it back.
        STEPS.add(new Step(5, () -> server(p -> p.level().setBlock(origin.above(),
                net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3))));
        STEPS.add(new Step(10, () -> server(p -> TabletItem.openTablet(p, tabletSlot, StorageKind.ARMORY.ordinal()))));
        STEPS.add(new Step(30, () -> shot("07b_no_network")));
        STEPS.add(new Step(5, () -> server(p -> {
            p.closeContainer();
            p.level().setBlock(origin.above(), AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState(), 3);
        })));
        // Other AE2 addons (only when the compatibility test run installed some).
        if (SelfTestAddons.present()) {
            STEPS.add(new Step(5, () -> server(p -> SelfTestAddons.setUp(p, tabletSlot, origin, origin.above()))));
            STEPS.add(new Step(60, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_DEVICES))));
            STEPS.add(new Step(10, () -> server(p -> openDeviceKind(p, ""))));
            STEPS.add(new Step(30, () -> shot("10a_addons_devices")));
            STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlot, TabletMenu.PAGE_MODULES))));
            STEPS.add(new Step(30, () -> shot("10b_addons_modules")));
            STEPS.add(new Step(5, () -> server(p -> AppliedQuartermaster.LOGGER.info("SELFTEST addon terminal opened={}",
                    TabletItem.openModule(p, tabletSlot, SelfTestAddons.MODULE_SLOT)))));
            STEPS.add(new Step(40, () -> {
                AppliedQuartermaster.LOGGER.info("SELFTEST addon terminal screen: {}", Minecraft.getInstance().screen);
                shot("10c_addons_terminal");
            }));
            STEPS.add(new Step(5, () -> ClientPacketDistributor.sendToServer(new ReturnToTabletPayload())));
            STEPS.add(new Step(30, () -> {
                AppliedQuartermaster.LOGGER.info("SELFTEST back from addon terminal: {}", Minecraft.getInstance().screen);
                shot("10d_addons_back_to_tablet");
            }));
            STEPS.add(new Step(5, () -> server(ServerPlayer::closeContainer)));
        }
        // Curios: wear the tablet in a curio slot, open it with the "Open ME Tablet" key's packet, use it, come back.
        if (io.github.moosasharwaan.appliedquartermaster.integration.curios.CuriosCompat.isLoaded()) {
            STEPS.add(new Step(5, () -> server(SelfTest::wearTablet)));
            STEPS.add(new Step(10, () -> ClientPacketDistributor.sendToServer(
                    new io.github.moosasharwaan.appliedquartermaster.network.OpenTabletPayload(true))));
            STEPS.add(new Step(30, () -> {
                AppliedQuartermaster.LOGGER.info("SELFTEST curios key opened: {}", Minecraft.getInstance().screen);
                shot("11a_curios_tablet_modules");
            }));
            STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, curioSlot, TabletMenu.PAGE_DEVICES))));
            STEPS.add(new Step(30, () -> shot("11b_curios_tablet_devices")));
            STEPS.add(new Step(5, () -> server(p -> AppliedQuartermaster.LOGGER.info("SELFTEST curios terminal opened={}",
                    TabletItem.openModule(p, curioSlot, 0)))));
            STEPS.add(new Step(40, () -> {
                AppliedQuartermaster.LOGGER.info("SELFTEST curios terminal screen: {}", Minecraft.getInstance().screen);
                shot("11c_curios_terminal");
            }));
            STEPS.add(new Step(5, () -> ClientPacketDistributor.sendToServer(new ReturnToTabletPayload())));
            STEPS.add(new Step(30, () -> {
                AppliedQuartermaster.LOGGER.info("SELFTEST curios back to tablet: {}", Minecraft.getInstance().screen);
                shot("11d_curios_back_to_tablet");
            }));
            STEPS.add(new Step(5, () -> server(p -> {
                var tablet = io.github.moosasharwaan.appliedquartermaster.tablet.TabletSlots.tablet(p, curioSlot);
                AppliedQuartermaster.LOGGER.info("SELFTEST curios tablet still worn={} modules kept={}", !tablet.isEmpty(),
                        !TabletModules.get(tablet, 0).isEmpty());
                p.closeContainer();
            })));
            STEPS.add(new Step(5, () -> server(p -> p.setGameMode(GameType.SURVIVAL))));
            STEPS.add(new Step(10, () -> {
                // Press Curios' own "open curios inventory" key to show its slot panel.
                for (var key : Minecraft.getInstance().options.keyMappings) {
                    if (key.getName().contains("curios")) {
                        AppliedQuartermaster.LOGGER.info("SELFTEST curios key {} = {}", key.getName(), key.getKey());
                        net.minecraft.client.KeyMapping.click(key.getKey());
                    }
                }
            }));
            STEPS.add(new Step(30, () -> {
                AppliedQuartermaster.LOGGER.info("SELFTEST curios screen: {}", Minecraft.getInstance().screen);
                shot("11e_inventory_with_curios");
            }));
            STEPS.add(new Step(5, () -> Minecraft.getInstance().setScreen(null)));
            STEPS.add(new Step(5, () -> server(p -> p.setGameMode(GameType.CREATIVE))));
        }
        // The same screens at GUI scale 3 and 2 (more room: the tablet grows up to 520 x 330).
        for (int scale : new int[] {3, 2}) {
            STEPS.add(new Step(5, () -> {
                var mc = Minecraft.getInstance();
                mc.options.guiScale().set(scale);
                mc.resizeGui();
            }));
            STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlotNow(), TabletMenu.PAGE_HOME))));
            STEPS.add(new Step(30, () -> shot("12_scale" + scale + "_home")));
            STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlotNow(), TabletMenu.PAGE_STATS))));
            STEPS.add(new Step(30, () -> shot("12_scale" + scale + "_statistics")));
            STEPS.add(new Step(5, () -> server(p -> TabletItem.openTablet(p, tabletSlotNow(), StorageKind.ARMORY.ordinal()))));
            STEPS.add(new Step(30, () -> shot("12_scale" + scale + "_armory")));
            STEPS.add(new Step(5, () -> server(p -> TabletItem.openModule(p, tabletSlotNow(), 0))));
            STEPS.add(new Step(40, () -> shot("12_scale" + scale + "_terminal")));
            STEPS.add(new Step(5, () -> server(ServerPlayer::closeContainer)));
        }
        STEPS.add(new Step(5, () -> {
            var mc = Minecraft.getInstance();
            mc.options.guiScale().set(0);
            mc.resizeGui();
        }));
        for (var page : List.of("applied_quartermaster", "me_tablet", "farm_automation", "recipes")) {
            STEPS.add(new Step(5, () -> guideme.GuidesCommon.openGuide(Minecraft.getInstance().player,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("ae2", "guide"),
                    guideme.PageAnchor.page(AppliedQuartermaster.id(page + ".md")))));
            STEPS.add(new Step(40, () -> shot("09_guide_" + page)));
        }
        STEPS.add(new Step(5, () -> Minecraft.getInstance().setScreen(null)));
        STEPS.add(new Step(20, () -> Minecraft.getInstance().stop()));
    }

    private static boolean mouseWarned;

    /** The tablet's slot: the curio slot once the Curios steps put it there. */
    private static int tabletSlotNow() {
        return curioSlot != Integer.MIN_VALUE ? curioSlot : tabletSlot;
    }

    /** Keeps the (virtual) mouse in the top left corner so screenshots show no hover tooltips. */
    private static void mouseAway(Minecraft mc) {
        try {
            for (var name : List.of("xpos", "ypos")) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(name);
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, 1.0);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!mouseWarned) {
                mouseWarned = true;
                AppliedQuartermaster.LOGGER.warn("SELFTEST could not move the mouse: {}", e.toString());
            }
        }
    }

    private static int curioSlot = Integer.MIN_VALUE;

    /** Moves the tablet from the hotbar into the player's "curio" slot. */
    private static void wearTablet(ServerPlayer player) {
        AppliedQuartermaster.LOGGER.info("SELFTEST curios slots: {}",
                io.github.moosasharwaan.appliedquartermaster.integration.curios.CuriosCompat.describe(player));
        var tablet = player.getInventory().getItem(tabletSlot).copy();
        curioSlot = io.github.moosasharwaan.appliedquartermaster.integration.curios.CuriosCompat.equip(player, "curio", tablet);
        if (curioSlot != Integer.MIN_VALUE) {
            player.getInventory().setItem(tabletSlot, ItemStack.EMPTY);
        }
        AppliedQuartermaster.LOGGER.info("SELFTEST curios equipped in slot {}; key finds slot {}; curio slot accepts tablet={}",
                curioSlot, io.github.moosasharwaan.appliedquartermaster.tablet.TabletSlots.find(player),
                tablet.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("curios", "curio"))));
    }

    private static void server(java.util.function.Consumer<ServerPlayer> action) {
        var mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                try {
                    action.accept(player);
                } catch (RuntimeException e) {
                    AppliedQuartermaster.LOGGER.error("SELFTEST server action failed", e);
                }
            }
        });
    }

    private static void shot(String name) {
        Minecraft.getInstance().getToastManager().clear();
        var mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "aq_" + name + ".png", mc.getMainRenderTarget(), 1,
                message -> AppliedQuartermaster.LOGGER.info("SELFTEST screenshot {}: {}", name, message.getString()));
    }

    private static BlockState facingWest(BlockState state) {
        return state.setValue(FacingMachineBlock.FACING, Direction.WEST);
    }

    /** Controller + creative cell + access point, two libraries, two stacked armories and a tool rack. */
    private static void build(ServerPlayer player) {
        var level = player.level();
        player.setGameMode(GameType.CREATIVE);
        origin = player.blockPosition().east(3);
        level.setBlock(origin, AEBlocks.CONTROLLER.block().defaultBlockState(), 3);
        level.setBlock(origin.north(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
        var wap = origin.above();
        level.setBlock(wap, AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState(), 3);
        level.setBlock(origin.south(), facingWest(ModBlocks.ME_LIBRARY.get().defaultBlockState()), 3);
        level.setBlock(origin.south(2), facingWest(ModBlocks.ME_LIBRARY.get().defaultBlockState()), 3);
        level.setBlock(origin.south().above(), facingWest(ModBlocks.ME_ARMORY.get().defaultBlockState()), 3);
        level.setBlock(origin.south(2).above(), facingWest(ModBlocks.ME_ARMORY.get().defaultBlockState()), 3);
        level.setBlock(origin.south(3), facingWest(ModBlocks.ME_TOOL_RACK.get().defaultBlockState()), 3);

        var book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Base notes"),
                "Dev", 0, List.of(Filterable.passThrough(Component.literal("Hello from the ME Library."))), true));
        fill(level.getBlockEntity(origin.south()), book, new ItemStack(Items.WRITABLE_BOOK), new ItemStack(Items.KNOWLEDGE_BOOK));
        fill(level.getBlockEntity(origin.south().above()), new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.NETHERITE_PICKAXE),
                new ItemStack(Items.BOW), new ItemStack(Items.TRIDENT), new ItemStack(Items.MACE), new ItemStack(Items.IRON_AXE),
                new ItemStack(Items.SHIELD));
        fill(level.getBlockEntity(origin.south(3)), new ItemStack(AEItems.NETWORK_TOOL), new ItemStack(AEItems.MEMORY_CARD));

        var terminal = new ItemStack(AEItems.WIRELESS_TERMINAL);
        terminal.set(AEComponents.WIRELESS_LINK_TARGET, GlobalPos.of(level.dimension(), wap));
        if (terminal.getItem() instanceof WirelessTerminalItem item) {
            item.injectAEPower(terminal, item.getAEMaxPower(terminal), Actionable.MODULATE);
        }
        var tablet = new ItemStack(ModItems.ME_TABLET.get());
        TabletModules.set(tablet, 0, terminal);
        var upgrades = TabletModules.readUpgrades(tablet);
        upgrades.set(0, new ItemStack(AEItems.WIRELESS_BOOSTER, 2));
        TabletModules.writeUpgrades(tablet, upgrades);
        tabletSlot = player.getInventory().getSelectedSlot();
        player.getInventory().setItem(tabletSlot, tablet);
        player.getInventory().setItem(9, new ItemStack(Items.ENCHANTED_BOOK));
        player.getInventory().setItem(10, new ItemStack(Items.GOLDEN_SWORD));
        player.getInventory().setItem(11, new ItemStack(Items.WRITTEN_BOOK));
    }

    private static void fill(Object be, ItemStack... stacks) {
        if (be instanceof StorageBlockEntity storage) {
            for (int i = 0; i < stacks.length && i < StorageKind.SLOTS; i++) {
                storage.setItem(i, stacks[i]);
            }
        } else {
            AppliedQuartermaster.LOGGER.error("SELFTEST expected a storage block entity, got {}", be);
        }
    }

    /** Shift-click (take) the first armory item, then store a carried golden sword, as the tablet buttons do. */
    private static void interact(ServerPlayer player) {
        if (!(player.containerMenu instanceof TabletMenu menu)) {
            AppliedQuartermaster.LOGGER.error("SELFTEST tablet menu not open: {}", player.containerMenu);
            return;
        }
        menu.broadcastChanges();
        var first = new ItemStack(Items.DIAMOND_SWORD);
        menu.handleAction(player, new TabletActionPayload(
                menu.containerId, TabletActionPayload.TAKE, 0, first, 0));
        AppliedQuartermaster.LOGGER.info("SELFTEST take: inventory has diamond sword={}",
                player.getInventory().contains(new ItemStack(Items.DIAMOND_SWORD)));
        menu.setCarried(new ItemStack(Items.GOLDEN_SWORD));
        menu.handleAction(player, new TabletActionPayload(
                menu.containerId, TabletActionPayload.STORE, -1, ItemStack.EMPTY, 0));
        AppliedQuartermaster.LOGGER.info("SELFTEST store: carried now={}", menu.getCarried());
    }

    /** A one-block crafting CPU and a pattern provider with a processing pattern: 9 iron ingots to an iron block. */
    private static void buildCrafting(ServerPlayer player) {
        var level = player.level();
        var cpu = origin.below(2);
        level.setBlock(cpu, AEBlocks.CRAFTING_STORAGE_1K.block().defaultBlockState(), 3);
        var provider = cpu.below();
        level.setBlock(provider, AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(), 3);
        var pattern = appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(
                java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT), 9)),
                java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(Items.IRON_BLOCK), 1)));
        if (level.getBlockEntity(provider) instanceof appeng.blockentity.crafting.PatternProviderBlockEntity be) {
            be.getLogic().getPatternInv().addItems(pattern);
            AppliedQuartermaster.LOGGER.info("SELFTEST crafting: provider has pattern={}", !be.getLogic().getPatternInv().getStackInSlot(0).isEmpty());
        } else {
            AppliedQuartermaster.LOGGER.error("SELFTEST crafting: no pattern provider at {}", provider);
        }
    }

    private static java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan> testPlan;

    private static void makeLoadouts(ServerPlayer player) {
        var tablet = player.getInventory().getItem(tabletSlot);
        int first = tabletSlot == 0 ? 1 : 0;
        var mining = new java.util.ArrayList<ItemStack>();
        var combat = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) {
            mining.add(ItemStack.EMPTY);
            combat.add(ItemStack.EMPTY);
        }
        mining.set(first, new ItemStack(Items.NETHERITE_PICKAXE));
        mining.set(first + 1, new ItemStack(Items.IRON_AXE));
        mining.set(first + 2, new ItemStack(AEItems.NETWORK_TOOL));
        mining.set(first + 3, new ItemStack(Items.COBBLESTONE, 32));
        combat.set(first, new ItemStack(Items.TRIDENT));
        combat.set(first + 1, new ItemStack(Items.BOW));
        combat.set(8, new ItemStack(Items.SHIELD));
        io.github.moosasharwaan.appliedquartermaster.tablet.Loadout.write(tablet, java.util.List.of(
                new io.github.moosasharwaan.appliedquartermaster.tablet.Loadout("Mining", mining),
                new io.github.moosasharwaan.appliedquartermaster.tablet.Loadout("Combat", combat)));
    }

    private static String hotbar(ServerPlayer player) {
        var sb = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            var stack = player.getInventory().getItem(i);
            sb.append(i + 1).append('=').append(stack.isEmpty() ? "-" : stack.getCount() + "x" + stack.getItem()).append(' ');
        }
        return sb.toString();
    }

    /** Opens the device list for the kind with the given name on the Devices page. */
    private static void openDeviceKind(ServerPlayer player, String name) {
        if (!(player.containerMenu instanceof TabletMenu menu)) {
            return;
        }
        menu.broadcastChanges();
        var grid = io.github.moosasharwaan.appliedquartermaster.tablet.TabletNetwork.find(player, menu.getTablet()).grid();
        if (grid == null) {
            AppliedQuartermaster.LOGGER.error("SELFTEST devices: no network");
            return;
        }
        var kinds = new java.util.ArrayList<appeng.api.stacks.AEItemKey>();
        var entries = io.github.moosasharwaan.appliedquartermaster.devices.DeviceScanner.kinds(
                io.github.moosasharwaan.appliedquartermaster.devices.DeviceScanner.devices(grid), kinds);
        for (int i = 0; i < entries.size(); i++) {
            AppliedQuartermaster.LOGGER.info("SELFTEST device kind {}: {} x{} ({} active, {} ch, {} AE/t)", i,
                    entries.get(i).name(), entries.get(i).count(), entries.get(i).active(), entries.get(i).channels(),
                    entries.get(i).power());
            if (entries.get(i).name().equals(name)) {
                automation(player, TabletActionPayload.DEVICE_OPEN, i);
            }
        }
    }

    private static void action(ServerPlayer player, int action, int entry, int arg) {
        if (player.containerMenu instanceof TabletMenu menu) {
            menu.broadcastChanges();
            menu.handleAction(player, new TabletActionPayload(menu.containerId, action, entry, ItemStack.EMPTY, arg));
        }
    }

    /** An ME Drive under the controller with a 64k cell, filled with a few kinds of items. */
    private static void buildStats(ServerPlayer player) {
        var level = player.level();
        var pos = origin.below();
        level.setBlock(pos, AEBlocks.DRIVE.block().defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof appeng.blockentity.storage.DriveBlockEntity drive) {
            drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_64K.stack());
            drive.getInternalInventory().setItemDirect(1, AEItems.ITEM_CELL_16K.stack());
        }
    }

    private static appeng.api.networking.IGrid grid(ServerPlayer player) {
        var node = appeng.api.networking.GridHelper.getNodeHost(player.level(), origin);
        if (node == null) {
            return null;
        }
        for (var dir : Direction.values()) {
            var n = node.getGridNode(dir);
            if (n != null && n.getGrid() != null) {
                return n.getGrid();
            }
        }
        return null;
    }

    private static void insert(appeng.api.networking.IGrid grid, net.minecraft.world.item.Item item, long amount) {
        grid.getStorageService().getInventory().insert(appeng.api.stacks.AEItemKey.of(item), amount,
                Actionable.MODULATE, appeng.api.networking.security.IActionSource.empty());
    }

    private static void extract(appeng.api.networking.IGrid grid, net.minecraft.world.item.Item item, long amount) {
        grid.getStorageService().getInventory().extract(appeng.api.stacks.AEItemKey.of(item), amount,
                Actionable.MODULATE, appeng.api.networking.security.IActionSource.empty());
    }

    private static void storeStock(ServerPlayer player) {
        var grid = grid(player);
        if (grid == null) {
            AppliedQuartermaster.LOGGER.error("SELFTEST stats: no grid at the controller");
            return;
        }
        insert(grid, Items.COBBLESTONE, 12_000);
        insert(grid, Items.IRON_INGOT, 2_400);
        insert(grid, Items.COAL, 900);
        insert(grid, Items.REDSTONE, 640);
        insert(grid, Items.DIAMOND, 120);
        insert(grid, Items.OAK_LOG, 512);
        insert(grid, Items.BREAD, 64);
        insert(grid, AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(), 300);
    }

    /** Records the stored items as they were 11 minutes ago, then takes some out so they show as falling. */
    private static void consumeStock(ServerPlayer player) {
        var grid = grid(player);
        if (grid == null) {
            return;
        }
        long now = player.level().getServer().getTickCount();
        var history = io.github.moosasharwaan.appliedquartermaster.devices.StockHistory.track(grid, now);
        history.sample(grid, now - 13_200);
        extract(grid, Items.COAL, 780);
        extract(grid, Items.IRON_INGOT, 900);
        extract(grid, Items.BREAD, 64);
        extract(grid, Items.DIAMOND, 30);
        extract(grid, Items.COBBLESTONE, 1_500);
        AppliedQuartermaster.LOGGER.info("SELFTEST stats falling: {}", history.falling(grid, now, 12_000, 6).items());
    }

    private static void automation(ServerPlayer player, int action, int entry) {
        if (player.containerMenu instanceof TabletMenu menu) {
            menu.broadcastChanges();
            menu.handleAction(player, new TabletActionPayload(menu.containerId, action, entry, ItemStack.EMPTY, 0));
        }
    }

    /** A farm: controller touching the creative cell, its farm cable with two plates and a lamp in front of each. */
    private static void buildFarm(ServerPlayer player) {
        var level = (net.minecraft.server.level.ServerLevel) player.level();
        var controller = origin.north(2);
        level.setBlock(controller, facingWest(ModBlocks.ME_FARM_CONTROLLER.get().defaultBlockState()), 3);
        var cable = origin.north(3);
        PartHelper.setPart(level, cable, null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        PartHelper.setPart(level, cable, Direction.WEST, player, ModItems.ME_REDSTONE_PLATE.get());
        PartHelper.setPart(level, cable, Direction.UP, player, ModItems.ME_REDSTONE_PLATE.get());
        level.setBlock(cable.above(), Blocks.REDSTONE_LAMP.defaultBlockState(), 3);
        if (level.getBlockEntity(controller) instanceof FarmControllerBlockEntity farm) {
            farm.setName("Mob Grinder");
            farm.setIcon(new ItemStack(Items.ROTTEN_FLESH));
        }
    }

    private static void reportFarm(ServerPlayer player) {
        var level = player.level();
        var controller = origin.north(2);
        if (level.getBlockEntity(controller) instanceof FarmControllerBlockEntity farm) {
            AppliedQuartermaster.LOGGER.info("SELFTEST farm online={} plates={} state={}", farm.isOnline(),
                    farm.getPlates().size(), level.getBlockState(controller));
            for (var plate : farm.getPlates()) {
                AppliedQuartermaster.LOGGER.info("SELFTEST plate side={} on={} online={} strength={}", plate.getSide(),
                        plate.isOn(), plate.isOnline(), plate.getStrength());
            }
        }
        var cable = origin.north(3);
        AppliedQuartermaster.LOGGER.info("SELFTEST lamp west={} lamp up={}", level.getBlockState(cable.west()),
                level.getBlockState(cable.above()));
    }

    private static void report(ServerPlayer player) {
        var level = player.level();
        for (int i = 1; i <= 3; i++) {
            for (var pos : List.of(origin.south(i), origin.south(i).above())) {
                var be = level.getBlockEntity(pos);
                if (be instanceof StorageBlockEntity storage) {
                    AppliedQuartermaster.LOGGER.info("SELFTEST {} at {}: active={} items={} state={}",
                            storage.getKind(), pos, storage.isActive(), storage.count(), level.getBlockState(pos));
                }
            }
        }
        // Store and take through the network directly, the same way the tablet does.
        for (var name : List.of("me_tablet", "me_library", "me_armory", "me_tool_rack", "me_farm_controller", "me_redstone_plate")) {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                    AppliedQuartermaster.id(name));
            AppliedQuartermaster.LOGGER.info("SELFTEST recipe {} loaded={}", name,
                    player.level().getServer().getRecipeManager().byKey(key).isPresent());
        }
        AppliedQuartermaster.LOGGER.info("SELFTEST library accepts written book={} enchanted book={} sword={}",
                StorageKind.LIBRARY.accepts(new ItemStack(Items.WRITTEN_BOOK)),
                StorageKind.LIBRARY.accepts(new ItemStack(Items.ENCHANTED_BOOK)),
                StorageKind.LIBRARY.accepts(new ItemStack(Items.DIAMOND_SWORD)));
    }
}
