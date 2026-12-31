package net.sonion.mixin;

import net.minecraft.client.Minecraft;
import net.sonion.SonionClient;
import net.sonion.event.Events;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void sonion$tick(CallbackInfo ci) {
        SonionClient.tick((Minecraft) (Object) this);
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void sonion$attack(CallbackInfoReturnable<Boolean> cir) {
        if (SonionClient.BUS.post(new Events.Attack()).cancelled()) cir.setReturnValue(false);
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void sonion$use(CallbackInfo ci) {
        if (SonionClient.BUS.post(new Events.Use()).cancelled()) ci.cancel();
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void sonion$mine(boolean down, CallbackInfo ci) {
        if (SonionClient.BUS.post(new Events.Attack()).cancelled()) ci.cancel();
    }
}
