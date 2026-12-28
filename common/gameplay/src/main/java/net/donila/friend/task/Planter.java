package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.ArrayDeque;
import java.util.Deque;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

final class Planter {
    static final double HAND = 4.0;
    static final int PAUSE = 12;
    static final int TOWARD_HOLE_PLANT = 400;
    private final Deque<Grove.SeedHole> plan = new ArrayDeque<>();
    private final Parcel parcel = new Parcel();
    private final ErrandWorld.Look aim = new ErrandWorld.Look();
    private Grove.SeedHole hole;
    private int pause;
    private int began;
    private int planted;

    void began2(BoryaEntity who, Grove grove) {
        reset();
        plan.addAll(grove.plan(PlantingWorld.level(who), who, IdleWorld.random(who)));
        McFriend.LOGGER.info("Боря: роща — сажать {} лунок, саженцев с собой {}", plan.size(), Grove.inSack(who));
    }

    boolean empty() { return plan.isEmpty() && hole == null; }

    int planted() { return planted; }

    void reset() {
        plan.clear();
        hole = null;
        aim.point = null;
        pause = 0;
        planted = 0;
        parcel.reset();
    }

    void stop(BoryaEntity who) {
        if (parcel.go2(who)) who.stop();
    }

    boolean tick(BoryaEntity who, Grove grove) {
        if (pause > 0) {
            pause--;
            return false;
        }
        if (hole == null) {
            hole = plan.pollFirst();
            if (hole == null) return true;
            began = ErrandWorld.age(who);
            parcel.reset();
            aim.point = hole.where().size() > 1
                ? PlantingWorld.corner(hole.where().get(0)).add(1.0, 0.5, 1.0)
                : ErrandWorld.center(hole.where().get(0));
        }
        if (PlantingWorld.eyes(who).distanceTo(aim.point) > HAND) {
            if (ErrandWorld.age(who) - began > TOWARD_HOLE_PLANT) {
                McFriend.LOGGER.info("Боря: роща — до лунки {} не дошёл, следующая", PositionText.format(hole.where().get(0)));
                hole = null;
            } else {
                parcel.toward(who, hole.where().get(0), aim.point, 1.5);
            }
            return false;
        }
        stop(who);
        if (grove.planted(PlantingWorld.level(who), who, hole)) planted++;
        hole = null;
        pause = PAUSE;
        return false;
    }
}
