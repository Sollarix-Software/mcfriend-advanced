package net.donila.friend.task;

import net.donila.friend.entity.Appearance;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

final class IdleWorld {
    private IdleWorld() {}

    static final class Focus {
        net.minecraft.resources.ResourceLocation sky;
        Entity lookOnPrep;
        Player player;
    }

    static net.minecraft.util.RandomSource random(BoryaEntity who) { return who.getRandom(); }
    static boolean firstBottom(BoryaEntity who) { return Appearance.firstBottom(who.level()); }
    static boolean present(Player player) { return !player.isRemoved(); }
    static boolean underground(BoryaEntity who, Player player) {
        return Cramped.underGround(who.level(), ErrandWorld.block(player));
    }

    static boolean yourBlock(BoryaEntity who, Ears.Sound z2) {
        return z2.who2() instanceof Player
            && ((z2.thisName(GameEvent.BLOCK_PLACE) && !who.level().getBlockState(BlockPos.containing(z2.where())).is(Blocks.TNT)) || z2.thisName(GameEvent.BLOCK_DESTROY))
            && z2.where().distanceTo(who.getEyePosition()) <= 10.0;
    }

    static boolean sees(BoryaEntity who, Player you) { return who.hasLineOfSight(you); }
    static boolean moved(Player you, Vec3 point) { return you.position().distanceToSqr(point) > Watches.MOVED * Watches.MOVED; }
    static float yaw(BoryaEntity who) { return who.yBodyRot; }
    static float pitch(BoryaEntity who) { return who.getXRot(); }
    static void look(BoryaEntity who, float pitch, float yaw, double distance) {
        Gaze.at(who, who.getEyePosition().add(Vec3.directionFromRotation(pitch, yaw).scale(distance)));
    }
    static final class Watch {
        Vec3 youWas;
        Vec3 block;
    }
    static final class Step {
        BlockPos target;
        void aside(BoryaEntity who, Spots.Columns columns) { target = Spots.aside(who.level(), columns, who); }
        void move(BoryaEntity who, double speed, boolean head) {
            Vec3 centre = Vec3.atBottomCenterOf(target);
            who.getMoveControl().setWantedPosition(centre.x, centre.y, centre.z, speed);
            if (head) who.getLookControl().setLookAt(centre.x, who.getEyeY(), centre.z);
        }
    }
}
