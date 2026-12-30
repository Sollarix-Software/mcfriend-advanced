package net.donila.friend.skills;
import java.util.UUID;
import java.util.function.Supplier;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.McFriend;
import net.donila.friend.skills.FriendshipMind.FriendshipView;
import net.donila.friend.entity.BoryaEntity;

/** Owner perks, reconciliation and danger priority. The native view performs world queries. */
final class FriendshipCare {
    private FriendshipCare() {}

    // A missing player must not transfer a personal or home owner's privileges.
    static UUID chooseOwner(UUID personal, UUID home, Supplier<UUID> nearest) {
        if (personal != null) return personal;
        return home != null ? home : nearest.get();
    }

    static UUID ownerId(BoryaEntity who) {
        if (who == null) return null;
        UUID personal = who.ownerId().orElse(null);
        HomeMemory.Home home = personal == null ? who.home().home() : null;
        return chooseOwner(personal, home == null ? null : home.whose(), () -> FriendshipOwner.nearestId(who, 64.0));
    }

    static boolean eligible(UUID owner, UUID candidate, boolean alive, boolean spectator, boolean sameWorld) {
        return owner != null && owner.equals(candidate) && alive && !spectator && sameWorld;
    }

    static UUID deathOwner(BoryaEntity who, UUID last) {
        HomeMemory.Home home = who.home().home();
        return chooseOwner(who.ownerId().orElse(null), home == null ? null : home.whose(), () -> last);
    }

    static void recovered(BoryaEntity who, FriendshipView view, UUID owner, boolean returned) {
        if (view.player != null && view.ownerId().equals(owner)) {
            who.answer2(McFriend.id(returned ? "friendship_loot_return" : "friendship_loot_saved"), view.player);
        }
    }

    static boolean accepts(BoryaEntity who, FriendshipView view, boolean offered, UUID recipient, long until) {
        if (!offered) return false;
        if (FriendshipView.SEPARATE_GUARD && (recipient == null || !recipient.equals(view.ownerId())
                || who.distanceTo(view.player) > 5 || view.time(who) > until)) return false;
        return FriendshipOwner.isOwner(who, view.player);
    }

    static void gift(Runnable insert, java.util.function.BooleanSupplier remains,
                     java.util.function.BooleanSupplier drop, Runnable clear) {
        insert.run();
        if (!remains.getAsBoolean() || drop.getAsBoolean()) clear.run();
    }

    static void expire(boolean offered, long now, long deadline, Runnable drop) {
        if (offered && now > deadline) drop.run();
    }

    /** The separate guard task keeps running at the death location while the
     * owner is away. In that mode gifts also expire without a nearby owner. */
    static void tick(BoryaEntity borya, boolean server) {
        boolean separate = FriendshipView.SEPARATE_GUARD;
        if (!server || separate && (!FriendshipProgress.unlocked() || !borya.isAlive() || borya.inFaint())) return;
        FriendshipView view = new FriendshipView(FriendshipOwner.owner(borya));
        long now = view.time(borya);
        if (separate) view.expireGift(borya, now);
        if (separate || view.player != null) {
            borya.friendshipState().lastOwner = view.player == null ? null : view.ownerId();
        }
        if (view.player == null || separate && !FriendshipOwner.perkFor(borya, view.player)) {
            borya.friendshipState().activity.stop();
            return;
        }
        tickXp(borya, view, now);
        if ((!separate || (now + view.id(borya)) % 10 == 0)
                && FriendshipEvents.active(FriendshipRules.DANGER_SENSE, borya, view.player)) {
            senseDanger(borya, view);
        }
        if (!separate) {
            view.guard(borya);
            view.expireGift(borya, now);
            view.notifyOwner(borya);
        }
    }

    static boolean visible(boolean miss, double distance) { return miss || distance < 1.5; }

    private static void tickXp(BoryaEntity borya, FriendshipView view, long now) {
        FriendshipActivity activity = borya.friendshipState().activity;
        if (!FriendshipProgress.unlocked() || !FriendshipOwner.perkFor(borya, view.player)) {
            activity.stop();
            return;
        }
        activity.tick(view.ownerId(), view.player.getX(), view.player.getZ(), view.day(borya), now, view.id(borya),
            borya.distanceTo(view.player), borya.tasks().behindByYou(), borya.byHome(), borya.isSleeping(),
            !view.player.isSleeping() && view.night(borya), view.speedSquared(),
            () -> view.campfire(borya, 6), () -> !borya.runsAwayNow() && !FriendshipMind.hostiles(borya, 12.0).isEmpty(),
            () -> !borya.tasks().withoutDoes());
    }

