package net.sonion.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.sonion.SonionClient;
import net.sonion.event.Events;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void sonion$turn(double yRot, double xRot, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        // identity check first: this also runs for server-side entities in singleplayer
        if (self == Minecraft.getInstance().player
                && SonionClient.BUS.post(new Events.Turn(self, yRot, xRot)).cancelled()) ci.cancel();
    }
}
