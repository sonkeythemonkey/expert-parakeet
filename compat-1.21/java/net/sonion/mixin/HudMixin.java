package net.sonion.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.sonion.compat.Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class HudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void sonion$hud(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        if (!Minecraft.getInstance().options.hideGui) net.sonion.ui.Hud.render(Compat.canvas(g));
    }
}
