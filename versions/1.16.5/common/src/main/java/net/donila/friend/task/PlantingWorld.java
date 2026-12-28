package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.entity.ItemEntity;
import net.donila.friend.shim.ItemOwner;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

final class PlantingWorld {
    private PlantingWorld() {}

    static final class Target {
        BlockPos pos;
    }

    static BlockPos home(HomeMemory.Home home) { return new BlockPos(home.x(), home.lower(), home.z()); }
    static Vec3d eyes(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()); }
    static Vec3d corner(BlockPos pos) { return Vec3d.of(pos); }
    static boolean droppedByPlayer(ItemEntity item) { return ItemOwner.of(item) instanceof PlayerEntity; }
    static boolean fallen(ItemEntity item) { return Wood.fallenWithTree(item.getStack()); }
    static double distanceSquared(BoryaEntity who, ItemEntity item) { return who.squaredDistanceTo(item); }
    static ServerWorld level(BoryaEntity who) { return (ServerWorld)who.getEntityWorld(); }
    static Vec3d bottom(BlockPos pos) { return Vec3d.ofBottomCenter(pos); }
}
