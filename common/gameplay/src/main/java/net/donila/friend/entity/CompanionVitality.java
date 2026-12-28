package net.donila.friend.entity;

import java.util.Collections;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Shield lifecycle, effect duration and responses to injury. */
final class CompanionVitality {
    private CompanionVitality() {}

    static boolean begin(BoryaEntity who, Runnable use) {
        if (!who.clientWorld() && who.behaviorTime() == who.releaseIn) return false;
        use.run();
        return !who.clientWorld() && who.shieldLifts();
    }

    static boolean releasing(BoryaEntity who) {
        if (who.clientWorld()) return false;
        if (who.isUsingItem()) who.releaseIn = who.behaviorTime();
        return who.shieldLifts();
    }

    static void syncPenalty(boolean raised, boolean applied, Runnable add, Runnable remove) {
        if (raised != applied) {
            if (raised) add.run();
            else remove.run();
        }
    }

    interface BreakSound {
        void play(float volume, float pitch);
    }

    static <H> void damageShield(BoryaEntity who, float amount, boolean shield,
            Supplier<H> using, ObjIntConsumer<H> damage, BooleanSupplier empty,
            Consumer<H> clear, DoubleSupplier random, BreakSound sound) {
        int wear = CompanionState.shieldWear(amount);
        if (!shield || wear == 0) return;
        H hand = using.get();
        damage.accept(hand, wear);
        if (!empty.getAsBoolean()) return;
        who.shieldWhere = "щит сломался";
        clear.accept(hand);
        sound.play(0.8F, 0.8F + (float)random.getAsDouble() * 0.4F);
        Remark.say2(who, Lines.FIGHT_BROKE, null, Collections.singleton("щит"));
    }

    static void block(BoryaEntity who, boolean disables, Runnable broadcast) {
        if (!disables) return;
        who.disableShieldUntilReady();
        broadcast.run();
    }

    static void unblocked(CompanionState who, Runnable effect) {
        if (!who.inShieldNow) effect.run();
    }

    static boolean dust(boolean sprinting, double speed) {
        return sprinting && speed > CompanionState.DUST_OFF_FROM;
    }

    static <E> E weaken(E original, boolean harmful, boolean instant, boolean infinite, int duration,
            IntFunction<E> shorter) {
        if (!harmful || instant || infinite) return original;
        return shorter.apply(Math.max(1, Math.round(duration / CompanionState.POTIONS_WEAKER)));
    }

    static <K> K potionLine(String id, BooleanSupplier beneficial, K heal, K harm, K poison, K invisible, K good, K slow) {
        switch (id) {
            case "instant_health":
            case "regeneration": return heal;
            case "instant_damage": return harm;
            case "poison":
            case "wither": return poison;
            case "invisibility": return invisible;
            default: return beneficial.getAsBoolean() ? good : slow;
        }
    }

    static void potion(BoryaEntity who, Supplier<String> id, BooleanSupplier beneficial) {
        long now = who.behaviorTime();
        if (now < who.nextPotionRemark || who.isSleeping() || who.inFaint()) return;
        if (Remark.say2(who, potionLine(id.get(), beneficial, Lines.POTION_HEAL, Lines.POTION_HARM,
                Lines.POTION_POISON, Lines.POTION_INVISIBILITY, Lines.POTION_GOOD, Lines.POTION_SLOW), who)) {
            who.nextPotionRemark = now + 200;
        }
    }

    static <K> void injury(BoryaEntity who, K kind, Predicate<K> speak, Supplier<String> source,
            Function<K, String> path) {
        if (kind != null && who.isAlive() && !who.isSleeping() && !who.inFaint() && speak.test(kind)) {
            McFriend.LOGGER.info("Боря: урон «{}» — фраза {}", source.get(), path.apply(kind));
        }
    }
}
