package net.sonion.modules;

import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.sonion.Setting;

public final class AutoShear extends Feeder {
    private final Setting sheep = add(Setting.toggle("Sheep", true));
    private final Setting mooshrooms = add(Setting.toggle("Mooshrooms", false)); // turns them into cows
    private final Setting golems = add(Setting.toggle("Snow golems", false)); // removes the pumpkin

    public AutoShear() { super("AutoShear", "Shears nearby animals", 40); }

    @Override
    Predicate<ItemStack> itemFor(Entity entity) {
        boolean wanted = entity instanceof Sheep && sheep.on()
                || entity instanceof MushroomCow && mooshrooms.on()
                || entity instanceof SnowGolem && golems.on();
        if (!wanted || !((Shearable) entity).readyForShearing()) return null;
        return stack -> stack.is(Items.SHEARS);
    }
}
