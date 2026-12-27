package net.donila.friend.wheel;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.minecraft.server.level.ServerPlayer;

public final class WheelAcceptance {
    private WheelAcceptance() {}

    public static void check(ServerPlayer player, BoryaEntity first) {
        var world = player.serverLevel();
        var second = java.util.Objects.requireNonNull(ModEntities.BORYA.create(world));
        player.moveTo(first.getX() + 3, first.getY(), first.getZ(), 0, 0);
        second.moveTo(first.getX() + 9, first.getY(), first.getZ(), 0, 0);
        if (!world.addFreshEntity(second)) throw new IllegalStateException("second shared companion");
        try {
            if (Wheel.selectForWindow(player) != first) throw new IllegalStateException("wrong initial target");
            second.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
            if (Wheel.nearest2(player) != second || Wheel.takeSelection(player) != first
                    || Wheel.takeSelection(player) != null) throw new IllegalStateException("selection changed or replayed");
            if (Wheel.selectForWindow(player) != second) throw new IllegalStateException("stale wheel");
            second.discard();
            if (Wheel.takeSelection(player) != null) throw new IllegalStateException("retargeted after unload");
            System.out.println("CI_WHEEL_TARGET_OK player=" + player.getUUID() + " selected=" + first.getUUID()
                    + " nearest=" + second.getUUID());
        } finally {
            if (!second.isRemoved()) second.discard();
        }
    }
}
