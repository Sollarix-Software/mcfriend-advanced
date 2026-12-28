/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.perception;
import net.donila.friend.shim.Vecs;
import net.donila.friend.platform.Platform;

import net.donila.friend.entity.FriendEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Eyes extends OreSight<BlockPos, Vec3d, Block> {
    private final FriendEntity friend;
    private final World level;
    private final Vec3d eye;
    private final Vec3d look;

    Eyes(FriendEntity friend) {
        this.friend = friend;
        this.level = friend.getEntityWorld();
        this.eye = new Vec3d(friend.getX(), friend.getEyeY(), friend.getZ());
        this.look = gaze(friend);
    }

    public static boolean isOre(BlockState state) {
        return state.isIn(Platform.get().registry().conventionalOres());
    }

    public static Vec3d gaze(FriendEntity friend) {
        return Vecs.fromPolar(friend.getPitch(0.0f), friend.getHeadYaw());
    }

    Iterable<BlockPos> area() {
        BlockPos center = friend.getBlockPos();
        return BlockPos.iterate(center.add(-RADIUS, -RADIUS, -RADIUS), center.add(RADIUS, RADIUS, RADIUS));
    }

    BlockPos frozen(BlockPos pos) { return pos.toImmutable(); }
    Block ore(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return isOre(state) ? state.getBlock() : null;
    }
    Vec3d target(BlockPos pos) { return Vec3d.ofCenter(pos); }
    double distance(Vec3d target) { return eye.distanceTo(target); }
    double alignment(Vec3d target) { return look.dotProduct(target.subtract(eye).normalize()); }
    int light(BlockPos air) { return level.getLightLevel(air); }
    Sighting sighting(BlockPos pos, Block block, Verdict verdict, double distance) {
        return new Sighting(pos, block, verdict, distance);
    }
    boolean hit(Vec3d target, BlockPos here) {
        BlockHitResult hit = level.raycast(new RaycastContext(eye, target, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)friend));
        return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(here);
    }

    BlockPos exposed(BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos side = pos.offset(dir);
            if (!level.getBlockState(side).isAir()) continue;
            return side.toImmutable();
        }
        return null;
    }

    public record Sighting(BlockPos pos, Block block, Verdict verdict, double distance) {
    }

    public static enum Verdict {
        SEEN,
        BURIED,
        OUT_OF_VIEW,
        BLOCKED,
        TOO_DARK;

    }
}

