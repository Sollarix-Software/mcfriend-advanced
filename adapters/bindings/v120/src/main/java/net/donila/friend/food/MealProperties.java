package net.donila.friend.food;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

public final class MealProperties {
    private MealProperties() {}

    public static FoodProperties get(ItemStack stack) {
        return stack.getItem().getFoodProperties();
    }

    static boolean specialBottle(ItemStack stack) { return false; }
    static int nutrition(FoodProperties food) { return food.getNutrition(); }
    static int ticks(ItemStack stack, FoodProperties food) {
        return (food.isFastFood() ? 16 : 32);
    }

    public static boolean harmful(ItemStack stack, FoodProperties food) {
        for (Pair<MobEffectInstance, Float> chance : food.getEffects()) {
            if (!chance.getFirst().getEffect().isBeneficial()) {
                return true;
            }
        }

        return false;
    }
}
