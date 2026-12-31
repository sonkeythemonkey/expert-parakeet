package net.sonion.modules;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.sonion.Category;
import net.sonion.Module;
import net.sonion.Setting;
import net.sonion.SonionClient;
import net.sonion.compat.Compat;
import net.sonion.event.Events;

/** Uses a hotbar item on one nearby animal at a time, then switches back. */
abstract class Feeder extends Module {
    private final Setting range = add(Setting.slider("Range", 3, 1, 5, 0.5));
    private final Setting delay = add(Setting.slider("Delay (ticks)", 5, 1, 40, 1));
    private final Map<Integer, Long> done = new HashMap<>();
    private final int repeatAfter;
    private ClientLevel world;
    private long ticks;
    private int wait;

    Feeder(String name, String description, int repeatAfter) {
        super(name, description, Category.WORLD);
        this.repeatAfter = repeatAfter;
        on(Events.Tick.class, e -> tick(e.mc()));
    }

    /** The item that works on this entity, or null to skip it. */
    abstract Predicate<ItemStack> itemFor(Entity entity);

    @Override protected void onEnable(Minecraft mc) { done.clear(); }

    private void tick(Minecraft mc) {
        ticks++;
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || Compat.screen(mc) != null
                || SonionClient.FREECAM.enabled || player.isSpectator() || player.isDeadOrDying()
                || player.isUsingItem() || --wait > 0) return;
        if (world != mc.level) {
            world = mc.level;
            done.clear();
        }
        double reach = Math.min(range.get(), player.entityInteractionRange());
        Vec3 eye = player.getEyePosition();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!entity.isAlive() || entity.getBoundingBox().distanceToSqr(eye) > reach * reach) continue;
            Long last = done.get(entity.getId());
            if (last != null && ticks - last < repeatAfter) continue;
            Predicate<ItemStack> item = itemFor(entity);
            if (item == null) continue;
            int slot = find(player, item);
            if (slot < 0) continue;
            int previous = player.getInventory().getSelectedSlot();
            player.getInventory().setSelectedSlot(slot);
            Compat.interact(mc, entity);
            player.getInventory().setSelectedSlot(previous);
            done.put(entity.getId(), ticks);
            wait = delay.getInt();
            return;
        }
    }

    private static int find(LocalPlayer player, Predicate<ItemStack> item) {
        int held = player.getInventory().getSelectedSlot();
        if (item.test(player.getInventory().getItem(held))) return held;
        for (int i = 0; i < 9; i++) {
            if (item.test(player.getInventory().getItem(i))) return i;
        }
        return -1;
    }
}
