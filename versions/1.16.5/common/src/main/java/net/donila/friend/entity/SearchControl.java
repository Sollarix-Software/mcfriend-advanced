package net.donila.friend.entity;

import java.util.EnumSet;
import net.donila.friend.entity.FriendEntity;
import net.donila.friend.shim.FuzzyTargeting;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.Vec3d;

abstract class SearchControl extends Goal {
    final FriendEntity friend;

    SearchControl(FriendEntity friend) {
        this.friend = friend;
        this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
    }

    abstract boolean eligible();

    public boolean canStart() { return eligible(); }
    public boolean shouldContinue() { return canStart(); }
    public boolean shouldRunEveryTick() { return true; }

    boolean stopped() { return friend.getNavigation().isIdle(); }
    float yaw() { return friend.getYaw(0.0F); }
    float head() { return friend.getHeadYaw(); }
    void face(float angle) { friend.yaw = angle; friend.setBodyYaw(angle); }
    void gaze(double x, double y, double z) { friend.getLookControl().lookAt(x, y, z); }

    boolean tryWalking(int width, int height) {
        Vec3d target = FuzzyTargeting.find(friend, width, height);
        if (target == null) return false;
        friend.getNavigation().startMovingTo(target.x, target.y, target.z, 1.0);
        return true;
    }
}
