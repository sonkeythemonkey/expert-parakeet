package net.sonion.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.sonion.SonionClient;
import net.sonion.ui.ClickGui;

final class ClickGuiScreen extends Screen {
    private final ClickGui gui = new ClickGui();

    ClickGuiScreen() { super(Component.literal("Sonion Client")); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        gui.render(Compat.canvas(g), width, height, mouseX, mouseY);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) { } // the menu dims the screen itself

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        gui.click((int) event.x(), (int) event.y(), event.button());
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        gui.drag((int) event.x());
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        gui.release();
        return true;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        gui.scroll(scrollY);
        return true;
    }

    @Override public boolean charTyped(CharacterEvent event) {
        gui.type(event.codepointAsString());
        return true;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (gui.key(event.key())) return true;
        if (event.key() == InputConstants.KEY_RSHIFT || event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void removed() {
        gui.release();
        SonionClient.save();
        super.removed();
    }
}
