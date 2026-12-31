package net.sonion;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public abstract class Module {
    public final String name, description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    public boolean enabled;
    public int key = -1; // -1 = not bound
    boolean keyDown;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected Setting add(Setting setting) {
        settings.add(setting);
        return setting;
    }

    /** Handlers only run while the module is enabled. */
    protected <E> void on(Class<E> type, Consumer<E> handler) { SonionClient.BUS.subscribe(type, this, handler); }

    public final void setEnabled(Minecraft mc, boolean value) {
        if (value == enabled) return;
        enabled = value;
        if (value) onEnable(mc);
        else onDisable(mc);
    }

    public void fail(Exception e) {
        SonionClient.LOG.error("{} stopped after an error", name, e);
        setEnabled(Minecraft.getInstance(), false);
        SonionClient.say(name + " stopped after an error. Check latest.log.");
    }

    /** False for modules that must always start switched off. */
    public boolean persistent() { return true; }
    protected void onEnable(Minecraft mc) {}
    protected void onDisable(Minecraft mc) {}
    /** Extra text shown next to the name on the HUD. */
    public String suffix() { return ""; }
    /** Live status lines shown on the settings page. */
    public List<String> info() { return List.of(); }
    public void save(JsonObject out) {}
    public void load(JsonObject in) {}
}
