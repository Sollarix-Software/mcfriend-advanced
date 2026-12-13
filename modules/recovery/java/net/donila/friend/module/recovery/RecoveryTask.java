package net.donila.friend.module.recovery;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Task;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

public final class RecoveryTask implements Task {
    private int trip = -1;
    private int nextPath;

    @Override public String name() { return "Помощь после падения"; }
    @Override public int rank() { return 16; }

    @Override
    public boolean claims(BoryaEntity borya) {
        return RecoveryModule.destination(borya) != null;
    }

    @Override
    public void begin(BoryaEntity borya) {
        nextPath = 0;
        trip = -1;
    }

    @Override
    public void tick(BoryaEntity borya) {
        BlockPos pos = RecoveryModule.destination(borya);
        if (pos == null || pos.equals(borya.blockPosition())) {
            stop(borya);
            return;
        }
        if (borya.tickCount < nextPath) return;
        nextPath = borya.tickCount + 20;
        BlockPos footing = footing(borya, pos);
        if (footing != null && !footing.equals(borya.blockPosition())) {
            borya.sendTo(footing);
            trip = borya.trip();
        }
    }

    @Override public void end(BoryaEntity borya) { stop(borya); }
    @Override public boolean done(BoryaEntity borya) { return !claims(borya); }

    private void stop(BoryaEntity borya) {
        if (trip == borya.trip()) borya.stop();
        trip = -1;
    }

    private static BlockPos footing(BoryaEntity borya, BlockPos point) {
        if (safe(borya, point)) return point;
        if (safe(borya, point.above())) return point.above();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = point.relative(side);
            if (safe(borya, next)) return next;
            if (safe(borya, next.below())) return next.below();
        }
        return null;
    }

    private static boolean safe(BoryaEntity borya, BlockPos pos) {
        Level level = borya.level();
        return level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(pos)
            && level.getFluidState(pos).isEmpty() && level.getFluidState(pos.below()).isEmpty()
            && !Terrain.painStands(level, pos) && Terrain.standable(level, pos, borya.getBbHeight());
    }
}
