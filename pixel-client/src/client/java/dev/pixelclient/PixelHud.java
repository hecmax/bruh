package dev.pixelclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** All HUD modules. Settings come from Config, which the in-game menu edits. */
public final class PixelHud {
    private record Line(String text, int color) { }

    private final Cps left = new Cps();
    private final Cps right = new Cps();

    public void render(Canvas c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config cfg = Config.get();

        left.poll(mc.options.keyAttack.isDown());
        right.poll(mc.options.keyUse.isDown());

        int col = cfg.textColor();
        List<Line> info = new ArrayList<>();
        if (cfg.fps) info.add(new Line(mc.getFps() + " FPS", col));
        if (cfg.cps) info.add(new Line(left.get() + " | " + right.get() + " CPS", col));
        if (cfg.coords) {
            info.add(new Line(String.format("XYZ %.0f %.0f %.0f",
                    mc.player.getX(), mc.player.getY(), mc.player.getZ()), col));
        }
        if (cfg.direction) info.add(new Line("Facing " + mc.player.getDirection().getName(), col));
        stack(c, mc, cfg, info, cfg.infoCorner);

        if (cfg.armor) stack(c, mc, cfg, armor(mc), cfg.armorCorner);
        if (cfg.keystrokes) keystrokes(c, mc, cfg);
    }

    private List<Line> armor(Minecraft mc) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] names = {"Helmet", "Chest", "Legs", "Boots"};
        List<Line> out = new ArrayList<>();
        for (int i = 0; i < slots.length; i++) {
            ItemStack s = mc.player.getItemBySlot(slots[i]);
            if (s.isEmpty() || s.getMaxDamage() <= 0) continue;
            int pct = 100 - Math.round(100f * s.getDamageValue() / s.getMaxDamage());
            int color = pct > 50 ? 0xFF7FD35A : pct > 20 ? 0xFFF2C94C : 0xFFEB5757;
            out.add(new Line(names[i] + " " + pct + "%", color));
        }
        return out;
    }

    /** Draws lines stacked against a screen corner. */
    private void stack(Canvas c, Minecraft mc, Config cfg, List<Line> lines, int corner) {
        if (lines.isEmpty()) return;
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        boolean rightSide = corner % 2 == 1;
        boolean bottom = corner >= 2;
        int y = bottom ? h - 4 - lines.size() * 13 + 3 : 4;
        for (Line l : lines) {
            int tw = c.width(l.text());
            int x = rightSide ? w - tw - 4 : 4;
            if (cfg.bgColor() >>> 24 != 0) c.fill(x - 2, y - 2, x + tw + 2, y + 10, cfg.bgColor());
            c.text(l.text(), x, y, l.color());
            y += 13;
        }
    }

    private void keystrokes(Canvas c, Minecraft mc, Config cfg) {
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int corner = cfg.keystrokesCorner;
        int x = corner % 2 == 1 ? w - 6 - 64 : 6;
        int y = corner >= 2 ? h - 6 - 66 : 6;
        key(c, cfg, "W", x + 22, y, 20, mc.options.keyUp.isDown());
        key(c, cfg, "A", x, y + 22, 20, mc.options.keyLeft.isDown());
        key(c, cfg, "S", x + 22, y + 22, 20, mc.options.keyDown.isDown());
        key(c, cfg, "D", x + 44, y + 22, 20, mc.options.keyRight.isDown());
        key(c, cfg, "LMB", x, y + 44, 31, mc.options.keyAttack.isDown());
        key(c, cfg, "RMB", x + 33, y + 44, 31, mc.options.keyUse.isDown());
    }

    private void key(Canvas c, Config cfg, String label, int x, int y, int w, boolean down) {
        int bg = cfg.bgColor() >>> 24 == 0 ? 0x33000000 : cfg.bgColor();
        c.fill(x, y, x + w, y + 20, down ? 0xCCFFFFFF : bg);
        c.text(label, x + (w - c.width(label)) / 2, y + 6, down ? 0xFF000000 : cfg.textColor());
    }
}
