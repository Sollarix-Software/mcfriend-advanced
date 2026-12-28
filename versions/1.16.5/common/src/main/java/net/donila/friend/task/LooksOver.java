package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Vecs;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class LooksOver extends CaveInspection {
    static final class Target {
        PlayerEntity candidate, you;
        Vec3d youWhere, look3;
        List<Vec3d> goals = List.of();
        BlockPos toward;

        void rails(BoryaEntity who) {
            List<Vec3d> rails = who.building22().rails((ServerWorld) ErrandWorld.level(who), who);
            if (!rails.isEmpty()) goals = rails;
        }

        String first() { return PositionText.format(new BlockPos(goals.get(0))); }

        void direction(BoryaEntity who, float turns, double up) {
            look3 = ErrandWorld.eyes(who).add(Vecs.fromPolar(0.0F, turns).add(0.0, up, 0.0).normalize().multiply(6.0));
        }
    }

    public static List<Vec3d> goalsInCave(BoryaEntity who, Identifier kind) {
        return features(kind, () -> ErrandWorld.server(who)
                ? who.building22().goals((ServerWorld)ErrandWorld.level(who), who, kind)
                : java.util.Collections.emptyList(), null);
    }

    public static boolean stalactite(BlockState what) {
        // 1.16.5: капельника нет — вырезано.
        return false;
    }

    public static boolean color(BlockState what) {
        // 1.16.5: пещерных лоз/спороцветов/азалий нет — вырезано.
        return false;
    }

    static boolean saw22(World world3, Entity who, Vec3d eye2, BlockPos toward) {
        BlockHitResult hit = world3.raycast(new RaycastContext(eye2, Vec3d.ofCenter((Vec3i)toward), RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, who));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(toward);
    }
}
