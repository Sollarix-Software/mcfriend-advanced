package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class LooksOver extends CaveInspection {
    static final class Target {
        Player candidate, you;
        Vec3 youWhere, look3;
        List<Vec3> goals = List.of();
        BlockPos toward;

        void rails(BoryaEntity who) {
            List<Vec3> rails = who.building22().rails((ServerLevel) ErrandWorld.level(who), who);
            if (!rails.isEmpty()) goals = rails;
        }

        String first() { return BlockPos.containing(goals.get(0)).toShortString(); }

        void direction(BoryaEntity who, float turns, double up) {
            look3 = ErrandWorld.eyes(who).add(Vec3.directionFromRotation(0.0F, turns).add(0.0, up, 0.0).normalize().scale(6.0));
        }
    }

    public static List<Vec3> goalsInCave(BoryaEntity who, ResourceLocation kind) {
        return features(kind, () -> ErrandWorld.server(who)
                ? who.building22().goals((ServerLevel)ErrandWorld.level(who), who, kind)
                : java.util.Collections.emptyList(), new Features<Vec3>() {
                    private final Vec3 eye = who.getEyePosition();
                    private final BlockPos center = BlockPos.containing(eye);
                    private final MutableBlockPos cursor = new MutableBlockPos();

                    public Vec3 visible(int dx, int dy, int dz, boolean karst) {
                        cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                        BlockState block = who.level().getBlockState(cursor);
                        if (!(karst ? stalactite(block) : color(block))) return null;
                        return saw22(who.level(), who, eye, cursor) ? Vec3.atCenterOf(cursor) : null;
                    }

                    public double distance(Vec3 point) { return point.distanceToSqr(eye); }
                    public Vec3 lower(Vec3 point, double amount) { return point.add(0, -amount, 0); }
                });
    }

    public static boolean stalactite(BlockState what) {
        return what.is(Blocks.POINTED_DRIPSTONE)
            && what.getValue(PointedDripstoneBlock.TIP_DIRECTION) == Direction.DOWN
            && what.getValue(PointedDripstoneBlock.THICKNESS) == DripstoneThickness.TIP;
    }

    public static boolean color(BlockState what) {
        return (what.is(Blocks.CAVE_VINES) || what.is(Blocks.CAVE_VINES_PLANT)) && (Boolean)what.getValue(CaveVines.BERRIES)
            || what.is(Blocks.SPORE_BLOSSOM)
            || what.is(Blocks.FLOWERING_AZALEA)
            || what.is(Blocks.AZALEA);
    }

    static boolean saw22(Level world3, Entity who, Vec3 eye2, BlockPos toward) {
        BlockHitResult hit = world3.clip(new ClipContext(eye2, Vec3.atCenterOf(toward), Block.OUTLINE, Fluid.NONE, who));
        return hit.getType() == Type.MISS || hit.getBlockPos().equals(toward);
    }
}
