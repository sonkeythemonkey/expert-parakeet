package net.sonion.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Invoker("startAttack") boolean sonion$startAttack();
    @Invoker("startUseItem") void sonion$startUseItem();
}
