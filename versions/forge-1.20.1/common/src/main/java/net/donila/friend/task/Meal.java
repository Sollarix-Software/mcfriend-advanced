package net.donila.friend.task;

import com.mojang.datafixers.util.Pair;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class Meal {
    private Meal() {}

    static boolean bad(ItemStack s) {
        FoodProperties food = s.getItem().getFoodProperties();
        if (food != null && !s.is(Items.CHICKEN)) {
            for (Pair<MobEffectInstance, Float> what : food.getEffects()) {
                if (!what.getFirst().getEffect().isBeneficial()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    static void remainder(BoryaEntity who, ItemStack portion) {
        if (portion.getItem().hasCraftingRemainingItem()) {
            HouseholdChests.placedThing(who, new ItemStack(portion.getItem().getCraftingRemainingItem()));
        }
    }

    static void finish(BoryaEntity who, ServerLevel world3, ItemStack s) {
        who.eat(world3, s.copyWithCount(1));
    }
}
