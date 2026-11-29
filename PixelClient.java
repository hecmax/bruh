package dev.pixelclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Pixel Client entrypoint for Minecraft 26.x. */
public class PixelClient implements ClientModInitializer {
    private final PixelHud hud = new PixelHud();

    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("pixelclient", "hud"),
                (g, delta) -> hud.render(canvas(g)));

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("pixelclient", "main"));
        KeyMapping openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pixelclient.open_menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.consumeClick()) {
                client.gui.setScreen(new PixelMenu(null));
            }
        });
    }

    private static Canvas canvas(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        return new Canvas() {
            public void fill(int x1, int y1, int x2, int y2, int argb) { g.fill(x1, y1, x2, y2, argb); }
            public void text(String s, int x, int y, int argb) { g.text(mc.font, s, x, y, argb, true); }
            public int width(String s) { return mc.font.width(s); }
        };
    }
}