    static boolean dontGetLost(BoryaEntity borya) {
        return net.donila.friend.module.impostor.ImpostorModule.trusts(borya)
            || FriendshipEvents.active(FriendshipRules.DONT_GET_LOST, borya, FriendshipOwner.owner(borya));
    }

    static boolean shoulder(BoryaEntity borya) {
        FriendshipView owner = new FriendshipView(FriendshipOwner.owner(borya));
        return owner.player != null
            && FriendshipEvents.active(FriendshipRules.SHOULDER_TO_SHOULDER, borya, owner.player)
            && borya.distanceTo(owner.player) <= 10.0
            && borya.getHealth() > borya.getMaxHealth() * 0.40F;
    }

    static boolean preferOwnerOverBurrow(BoryaEntity borya) {
        FriendshipView owner = new FriendshipView(FriendshipOwner.owner(borya));
        return owner.player != null && dontGetLost(borya)
            && FriendshipActivity.stayNearOwner(borya.getHealth(), borya.getMaxHealth(), borya.distanceTo(owner.player),
                () -> FriendshipMind.hostiles(borya, 12.0).size());
    }

    static int followGiveUp(BoryaEntity borya) {
        return dontGetLost(borya) ? FriendshipRules.FOLLOW_GIVE_UP : FriendshipRules.FOLLOW_BASE_GIVE_UP;
    }

    static double followSearch(BoryaEntity borya) {
        return dontGetLost(borya) ? 96.0 : 64.0;
    }

    static boolean forgiveCombatHit(BoryaEntity borya, FriendshipView view) {
        if (!FriendshipEvents.active(FriendshipRules.QUICK_RECONCILE, borya, view.player)) {
            return false;
        }
        if (FriendshipMind.hostiles(borya, 8.0).isEmpty()) {
            return false;
        }
        long now = view.time(borya);
        if (now < borya.friendshipState().forgiveHitUntil) {
            return false;
        }
        borya.friendshipState().forgiveHitUntil = now + FriendshipRules.HIT_FORGIVE_COOLDOWN;
        borya.answer2(McFriend.id("friendship_careful"), view.player);
        return true;
    }

    static int hitThreshold(BoryaEntity borya, FriendshipView view) {
        if (net.donila.friend.module.impostor.ImpostorModule.trusts(borya)) return 4;
        if (FriendshipEvents.active(FriendshipRules.QUICK_RECONCILE, borya, view.player)
            && !FriendshipMind.hostiles(borya, 8.0).isEmpty()) {
            return 4;
        }
        return 3;
    }

    static boolean apologize(BoryaEntity borya, FriendshipView view) {
        if (borya.inFaint() || borya.perished() || borya.distanceTo(view.player) > 8.0F
            || !FriendshipProgress.learned(FriendshipRules.QUICK_RECONCILE)
            || !FriendshipOwner.isOwner(borya, view.player)
            || !borya.refusesHelp(view.player)) {
            return false;
        }
        long now = view.time(borya);
        if (now < borya.friendshipState().apologyUntil) {
            return false;
        }
        view.shortenRefusal(borya, now);
        borya.friendshipState().apologyUntil = now + FriendshipRules.APOLOGY_COOLDOWN;
        borya.answer2(McFriend.id("friendship_apology"), view.player);
        FriendshipEvents.addXp(borya, view.player, FriendshipRules.XP_GIFT_OR_PEACE, "peace", FriendshipRules.CD_GIFT_OR_PEACE);
        return true;
    }

    static void fed(BoryaEntity borya, FriendshipView view) {
        if (!FriendshipOwner.isOwner(borya, view.player)) return;
        FriendshipEvents.addXp(borya, view.player, FriendshipRules.XP_FEED, "feed", FriendshipRules.CD_FEED);
        long now = view.time(borya);
        if (!FriendshipActivity.canTreat(now, borya.friendshipState().treatUntil, borya.refusesHelp(view.player))) {
            return;
        }
        view.clearRefusal(borya);
        borya.friendshipState().treatUntil = now + FriendshipRules.TREAT_COOLDOWN;
        borya.answer2(McFriend.id("friendship_treat"), view.player);
        FriendshipEvents.addXp(borya, view.player, FriendshipRules.XP_GIFT_OR_PEACE, "peace", FriendshipRules.CD_GIFT_OR_PEACE);
    }

