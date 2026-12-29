package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;

final class CombatItems {
    private CombatItems() {}

    static AbstractArrow arrow(BoryaEntity who, ItemStack bow, ItemStack ammo, float power) {
        return ProjectileUtil.getMobArrow(who, ammo, power, bow);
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
