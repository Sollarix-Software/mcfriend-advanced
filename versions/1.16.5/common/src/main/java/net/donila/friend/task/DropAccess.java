package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;

import net.minecraft.entity.ItemEntity;

import net.minecraft.util.math.BlockPos;

abstract class DropAccess {
    ItemEntity what;
    BlockPos whereTo;

    static boolean available(BoryaEntity who, ItemEntity item) { return true; }
    static double distance(ItemEntity item, BlockPos pos) { return item.getBlockPos().getSquaredDistance(pos); }
    static boolean lying(ItemEntity e) {
        return e.isOnGround() || e.getVelocity().lengthSquared() < 0.01;
    }

    static boolean tookOut2(BoryaEntity who, ItemEntity e) {
        double hand = Settings.get().pickupReach();
        return who.getBoundingBox().expand(hand, 0.5, hand).intersects(e.getBoundingBox());
    }
}
