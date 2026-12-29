package net.donila.friend.task;
import net.donila.friend.shim.Vecs;

import net.donila.friend.entity.Appearance;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.task.Cramped;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;

final class IdleWorld {
    private IdleWorld() {}

    static final class Focus {
        net.minecraft.util.Identifier sky;
        Entity lookOnPrep;
        PlayerEntity player;
    }

    static java.util.Random random(BoryaEntity who) { return who.getEntityWorld().random; }
    static boolean firstBottom(BoryaEntity who) { return Appearance.firstBottom(who.getEntityWorld()); }
    static boolean present(PlayerEntity player) { return !player.removed; }
    static boolean underground(BoryaEntity who, PlayerEntity player) {
        return Cramped.underGround(who.getEntityWorld(), ErrandWorld.block(player));
    }

    static boolean yourBlock(BoryaEntity who, Ears.Sound z2) {
        return z2.who2() instanceof PlayerEntity && (z2.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_PLACE) || z2.thisName((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_DESTROY)) && z2.where().distanceTo(new Vec3d(who.getX(), who.getEyeY(), who.getZ())) <= 10.0;
    }

    static boolean sees(BoryaEntity who, PlayerEntity you) { return who.canSee(you); }
    static boolean moved(PlayerEntity you, Vec3d point) { return you.getPos().squaredDistanceTo(point) > Watches.MOVED * Watches.MOVED; }
    static float yaw(BoryaEntity who) { return who.bodyYaw; }
    static float pitch(BoryaEntity who) { return who.getPitch(0.0F); }
    static void look(BoryaEntity who, float pitch, float yaw, double distance) {
        Vec3d eyes = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        Gaze.at(who, eyes.add(Vecs.fromPolar(pitch, yaw).multiply(distance)));
    }
    static final class Watch {
        Vec3d youWas;
        Vec3d block;
    }
    static final class Step {
        BlockPos target;
        void aside(BoryaEntity who, Spots.Columns columns) { target = Spots.aside(who.getEntityWorld(), columns, who); }
        void move(BoryaEntity who, double speed, boolean head) {
            Vec3d centre = Vec3d.ofBottomCenter(target);
            who.getMoveControl().moveTo(centre.x, centre.y, centre.z, speed);
            if (head) who.getLookControl().lookAt(centre.x, who.getEyeY(), centre.z);
        }
    }
}
