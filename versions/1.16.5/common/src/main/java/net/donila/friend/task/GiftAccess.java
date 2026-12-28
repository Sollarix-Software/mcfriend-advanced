package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.shim.ItemOwner;
import net.donila.friend.shim.Stacks;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

abstract class GiftAccess {
    PlayerEntity you;
    Vec3d hand;
    ItemStack wasLeft = ItemStack.EMPTY;

    static ItemStack empty() { return ItemStack.EMPTY; }
    static ItemStack offhand(BoryaEntity who) { return who.getOffHandStack(); }
    static void swing(BoryaEntity who) { who.swingHand(Hand.OFF_HAND); }
    static boolean same(ItemStack a, ItemStack b) { return ItemStack.areEqual(a, b); }
    static boolean tool(ItemStack in) { return in.getItem() instanceof SwordItem || in.getItem() instanceof AxeItem; }
    static boolean sameWorld(BoryaEntity who, PlayerEntity player) { return player.getEntityWorld() == who.getEntityWorld(); }

    static void display(BoryaEntity who, ItemStack stack) {
        who.equipStack(EquipmentSlot.OFFHAND, Stacks.copyWithCount(stack, 1));
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }

    static void restore(BoryaEntity who, ItemStack stack) {
        who.equipStack(EquipmentSlot.OFFHAND, stack);
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085F);
    }

    static abstract class Thrown extends GiftReaction {
        ItemEntity drop;
        ItemEntity candidate;

        final boolean ownerMoved(ItemEntity drop, double threshold) {
            Vec3d where = ownerPosition(drop);
            if (where == null) return false;
            boolean moved = youWas != null && where.distanceTo(youWas) > threshold;
            youWas = where;
            return moved;
        }
        Vec3d youWas;
        static ItemStack stack(ItemEntity item) { return item.getStack(); }
        static Vec3d ownerPosition(ItemEntity item) {
            Entity owner = ItemOwner.of(item);
            return owner instanceof PlayerEntity ? owner.getPos() : null;
        }
        static Vec3d location(ItemEntity item) { return item.getPos(); }
    }

    static Vec3d whereHand(BoryaEntity who) {
        float corner2 = who.bodyYaw * ((float)Math.PI / 180);
        double AHEAD = 0.55;
        double LEFT = 0.3;
        return new Vec3d(who.getX() - (double)MathHelper.sin((float)corner2) * AHEAD + (double)MathHelper.cos((float)corner2) * LEFT, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos((float)corner2) * AHEAD + (double)MathHelper.sin((float)corner2) * LEFT);
    }

}
