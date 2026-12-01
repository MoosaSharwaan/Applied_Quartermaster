package io.github.moosasharwaan.appliedquartermaster.client;

import io.github.moosasharwaan.appliedquartermaster.network.QuickSwapListPayload;
import io.github.moosasharwaan.appliedquartermaster.network.QuickSwapPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/**
 * The Quick swap ring: hold the key, point at a tool from the network's racks, let go to take it into the main
 * hand (what was held goes back home). The loadouts sit under the ring. A click picks too, and Esc cancels.
 */
public class QuickSwapScreen extends Screen {

    private static final int RING = 72;
    private static final int BOX = 26;
    private static final int FACE = 0xF0262531;
    private static final int BUTTON = 0xFF3A3948;
    private static final int OUTLINE = 0xFF0C0B12;
    private static final int PURPLE_LIGHT = 0xFFA37CFF;
    private static final int SELECT = 0xFF3A3456;
    private static final int TEXT = 0xFFEEF3FF;
    private static final int TEXT_DIM = 0xFFB8BDD6;

    /** Set when the key asked the server for the list; the screen opens when it arrives. */
    static boolean waiting;

    private final List<ItemStack> tools;
    private final List<String> loadouts;
    /** Opened by a key that can be released (a keyboard key); otherwise picking needs a click. */
    private final boolean holdToPick;
    private int hoverTool = -1;
    private int hoverLoadout = -1;
    /** For screenshots: a tool to show as pointed at whatever the mouse does. */
    private int forced = -1;

    public QuickSwapScreen(List<ItemStack> tools, List<String> loadouts, boolean holdToPick) {
        super(Component.translatable("gui.appliedquartermaster.quick_swap.title"));
        this.tools = tools;
        this.loadouts = loadouts;
        this.holdToPick = holdToPick;
    }

