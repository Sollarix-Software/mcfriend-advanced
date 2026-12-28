package net.donila.friend.task;

import java.util.List;
import java.util.UUID;
import net.donila.friend.task.MinePreparation.Supply;

/** Exercise the real visit planner with two halves of one chest and a separate barrel. */
public final class ExpeditionProbe extends MineStock<Integer, int[], Integer> {
    private final int[] bag = new int[Supply.values().length];
    private final int[] chest = bag.clone();
    private final int[] barrel = bag.clone();
    private final Object[] blocks = { new Object(), new Object(), new Object() };
    private boolean allowed = true;
    private int room = 64;

    private ExpeditionProbe() { super(new MinePreparation<Integer>() {}); }
    @Override Iterable<Integer> positions() { return List.of(0, 1, 2); }
    @Override Integer other(Integer pos) { return pos == 2 ? 2 : 1 - pos; }
    @Override Object entity(Integer pos) { return blocks[pos]; }
    @Override int[] open(Integer pos) { return pos == 2 ? barrel : allowed ? chest : null; }
    @Override double distance(Integer pos) { return pos + 1; }
    @Override boolean overflow() { return false; }
    @Override int held(Supply wanted) { return bag[wanted.ordinal()]; }
    @Override int size(int[] source) { return source.length; }
    @Override Integer stack(int[] source, int index) { return source[index] * 10 + index; }
    @Override int count(Integer stack) { return stack / 10; }
    @Override Supply kind(Integer stack) { return Supply.values()[stack % 10]; }
    @Override int move(int[] source, int index, int limit, Integer pos) {
        int n = Math.min(room, Math.min(source[index], limit));
        bag[index] += n;
        source[index] -= n;
        room -= n;
        return n;
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    private void run() {
        UUID owner = UUID.randomUUID();
        OwnMine.Goal goal = OwnMine.Goal.DIAMOND;
        chest[Supply.IRON.ordinal()] = 2;
        check(!ironAvailable(), "double chest counted twice");
        barrel[Supply.IRON.ordinal()] = 1;
        check(ironAvailable(), "split iron stock");
        chest[Supply.FOOD.ordinal()] = 12;
        check(planVisit(owner, 1, goal, Supply.FOOD), "food");
        allowed = false;
        collectVisit();
        check(held(Supply.FOOD) == 0, "permission revoked en route");
        allowed = true;
        blocks[1] = new Object();
        collectVisit();
        check(held(Supply.FOOD) == 0, "other half replaced");
        order.clearPreparation();
        check(planVisit(owner, 2, goal, Supply.FOOD), "retry after cancellation");
        collectVisit();
        check(held(Supply.FOOD) == 8 && chest[Supply.FOOD.ordinal()] == 4, "food cap");
        check(planVisit(owner, 3, goal, Supply.IRON), "reuse food chest for iron");
        collectVisit();
        check(planVisit(owner, 4, goal, Supply.IRON) && order.target == 2, "second iron source");
        collectVisit();
        check(held(Supply.IRON) == 3, "pickaxe supplies");

        chest[Supply.FUEL.ordinal()] = 4;
        barrel[Supply.STICK.ordinal()] = 4;
        check(planVisit(owner, 5, goal, Supply.TORCH) && order.target == 0, "fuel");
        collectVisit();
        check(planVisit(owner, 6, goal, Supply.TORCH) && order.target == 2, "stick");
        collectVisit();
        check(held(Supply.FUEL) == 1 && held(Supply.STICK) == 1, "ingredients");
        check(!planVisit(owner, 7, goal, Supply.TORCH), "failed crafting loop");
        order.clearPreparation();
        barrel[Supply.TORCH.ordinal()] = 30;
        check(planVisit(owner, 8, goal, Supply.TORCH) && order.target == 2, "ready torches first");
        room = 2;
        collectVisit();
        check(held(Supply.TORCH) == 2 && barrel[Supply.TORCH.ordinal()] == 28, "partial transfer");
        check(order.ownsPreparation(owner) && !order.ownsPreparation(UUID.randomUUID()), "wrong requester");
        order.waitForPickaxe(owner, 9, goal);
        check(order.awaitingPickaxe() && order.target == null && order.selected == null, "stale target");
        order.clearPreparation();
        check(!order.preparing() && !order.ownsPreparation(owner), "cancel");
    }

    public static void verifyTrip(Class<?> tag, boolean legacy) throws Exception {
        UUID owner = UUID.randomUUID();
        OwnMine mine = new OwnMine();
        OwnMine.Expedition trip = mine.began2(owner, 42, 9, true, OwnMine.Goal.TOP);
        check(trip.share2[0] == (legacy ? 9 : 4) && trip.share2[1] == (legacy ? 0 : 5), "upper levels");
        check(!trip.diggingOut(0, Underground.Ore.DIAMOND) && trip.diggingOut(0, Underground.Ore.IRON),
            "upper ore filter");
        mine.ended(false);
        trip = mine.began2(owner, 42, 9, true, OwnMine.Goal.ALL);
        check(trip.diggingOut(0, Underground.Ore.COAL) && trip.diggingOut(0, Underground.Ore.COAL)
            && !trip.diggingOut(0, Underground.Ore.COAL), "ore diversity");
        trip.againCarryDown(2);
        check(trip.share2[0] == 2 && trip.share2[1] == 0 && trip.share2[2] == 7, "carry remaining quota");
        trip.step2 = OwnMine.Step.DOWN;
        trip.returnFrom(true, "хватит");
        check(trip.step2 == OwnMine.Step.UP && !mine.canFinish(owner), "return from shaft");
        for (OwnMine.Step step : new OwnMine.Step[]{OwnMine.Step.UP, OwnMine.Step.FROM_GIVE, OwnMine.Step.AT_MET}) {
            trip.step2 = step;
            trip.notEarly = 170;
            Object saved = tag.getConstructor().newInstance();
            mine.getClass().getMethod("save", tag).invoke(mine, saved);
            OwnMine copy = new OwnMine();
            copy.getClass().getMethod("load", tag, long.class).invoke(copy, saved, 90L);
            OwnMine.Expedition loaded = copy.trip();
            check(loaded.step2 == step && loaded.whose.equals(owner) && loaded.behindMe && loaded.notEarly == 170
                && loaded.share2[2] == 7 && loaded.all2() == 2 && loaded.kind2[Underground.Ore.COAL.ordinal()] == 2
                && loaded.throwName.equals("хватит"), "return state after reload " + step);
        }
        mine.ended(false);
        trip = mine.began2(owner, 100, 1, false, OwnMine.Goal.DIAMOND);
        check(!trip.diggingOut(2, Underground.Ore.IRON) && trip.diggingOut(2, Underground.Ore.DIAMOND)
            && !trip.diggingOut(2, Underground.Ore.DIAMOND) && trip.gathered(), "diamond quota");
        System.out.println("CI_EXPEDITION_TRIP_OK");
    }

    public static void verify() {
        new ExpeditionProbe().run();
        System.out.println("CI_EXPEDITION_SUPPLIES_OK");
    }
}
