package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

public final class Throws extends GiftTracker {
    @Override
    boolean diagnostics(BoryaEntity who) { return who.getTags().contains("mcfriend.proba_podarka"); }

    @Override
    void observe(BoryaEntity who, long now) {
        ServerLevel level = (ServerLevel)who.level();
        observeDrops(who, now, new Survey(level));
    }

    static final class Survey {
        private final ServerLevel level;
        Survey(ServerLevel level) { this.level = level; }
        void players(java.util.function.Consumer<Player> action) { level.players().forEach(action); }
        void drops(BoryaEntity who, java.util.function.Consumer<ItemEntity> action) {
            level.getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(NOTICED),
                item -> item.isAlive() && item.getAge() <= 2).forEach(action);
        }
        void owned(ItemEntity item, java.util.function.Consumer<Player> action) {
            Entity owner = item.getOwner();
            if (owner instanceof Player) action.accept((Player)owner);
        }
        Offering offering(ItemEntity item) { return new Offering(item.getItem()); }
    }

    static final class Offering {
        final ItemStack stack;
        Offering(ItemStack stack) { this.stack = stack; }
        boolean edible() { return GameCompat.edible(stack); }
        boolean axe() { return stack.is(ItemTags.AXES); }
        boolean sword() { return stack.is(ItemTags.SWORDS); }
        boolean armor() { return stack.getItem() instanceof ArmorItem; }
    }

    double speed(Player player) { return speedOf(player.getUUID()); }

    public ItemEntity nearestGift(BoryaEntity who, Predicate<ItemStack> which) {
        Throw gift = closest(who, candidate -> which.test(candidate.thing2.getItem()));
        return gift == null ? null : gift.thing2;
    }

    public ItemEntity look(long now) {
        Throw gift = recent(now);
        return gift == null ? null : gift.thing2;
    }

    public boolean trashNearby(Player player, BoryaEntity who) { return reclaim(player, who, false) != 0; }
    public int thisYouDat(Player player, BoryaEntity who) { return reclaim(player, who, true); }

    static boolean requestWord(BoryaEntity who, ItemStack s, long now2) {
        return requested(who, new Offering(s), now2);
    }

    static double corner2(Player you, Entity toward) {
        return throwAngle(toward.getX() - you.getX(), toward.getZ() - you.getZ(), you.getYRot());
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

    public static final class Throw {
        final ItemEntity thing2;
        final Player who2;
        final double corner2;
        final double far;
        final double speed;
        Throws.Judgment judgment;
        double percent = -1.0;
        double fallen = -1.0;
        long judgmentIn = -1L;
        long throwIn;
        boolean cannotReach;

        Throw(ItemEntity thing2, Player who2, double corner2, double far, double speed, Throws.Judgment judgment, long throwIn) {
            this.thing2 = thing2;
            this.who2 = who2;
            this.corner2 = corner2;
            this.far = far;
            this.speed = speed;
            this.judgment = judgment;
            this.throwIn = throwIn;
        }

        String label() { return thing2.getItem().getHoverName().getString(); }
        int age() { return thing2.getAge(); }
        double motion() { return thing2.getDeltaMovement().lengthSqr(); }
        boolean landed() { return thing2.onGround() || thing2.isInWater() || !thing2.hasPickUpDelay(); }

        boolean take2() { return accepted(judgment); }
    }

    public enum Judgment {
        FLIES,
        GIFT,
        TRASH,
        REQUEST_WORD;
    }
}
