package dev.pixelclient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Pixel Client's own menu. Everything is drawn by hand (no vanilla buttons or widgets):
 * each frame the screen draws its controls and records where they are, and clicks are matched against that list.
 */
public class PixelMenu extends Screen {
    private static final int BG = 0xF0161A22, SIDE = 0xFF10131A, BORDER = 0xFF2B3242;
    private static final int TEXT = 0xFFE6EAF2, MUTED = 0xFF8B93A7, ACCENT = 0xFF5BD6A0, OFF = 0xFF3A4152;
    private static final int HOVER = 0x22FFFFFF;

    private record Hit(int x, int y, int w, int h, Runnable action) { }
    private record Mod(String name, BooleanSupplier get, Runnable toggle) { }
    private record Place(String name, IntSupplier get, IntConsumer set) { }

    private final Screen parent;
    private final Config cfg = Config.get();
    private final List<Hit> hits = new ArrayList<>();
    private final String[] tabs = {"Modules", "Layout", "Style"};
    private final List<Mod> mods = new ArrayList<>();
    private final List<Place> places = new ArrayList<>();
    private int tab = 0;
    private int mx, my;
    private boolean wasDown;
    private boolean eventClick;
    private int eventCount, pollCount, lastButton = -1;

    public PixelMenu(Screen parent) {
        super(Component.literal("Pixel Client"));
        this.parent = parent;
        mods.add(new Mod("FPS counter", () -> cfg.fps, () -> cfg.fps = !cfg.fps));
        mods.add(new Mod("CPS counter", () -> cfg.cps, () -> cfg.cps = !cfg.cps));
        mods.add(new Mod("Coordinates", () -> cfg.coords, () -> cfg.coords = !cfg.coords));
        mods.add(new Mod("Facing direction", () -> cfg.direction, () -> cfg.direction = !cfg.direction));
        mods.add(new Mod("Keystrokes", () -> cfg.keystrokes, () -> cfg.keystrokes = !cfg.keystrokes));
        mods.add(new Mod("Armor durability", () -> cfg.armor, () -> cfg.armor = !cfg.armor));
        places.add(new Place("Info lines", () -> cfg.infoCorner, v -> cfg.infoCorner = v));
        places.add(new Place("Keystrokes", () -> cfg.keystrokesCorner, v -> cfg.keystrokesCorner = v));
        places.add(new Place("Armor", () -> cfg.armorCorner, v -> cfg.armorCorner = v));
    }

    // ---- drawing helpers -------------------------------------------------------------------

