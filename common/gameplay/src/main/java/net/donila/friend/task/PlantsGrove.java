package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Collect the missing saplings, plant the grove and return leftovers to storage. */
public final class PlantsGrove implements Task {
    static final int RANK = 1;
    public static final String TAKE = "берёт саженцы из сундука";
    public static final String PLANTED = "сажает рощу";
    public static final String HOME2 = "идёт домой";
    static final int LOOK_EVERY = 100;
    static final int WILL_REACH = 2400;
    static final double ARRIVED_HE = 8.0;
    private static final long CHECK_NOW = Long.MIN_VALUE / 2;

    private enum Step { TAKE, GO, PLANTED, BACK, HOME2 }

    private Step step = Step.TAKE;
    private boolean scheduled;
    private boolean ended;
    private boolean returning;
    private long checkedAt = CHECK_NOW;
    private int startedAt;
    private final PlantingWorld.Target storage = new PlantingWorld.Target();
    private final ToTheChest chest = new ToTheChest();
    private final Parcel parcel = new Parcel();
    private final Planter planter = new Planter();
    private final GroveToHome homeward = new GroveToHome();

    @Override
    public String name() {
        switch (step) {
            case TAKE: return TAKE;
            case BACK: return "кладёт саженцы в сундук";
            case HOME2: return HOME2;
            default: return PLANTED;
        }
    }

    @Override
    public int rank() { return RANK; }

    @Override
    public String doing() { return step.name().toLowerCase(Locale.ROOT); }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !ended;
        if (!ErrandWorld.server(who) || !Grove.free(who)) return false;
        long now = ErrandWorld.time(who);
        Grove grove = who.grove();
        if (now - checkedAt < LOOK_EVERY && !grove.hold2(now)) return scheduled;

        checkedAt = now;
        scheduled = false;
        storage.pos = null;
        HomeMemory.Home home = who.home().home();
        if (home == null || !grove.nearby(who) || !grove.timeToPlanted(PlantingWorld.level(who), who)) return false;
        if (Grove.inChest(PlantingWorld.level(who), home) > 0 && grove.must(PlantingWorld.level(who)) > Grove.cellInSack(who)) {
            storage.pos = Grove.chestSapling(PlantingWorld.level(who), home);
            if (storage.pos == null) return false;
        }
        scheduled = true;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        step = Step.TAKE;
        ended = !scheduled;
        scheduled = false;
        returning = false;
        startedAt = ErrandWorld.age(who);
        parcel.reset();
        planter.reset();
        who.grove().release2();
        if (ended) return;
        if (storage.pos == null) {
            walkToGrove(who);
        } else {
            chest.began2(who, storage.pos);
            McFriend.LOGGER.info("Боря: роща — беру саженцы из сундука {}, с собой {}", PositionText.format(storage.pos), Grove.inSack(who));
            storage.pos = null;
        }
    }

    private void walkToGrove(BoryaEntity who) {
        step = Step.GO;
        startedAt = ErrandWorld.age(who);
        parcel.reset();
        Grove grove = who.grove();
        McFriend.LOGGER.info("Боря: роща — с собой {} саженцев, иду сажать в {}{}",
            new Object[]{Grove.inSack(who), PositionText.format(grove.middle()), grove.plantMore() ? " (досаживаю)" : ""});
        if (Grove.youNearby(who) && who.stockBlock().byOwnHome(who)) {
            Remark.say2(who, Lines.GROVE_GO, this, grove.mark2());
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (ended || !ErrandWorld.server(who)) return;
        Grove grove = who.grove();
        switch (step) {
            case TAKE:
                ToTheChest.Result result = chest.tick(PlantingWorld.level(who), who,
                    box -> Grove.take2(who, box, grove.must(PlantingWorld.level(who)) - Grove.cellInSack(who)));
                if (result == ToTheChest.Result.GO) return;
                if (result != ToTheChest.Result.NOT_STEPPED_TO && Grove.inSack(who) != 0) {
                    walkToGrove(who);
                } else {
                    McFriend.LOGGER.info("Боря: роща — из сундука ничего не взял ({})", result == ToTheChest.Result.READY ? "пусто" : "не дошёл");
                    ended = true;
                }
                break;
            case GO:
                if (grove.middle() == null) {
                    back();
                } else if (Math.hypot(who.getX() - (grove.middle().getX() + 0.5),
                        who.getZ() - (grove.middle().getZ() + 0.5)) <= ARRIVED_HE) {
                    if (parcel.go2(who)) who.stop();
                    planter.began2(who, grove);
                    step = Step.PLANTED;
                } else if (ErrandWorld.age(who) - startedAt > WILL_REACH) {
                    McFriend.LOGGER.info("Боря: роща — до рощи не дошёл, несу саженцы назад");
                    back();
                } else {
                    parcel.toward(who, grove.middle(), PlantingWorld.bottom(grove.middle()), 2.0);
                }
                break;
            case PLANTED:
                if (!planter.tick(who, grove)) return;
                McFriend.LOGGER.info("Боря: роща — посадил {}, саженцев с собой {}", planter.planted(), Grove.inSack(who));
                grove.plantMore(false);
                if (Grove.inSack(who) > 0) {
                    back();
                } else if (!who.stockBlock().byOwnHome(who)) {
                    step = Step.HOME2;
                    homeward.began2(who);
                } else {
                    ended = true;
                }
                break;
            case BACK:
                returnSaplings(who);
                break;
            case HOME2:
                ended = homeward.tick(who);
                break;
        }
    }

    private void back() {
        step = Step.BACK;
        returning = false;
    }

    private void returnSaplings(BoryaEntity who) {
        if (!returning) {
            HomeMemory.Home home = who.home().home();
            storage.pos = home == null ? null : Grove.chestWithPlace(PlantingWorld.level(who), who, home);
            if (storage.pos == null) {
                ended = true;
                return;
            }
            chest.began2(who, storage.pos);
            storage.pos = null;
            returning = true;
        }
        if (chest.tick(PlantingWorld.level(who), who, box -> Box.move(who.bag(), box, Grove::sapling, Integer.MAX_VALUE)) != ToTheChest.Result.GO) {
            McFriend.LOGGER.info("Боря: роща — остаток в сундук, с собой {}", Grove.inSack(who));
            ended = true;
        }
    }

    private boolean outdoors() { return step == Step.GO || step == Step.PLANTED; }

    @Override
    public boolean done(BoryaEntity who) {
        return ended || !ErrandWorld.server(who) || outdoors()
            && (Grove.timeToThrow(PlantingWorld.level(who), who) || Grove.pours(PlantingWorld.level(who), who.grove().middle()));
    }

    @Override
    public void end(BoryaEntity who) {
        Grove grove = who.grove();
        boolean interrupted = !ended && outdoors() && Grove.inSack(who) > 0;
        if (interrupted) {
            grove.plantMore(true);
            McFriend.LOGGER.info("Боря: роща — посадку перебили, с собой {} саженцев: досажу потом", Grove.inSack(who));
        }
        if (ErrandWorld.server(who)) {
            chest.closes2(PlantingWorld.level(who));
            if (interrupted && Grove.pours(PlantingWorld.level(who), grove.middle())) grove.hold(ErrandWorld.time(who));
            checkedAt = interrupted ? CHECK_NOW : ErrandWorld.time(who);
        }
        chest.stop(who);
        if (parcel.go2(who)) who.stop();
        planter.stop(who);
        planter.reset();
        homeward.stop(who);
        ended = false;
        step = Step.TAKE;
    }
}