    static void senseDanger(BoryaEntity borya, FriendshipView view) {
        if (borya.distanceTo(view.player) > 12.0 || borya.isSleeping() || borya.inFaint()) return;
        long now = view.time(borya);
        if (view.warnCreeper(borya)) {
            borya.answer2(McFriend.id("friendship_creeper"), view.player);
            borya.friendshipState().lastDangerCreep = now;
            return;
        }
        if (view.sneaking()) return;
        if (now >= borya.friendshipState().lastDangerLava + 300 && view.lava(borya)) {
            borya.friendshipState().lastDangerLava = now;
            borya.answer2(McFriend.id("friendship_lava"), view.player);
        } else if (now >= borya.friendshipState().lastDangerCliff + 300 && view.cliff(borya)) {
            borya.friendshipState().lastDangerCliff = now;
            borya.answer2(McFriend.id("friendship_cliff"), view.player);
        }
    }

    static boolean behind(double dot) {
        return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot)))) > 95.0;
    }

    static boolean cliff(java.util.function.IntPredicate fluid, java.util.function.IntPredicate air) {
        for (int i = 1; i <= 6; i++) {
            if (fluid.test(i)) return false;
            if (!air.test(i)) return i >= 6;
        }
        return true;
    }

    static boolean active(String id, BoryaEntity who, FriendshipView view) {
        return FriendshipProgress.learned(id) && FriendshipOwner.perkFor(who, view.player);
    }

    private static boolean eligible(BoryaEntity who, FriendshipView view, String source) {
        return who != null && view.player != null && view.server(who)
            && FriendshipProgress.unlocked() && FriendshipOwner.isOwner(who, view.player)
            && (!who.refusesHelp(view.player) || "peace".equals(source));
    }

    static boolean award(BoryaEntity who, FriendshipView view, int amount, String source, int cooldown) {
        return eligible(who, view, source) && FriendshipProgress.award(view.day(who) / FriendshipRules.DAY_TICKS,
            view.time(who), amount, source, cooldown);
    }

    static void grantNight(BoryaEntity who, FriendshipView view) {
        if (eligible(who, view, "night")) {
            FriendshipProgress.grantNight(view.day(who) / FriendshipRules.DAY_TICKS, view.time(who));
        }
    }

    static long offerGift(BoryaEntity who, FriendshipView view) {
        long until = view.time(who) + 1200L;
        who.answer2(McFriend.id("friendship_gift"), view.player);
        FriendshipEvents.addXp(who, view.player, FriendshipRules.XP_GIFT_OR_PEACE, "gift", FriendshipRules.CD_GIFT_OR_PEACE);
        return until;
    }

    static <T> boolean warn(Iterable<T> threats, java.util.function.Predicate<T> known,
            java.util.function.Predicate<T> visible, java.util.function.ToDoubleFunction<T> facing,
            java.util.function.Consumer<T> warn) {
        for (T threat : threats) {
            if (known.test(threat) || !visible.test(threat) || !behind(facing.applyAsDouble(threat))) continue;
            warn.accept(threat);
            return true;
        }
        return false;
    }

    static <P> boolean nearby(Iterable<P> area, java.util.function.Predicate<P> found) {
        for (P pos : area) if (found.test(pos)) return true;
        return false;
    }

    static boolean acceptGift(BoryaEntity who, FriendshipView view, boolean offered, UUID recipient,
            long until, Runnable insert, java.util.function.BooleanSupplier remains,
            java.util.function.BooleanSupplier drop, Runnable clear) {
        if (!accepts(who, view, offered, recipient, until)) return false;
        gift(insert, remains, drop, clear);
        return true;
    }

    static <P> boolean campfire(Iterable<P> area, int radius,
            java.util.function.ToDoubleFunction<P> distance, java.util.function.Predicate<P> lit) {
        return nearby(area, pos -> (!FriendshipView.SEPARATE_GUARD
                || distance.applyAsDouble(pos) <= radius * radius) && lit.test(pos));
    }

    static void owned(Iterable<BoryaEntity> candidates, FriendshipView owner,
            java.util.function.Consumer<BoryaEntity> action) {
        for (BoryaEntity who : candidates) {
            if (FriendshipOwner.isOwner(who, owner.player)) action.accept(who);
        }
    }
}
