package net.donila.friend.debug;

import java.util.List;
import net.donila.friend.debug.MotionTrack.Point;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ProbeWorld {
    final ServerPlayer player;
    final BlockPos from, to;

    ProbeWorld(ServerPlayer player, BlockPos from, BlockPos to) {
        this.player = player;
        this.from = from;
        this.to = to;
    }

    WalkerEntity findWalker(boolean jumping) {
        List<WalkerEntity> found = player.serverLevel().getEntitiesOfClass(WalkerEntity.class,
            jumping ? player.getBoundingBox().inflate(64.0) : new AABB(from).inflate(256.0));
        return found.isEmpty() ? null : found.get(0);
    }

    Point standingAt(double x, double z) {
        BlockPos spot = BlockPos.containing(x, from.getY(), z);
        return Terrain.standable(player.level(), spot, 1.8) ? new Point(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5) : null;
    }

    Point position(WalkerEntity walker) {
        Vec3 p = walker == null ? player.position() : walker.position();
        return new Point(p.x, p.y, p.z);
    }

    boolean grounded(WalkerEntity walker) { return walker == null ? player.onGround() : walker.onGround(); }
    void say(String text) { player.displayClientMessage(Component.literal(text), true); }
    void teleport(double x, double y, double z, float yaw, float pitch) { player.connection.teleport(x, y, z, yaw, pitch); }
    void stopPlayer() { player.setDeltaMovement(Vec3.ZERO); }
    void stopWalker(WalkerEntity walker) { walker.setDeltaMovement(Vec3.ZERO); }
    void face(WalkerEntity walker, float yaw) { walker.setYBodyRot(yaw); }
    void speed(WalkerEntity walker, double value) { walker.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(value); }
    void headToFinish(WalkerEntity walker) { walker.sendTo(to); }
    void jump(WalkerEntity walker) { walker.getJumpControl().jump(); }

    void move(WalkerEntity walker, double x, double y, double z, float yaw, float pitch) {
        walker.moveTo(x, y, z, yaw, pitch);
    }

    void walk(WalkerEntity walker, double x, double y, double z, double speed) {
        walker.getMoveControl().setWantedPosition(x, y, z, speed);
    }
}
