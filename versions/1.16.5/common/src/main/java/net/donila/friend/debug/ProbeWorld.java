package net.donila.friend.debug;
import net.minecraft.text.LiteralText;

import java.util.List;
import net.donila.friend.debug.MotionTrack.Point;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

final class ProbeWorld {
    final ServerPlayerEntity player;
    final BlockPos from, to;

    ProbeWorld(ServerPlayerEntity player, BlockPos from, BlockPos to) {
        this.player = player;
        this.from = from;
        this.to = to;
    }

    WalkerEntity findWalker(boolean jumping) {
        List<WalkerEntity> found = player.getServerWorld().getNonSpectatingEntities(WalkerEntity.class,
            jumping ? player.getBoundingBox().expand(64.0) : new Box(from).expand(256.0));
        return found.isEmpty() ? null : found.get(0);
    }

    Point standingAt(double x, double z) {
        BlockPos spot = new BlockPos(x, from.getY(), z);
        return Terrain.standable(player.getEntityWorld(), spot, 1.8) ? new Point(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5) : null;
    }

    Point position(WalkerEntity walker) {
        Vec3d p = walker == null ? player.getPos() : walker.getPos();
        return new Point(p.x, p.y, p.z);
    }

    boolean grounded(WalkerEntity walker) { return walker == null ? player.isOnGround() : walker.isOnGround(); }
    void say(String text) { player.sendMessage(new LiteralText(text), true); }
    void teleport(double x, double y, double z, float yaw, float pitch) { player.networkHandler.requestTeleport(x, y, z, yaw, pitch); }
    void stopPlayer() { player.setVelocity(Vec3d.ZERO); }
    void stopWalker(WalkerEntity walker) { walker.setVelocity(Vec3d.ZERO); }
    void face(WalkerEntity walker, float yaw) { walker.setBodyYaw(yaw); }
    void speed(WalkerEntity walker, double value) { walker.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(value); }
    void headToFinish(WalkerEntity walker) { walker.WalkTo(to); }
    void jump(WalkerEntity walker) { walker.getJumpControl().setActive(); }

    void move(WalkerEntity walker, double x, double y, double z, float yaw, float pitch) {
        walker.refreshPositionAndAngles(x, y, z, yaw, pitch);
    }

    void walk(WalkerEntity walker, double x, double y, double z, double speed) {
        walker.getMoveControl().moveTo(x, y, z, speed);
    }
}
