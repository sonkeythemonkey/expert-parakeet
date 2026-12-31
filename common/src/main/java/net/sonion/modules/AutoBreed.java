package net.sonion.modules;

import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;

public final class AutoBreed extends Feeder {
    public AutoBreed() { super("AutoBreed", "Feeds nearby animals", 6000); } // 5 minute breeding delay

    @Override
    Predicate<ItemStack> itemFor(Entity entity) {
        if (!(entity instanceof Animal animal) || animal.isBaby()) return null;
        return stack -> !stack.isEmpty() && animal.isFood(stack);
    }
}
