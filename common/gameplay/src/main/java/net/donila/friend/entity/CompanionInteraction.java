package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

import net.donila.friend.McFriend;
import net.donila.friend.settings.HitReactions;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Selection of a player, short-lived responses and memory of player interactions. */
final class CompanionInteraction {
    private CompanionInteraction() {}

    static boolean shared(BoryaEntity who, BooleanSupplier personal) {
        return !who.ownerId().isPresent() && (!who.serverSide() || !personal.getAsBoolean());
    }

    static <P> P nearby(BoryaEntity who, double radius, Supplier<P> closest, Function<UUID, P> find,
            Predicate<P> spectator, Predicate<P> alive, ToDoubleFunction<P> distanceSquared) {
        UUID id = who.ownerId().orElse(null);
        if (id == null) return who.sharedCompanion() ? closest.get() : null;
        P owner = find.apply(id);
        return owner != null && !spectator.test(owner) && alive.test(owner)
            && (radius < 0 || distanceSquared.applyAsDouble(owner) <= radius * radius) ? owner : null;
    }

    static void lead(CompanionState who, UUID player) {
        if (player == null) return;
        who.guidedPlayer = player;
        who.guideStart = true;
    }

    static <K> K ordered(BoryaEntity who, K kind, Runnable clear) {
        clear.run();
        return kind != null && who.behaviorTime() - who.orderedWhen > 100L ? null : kind;
    }

    static void clearRefusal(CompanionState who, UUID id) {
        who.playerHits.clearRefusal(id);
        if (id.equals(who.poutsOnPrep)) who.poutsTo = -1;
    }

    static void shortenRefusal(CompanionState who, UUID id, long now) {
        who.playerHits.shortenRefusal(id, now, 0.5);
        if (id.equals(who.poutsOnPrep) && who.poutsTo > now) who.poutsTo = now + (who.poutsTo - now) / 2;
    }

    static boolean refuses(BoryaEntity who, UUID id) {
        return HitReactions.enabled() && who.playerHits.refuses(id, who.behaviorTime());
    }

    static void pout(CompanionState who, UUID id, long until) {
        who.poutsOnPrep = id;
        who.poutsTo = until;
    }

    static UUID pouting(BoryaEntity who) {
        return who.poutsOnPrep != null && who.behaviorTime() < who.poutsTo ? who.poutsOnPrep : null;
    }

    static void push(BoryaEntity who, UUID id) {
        who.pushedWho = id;
        who.pushedIn = who.behaviorTime();
    }

    static <P> P pushed(BoryaEntity who, long ticks, Function<UUID, P> player) {
        return who.pushedWho != null && who.behaviorTime() - who.pushedIn <= ticks
            ? player.apply(who.pushedWho) : null;
    }

    static void noticePush(BoryaEntity who, boolean spectator, Runnable record) {
        if (!who.clientWorld() && !spectator) record.run();
    }

    static boolean grumble(BooleanSupplier say, Runnable remember) {
        if (!say.getAsBoolean()) return false;
        remember.run();
        return true;
    }

    static void grumbling(BoryaEntity who) {
        if (who.grumblingOnPrep != null && (!who.bubble.my(who.grumbling)
                || !who.grumblingOnPrep.isAlive() || !who.sameWorldAs(who.grumblingOnPrep)
                || who.grumblingOnPrep.distanceTo(who) > CompanionState.GRUMBLING_FAR)) {
            who.grumblingOnPrep = null;
        }
    }

    static void look(BoryaEntity who, Object whose) {
        who.lookWhose = whose;
        who.lookWaitTo = who.behaviorTime() + 600L;
        who.lookBegan = false;
    }

    static <V> V speaking(BoryaEntity who, V point) {
        return point != null && who.bubble.whose() == who.lookWhose ? point : null;
    }

    static boolean answer(BoryaEntity who, Predicate<Object> speak, Runnable remember) {
        Object sign = new Object();
        if (!speak.test(sign)) return false;
        remember.run();
        CompanionBehavior.answered(who, sign);
        return true;
    }

    static boolean greet(BoryaEntity who, PlayerRelations.Greeting greeting, String name, Runnable lookAtPlayer) {
        return answer(who, sign -> Remark.say2(who, McFriend.id(greeting.topic), sign,
            Collections.emptySet(), Collections.emptySet(), Collections.singletonMap("player", name)), lookAtPlayer);
    }

    static <P> void sounded(BoryaEntity who, Lines.Phrase phrase, Object whose, DoubleFunction<P> owner,
            Predicate<P> spectator, Consumer<P> remember) {
        if (!CompanionBehavior.lookAtSpeaker(who, phrase, whose)) return;
        P you = owner.apply(CompanionState.YOU_DAT_NEARBY);
        if (you == null || spectator.test(you)) return;
        who.youDatPhrase = phrase;
        remember.accept(you);
        who.youDatWith = who.behaviorTime();
        who.youDatArrived = -1L;
    }

    static <P> boolean notSeen(BoryaEntity who, Object whose, DoubleFunction<P> owner,
            Predicate<P> spectator, Predicate<P> seen) {
        if (!CompanionBehavior.checkSight(who, whose)) return false;
        P you = owner.apply(64.0);
        return you != null && !spectator.test(you) && !seen.test(you);
    }

    static void afterBrawl(BoryaEntity who, boolean present, Runnable remember) {
        if (who.clientWorld() || !present || who.isSleeping() || who.inFaint()) return;
        McFriend.LOGGER.info("Боря: после драки — гляжу на тебя");
        remember.run();
        who.afterBrawlWith = who.behaviorTime();
        who.afterBrawlArrived = -1L;
        who.afterBrawlSay = true;
    }

    interface Look<T> { void at(T item, double height, int ticks); }

    static <T> void watchThrow(BoryaEntity who, T item, Look<T> look) {
        if (item != null && !who.isSleeping() && !who.inFaint() && !who.fightHim) look.at(item, 0.2, 2);
    }

    // Only undo blocks this companion actually placed. Unknown legacy positions are left alone.
    static <P> void remember(Map<P, String> blocks, P pos, Object dimension, Object placed) {
        if (blocks.size() >= 64) blocks.remove(blocks.keySet().iterator().next());
        blocks.put(pos, dimension + "|" + placed);
    }

    static boolean owns(String expected, BooleanSupplier loaded, Supplier<?> dimension, Supplier<?> block) {
        return expected != null && loaded.getAsBoolean() && expected.equals(dimension.get() + "|" + block.get());
    }

    static <P> List<P> openings(BoryaEntity who, List<P> what) {
        List<P> copy = Collections.unmodifiableList(new ArrayList<>(what));
        who.burrowBlocks.keySet().retainAll(what);
        if (what.isEmpty()) {
            who.burrowStands = false;
            who.burrowEntrance = Collections.emptyList();
        }
        return copy;
    }
}
