package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BedWorld {
    final Set<BlockPos> bad = new HashSet<>();
    BlockPos origin;
    BlockPos stand;
    Vec3 goal;
    Vec3 gaze;

    static BlockPos fit(BoryaEntity who) {
        return BedShelter.fit(Sleep.level(who), who.bed().carryIn(), who.bed().carryLook(), who.getBbHeight());
    }

    static boolean fits(BoryaEntity who, BedShelter.Place place) {
        return BedShelter.fit(Sleep.level(who), place.head(), place.look3(), who.getBbHeight()) != null;
    }

    static void swing(BoryaEntity who) { who.swing(InteractionHand.OFF_HAND); }

    static void clearCollision(BoryaEntity who, BedShelter.Place m) {
        if (who.getBoundingBox().intersects(new AABB(m.head()).minmax(new AABB(m.feet())))) {
            who.setPos(m.head().getX() + 0.5, m.head().getY() + 0.5625, m.head().getZ() + 0.5);
        }
    }
}
