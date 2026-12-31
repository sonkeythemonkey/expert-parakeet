package net.sonion.ui;

/** The only drawing calls the UI needs; each Minecraft version implements them. */
public interface Canvas {
    void fill(int x1, int y1, int x2, int y2, int argb);
    void text(String text, int x, int y, int argb, boolean shadow);
    int width(String text);

    default void text(String text, int x, int y, int argb) { text(text, x, y, argb, false); }

    /** Rectangle with softly rounded corners. */
    default void round(int x1, int y1, int x2, int y2, int argb) {
        if (x2 - x1 < 4 || y2 - y1 < 4) {
            fill(x1, y1, x2, y2, argb);
            return;
        }
        fill(x1 + 2, y1, x2 - 2, y1 + 1, argb);
        fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, argb);
        fill(x1, y1 + 2, x2, y2 - 2, argb);
        fill(x1 + 1, y2 - 2, x2 - 1, y2 - 1, argb);
        fill(x1 + 2, y2 - 1, x2 - 2, y2, argb);
    }

    /** Rounded rectangle with a one pixel border. */
    default void panel(int x1, int y1, int x2, int y2, int fill, int border) {
        round(x1, y1, x2, y2, border);
        round(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
    }

    default String fit(String text, int max) {
        if (width(text) <= max) return text;
        while (!text.isEmpty() && width(text + "..") > max) text = text.substring(0, text.length() - 1);
        return text + "..";
    }

    /** Blend between two ARGB colours, t from 0 to 1. */
    static int mix(int a, int b, double t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int x = a >>> shift & 255, y = b >>> shift & 255;
            out |= (int) Math.round(x + (y - x) * Math.max(0, Math.min(1, t))) << shift;
        }
        return out;
    }
}