    private void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    private void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(this.font, s, x, y, color, false);
    }

    private void centered(GuiGraphicsExtractor g, String s, int x, int y, int w, int h, int color) {
        g.text(this.font, s, x + (w - this.font.width(s)) / 2, y + (h - 8) / 2, color, false);
    }

    /** Registers a clickable region and reports whether the mouse is over it. */
    private boolean hit(int x, int y, int w, int h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---- screen ----------------------------------------------------------------------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        this.mx = mouseX;
        this.my = mouseY;
        hits.clear();

        int pw = Math.min(380, this.width - 16);
        int ph = Math.min(220, this.height - 16);
        int px = (this.width - pw) / 2;
        int py = (this.height - ph) / 2;
        int side = 84;

        rect(g, px, py, pw, ph, BG);
        rect(g, px, py, side, ph, SIDE);
        g.outline(px, py, pw, ph, BORDER);

        text(g, "Pixel Client", px + 10, py + 10, TEXT);
        text(g, "Right Shift opens this menu", px + 10, py + ph - 16, MUTED);

        // tabs
        for (int i = 0; i < tabs.length; i++) {
            int ty = py + 34 + i * 24;
            final int idx = i;
            boolean over = hit(px, ty, side, 22, () -> tab = idx);
            if (tab == i) {
                rect(g, px, ty, side, 22, 0x22FFFFFF);
                rect(g, px, ty, 3, 22, ACCENT);
            } else if (over) {
                rect(g, px, ty, side, 22, HOVER);
            }
            text(g, tabs[i], px + 12, ty + 7, tab == i ? TEXT : MUTED);
        }

        // close button
        boolean overClose = hit(px + pw - 20, py + 4, 16, 16, this::onClose);
        centered(g, "x", px + pw - 20, py + 4, 16, 16, overClose ? TEXT : MUTED);

        int cx = px + side + 12;
        int cw = pw - side - 24;
        int cy = py + 30;
        switch (tab) {
            case 0 -> modulesTab(g, cx, cy, cw);
            case 1 -> layoutTab(g, cx, cy, cw);
            default -> styleTab(g, cx, cy, cw);
        }

        // Click handling: detect the left button going down and use the same GUI-space mouse
        // position that the hover checks use, so clicks line up with what is drawn.
        // Clicks arrive through mouseClicked() below; polling is a fallback in case that is not delivered.
        boolean down = this.minecraft.mouseHandler.isLeftPressed();
        if (down && !wasDown && !eventClick) {
            pollCount++;
            handleClick();
        }
        eventClick = false;
        wasDown = down;
        String dbg = "mouse " + mx + "," + my + "   clicks: event " + eventCount + " / poll " + pollCount + "   btn " + lastButton;
        text(g, dbg, px + pw - this.font.width(dbg) - 8, py + ph - 16, 0xFF566078);
    }

    private void handleClick() {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (mx >= h.x() && mx < h.x() + h.w() && my >= h.y() && my < h.y() + h.h()) {
                h.action().run();
                cfg.save();
                return;
            }
        }
    }

    private void modulesTab(GuiGraphicsExtractor g, int x, int y, int w) {
        text(g, "Modules", x, y - 14, MUTED);
        for (int i = 0; i < mods.size(); i++) {
            Mod m = mods.get(i);
            int ry = y + i * 24;
            boolean over = hit(x, ry, w, 22, m.toggle());
            if (over) rect(g, x, ry, w, 22, HOVER);
            text(g, m.name(), x + 6, ry + 7, TEXT);
            boolean on = m.get().getAsBoolean();
            int sx = x + w - 32, sy = ry + 5;
            rect(g, sx, sy, 26, 12, on ? ACCENT : OFF);
            rect(g, on ? sx + 16 : sx + 2, sy + 2, 8, 8, 0xFFFFFFFF);
        }
    }

    private void layoutTab(GuiGraphicsExtractor g, int x, int y, int w) {
        text(g, "Screen corner for each module group", x, y - 14, MUTED);
        for (int i = 0; i < places.size(); i++) {
            Place p = places.get(i);
            int ry = y + i * 36;
            text(g, p.name(), x + 6, ry + 10, TEXT);
            int gx = x + w - 40;
            rect(g, gx - 3, ry - 3, 40, 32, SIDE);
            for (int c = 0; c < 4; c++) {
                int cellX = gx + (c % 2) * 18;
                int cellY = ry + (c / 2) * 15;
                final int corner = c;
                boolean over = hit(cellX, cellY, 16, 13, () -> p.set().accept(corner));
                boolean sel = Math.floorMod(p.get().getAsInt(), 4) == c;
                rect(g, cellX, cellY, 16, 13, sel ? ACCENT : over ? 0xFF566078 : OFF);
            }
        }
        text(g, "Two groups in the same corner will overlap.", x, y + places.size() * 36 + 4, MUTED);
    }

    private void styleTab(GuiGraphicsExtractor g, int x, int y, int w) {
        text(g, "Text color", x, y - 14, MUTED);
        for (int i = 0; i < Config.COLORS.length; i++) {
            int sx = x + 6 + i * 26;
            final int idx = i;
            boolean over = hit(sx, y, 20, 20, () -> cfg.color = idx);
            rect(g, sx, y, 20, 20, Config.COLORS[i]);
            if (Math.floorMod(cfg.color, Config.COLORS.length) == i) g.outline(sx - 2, y - 2, 24, 24, TEXT);
            else if (over) g.outline(sx - 1, y - 1, 22, 22, MUTED);
        }
        text(g, Config.COLOR_NAMES[Math.floorMod(cfg.color, Config.COLORS.length)], x + 6, y + 28, TEXT);

        int by = y + 54;
        text(g, "Background", x, by - 14, MUTED);
        int bw = Math.min(60, (w - 12) / 3);
        for (int i = 0; i < Config.BG_NAMES.length; i++) {
            int sx = x + 6 + i * (bw + 4);
            final int idx = i;
            boolean over = hit(sx, by, bw, 20, () -> cfg.background = idx);
            boolean sel = Math.floorMod(cfg.background, Config.BG_NAMES.length) == i;
            rect(g, sx, by, bw, 20, sel ? ACCENT : over ? 0xFF566078 : OFF);
            centered(g, Config.BG_NAMES[i], sx, by, bw, 20, sel ? 0xFF10131A : TEXT);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // Count every click event and remember which button number it reported. Minecraft 26.x reads
        // input through SDL, where the left button is 1 rather than 0, so accept both 0 and 1 for now.
        eventCount++;
        lastButton = event.button();
        if (lastButton == 0 || lastButton == 1) {
            eventClick = true;
            handleClick();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        cfg.save();
        this.minecraft.gui.setScreen(parent);
    }
}
