package net.sonion.modules;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import net.sonion.Category;
import net.sonion.Module;
import net.sonion.Setting;
import net.sonion.compat.Compat;
import net.sonion.event.Events;
import net.sonion.mixin.MinecraftAccessor;

public final class AutoClicker extends Module {
    private final Setting left = add(Setting.toggle("Left button", true));
    private final Setting leftCps = add(Setting.slider("Left CPS", 10, 1, 20, 1));
    private final Setting right = add(Setting.toggle("Right button", false));
    private final Setting rightCps = add(Setting.slider("Right CPS", 10, 1, 20, 1));
    private final Setting spread = add(Setting.slider("Randomness (+/- CPS)", 2, 0, 5, 1));
    private final Setting hold = add(Setting.toggle("Only while held", true));
    private final Timer leftTimer = new Timer(), rightTimer = new Timer();

    public AutoClicker() {
        super("AutoClicker", "Clicks for you", Category.COMBAT);
        on(Events.Tick.class, e -> tick(e.mc()));
    }

    private void tick(Minecraft mc) {
        boolean ready = mc.player != null && mc.gameMode != null && Compat.screen(mc) == null
                && !mc.player.isDeadOrDying() && !mc.player.isUsingItem();
        // block breaking is left to the game so mining progress is not reset
        boolean mining = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
        int attacks = leftTimer.clicks(ready && !mining && active(left, mc.options.keyAttack), leftCps);
        for (int i = 0; i < attacks; i++) ((MinecraftAccessor) mc).sonion$startAttack();
        int uses = rightTimer.clicks(ready && active(right, mc.options.keyUse), rightCps);
        for (int i = 0; i < uses; i++) ((MinecraftAccessor) mc).sonion$startUseItem();
    }

    private boolean active(Setting button, KeyMapping key) {
        return button.on() && (!hold.on() || key.isDown());
    }

    private final class Timer {
        private double progress, rate;

        int clicks(boolean running, Setting cps) {
            if (!running) {
                progress = rate = 0;
                return 0;
            }
            if (rate == 0) rate = next(cps);
            progress += rate / 20;
            if (progress < 1) return 0;
            progress -= 1;
            rate = next(cps);
            return 1;
        }

        private double next(Setting cps) {
            double s = spread.get();
            double value = cps.get() + (s > 0 ? ThreadLocalRandom.current().nextDouble(-s, s) : 0);
            return Math.max(1, Math.min(20, value));
        }
    }
}
