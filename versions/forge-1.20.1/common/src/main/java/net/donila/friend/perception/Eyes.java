package net.donila.friend.perception;

import net.donila.friend.platform.Platform;

import net.donila.friend.entity.FriendEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class Eyes extends OreSight<BlockPos, Vec3, Block> {
    private final FriendEntity friend;
    private final Level level;
    private final Vec3 eye;
    private final Vec3 look;

    Eyes(FriendEntity friend) {
        this.friend = friend;
        this.level = friend.level();
        this.eye = friend.getEyePosition();
        this.look = gaze(friend);
    }

    public static boolean isOre(BlockState state) {
        return state.is(Platform.get().registry().conventionalOres());
    }

    public static Vec3 gaze(FriendEntity friend) {
        // В 1.20.1 Entity.calculateViewVector protected, поэтому считаем в точности то же самое руками.
        // getViewVector() не подходит: внутри он берёт getYRot() (поворот тела), а нужен getYHeadRot().
        return new Vec3(0.0, 0.0, 1.0)
            .xRot(-friend.getXRot() * ((float)Math.PI / 180.0F))
            .yRot(-friend.getYHeadRot() * ((float)Math.PI / 180.0F));
    }

    Iterable<BlockPos> area() {
        BlockPos center = friend.blockPosition();
        return BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS), center.offset(RADIUS, RADIUS, RADIUS));
    }

    BlockPos frozen(BlockPos pos) { return pos.immutable(); }
    Block ore(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return isOre(state) ? state.getBlock() : null;
    }
    Vec3 target(BlockPos pos) { return Vec3.atCenterOf(pos); }
    double distance(Vec3 target) { return eye.distanceTo(target); }
    double alignment(Vec3 target) { return look.dot(target.subtract(eye).normalize()); }
    int light(BlockPos air) { return level.getMaxLocalRawBrightness(air); }
    Sighting sighting(BlockPos pos, Block block, Verdict verdict, double distance) {
        return new Sighting(pos, block, verdict, distance);
    }
    boolean hit(Vec3 target, BlockPos here) {
        BlockHitResult hit = level.clip(new ClipContext(eye, target, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, friend));
        return hit.getType() == Type.BLOCK && hit.getBlockPos().equals(here);
    }

    BlockPos exposed(BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos side = pos.relative(dir);
            if (level.getBlockState(side).isAir()) {
                return side.immutable();
            }
        }

        return null;
    }

    public record Sighting(BlockPos pos, Block block, Eyes.Verdict verdict, double distance) {
    }

    public enum Verdict {
        SEEN,
        BURIED,
        OUT_OF_VIEW,
        BLOCKED,
        TOO_DARK;
    }
}
