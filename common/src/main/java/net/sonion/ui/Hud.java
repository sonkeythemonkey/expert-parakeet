package net.sonion.ui;

import static net.sonion.ui.Theme.*;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.sonion.Module;
import net.sonion.SonionClient;

/** Watermark top left, active modules sliding in top right. */
public final class Hud {
    private static final Map<Module, Double> SHOWN = new HashMap<>();
    private static long last = System.nanoTime();

    private Hud() {}

    public static void render(Canvas c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long now = System.nanoTime();
        double ease = 1 - Math.exp(-Math.min(0.1, (now - last) / 1e9) * 14);
        last = now;

        c.round(4, 4, 24 + c.width("sonion"), 17, 0xB00A0A0D);
        c.round(9, 9, 13, 13, ACCENT);
        c.text("sonion", 17, 7, TEXT, true);

        int screen = mc.getWindow().getGuiScaledWidth();
        int y = mc.player.getActiveEffects().isEmpty() ? 4 : 54; // stay clear of the effect icons
        var modules = SonionClient.MODULES.stream()
                .sorted(Comparator.comparingInt((Module m) -> c.width(label(m))).reversed()).toList();
        for (Module m : modules) {
            double t = SHOWN.getOrDefault(m, 0.0);
            t += ((m.enabled ? 1 : 0) - t) * ease;
            SHOWN.put(m, t);
            if (t < 0.02) continue;
            int width = c.width(label(m)) + 10;
            int x = screen - (int) Math.round(width * t);
            c.fill(x, y, x + width - 2, y + 11, 0x900A0A0D);
            c.fill(x + width - 2, y, x + width, y + 11, ACCENT);
            c.text(m.name, x + 4, y + 2, TEXT, true);
            if (!m.suffix().isEmpty()) c.text(m.suffix(), x + 8 + c.width(m.name), y + 2, MUTED, true);
            y += (int) Math.round(11 * t);
        }
    }

    private static String label(Module m) { return m.suffix().isEmpty() ? m.name : m.name + " " + m.suffix(); }
}
