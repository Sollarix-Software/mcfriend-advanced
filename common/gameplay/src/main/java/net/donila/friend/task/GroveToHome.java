package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

final class GroveToHome {
    static final int LONG = 2400;
    static final double STEPPED_TO = 1.0;
    private int began;
    private final Parcel parcel = new Parcel();

    void began2(BoryaEntity who) {
        began = ErrandWorld.age(who);
        parcel.reset();
        McFriend.LOGGER.info("Боря: роща — посадил всё, иду домой");
    }

    boolean tick(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home == null) return true;
        boolean timedOut = ErrandWorld.age(who) - began > LONG;
        if (BlockStock.offFromEdgeHome(home, who.getX(), who.getZ()) <= STEPPED_TO || timedOut) {
            McFriend.LOGGER.info("Боря: роща — {}", timedOut ? "домой не дошёл за 2 минуты" : "дома");
            stop(who);
            return true;
        }
        parcel.toward(who, PlantingWorld.home(home), PlantingWorld.bottom(PlantingWorld.home(home)), 2.0);
        return false;
    }

    void stop(BoryaEntity who) {
        if (parcel.go2(who)) who.stop();
    }
}
