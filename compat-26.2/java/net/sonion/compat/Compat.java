package net.sonion.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.EntityHitResult;
import net.sonion.ui.Canvas;

/** Everything that differs between Minecraft versions. */
public final class Compat {
    private Compat() {}

    public static void message(LocalPlayer player, Component text) {
        player.sendSystemMessage(text);
    }

    public static Screen screen(Minecraft mc) {
        return mc.gui.screen();
    }

    public static void openMenu(Minecraft mc) {
        mc.gui.setScreen(new ClickGuiScreen());
    }

    public static Entity cameraEntity(ClientLevel level) {
        return new Marker(EntityTypes.MARKER, level);
    }

    public static void interact(Minecraft mc, Entity entity) {
        mc.gameMode.interact(mc.player, entity, new EntityHitResult(entity), InteractionHand.MAIN_HAND);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    public static void quickMove(Minecraft mc, int containerId, int slot) {
        mc.gameMode.handleContainerInput(containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player);
    }

    public static Canvas canvas(GuiGraphicsExtractor g) {
        return new Canvas() {
            @Override public void fill(int x1, int y1, int x2, int y2, int argb) { g.fill(x1, y1, x2, y2, argb); }
            @Override public void text(String s, int x, int y, int argb, boolean shadow) {
                g.text(Minecraft.getInstance().font, s, x, y, argb, shadow);
            }
            @Override public int width(String s) { return Minecraft.getInstance().font.width(s); }
        };
    }
}
