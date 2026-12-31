package net.donila.friend.entity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.LongFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.donila.friend.McFriend;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Danger;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.LooksOver;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.ShowsOre;
import net.donila.friend.task.Task;

/** Rules for player orders, automatic routes, excavation and construction. */
final class CompanionOrders {
    private CompanionOrders() {}

    static boolean begin(BoryaEntity who, BoryaEntity.Destination goal) {
        if (goal.owner != null && (!SharedAccess.orders(who, CompanionWorld.id(goal.owner))
                || who.sharedCompanion() && who.tasks().queue.busy(who))) return false;
        if (goal.owner != null && who.refusesHelp(goal.owner)) {
            who.answer2(McFriend.id("player_hit_refuse"), goal.owner);
            return false;
        }
        if (goal.stayDry(who) && goal.raining(who)) return false;
        if (goal.owner != null && who.perished()) return false;
        if (goal.owner != null && (Tiredness.withoutStrength(who) || who.inFaint())) {
            McFriend.LOGGER.info("Боря: приказ не беру — сил нет");
            Remark.say2(who, Lines.NOT_I_WILL_GO, null);
            return false;
        }
        who.ordered = goal.owner != null;
        who.digging = false;
        who.underOneself = false;
        who.underGroundDig = false;
        who.upWaitWith = -1L;
        who.trip++;
        who.crouch = false;
        return true;
    }

    static boolean stayOnRoute(BoryaEntity who, boolean player) {
        return BoryaEntity.HIT_NOT_KNOCKS_OFF_HOME && !player && who.tasks().current() instanceof HomeIdle && who.inPathHome();
    }

    static boolean shortcut(BoryaEntity who, int x, int z, double distanceSquared, BooleanSupplier underground) {
        boolean threatened = WalkerEntity.WAY_ANGRY == 2 && who.inPathHome() && who.angryNearby().exists();
        if ((!who.tasks().behindByYou() && !threatened) || distanceSquared <= 4096.0 || underground.getAsBoolean()) return false;
        HomeMemory.Home home = who.home().home();
        return home == null || Math.hypot(x + 0.5 - home.x(), z + 0.5 - home.z()) > 32.0;
    }

    static <M,V> Danger danger(BoryaEntity who, java.util.function.DoubleFunction<? extends Iterable<M>> enemies,
            Object attacker, int sinceAttack, Predicate<M> targeting, Function<M,V> position, Function<List<V>,Danger> result) {
        if (!who.inPathHome()) return Danger.NONE;
        List<V> positions = new ArrayList<>();
        for (M mob : enemies.apply(48.0)) {
            if (targeting.test(mob) || (mob == attacker && sinceAttack <= 40)) positions.add(position.apply(mob));
        }
        return positions.isEmpty() ? Danger.NONE : result.apply(Collections.unmodifiableList(positions));
    }

    static <P> Set<P> protectedBlocks(java.util.function.IntFunction<long[]> placed, LongFunction<P> fromLong,
            Supplier<? extends Iterable<P>> mine) {
        Set<P> positions = new HashSet<>();
        for (long key : placed.apply(72)) positions.add(fromLong.apply(key));
        for (P cell : mine.get()) positions.add(cell);
        return positions;
    }

    static boolean undergroundTask(BoryaEntity who) {
        if (who.getsOutOutward()) return true;
        Task task = who.tasks().current();
        return task != null && !(task instanceof ShowsOre) && !(task instanceof LooksOver) && !(task instanceof NothingToDo)
                && who.goalsMove() != null && who.playerAtGoal(who.goalsMove(), 8.0);
    }

    static boolean pickaxe(BooleanSupplier main, BooleanSupplier off, int size, IntPredicate slot) {
        if (main.getAsBoolean() || off.getAsBoolean()) return true;
        for (int i = 0; i < size; i++) if (slot.test(i)) return true;
        return false;
    }

    static boolean usablePick(boolean pick, BooleanSupplier hidden, BooleanSupplier strong) {
        return pick && !hidden.getAsBoolean() && strong.getAsBoolean();
    }

    static boolean brick(BoryaEntity who, boolean allowed, boolean cobble, boolean dirt) {
        return allowed && (who.ordered || cobble || dirt);
    }

    static int available(BoryaEntity who) {
        return who.cobblestoneCount() + who.dirtCount();
    }

    static int available(BoryaEntity who, java.util.function.IntSupplier ordered) {
        return who.ordered ? ordered.getAsInt() : available(who);
    }

    static void placed(BoryaEntity who, Runnable record) {
        if (!who.ordered) record.run();
    }
}
