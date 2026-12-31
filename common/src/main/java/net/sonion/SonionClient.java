package net.sonion;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.sonion.compat.Compat;
import net.sonion.event.EventBus;
import net.sonion.event.Events;
import net.sonion.modules.ModuleDistribution;
import net.sonion.modules.AntiView;
import net.sonion.modules.AutoBreed;
import net.sonion.modules.AutoClicker;
import net.sonion.modules.AutoShear;
import net.sonion.modules.Freecam;
import net.sonion.modules.NoFall;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SonionClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("Sonion");
    public static final EventBus BUS = new EventBus(); // must stay above the modules
    public static final AntiView ANTIVIEW = new AntiView();
    public static final Freecam FREECAM = new Freecam();
    public static final List<Module> MODULES = List.of(
            new AutoClicker(), new NoFall(), FREECAM, new AutoBreed(), new AutoShear(), new ModuleDistribution(), ANTIVIEW);
    private static boolean ready, menuDown;

    @Override
    public void onInitializeClient() {
        Config.load();
        ready = true;
    }

    /** End of every client tick. */
    public static void tick(Minecraft mc) {
        if (!ready) return;
        keys(mc);
        if (mc.player == null) FREECAM.setEnabled(mc, false);
        BUS.post(new Events.Tick(mc));
    }

    private static void keys(Minecraft mc) {
        boolean free = mc.player != null && Compat.screen(mc) == null;
        for (Module m : MODULES) {
            boolean down = m.key >= 0 && InputConstants.isKeyDown(mc.getWindow(), m.key);
            if (down && !m.keyDown && free) toggle(m);
            m.keyDown = down;
        }
        boolean menu = InputConstants.isKeyDown(mc.getWindow(), InputConstants.KEY_RSHIFT);
        if (menu && !menuDown && free) Compat.openMenu(mc);
        menuDown = menu;
    }

    public static void toggle(Module m) {
        m.setEnabled(Minecraft.getInstance(), !m.enabled);
        save();
    }

    public static void save() { Config.save(); }

    public static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) Compat.message(mc.player, Component.literal("§d[Sonion]§r " + text));
    }

    /** /antiview on|off and /antiview filter add|remove <name>. Returns true if the command must not be sent to the server. */
    public static boolean command(String command) {
        String[] parts = command.trim().split("\\s+");
        if (!parts[0].equalsIgnoreCase("antiview")) return false;
        String arg = parts.length > 1 ? parts[1].toLowerCase(Locale.ROOT) : "";
        if (arg.equals("filter")) {
            String action = parts.length > 2 ? parts[2].toLowerCase(Locale.ROOT) : "";
            String name = parts.length > 3 ? parts[3] : "";
            if (action.equals("add")) ANTIVIEW.filter.add(name);
            else if (action.equals("remove")) ANTIVIEW.filter.remove(name);
            save();
            var names = ANTIVIEW.filter.names;
            say("Filtered players: " + (names.isEmpty() ? "none" : String.join(", ", names)));
            return true;
        }
        if (arg.equals("on") || arg.equals("off")) {
            ANTIVIEW.setEnabled(Minecraft.getInstance(), arg.equals("on"));
            save();
        }
        say("AntiView is " + (ANTIVIEW.enabled ? "ON" : "OFF") + ". Use /antiview on or /antiview off.");
        return true;
    }
}
