package net.donila.friend.nodes;
import net.donila.friend.food.Food;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.FoodProperties.PossibleEffect;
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
        FoodProperties food = (FoodProperties)stack.get(DataComponents.FOOD);
        if (food == null) {
            return false;
        }

        for (PossibleEffect chance : food.effects()) {
            if (!((MobEffect)chance.effect().getEffect().value()).isBeneficial()) {
                return true;
            }
        }

        return false;
    }

    private static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof DiggerItem || stack.getItem() instanceof SwordItem || stack.getItem() instanceof ShearsItem;
    }

}
