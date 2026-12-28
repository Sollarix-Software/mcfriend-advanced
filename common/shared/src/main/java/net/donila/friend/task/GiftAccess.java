package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.GameCompat;

import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

abstract class GiftAccess {
    Player you;
    Vec3 hand;
    ItemStack wasLeft = ItemStack.EMPTY;

    static ItemStack empty() { return ItemStack.EMPTY; }
    static ItemStack offhand(BoryaEntity who) { return who.getOffhandItem(); }
    static void swing(BoryaEntity who) { who.swing(InteractionHand.OFF_HAND); }
    static boolean same(ItemStack a, ItemStack b) { return GameCompat.same(a, b); }
    static boolean tool(ItemStack in) { return in.is(ItemTags.SWORDS) || in.is(ItemTags.AXES); }
    static boolean sameWorld(BoryaEntity who, Player player) { return player.level() == who.level(); }

    static void display(BoryaEntity who, ItemStack stack) {
        who.setItemSlot(EquipmentSlot.OFFHAND, stack.copyWithCount(1));
        who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }

    static void restore(BoryaEntity who, ItemStack stack) {
        who.setItemSlot(EquipmentSlot.OFFHAND, stack);
        who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
    }

    static abstract class Thrown extends GiftReaction {
        ItemEntity drop;
        ItemEntity candidate;

        final boolean ownerMoved(ItemEntity drop, double threshold) {
            Vec3 where = ownerPosition(drop);
            if (where == null) return false;
            boolean moved = youWas != null && where.distanceTo(youWas) > threshold;
            youWas = where;
            return moved;
        }
        Vec3 youWas;
        static ItemStack stack(ItemEntity item) { return item.getItem(); }
        static Vec3 ownerPosition(ItemEntity item) {
            return item.getOwner() instanceof Player player ? player.position() : null;
        }
        static Vec3 location(ItemEntity item) { return item.position(); }
    }

    static Vec3 whereHand(BoryaEntity who) {
        float corner2 = who.yBodyRot * (float) (Math.PI / 180.0);
        double AHEAD = 0.55;
        double LEFT = 0.3;
        return new Vec3(
            who.getX() - Mth.sin(corner2) * AHEAD + Mth.cos(corner2) * LEFT,
            who.getY() + who.getBbHeight() * 0.58,
            who.getZ() + Mth.cos(corner2) * AHEAD + Mth.sin(corner2) * LEFT
        );
    }

}
