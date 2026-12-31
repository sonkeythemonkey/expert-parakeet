package net.sonion.modules;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.HitResult;
import net.sonion.Category;
import net.sonion.Module;
import net.sonion.Setting;
import net.sonion.SonionClient;
import net.sonion.antiview.SpectatorParser;
import net.sonion.compat.Compat;
import net.sonion.event.Events;

/**
 * Right-click a machine with the Wrench and the server opens its module screen.
 * This then shift-clicks the chosen module card from your inventory into it.
 */
public final class ModuleDistribution extends Module {
    public static final List<String> PRESETS = List.of(
            "Row Module", "Filter Module", "Collector Module", "Speed Module", "Range Module");

    private final Setting stacks = add(Setting.slider("Stacks per machine", 1, 1, 5, 1));
    private final Setting delay = add(Setting.slider("Click delay (ticks)", 3, 1, 20, 1));
    private final Setting close = add(Setting.toggle("Close screen when done", true));
    private final Setting requireRod = add(Setting.toggle("Wrench is a Breeze Rod", true));

    public final List<String> custom = new ArrayList<>(List.of("Custom Module"));
    public String selected = "Speed Module";

    private int armed, menuId = -1, remaining, moved, wait;
    private String result = "Right-click a machine";

    public ModuleDistribution() {
        super("Module Distribution", "Loads cards with your Wrench", Category.WORLD);
        on(Events.Use.class, e -> arm(Minecraft.getInstance()));
        on(Events.Tick.class, e -> tick(e.mc()));
    }

    @Override protected void onDisable(Minecraft mc) { armed = 0; menuId = -1; }

    private void arm(Minecraft mc) {
        if (mc.player == null || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) return;
        ItemStack held = mc.player.getMainHandItem();
        if (named(held, "wrench") && (!requireRod.on() || held.is(Items.BREEZE_ROD))) armed = 40;
    }

    private void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) {
            armed = 0;
            menuId = -1;
            return;
        }
        AbstractContainerMenu menu = player.containerMenu;
        if (armed > 0) {
            armed--;
            if (menu != player.inventoryMenu && Compat.screen(mc) != null) {
                menuId = menu.containerId;
                remaining = stacks.getInt();
                moved = 0;
                wait = 5; // let the server fill the screen first
                armed = 0;
            }
            return;
        }
        if (menuId < 0) return;
        if (menu.containerId != menuId || menu == player.inventoryMenu) { // closed by you or the server
            menuId = -1;
            return;
        }
        if (--wait > 0 || !menu.getCarried().isEmpty()) return;
        if (remaining > 0) {
            for (Slot slot : menu.slots) {
                // only your own inventory: never pull installed cards out of the machine
                if (slot.container != player.getInventory() || !named(slot.getItem(), selected)) continue;
                Compat.quickMove(mc, menuId, slot.index);
                remaining--;
                moved++;
                wait = delay.getInt();
                return;
            }
        }
        result = moved == 0 ? "No " + selected + " in inventory" : "Shift-clicked " + moved + " stack(s)";
        if (moved == 0) SonionClient.say(result);
        menuId = -1;
        if (close.on()) player.closeContainer();
    }

    private static boolean named(ItemStack stack, String name) {
        return !stack.isEmpty() && SpectatorParser.normalize(stack.getHoverName().getString())
                .contains(SpectatorParser.normalize(name));
    }

    /** Adds a new custom name, or renames {@code old} when it is not null. */
    public void put(String old, String name) {
        name = name.trim();
        if (name.isEmpty() || PRESETS.contains(name) || custom.contains(name)) return;
        int index = old == null ? -1 : custom.indexOf(old);
        if (index < 0) custom.add(name);
        else custom.set(index, name);
        if (old == null || old.equals(selected)) selected = name;
    }

    public void remove(String name) {
        custom.remove(name);
        if (name.equals(selected)) selected = PRESETS.get(0);
    }

    @Override public String suffix() { return selected.replace(" Module", ""); }
    @Override public List<String> info() { return List.of("Active: " + selected, result); }

    @Override
    public void save(JsonObject out) {
        JsonArray names = new JsonArray();
        custom.forEach(names::add);
        out.add("custom", names);
        out.addProperty("selected", selected);
    }

    @Override
    public void load(JsonObject in) {
        if (in.has("custom")) {
            custom.clear();
            for (JsonElement e : in.getAsJsonArray("custom")) custom.add(e.getAsString());
        }
        if (in.has("selected")) selected = in.get("selected").getAsString();
        if (!PRESETS.contains(selected) && !custom.contains(selected)) selected = PRESETS.get(0);
    }
}
