package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.Enchantments;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;

final class CombatItems {
    private CombatItems() {}

    static AbstractArrow arrow(BoryaEntity who, ItemStack bow) {
        return ProjectileUtil.getMobArrow(who, new ItemStack(Items.ARROW), 1.0F, bow);
    }

    static int power(ItemStack stack) {
        return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.POWER);
    }

    static int infinity(ItemStack stack) {
        return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.INFINITY);
    }

    static int protection(ItemStack stack) {
        return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.PROTECTION);
    }

    static boolean smite(Entity target) {
        return target != null && target.getType().is(EntityTypeTags.SENSITIVE_TO_SMITE);
    }

    static boolean bane(Entity target) {
        return target != null && target.getType().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS);
    }

    static boolean armorSlot(EquipmentSlot slot) {
        return slot.getType() == Type.HUMANOID_ARMOR;
    }
}
