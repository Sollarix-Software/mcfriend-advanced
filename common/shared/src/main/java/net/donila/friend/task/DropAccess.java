package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;

import net.minecraft.core.BlockPos;

import net.minecraft.world.entity.item.ItemEntity;

abstract class DropAccess {
    ItemEntity what;
    BlockPos whereTo;

    static boolean available(BoryaEntity who, ItemEntity item) { return !who.tasks().reservesCarcass(item.getItem()); }
    static double distance(ItemEntity item, BlockPos pos) { return item.blockPosition().distSqr(pos); }
    static boolean lying(ItemEntity e) {
        return e.onGround() || e.getDeltaMovement().lengthSqr() < 0.01;
    }

    static boolean tookOut2(BoryaEntity who, ItemEntity e) {
        double hand = Settings.get().pickupReach();
        return who.getBoundingBox().inflate(hand, 0.5, hand).intersects(e.getBoundingBox());
    }
}
