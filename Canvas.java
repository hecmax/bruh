package dev.pixelclient;

/** Tiny drawing surface so the HUD logic is shared across Minecraft versions. */
public interface Canvas {
    void fill(int x1, int y1, int x2, int y2, int argb);
    void text(String s, int x, int y, int argb);
    int width(String s);
}
