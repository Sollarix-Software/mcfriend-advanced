package net.donila.friend.task;

import net.donila.friend.drop.Drops;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Valuables extends ValuableQueue {
    public static String mark(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        } else if (s.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return "зачарованное яблоко";
        } else if (s.is(Items.GOLDEN_APPLE)) {
            return "золотое яблоко";
        } else if (s.is(Items.DIAMOND)) {
            return "алмаз";
        } else if (s.is(Items.EMERALD)) {
            return "изумруд";
        } else if (s.is(Items.NETHERITE_INGOT)) {
            return "незерит";
        } else if (s.is(Items.TOTEM_OF_UNDYING)) {
            return "тотем";
        } else {
            return s.is(Items.ELYTRA) ? "элитры" : null;
        }
    }

    static Gift gift(Drops.Taken take, String mark, long now) {
        return new Gift(take.what().copyWithCount(1), mark, take.from(), now);
    }

    static boolean apple(Drops.Taken take) {
        return take.what().getItem() == Items.GOLDEN_APPLE || take.what().getItem() == Items.ENCHANTED_GOLDEN_APPLE;
    }

    static ResourceLocation kind(Valuables.Gift p) {
        return "золотое яблоко".equals(p.mark()) ? Lines.FOOD_GOLD : Lines.VALUABLE;
    }

    record Gift(ItemStack thing2, String mark, Player offFrom, long whenName) {
    }
}
