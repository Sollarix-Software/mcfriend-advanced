package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

final class PlantingWorld {
    private PlantingWorld() {}

    static final class Target {
        BlockPos pos;
    }

    static BlockPos home(HomeMemory.Home home) { return BlockPos.containing(home.x(), home.lower(), home.z()); }
    static Vec3 eyes(BoryaEntity who) { return who.getEyePosition(); }
    static Vec3 corner(BlockPos pos) { return Vec3.atLowerCornerOf(pos); }
    static boolean droppedByPlayer(ItemEntity item) { return item.getOwner() instanceof Player; }
    static boolean fallen(ItemEntity item) { return Wood.fallenWithTree(item.getItem()); }
    static double distanceSquared(BoryaEntity who, ItemEntity item) { return who.distanceToSqr(item); }
    static ServerLevel level(BoryaEntity who) { return (ServerLevel)who.level(); }
    static Vec3 bottom(BlockPos pos) { return Vec3.atBottomCenterOf(pos); }
}
