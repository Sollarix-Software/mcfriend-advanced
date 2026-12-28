package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

final class BedWorld {
    final Set<BlockPos> bad = new HashSet<>();
    BlockPos origin;
    BlockPos stand;
    Vec3d goal;
    Vec3d gaze;

    static BlockPos fit(BoryaEntity who) {
        return BedShelter.fit(Sleep.level(who), who.bed().carryIn(), who.bed().carryLook(), who.getHeight());
    }

    static boolean fits(BoryaEntity who, BedShelter.Place place) {
        return BedShelter.fit(Sleep.level(who), place.head(), place.look3(), who.getHeight()) != null;
    }

    static void swing(BoryaEntity who) { who.swingHand(Hand.OFF_HAND); }

    static void clearCollision(BoryaEntity who, BedShelter.Place m) {
        if (who.getBoundingBox().intersects(new Box(m.head()).union(new Box(m.feet())))) {
            who.setPosition((double)m.head().getX() + 0.5, (double)m.head().getY() + 0.5625, (double)m.head().getZ() + 0.5);
        }
    }
}
