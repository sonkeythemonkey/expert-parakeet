package net.sonion.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.sonion.compat.Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudMixin {
    @Shadow private boolean isHidden;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void sonion$hud(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
        if (!isHidden) net.sonion.ui.Hud.render(Compat.canvas(g));
    }
}
