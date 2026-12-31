package net.sonion.modules;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.sonion.Category;
import net.sonion.Module;
import net.sonion.event.Events;
import net.sonion.Setting;
import net.sonion.compat.Compat;

/** Moves the camera to a client-only marker entity while your player stays put. */
public final class Freecam extends Module {
    private final Setting speed = add(Setting.slider("Speed", 0.6, 0.1, 3.0, 0.1));
    private Entity camera;
    private LocalPlayer owner;
    private ClientLevel world;
    private ClientInput savedInput;

    public Freecam() {
        super("Freecam", "Fly your camera around", Category.RENDER);
        on(Events.Tick.class, e -> tick(e.mc()));
        on(Events.Attack.class, Events.Attack::cancel);
        on(Events.Use.class, Events.Use::cancel);
        on(Events.Turn.class, this::turn);
    }

    @Override public boolean persistent() { return false; }

    @Override
    protected void onEnable(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.player.isPassenger()) {
            enabled = false;
            return;
        }
        owner = mc.player;
        world = mc.level;
        camera = Compat.cameraEntity(world);
        Vec3 eye = owner.getEyePosition();
        camera.setPos(eye.x, eye.y, eye.z);
        camera.setYRot(owner.getYRot());
        camera.setXRot(owner.getXRot());
        camera.setOldPosAndRot();
        savedInput = owner.input;
        owner.input = new ClientInput(); // the player stops moving
        mc.gameMode.stopDestroyBlock();
        mc.setCameraEntity(camera);
    }

    @Override
    protected void onDisable(Minecraft mc) {
        if (mc.player != null) {
            if (mc.player == owner && savedInput != null) owner.input = savedInput;
            mc.setCameraEntity(mc.player);
        }
        camera = null;
        owner = null;
        world = null;
        savedInput = null;
    }

    private void tick(Minecraft mc) {
        if (camera == null || mc.player != owner || mc.level != world
                || owner.isDeadOrDying() || owner.hurtTime > 0) {
            setEnabled(mc, false);
            return;
        }
        camera.setOldPosAndRot();
        if (Compat.screen(mc) != null) return;
        double forward = axis(mc.options.keyUp, mc.options.keyDown);
        double left = axis(mc.options.keyLeft, mc.options.keyRight);
        double up = axis(mc.options.keyJump, mc.options.keyShift);
        double length = Math.max(1, Math.hypot(forward, left));
        double move = speed.get() * (mc.options.keySprint.isDown() ? 2 : 1);
        double yaw = Math.toRadians(camera.getYRot());
        double dx = (-Math.sin(yaw) * forward + Math.cos(yaw) * left) / length;
        double dz = (Math.cos(yaw) * forward + Math.sin(yaw) * left) / length;
        camera.setPos(camera.getX() + dx * move, camera.getY() + up * move, camera.getZ() + dz * move);
    }

    private static double axis(KeyMapping plus, KeyMapping minus) {
        return (plus.isDown() ? 1 : 0) - (minus.isDown() ? 1 : 0);
    }

    /** Mouse movement turns the camera instead of the player. */
    private void turn(Events.Turn event) {
        if (camera == null || event.entity != owner) return;
        camera.turn(event.yRot, event.xRot);
        event.cancel();
    }
}
