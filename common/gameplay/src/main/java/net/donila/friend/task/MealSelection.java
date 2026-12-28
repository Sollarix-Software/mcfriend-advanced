package net.donila.friend.task;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;

/** Food eligibility, gifts and hunting. Implementations supply native item and entity operations. */
abstract class MealSelection<W, P, A, B, S, C, E, I> extends MealRoutine<W, P, A, B, S, C, E, I> {
    MealSelection(S none) { super(none); }

    static <S> boolean suitable(S food, Predicate<S> edible, Predicate<S> unsafe, Predicate<S> special) {
        return edible.test(food) && !unsafe.test(food) && !special.test(food);
    }

    static <S> boolean giftAllowed(S food, Predicate<S> suitable, Predicate<S> carrot) {
        return suitable.test(food) || carrot.test(food);
    }

    static <T> boolean harmful(boolean chicken, Iterable<T> effects, Predicate<T> beneficial) {
        if (chicken || effects == null) return false;
        for (T effect : effects) if (!beneficial.test(effect)) return true;
        return false;
    }

    static double roomForMeal(BoryaEntity who, double sated) {
        Meter satiety = who.meters().get("сытость");
        return (satiety == null ? 10.0 : satiety.max()) - sated;
    }

    static boolean huntable(boolean species, boolean alive, boolean baby, boolean named, boolean leashed) {
        return species && alive && !baby && !named && !leashed;
    }

    static <T> T playerNear(BoryaEntity who, Iterable<T> players, boolean limited, Predicate<T> active,
            ToDoubleFunction<T> distance) {
        if (who.mine().youUnreachable()) return null;
        return FoodSearch.nearestPlayer(players, limited, active, distance);
    }

    static String phraseText(Lines.Phrase phrase, boolean reminded) {
        if (!phrase.empty()) return phrase.text();
        return reminded ? "дай пожалуйста еды чувак" : "есть что поесть?";
    }

    static boolean safeLanding(boolean wet, boolean waterBelow, java.util.function.BooleanSupplier burning) {
        return !wet && !waterBelow && !burning.getAsBoolean();
    }

    abstract boolean samePortion(S stack, S expected);
    @Override final S matching(BoryaEntity who, S expected) {
        for (int i = 0; i < size(who); i++) {
            S candidate = stack(who, i);
            if (!empty(candidate) && samePortion(candidate, expected)) return candidate;
        }
        return emptyStack();
    }

    @Override final S receivedPortion(BoryaEntity who, BoryaEntity.PickedUp piece) { return matching(who, gift(piece)); }
    @Override final void prepare(S what) {
        food = what;
        speech.kind = null;
        costume = emptyStack();
    }
    @Override final S portion() { return food; }
    @Override final void requestFood(boolean arrived, long until) {
        speech.kind = arrived ? Lines.FOOD_ARRIVED_HE : Lines.FOOD_LAZY;
        requestWordTo = until;
    }
    @Override final void failedHunt(long until) {
        speech.kind = Lines.FOOD_HUNT_NOT_LEFT_PLACE;
        requestWordTo = until;
    }
    @Override final void noPrey(long until) {
        speech.kind = Lines.FOOD_GO_AROUND;
        requestWordTo = until;
    }
    @Override final boolean available(P player, W world) {
        return playerAlive(player) && sameWorld(player, world) && !spectator(player);
    }

    abstract P ownerInRange(BoryaEntity who, double range);
    abstract double moved(P player);
    @Override final P visibleOwner(BoryaEntity who) {
        P owner = ownerInRange(who, 8.0);
        return owner != null && !spectator(owner) && seePlayer(who, owner) ? owner : null;
    }
    @Override final boolean movedAway(P player) { return moved(player) > 24.0; }

    abstract List<E> nearbyDrops(BoryaEntity who, W world, double range, Predicate<E> include);
    abstract boolean fromPlayer(E drop);
    abstract boolean from(E drop, P player);
    abstract boolean onGround(E drop);
    abstract boolean trash(BoryaEntity who, E drop);
    abstract S droppedFood(E drop);

    @Override final List<E> thrownFood(BoryaEntity who, W world, long now) {
        return nearbyDrops(who, world, 8.0, drop -> dropAlive(drop) && fromPlayer(drop) && onGround(drop)
            && !trash(who, drop) && accepted(droppedFood(drop)) && mayTake(drop, now));
    }
    @Override final List<E> thrownBy(BoryaEntity who, W world, P player, long now) {
        return nearbyDrops(who, world, 8.0, drop -> dropAlive(drop) && from(drop, player) && onGround(drop)
            && !trash(who, drop) && mayTake(drop, now));
    }
    @Override final List<E> foodFrom(BoryaEntity who, W world, P player) {
        return nearbyDrops(who, world, 8.0, drop -> dropAlive(drop) && from(drop, player) && accepted(droppedFood(drop)));
    }

    abstract boolean axe(S hand);
    abstract boolean sword(S hand);
    abstract float damage(S hand, A animal);
    abstract boolean attack(BoryaEntity who, A animal, float strength);
    abstract void recordAttack(BoryaEntity who, A animal, boolean weapon);
    abstract void wearWeapon(BoryaEntity who, S hand);
    @Override final void stowAxe(BoryaEntity who) {
        S held = hand(who);
        if (axe(held)) handStack(who, stowHand(who, held));
    }
    @Override final void hit(BoryaEntity who, A animal, long now) {
        readyIn = now + HIT_EVERY;
        swing(who);
        S held = hand(who);
        boolean weapon = sword(held) || axe(held);
        if (!attack(who, animal, weapon ? damage(held, animal) : 2.0F)) return;
        recordAttack(who, animal, weapon);
        if (weapon) wearWeapon(who, held);
    }

    abstract static class Search<W, B, D> extends FoodSearch<W, B, D> {
        abstract boolean loaded(W world, B pos);
        abstract boolean container(W world, B pos);
        abstract boolean trapped(W world, B pos);
        abstract boolean atHome(HomeMemory.Home home, B pos);
        abstract boolean foodIn(W world, HomeMemory.Home home, B pos);
        abstract boolean fenced(W world, B pos);
        abstract boolean clear(W world, B pos);
        @Override final boolean storage(W world, B pos) {
            return loaded(world, pos) && container(world, pos) && !trapped(world, pos);
        }
        @Override final boolean hasFood(W world, HomeMemory.Home home, B pos) {
            return atHome(home, pos) && foodIn(world, home, pos);
        }
        @Override final Cell cell(W world, B pos) {
            if (!loaded(world, pos)) return Cell.UNKNOWN;
            if (fenced(world, pos)) return Cell.FENCE;
            return clear(world, pos) ? Cell.OPEN : Cell.BLOCKED;
        }
    }
}
