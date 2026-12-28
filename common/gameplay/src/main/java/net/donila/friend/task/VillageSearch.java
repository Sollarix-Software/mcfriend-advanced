package net.donila.friend.task;

import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;

abstract class VillageSearch {
    static final int FAR_WITH_BUTTON = 32;
    static final int FAR = 64;
    static final int HIGHER_LOWER = 4;
    static final double ANGRY = 24.0;
    static final int WILL_REACH = 300;
    static final int ALL_WITH_BUTTON = 600;
    static final long NOT_GO = 6000L;
    static final double TOWARD_YOU_DAT_RUN = 32.0;

    static boolean favorable(boolean day, boolean night, boolean rain, boolean storm) {
        return day && !night && !rain && !storm;
    }

    static VillagerHome.Chest find(BoryaEntity who, HouseholdAccess.Area area, boolean button,
                                   Map<Long, Long> cannotReach, long now) {
        if (!VillagerHome.weather(area.world) || VillagerHome.angryNearby(area.world, ErrandWorld.position(who))) return null;
        cannotReach.values().removeIf(until -> until < now);
        int far = button ? FAR_WITH_BUTTON : FAR;
        HomeMemory.Home home = who.home().home();
        int x = ErrandWorld.block(who).getX(), y = ErrandWorld.block(who).getY(), z = ErrandWorld.block(who).getZ();
        Placed placed = Placed.of(area.world);
        VillagerHome.Chest best = null;
        double nearest = far * far;
        VillagerHome.Site site = new VillagerHome.Site();
        for (int cx = (x - far) >> 4; cx <= (x + far) >> 4; cx++) {
            for (int cz = (z - far) >> 4; cz <= (z + far) >> 4; cz++) {
                if (!site.load(area.world, cx, cz)) continue;
                while (site.next()) {
                    double distance = site.distance(who);
                    if (Math.abs(site.pos.getY() - y) > HIGHER_LOWER || distance > nearest
                            || cannotReach.containsKey(site.pos.asLong()) || net.donila.friend.box.Box.trapped(area.world, site.pos)
                            || home != null && BoryaBed.inHome(home, site.pos)
                            || !who.mine().mayThereTo(who, site.pos) || !Structures.existsParts(area.world, site.pos)) continue;
                    Structures.Building building = Structures.which(area.world, site.pos);
                    if (building == null || !"деревня".equals(building.group())
                            || VillagerHome.angryNearby(area.world, ErrandWorld.center(site.pos))) continue;
                    site.unpack();
                    if (!site.food(area.world)) continue;
                    best = new VillagerHome.Chest(site.fixed(), placed.exists(site.pos));
                    nearest = distance;
                }
            }
        }
        return best;
    }

    static void towardYouDat(BoryaEntity who) {
        ErrandWorld.Recipient nearest = new ErrandWorld.Recipient();
        nearest.player = VillagerHome.closest(who);
        if (nearest.player != null && who.distanceTo(nearest.player) > TOWARD_YOU_DAT_RUN
                && Teleport.alongNearest(who, nearest.player)) {
            McFriend.LOGGER.info("Боря: в деревне злой, а ты далеко — к тебе, незаметно");
        }
    }
}
