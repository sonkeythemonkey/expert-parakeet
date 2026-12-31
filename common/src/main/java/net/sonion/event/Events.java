package net.sonion.event;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public final class Events {
    private Events() {}

    public record Tick(Minecraft mc) {}

    /** A system chat or action bar message sent by the server. */
    public record ServerMessage(String text) {}

    public static class Cancellable {
        private boolean cancelled;
        public void cancel() { cancelled = true; }
        public boolean cancelled() { return cancelled; }
    }

    public static final class Attack extends Cancellable {}

    public static final class Use extends Cancellable {}

    public static final class Turn extends Cancellable {
        public final Entity entity;
        public final double yRot, xRot;

        public Turn(Entity entity, double yRot, double xRot) {
            this.entity = entity;
            this.yRot = yRot;
            this.xRot = xRot;
        }
    }
}
