package net.donila.friend.task;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Farming.Work;
import net.donila.friend.task.GardenAccess.Goal;

/** Scan loaded cells only, and recheck the selected crop before spending seeds or tool life. */
abstract class GardenPlan<W,P,S,D> {
    int tomatoes;
    final java.util.Set<P> rejected = new java.util.HashSet<>();

    final class Fields {
        Goal delight;
        double delightDistance = Double.MAX_VALUE;
        double dRipe = Double.MAX_VALUE;
        P ripe, fruit, reeds, empty, underHoe;
    }

    abstract W world(BoryaEntity who);
    abstract P center(BoryaEntity who);
    abstract P position(Goal goal);
    abstract Goal target(P p, Work work);
    abstract P up(P p);
    abstract P down(P p);
    abstract P fixed(P p);
    abstract int y(P p);
    abstract int height(W world);
    abstract Iterable<D> horizontal();
    abstract P adjacent(P p, D side);
    abstract Iterable<P> area(P center, int r, int below, int above);
    abstract double range(BoryaEntity who, P p);
    abstract boolean loaded(W world, P p);
    abstract S state(W world, P p);
    abstract boolean water(W world, P p);
    abstract boolean field(S s);
    abstract boolean soil(S s);
    abstract boolean air(S s);
    abstract boolean stem(S s);
    abstract boolean fruit(S s);
    abstract boolean cane(S s);
    abstract boolean ripe(S s);
    abstract boolean seed(BoryaEntity who, W world, P p);
    abstract GardenAccess.Action action(W world, P p, S s, BoryaEntity who);
    boolean tomato(S s) { return false; }
    boolean wild(S s) { return false; }
    boolean knifeRequired(S s) { return false; }
    boolean knife(BoryaEntity who) { return false; }

    final Fields scan(BoryaEntity who, int r, boolean existsSeeds, boolean canDig2, boolean ask) {
        W world3 = world(who);
        Fields fields = new Fields();
        double dFruit = Double.MAX_VALUE;
        double dReeds = Double.MAX_VALUE;
        double dEmpty = Double.MAX_VALUE;
        double dHOE = Double.MAX_VALUE;

        for (P toward : area(center(who), r, 3, 4)) {
            if (!loaded(world3, toward)) continue;
            S st = state(world3, toward);
            double d = range(who, toward);

            if (d < fields.delightDistance && !rejected.contains(toward)) {
                if (tomato(st)) {
                    fields.delight = target(fixed(toward), Work.PICK_TOMATO);
                    fields.delightDistance = d;
                } else if (wild(st) && (!knifeRequired(st) || knife(who))) {
                    fields.delight = target(fixed(toward), Work.GATHER_WILD);
                    fields.delightDistance = d;
                }
            }

            if (field(st)) {
                P above = up(toward);
                S crop = state(world3, above);
                if (ripe(crop) && d < fields.dRipe) {
                    fields.dRipe = d;
                    fields.ripe = fixed(above);
                } else if (air(crop) && d < dEmpty && (!existsSeeds || seed(who, world3, above))) {
                    dEmpty = d;
                    fields.empty = fixed(above);
                }
            } else if (fruit(st) && nearbyStem(world3, toward) && d < dFruit) {
                dFruit = d;
                fields.fruit = fixed(toward);
            } else if (cane(st) && cane(state(world3, down(toward)))) {
                P top = toward;
                while (y(top) < height(world3) - 1 && cane(state(world3, up(top)))) top = up(top);
                double dv = range(who, top);
                if (dv < dReeds) {
                    dReeds = dv;
                    fields.reeds = fixed(top);
                }
            } else if (canDig2 && soil(st) && air(state(world3, up(toward)))
                    && moistenedAndProper(world3, toward, ask) && d < dHOE) {
                dHOE = d;
                fields.underHoe = fixed(toward);
            }
        }
        return fields;
    }

    private boolean nearbyStem(W world, P p) {
        for (D side : horizontal()) if (stem(state(world, adjacent(p, side)))) return true;
        return false;
    }

    private boolean moistenedAndProper(W world, P p, boolean asked) {
        for (P water : area(p, 4, 0, 1)) {
            if (!loaded(world, water) || !water(world, water)) continue;
            if (asked) return true;
            for (P near : area(p, 2, 1, 1)) if (loaded(world, near) && field(state(world, near))) return true;
            break;
        }
        return false;
    }

    final boolean goalsCurrent(W world, BoryaEntity who, Goal goal) {
        P p = position(goal);
        if (!loaded(world, p)) return false;
        S st = state(world, p);
        switch (goal.task2()) {
            case PICK_TOMATO: return tomato(st);
            case GATHER_WILD: return wild(st);
            case WITH_TAKE: return field(state(world, down(p))) && ripe(st);
            case FRUIT: return fruit(st) && nearbyStem(world, p);
            case REEDS: return cane(st) && cane(state(world, down(p)));
            case PLANTED: return field(state(world, down(p))) && air(st) && seed(who, world, p);
            case TILL: return soil(st) && air(state(world, up(p))) && HouseholdChests.existsInSack(who, GardenAccess.THIS_HOE);
            default: return false;
        }
    }

    final void done(W world, BoryaEntity who, Goal goal) {
        P p = position(goal);
        GardenAccess.Action action = action(world, p, state(world, p), who);
        HouseholdAccess.swing(who);
        switch (goal.task2()) {
            case WITH_TAKE:
            case FRUIT:
            case REEDS:
                boolean crop = goal.task2() == Work.WITH_TAKE;
                action.drops(crop);
                if (!action.harvest()) return;
                HouseholdChests.placedDrop(who, action.loot);
                if (crop) action.cropEffect();
                else action.fruitEffect();
                break;
            case PLANTED:
                if (!action.selectSeed()) return;
                boolean save = who.getRandom().nextDouble() < Farming.chanceNSaveItSeeds();
                if (!action.plant()) return;
                if (!save) {
                    Excess.ACCESS.remove(action.seed, 1);
                    HouseholdAccess.changed(who);
                }
                action.plantEffect();
                break;
            case TILL:
                if (!HouseholdChests.existsInSack(who, GardenAccess.THIS_HOE) || !action.till()) return;
                HouseholdChests.wearTool(who, GardenAccess.THIS_HOE);
                action.tillEffect();
                break;
            default: break;
        }
    }
}
