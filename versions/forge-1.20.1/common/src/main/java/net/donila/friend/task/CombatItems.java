package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.Enchantments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;

final class CombatItems {
    private CombatItems() {}

    static AbstractArrow arrow(BoryaEntity who, ItemStack bow) {
        return ProjectileUtil.getMobArrow(who, new ItemStack(Items.ARROW), 1.0F);
    }

    static int power(ItemStack stack) {
        return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS);
    }

    static int infinity(ItemStack stack) {
        return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.INFINITY_ARROWS);
    }

    static int protection(ItemStack stack) {
        return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION);
    }

    static boolean smite(Entity target) {
        return target instanceof LivingEntity alive && alive.getMobType() == MobType.UNDEAD;
    }

    static boolean bane(Entity target) {
        return target instanceof LivingEntity alive && alive.getMobType() == MobType.ARTHROPOD;
    }

    static boolean armorSlot(EquipmentSlot slot) {
        return slot.getType() == Type.ARMOR;
    }
}