    public static void onList(QuickSwapListPayload payload) {
        var mc = Minecraft.getInstance();
        if (!waiting || mc.player == null || mc.screen != null) {
            waiting = false;
            return;
        }
        waiting = false;
        if (payload.tools().isEmpty() && payload.loadouts().isEmpty()) {
            mc.player.sendOverlayMessage(Component.translatable("gui.appliedquartermaster.quick_swap.empty"));
            return;
        }
        mc.setScreen(new QuickSwapScreen(payload.tools(), payload.loadouts(), TabletKeys.quickSwapIsKeyboard()));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int cx() {
        return width / 2;
    }

    private int cy() {
        return height / 2 - 14;
    }

    private int[] toolPos(int i) {
        double angle = -Math.PI / 2 + i * 2 * Math.PI / Math.max(1, tools.size());
        return new int[] {cx() + (int) Math.round(Math.cos(angle) * RING), cy() + (int) Math.round(Math.sin(angle) * RING)};
    }

    private int chipW(int i) {
        return font.width(loadouts.get(i)) + 12;
    }

    private int chipsY() {
        return cy() + RING + BOX / 2 + 28;
    }

    private int chipX(int i) {
        int total = 0;
        for (int j = 0; j < loadouts.size(); j++) {
            total += chipW(j) + 4;
        }
        int x = cx() - (total - 4) / 2;
        for (int j = 0; j < i; j++) {
            x += chipW(j) + 4;
        }
        return x;
    }

    void pointAt(int tool) {
        forced = tool;
    }

    private void updateHover(int mx, int my) {
        hoverTool = forced;
        hoverLoadout = -1;
        if (forced >= 0) {
            return;
        }
        for (int i = 0; i < loadouts.size(); i++) {
            int x = chipX(i);
            if (mx >= x && mx < x + chipW(i) && my >= chipsY() && my < chipsY() + 14) {
                hoverLoadout = i;
                return;
            }
        }
        double dx = mx - cx();
        double dy = my - cy();
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (tools.isEmpty() || dist < 26 || dist > RING + 40) {
            return;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2;
        double step = 2 * Math.PI / tools.size();
        int index = (int) Math.round(angle / step);
        hoverTool = Math.floorMod(index, tools.size());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        updateHover(mouseX, mouseY);
        int cx = cx();
        int cy = cy();
        var hint = Component.translatable(holdToPick ? "gui.appliedquartermaster.quick_swap.hint"
                : "gui.appliedquartermaster.quick_swap.hint_click");
        g.text(font, hint, cx - font.width(hint) / 2, cy - RING - BOX / 2 - 22, TEXT, true);
        // The ring's middle: the tool under the mouse.
        g.fill(cx - 44, cy - 22, cx + 44, cy + 22, FACE);
        g.outline(cx - 45, cy - 23, 90, 46, OUTLINE);
        if (hoverTool >= 0) {
            var tool = tools.get(hoverTool);
            var name = tool.getHoverName().getString();
            if (font.width(name) > 84) {
                name = font.plainSubstrByWidth(name, 80) + "…";
            }
            g.text(font, name, cx - font.width(name) / 2, cy - 15, TEXT, false);
            String sub = tool.isDamageableItem()
                    ? Math.round(100.0 * (tool.getMaxDamage() - tool.getDamageValue()) / tool.getMaxDamage()) + "%"
                    : "";
            g.text(font, sub, cx - font.width(sub) / 2, cy - 4, TEXT_DIM, false);
            var held = minecraft.player.getMainHandItem();
            if (!held.isEmpty() && !held.is(io.github.moosasharwaan.appliedquartermaster.registry.ModItems.ME_TABLET.get())) {
                var home = Component.translatable("gui.appliedquartermaster.quick_swap.goes_home");
                g.pose().pushMatrix();
                g.pose().translate(cx - font.width(home) * 0.75f / 2, cy + 8);
                g.pose().scale(0.75f, 0.75f);
                g.text(font, home, 0, 0, TEXT_DIM, false);
                g.pose().popMatrix();
            }
        } else if (hoverLoadout >= 0) {
            var name = loadouts.get(hoverLoadout);
            var label = Component.translatable("gui.appliedquartermaster.quick_swap.equip", name).getString();
            if (font.width(label) > 84) {
                label = font.plainSubstrByWidth(label, 80) + "…";
            }
            g.text(font, label, cx - font.width(label) / 2, cy - 4, TEXT, false);
        } else {
            var none = Component.translatable("gui.appliedquartermaster.quick_swap.point");
            g.text(font, none, cx - font.width(none) / 2, cy - 4, TEXT_DIM, false);
        }
        for (int i = 0; i < tools.size(); i++) {
            int[] p = toolPos(i);
            boolean on = i == hoverTool;
            int x0 = p[0] - BOX / 2;
            int y0 = p[1] - BOX / 2;
            g.fill(x0, y0, x0 + BOX, y0 + BOX, on ? SELECT : FACE);
            g.outline(x0 - 1, y0 - 1, BOX + 2, BOX + 2, on ? PURPLE_LIGHT : OUTLINE);
            g.item(tools.get(i), p[0] - 8, p[1] - 8);
            g.itemDecorations(font, tools.get(i), p[0] - 8, p[1] - 8);
        }
        if (!loadouts.isEmpty()) {
            var or = Component.translatable("gui.appliedquartermaster.quick_swap.or_loadout");
            g.text(font, or, cx - font.width(or) / 2, chipsY() - 12, TEXT_DIM, true);
            for (int i = 0; i < loadouts.size(); i++) {
                int x = chipX(i);
                boolean on = i == hoverLoadout;
                g.fill(x, chipsY(), x + chipW(i), chipsY() + 14, on ? SELECT : BUTTON);
                g.outline(x - 1, chipsY() - 1, chipW(i) + 2, 16, on ? PURPLE_LIGHT : OUTLINE);
                g.text(font, loadouts.get(i), x + 6, chipsY() + 3, TEXT, false);
            }
        }
    }

    private void pick() {
        if (hoverTool >= 0) {
            ClientPacketDistributor.sendToServer(new QuickSwapPayload(QuickSwapPayload.TAKE, hoverTool, tools.get(hoverTool)));
            click();
        } else if (hoverLoadout >= 0) {
            ClientPacketDistributor.sendToServer(new QuickSwapPayload(QuickSwapPayload.EQUIP, hoverLoadout, ItemStack.EMPTY));
            click();
        }
        onClose();
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        updateHover((int) event.x(), (int) event.y());
        if (hoverTool >= 0 || hoverLoadout >= 0) {
            pick();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (holdToPick && TabletKeys.isQuickSwapKey(event.key())) {
            pick();
            return true;
        }
        return super.keyReleased(event);
    }
}
