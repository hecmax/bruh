package dev.pixelclient;

import java.util.ArrayDeque;

/** Clicks per second, counted from button press edges over the last second. */
final class Cps {
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean was;

    void poll(boolean down) {
        if (down && !was) clicks.addLast(System.currentTimeMillis());
        was = down;
    }

    int get() {
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.pollFirst();
        return clicks.size();
    }
}
