package net.donila.friend.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

public abstract class PickupPlatform extends Goal {
    final FriendEntity friend;
    ItemEntity target;

    PickupPlatform(FriendEntity friend) {
        this.friend = friend;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    abstract boolean select();
    abstract boolean pursuing();
    public boolean canUse() { return select(); }
    public boolean canContinueToUse() { return pursuing(); }
    public boolean requiresUpdateEveryTick() { return true; }

    boolean active() { return target.isAlive() && !target.isRemoved(); }
    void stopWalking() { friend.getNavigation().stop(); }
    boolean idle() { return friend.getNavigation().isDone(); }
    boolean stuck() { return friend.getNavigation().isStuck(); }
    boolean approach() { return friend.getNavigation().moveTo(target, 1.1); }
    boolean reachable(ItemEntity item) { return friend.canWalkTo(item.blockPosition()); }
    double rangeSquared() { return friend.distanceToSqr(target); }
    void look() { friend.getLookControl().setLookAt(target, 30.0F, 30.0F); }

    List<ItemEntity> candidates() {
        AABB around = this.friend.getBoundingBox().inflate(PickUpGoal.SEARCH_RANGE, 4.0, PickUpGoal.SEARCH_RANGE);
        List<ItemEntity> items = this.friend
            .level()
            .getEntitiesOfClass(
                ItemEntity.class,
                around,
                itemx -> itemx.isAlive() && !itemx.hasPickUpDelay() && !itemx.getItem().isEmpty() && this.friend.wantsToPickUp(itemx.getItem())
            );
        items.sort(Comparator.comparingDouble(this.friend::distanceToSqr));
        return items;
    }
}
