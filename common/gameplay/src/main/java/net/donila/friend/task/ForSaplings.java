package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Collect fallen saplings around recent cuts and replant the grove when possible. */
public final class ForSaplings implements Task {
    static final int RANK = 1;
    public static final String NAME = "собирает саженцы";
    static final int LOOK_EVERY = 40;
    static final int GATHER = 1200;
    static final int STILL_TREE = 600;
    static final int GATHER_LONG = 3600;

    private enum Step { GATHER, PLANTED, HOME2 }

    private List<Grove.Felled> decision = Collections.emptyList();
    private List<Grove.Felled> goals = Collections.emptyList();
    private Step step = Step.GATHER;
    private long checkedAt = Long.MIN_VALUE / 2;
    private boolean ended;
    private int startedAt;
    private int duration;
    private final Parcel parcel = new Parcel();
    private final Planter planter = new Planter();
    private final GroveToHome homeward = new GroveToHome();
    private final ErrandWorld.Dropped nearest = new ErrandWorld.Dropped();

    @Override
    public String name() {
        switch (step) {
            case PLANTED: return PlantsGrove.PLANTED;
            case HOME2: return PlantsGrove.HOME2;
            default: return NAME;
        }
    }

    @Override
    public int rank() { return RANK; }

    @Override
    public String doing() {
        switch (step) {
            case PLANTED: return "сажает у срубленного";
            case HOME2: return "домой";
            default: return goals.isEmpty() ? "" : "к деревьям " + goals.size();
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !ended;
        if (!ErrandWorld.server(who) || !Grove.free(who)) return false;
        long now = ErrandWorld.time(who);
        if (now - checkedAt < LOOK_EVERY) return !decision.isEmpty();
        checkedAt = now;
        decision = Collections.emptyList();
        HomeMemory.Home home = who.home().home();
        if (home == null || !Grove.mayGo(PlantingWorld.level(who), who)
                || Grove.chestWithPlace(PlantingWorld.level(who), who, home) == null) return false;
        List<Grove.Felled> trees = who.grove().call(PlantingWorld.level(who), who);
        if (trees.stream().anyMatch(tree -> Grove.pours(PlantingWorld.level(who), tree.lower()))) return false;
        decision = trees;
        return !decision.isEmpty();
    }

    static int gatherTicks(int trees) {
        return Math.min(GATHER_LONG, GATHER + Math.max(0, trees - 1) * STILL_TREE);
    }

    @Override
    public void begin(BoryaEntity who) {
        goals = decision;
        decision = Collections.emptyList();
        ended = goals.isEmpty();
        step = Step.GATHER;
        startedAt = ErrandWorld.age(who);
        duration = gatherTicks(goals.size());
        parcel.reset();
        planter.reset();
        if (ended || !ErrandWorld.server(who)) return;
        who.grove().release2();
        List<Grove.Felled> trees = goals;
        who.wanted(NAME, item -> trees.stream().anyMatch(tree -> tree.frameBox().contains(ErrandWorld.position(item)))
                && PlantingWorld.fallen(item) && !PlantingWorld.droppedByPlayer(item),
            ErrandWorld.time(who) + duration + 200L);
        boolean repeat = trees.stream().allMatch(tree -> tree.call() > 0);
        McFriend.LOGGER.info("Боря: роща — иду за саженцами к деревьям ({}): {}{}{}", new Object[]{
            trees.size(), trees.stream().map(tree -> PositionText.format(tree.lower())).collect(Collectors.joining("; ")),
            repeat ? ", ещё раз: нападало после" : "", trees.stream().anyMatch(Grove.Felled::inGrove) ? " (есть в роще)" : ""});
        if (!repeat && Grove.youNearby(who)) {
            Remark.say2(who, Lines.SAPLING_GO, this, who.grove().mark2());
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (ended || !ErrandWorld.server(who)) return;
        switch (step) {
            case PLANTED:
                if (planter.tick(who, who.grove())) {
                    McFriend.LOGGER.info("Боря: роща — посадил у срубленного {}, саженцев с собой {}", planter.planted(), Grove.inSack(who));
                    finish(who);
                }
                break;
            case HOME2:
                ended = homeward.tick(who);
                break;
            case GATHER:
                gather(who);
                break;
        }
    }

    private void gather(BoryaEntity who) {
        nearest.item = goals.stream().flatMap(tree -> Grove.lying(PlantingWorld.level(who), tree).stream())
            .distinct().min(Comparator.comparingDouble(item -> PlantingWorld.distanceSquared(who, item))).orElse(null);
        if (nearest.item != null && ErrandWorld.age(who) - startedAt <= duration) {
            parcel.toward(who, ErrandWorld.block(nearest.item), ErrandWorld.position(nearest.item), 1.5);
            return;
        }
        who.notWanted(NAME);
        who.grove().withTake(goals);
        if (parcel.go2(who)) who.stop();
        McFriend.LOGGER.info("Боря: роща — собрал у деревьев ({}), саженцев с собой {}{}",
            new Object[]{goals.size(), Grove.inSack(who), nearest.item == null ? "" : ", остальное не достал"});
        nearest.item = null;
        if (goals.stream().anyMatch(Grove.Felled::inGrove) && Grove.inSack(who) > 0) {
            planter.began2(who, who.grove());
            if (!planter.empty()) {
                step = Step.PLANTED;
                return;
            }
        }
        finish(who);
    }

    private void finish(BoryaEntity who) {
        if (Grove.inSack(who) > 0) {
            who.grove().hold(ErrandWorld.time(who));
            ended = true;
        } else if (step == Step.PLANTED && !who.stockBlock().byOwnHome(who)) {
            step = Step.HOME2;
            homeward.began2(who);
        } else {
            ended = true;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return ended || !ErrandWorld.server(who) || step != Step.HOME2
            && (Grove.timeToThrow(PlantingWorld.level(who), who) || Grove.pours(PlantingWorld.level(who), ErrandWorld.block(who)));
    }

    @Override
    public void end(BoryaEntity who) {
        who.notWanted(NAME);
        if (parcel.go2(who)) who.stop();
        planter.stop(who);
        planter.reset();
        homeward.stop(who);
        if (ErrandWorld.server(who)) {
            if (!ended && Grove.pours(PlantingWorld.level(who), ErrandWorld.block(who))) who.grove().hold(ErrandWorld.time(who));
            checkedAt = ErrandWorld.time(who);
        }
        nearest.item = null;
        goals = Collections.emptyList();
        step = Step.GATHER;
        ended = false;
    }
}
