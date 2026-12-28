package net.donila.friend.skills;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.ToIntFunction;
import java.util.function.Function;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind.FriendshipView;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Guard only the deceased player's drops. Storage and item age are native operations. */
final class LootRecovery {
    private LootRecovery() {}

    /** A guard may expire while the companion still holds the owner’s property. */
    public static class Guard<P> {
        UUID lootOwner;
        public P lootDeath;
        public long lootGuardUntil;

        final void beginGuard(UUID owner, P where, long deadline) {
            lootOwner = owner;
            lootDeath = where;
            lootGuardUntil = deadline;
        }

        final P target(java.util.function.BooleanSupplier enabled, java.util.function.LongSupplier clock,
                java.util.function.BooleanSupplier empty) {
            if (lootDeath == null) return null;
            return guarding(enabled.getAsBoolean(), clock.getAsLong(), empty.getAsBoolean()) ? lootDeath : null;
        }

        final boolean patrol(P target, int age, UUID owner) {
            return target != null && (FriendshipView.SEPARATE_GUARD
                    ? readyToGuard(age) : mayCollect(lootOwner, owner));
        }

        final UUID recipient(java.util.function.Supplier<UUID> fallback) {
            return lootOwner != null ? lootOwner : fallback.get();
        }

        final UUID claim(boolean holding) {
            return lootDeath != null || holding ? lootOwner : null;
        }

        final void finishGuard(boolean releaseOwner) {
            lootDeath = null;
            if (releaseOwner) lootOwner = null;
        }

        final boolean guarding(boolean enabled, long now, boolean releaseOwner) {
            if (lootDeath == null) return false;
            if (active(enabled, now, lootGuardUntil)) return true;
            finishGuard(releaseOwner);
            return false;
        }
    }

    static void preserve(int age, java.util.function.IntConsumer setAge) {
        protect(age, !FriendshipView.SEPARATE_GUARD, setAge);
    }

    static void protect(int age, boolean reset, java.util.function.IntConsumer setAge) {
        if (reset) setAge.accept(0);
        else if (age > 5000) setAge.accept(5000);
    }

    static boolean readyToGuard(int ticks) { return ticks % 10 == 0; }

    static boolean originMatches(UUID owner, UUID origin, boolean alive, boolean empty) {
        return owner != null && owner.equals(origin) && alive && !empty;
    }

    static void conclude(Guard<?> account, boolean holding, boolean noDrops, Runnable give) {
        if (holding) give.run();
        else if (noDrops) account.finishGuard(false);
    }

    static void notifyNearby(BoryaEntity who, FriendshipView view, String notice, UUID owner, Runnable clear) {
        if (notice == null || notice.isEmpty() || who.distanceTo(view.player) > 8.0
                || !mayCollect(owner, view.ownerId())) return;
        who.answer2(net.donila.friend.McFriend.id(notice(notice)), view.player);
        clear.run();
    }

    static boolean start(UUID owner, UUID player, UUID previous, double distance, boolean refused) {
        return owner != null && owner.equals(player) && (previous == null || previous.equals(player))
            && !refused && distance <= 48.0;
    }

    static boolean enabled(boolean graveMods) {
        return FriendshipProgress.learned(FriendshipRules.LOOT_GUARD) && FriendshipRules.lootGuardAllowed(graveMods);
    }

    static <P> boolean danger(int hostiles, Iterable<P> positions, Predicate<P> hazard) {
        if (hostiles >= 2) return true;
        for (P pos : positions) if (hazard.test(pos)) return true;
        return false;
    }

    static boolean mayCollect(UUID saved, UUID owner) {
        return saved == null || saved.equals(owner);
    }

    static boolean active(boolean enabled, long now, long until) { return enabled && now < until; }

    static boolean returnable(UUID owner, UUID player, boolean alive, boolean spectator, boolean sameWorld, double distance) {
        return owner != null && owner.equals(player) && alive && !spectator && sameWorld && distance <= 5.0;
    }

    static <D> boolean guard(Iterable<D> drops, boolean danger, Predicate<D> reachable,
            Predicate<D> rescue, Consumer<D> protect) {
        boolean saved = false;
        for (D drop : drops) {
            if (!reachable.test(drop)) continue;
            if (danger) saved |= rescue.test(drop);
            else protect.accept(drop);
        }
        return saved;
    }

    static <D> void watch(BoryaEntity who, UUID owner, java.util.function.Supplier<FriendshipView> view,
            java.util.List<D> drops, boolean danger, Predicate<D> reachable, Predicate<D> rescue,
            Consumer<D> protect, Runnable remember) {
        if (guard(drops, danger, reachable, rescue, protect)) {
            remember.run();
            FriendshipCare.recovered(who, view.get(), owner, false);
        }
    }

    static String notice(String state) {
        if ("chest".equals(state)) return "friendship_loot_chest";
        if ("bag".equals(state)) return "friendship_loot_bag";
        return "friendship_loot_partial";
    }

    /** Player lists can already exclude a dead owner at this point. */
    static void begin(Iterable<BoryaEntity> nearby, FriendshipView view, long time,
            Function<BoryaEntity, UUID> previous, java.util.function.ObjLongConsumer<BoryaEntity> begin) {
        UUID id = view.ownerId();
        for (BoryaEntity who : nearby) {
            UUID owner = FriendshipCare.deathOwner(who, who.friendshipState().lastOwner);
            if (start(owner, id, previous.apply(who), who.distanceTo(view.player), who.refusesHelp(view.player))) {
                begin.accept(who, time + FriendshipRules.LOOT_GUARD_TICKS);
            }
        }
    }

    static boolean reachable(boolean alive, boolean grounded, int amount, double distance) {
        return alive && grounded && amount > 0 && distance <= 3.0;
    }

    /** Commit only a decrease. A full bag must leave the original drop untouched. */
    static <S> boolean rescue(S original, ToIntFunction<S> count, Function<S, S> store,
            Runnable discard, Consumer<S> replace) {
        int before = count.applyAsInt(original);
        if (before == 0) return false;
        S remaining = store.apply(original);
        int after = count.applyAsInt(remaining);
        if (after >= before) return false;
        if (after == 0) discard.run();
        else replace.accept(remaining);
        return true;
    }

    static boolean deliver(BoryaEntity who, FriendshipView view, UUID owner, int[] slots,
            IntPredicate give, Runnable finish) {
        if (!returnable(owner, view.ownerId(), view.player.isAlive(), view.player.isSpectator(),
                view.sameWorld(who), who.distanceTo(view.player))) return false;
        boolean moved = false;
        for (int slot : slots) moved |= give.test(slot);
        if (moved) FriendshipCare.recovered(who, view, owner, true);
        finish.run();
        return moved;
    }
}
