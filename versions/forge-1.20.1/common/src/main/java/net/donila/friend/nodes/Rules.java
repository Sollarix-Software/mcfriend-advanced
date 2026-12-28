package net.donila.friend.nodes;
import net.donila.friend.food.Food;
import java.util.function.Predicate;
import com.mojang.datafixers.util.Pair;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SwordItem;

final class Rules extends ItemRules {
    private Rules() {}

    static Predicate<ItemStack> of(String name) {
        return select(name, Rules::tool, Food::edible, Rules::poisons, ItemStack::isEmpty);
    }

    private static boolean poisons(ItemStack stack) {
        FoodProperties food = stack.getItem().getFoodProperties();
        if (food == null) {
            return false;
        }

        for (Pair<MobEffectInstance, Float> chance : food.getEffects()) {
            if (!chance.getFirst().getEffect().isBeneficial()) {
                return true;
            }
        }

        return false;
    }

    private static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof DiggerItem || stack.getItem() instanceof SwordItem || stack.getItem() instanceof ShearsItem;
    }

}
