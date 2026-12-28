package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;
import net.minecraft.item.SwordItem;
import net.donila.friend.shim.ItemOwner;
import net.minecraft.item.AxeItem;

import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;

public final class Throws extends GiftTracker {
    @Override
    boolean diagnostics(BoryaEntity who) { return who.getScoreboardTags().contains("mcfriend.proba_podarka"); }

    @Override
    void observe(BoryaEntity who, long now) {
        ServerWorld level = (ServerWorld)who.getEntityWorld();
        observeDrops(who, now, new Survey(level));
    }

    static final class Survey {
        private final ServerWorld level;
        Survey(ServerWorld level) { this.level = level; }
        void players(java.util.function.Consumer<PlayerEntity> action) { level.getPlayers().forEach(action); }
        void drops(BoryaEntity who, java.util.function.Consumer<ItemEntity> action) {
            level.getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(NOTICED),
                item -> item.isAlive() && ServerValues.age(item) <= 2).forEach(action);
        }
        void owned(ItemEntity item, java.util.function.Consumer<PlayerEntity> action) {
            Entity owner = ItemOwner.of(item);
            if (owner instanceof PlayerEntity) action.accept((PlayerEntity)owner);
        }
        Offering offering(ItemEntity item) { return new Offering(item.getStack()); }
    }

    static final class Offering {
        final ItemStack stack;
        Offering(ItemStack stack) { this.stack = stack; }
        boolean edible() { return stack.getItem().isFood(); }
        boolean axe() { return stack.getItem() instanceof AxeItem; }
        boolean sword() { return stack.getItem() instanceof SwordItem; }
        boolean armor() { return stack.getItem() instanceof ArmorItem; }
    }

    double speed(PlayerEntity player) { return speedOf(player.getUuid()); }

    public ItemEntity nearestGift(BoryaEntity who, Predicate<ItemStack> which) {
        Throw gift = closest(who, candidate -> which.test(candidate.thing2.getStack()));
        return gift == null ? null : gift.thing2;
    }

    public ItemEntity look(long now) {
        Throw gift = recent(now);
        return gift == null ? null : gift.thing2;
    }

    public boolean trashNearby(PlayerEntity player, BoryaEntity who) { return reclaim(player, who, false) != 0; }
    public int thisYouDat(PlayerEntity player, BoryaEntity who) { return reclaim(player, who, true); }

    static boolean requestWord(BoryaEntity who, ItemStack s, long now2) {
        return requested(who, new Offering(s), now2);
    }

    static double corner2(PlayerEntity you, Entity toward) {
        return throwAngle(toward.getX() - you.getX(), toward.getZ() - you.getZ(), you.getYaw(0.0F));
    }

    public boolean trash(ItemEntity e) {
        return matches(ErrandWorld.id(e), Judgment.TRASH);
    }

    public boolean waitJudgment(ItemEntity e) {
        return matches(ErrandWorld.id(e), Judgment.FLIES);
    }

    public boolean isGift(ItemEntity e) {
        return matches(ErrandWorld.id(e), Judgment.GIFT);
    }

    public Boolean judgment(ItemEntity e) {
        return decided(ErrandWorld.id(e));
    }

    public void cannotReach(ItemEntity e) {
        inaccessible(ErrandWorld.id(e));
    }

    public static enum Judgment {
        FLIES,
        GIFT,
        TRASH,
        REQUEST_WORD;

    }

    public static final class Throw {
        final ItemEntity thing2;
        final PlayerEntity who2;
        final double corner2;
        final double far;
        final double speed;
        Judgment judgment;
        double percent = -1.0;
        double fallen = -1.0;
        long judgmentIn = -1L;
        long throwIn;
        boolean cannotReach;

        Throw(ItemEntity thing2, PlayerEntity who2, double corner2, double far, double speed, Judgment judgment, long throwIn) {
            this.thing2 = thing2;
            this.who2 = who2;
            this.corner2 = corner2;
            this.far = far;
            this.speed = speed;
            this.judgment = judgment;
            this.throwIn = throwIn;
        }

        String label() { return thing2.getStack().getName().getString(); }
        int age() { return ServerValues.age(thing2); }
        double motion() { return thing2.getVelocity().lengthSquared(); }
        boolean landed() { return thing2.isOnGround() || thing2.isTouchingWater() || !thing2.cannotPickup(); }

        boolean take2() { return accepted(judgment); }
    }
}

