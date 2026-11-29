package dev.pixelclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Module settings, saved to config/pixel-client.json. Edited from the in-game menu (Right Shift). */
public final class Config {
    public boolean fps = true;
    public boolean cps = true;
    public boolean coords = true;
    public boolean direction = true;
    public boolean keystrokes = true;
    public boolean armor = true;

    /** 0 top left, 1 top right, 2 bottom left, 3 bottom right. */
    public int infoCorner = 0;
    public int keystrokesCorner = 2;
    public int armorCorner = 1;
    public int background = 1;
    public int color = 0;

    public static final String[] CORNERS = {"Top left", "Top right", "Bottom left", "Bottom right"};
    public static final String[] COLOR_NAMES = {"White", "Green", "Cyan", "Pink", "Yellow"};
    public static final int[] COLORS = {0xFFFFFFFF, 0xFF7FD35A, 0xFF5AD1E6, 0xFFF28AB5, 0xFFF2C94C};
    public static final String[] BG_NAMES = {"Off", "Light", "Dark"};
    public static final int[] BG = {0x00000000, 0x55000000, 0xAA000000};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    public static Config get() {
        if (instance == null) instance = load();
        return instance;
    }

    public int textColor() { return COLORS[Math.floorMod(color, COLORS.length)]; }
    public int bgColor() { return BG[Math.floorMod(background, BG.length)]; }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("pixel-client.json");
    }

    private static Config load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file()), Config.class);
                if (c != null) return c;
            }
        } catch (Exception ignored) { }
        Config c = new Config();
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception ignored) { }
    }
}
