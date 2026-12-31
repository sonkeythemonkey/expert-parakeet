package net.sonion.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.sonion.SonionClient;
import net.sonion.event.Events;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void sonion$command(String command, CallbackInfo ci) {
        if (SonionClient.command(command)) ci.cancel();
    }

    // Packet handlers run once on the network thread and again on the client thread; use the second.
    @Inject(method = "handleSystemChat", at = @At("HEAD"))
    private void sonion$chat(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) {
            SonionClient.BUS.post(new Events.ServerMessage(packet.content().getString()));
        }
    }

    @Inject(method = "setActionBarText", at = @At("HEAD"))
    private void sonion$actionBar(ClientboundSetActionBarTextPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) {
            SonionClient.BUS.post(new Events.ServerMessage(packet.text().getString()));
        }
    }
}
