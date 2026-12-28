package net.donila.friend.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

abstract class SearchControl extends Goal {
    final FriendEntity friend;

    SearchControl(FriendEntity friend) {
        this.friend = friend;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    abstract boolean eligible();

    public boolean canUse() { return eligible(); }
    public boolean canContinueToUse() { return canUse(); }
    public boolean requiresUpdateEveryTick() { return true; }

    boolean stopped() { return friend.getNavigation().isDone(); }
    float yaw() { return friend.getYRot(); }
    float head() { return friend.getYHeadRot(); }
    void face(float angle) { friend.setYRot(angle); friend.setYBodyRot(angle); }
    void gaze(double x, double y, double z) { friend.getLookControl().setLookAt(x, y, z); }

    boolean tryWalking(int width, int height) {
        Vec3 target = LandRandomPos.getPos(friend, width, height);
        if (target == null) return false;
        friend.getNavigation().moveTo(target.x, target.y, target.z, 1.0);
        return true;
    }
}
