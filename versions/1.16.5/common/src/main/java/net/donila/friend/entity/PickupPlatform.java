package net.donila.friend.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.donila.friend.entity.FriendEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.Box;

public abstract class PickupPlatform extends Goal {
    final FriendEntity friend;
    ItemEntity target;

    PickupPlatform(FriendEntity friend) {
        this.friend = friend;
        this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
    }

    abstract boolean select();
    abstract boolean pursuing();
    public boolean canStart() { return select(); }
    public boolean shouldContinue() { return pursuing(); }
    public boolean shouldRunEveryTick() { return true; }

    boolean active() { return target.isAlive() && !target.removed; }
    void stopWalking() { friend.getNavigation().stop(); }
    boolean idle() { return friend.getNavigation().isIdle(); }
    boolean stuck() { return friend.getNavigation().isNearPathStartPos(); }
    boolean approach() { return friend.getNavigation().startMovingTo(target, 1.1); }
    boolean reachable(ItemEntity item) { return friend.canWalkTo(item.getBlockPos()); }
    double rangeSquared() { return friend.squaredDistanceTo(target); }
    void look() { friend.getLookControl().lookAt(target, 30.0F, 30.0F); }

    List<ItemEntity> candidates() {
        Box around = this.friend.getBoundingBox().expand(PickUpGoal.SEARCH_RANGE, 4.0, PickUpGoal.SEARCH_RANGE);
        List<ItemEntity> items = this.friend.getEntityWorld().getEntitiesByClass(ItemEntity.class, around, item -> item.isAlive() && !item.cannotPickup() && !item.getStack().isEmpty() && this.friend.canGather(item.getStack()));
        items.sort(Comparator.comparingDouble(arg_0 -> ((FriendEntity)this.friend).squaredDistanceTo(arg_0)));
        return items;
    }
}
