/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.nodes;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.food.Food;
import net.minecraft.entity.effect.StatusEffectInstance;
import com.mojang.datafixers.util.Pair;
import java.util.function.Predicate;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.ShearsItem;
import net.minecraft.item.SwordItem;

final class Rules extends ItemRules {
    private Rules() {}

    static Predicate<ItemStack> of(String name) {
        return select(name, Rules::tool, Food::edible, Rules::poisons, ItemStack::isEmpty);
    }

    private static boolean poisons(ItemStack stack) {
        FoodComponent food = stack.getItem().getFoodComponent();
        if (food == null) {
            return false;
        }
        for (Pair<StatusEffectInstance, Float> chance : food.getStatusEffects()) {
            if (ServerValues.beneficial(chance.getFirst().getEffectType())) continue;
            return true;
        }
        return false;
    }

    private static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof MiningToolItem || stack.getItem() instanceof SwordItem || stack.getItem() instanceof ShearsItem;
    }

}
