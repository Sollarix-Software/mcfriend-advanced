/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.shim.Stacks;

import net.donila.friend.drop.Drops;
import net.donila.friend.talk.Lines;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

public final class Valuables extends ValuableQueue {
    public static String mark(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        }
        if (s.getItem() == Items.ENCHANTED_GOLDEN_APPLE) {
            return "зачарованное яблоко";
        }
        if (s.getItem() == Items.GOLDEN_APPLE) {
            return GOLD;
        }
        if (s.getItem() == Items.DIAMOND) {
            return "алмаз";
        }
        if (s.getItem() == Items.EMERALD) {
            return "изумруд";
        }
        if (s.getItem() == Items.NETHERITE_INGOT) {
            return "незерит";
        }
        if (s.getItem() == Items.TOTEM_OF_UNDYING) {
            return "тотем";
        }
        return s.getItem() == Items.ELYTRA ? "элитры" : null;
    }

    static Gift gift(Drops.Taken take, String mark, long now) {
        return new Gift(Stacks.copyWithCount(take.what(), 1), mark, take.from(), now);
    }

    static boolean apple(Drops.Taken take) {
        return take.what().getItem() == Items.GOLDEN_APPLE || take.what().getItem() == Items.ENCHANTED_GOLDEN_APPLE;
    }

    static Identifier kind(Gift p) {
        return GOLD.equals(p.mark()) ? Lines.FOOD_GOLD : Lines.VALUABLE;
    }

    record Gift(ItemStack thing2, String mark, PlayerEntity offFrom, long whenName) {
    }
}

