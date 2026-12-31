package net.sonion.modules;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.item.Items;
import net.sonion.Category;
import net.sonion.Module;
import net.sonion.event.Events;

public final class NoFall extends Module {
    public NoFall() {
        super("NoFall", "Prevents most fall damage", Category.MOVEMENT);
        on(Events.Tick.class, e -> {
            LocalPlayer p = e.mc().player;
            if (p == null || p.onGround() || p.fallDistance <= 2.0 || p.isFallFlying() || p.isPassenger()
                    || p.getAbilities().flying || p.getMainHandItem().is(Items.MACE)) return;
            p.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, p.horizontalCollision));
        });
    }
}
