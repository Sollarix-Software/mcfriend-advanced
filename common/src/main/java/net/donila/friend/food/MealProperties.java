package net.donila.friend.food;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.FoodProperties.PossibleEffect;
import net.minecraft.world.item.ItemStack;

public final class MealProperties {
    private MealProperties() {}

    public static FoodProperties get(ItemStack stack) {
        return (FoodProperties)stack.get(DataComponents.FOOD);
    }

    static boolean specialBottle(ItemStack stack) { return stack.is(Items.OMINOUS_BOTTLE); }
    static int nutrition(FoodProperties food) { return food.nutrition(); }
    static int ticks(ItemStack stack, FoodProperties food) {
        return Math.round(food.eatSeconds() * 20.0F);
    }

    public static boolean harmful(ItemStack stack, FoodProperties food) {
        for (PossibleEffect chance : food.effects()) {
            if (!((MobEffect)chance.effect().getEffect().value()).isBeneficial()) {
                return true;
            }
        }

        return false;
    }
}
