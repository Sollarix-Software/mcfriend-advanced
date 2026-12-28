package net.donila.friend.glow;
import net.donila.friend.entity.BoryaEntity;

abstract class SearchSight {
    abstract BoryaEntity candidate();
    abstract boolean inWorld(BoryaEntity who);
    abstract boolean allowed(BoryaEntity who);
    abstract double distance(BoryaEntity who);
    abstract boolean visible(BoryaEntity who);
    abstract boolean inView(BoryaEntity who);

    final BoryaEntity target() {
        BoryaEntity who = candidate();
        return who != null && who.isAlive() && inWorld(who) && allowed(who) ? who : null;
    }

    final boolean spotted(BoryaEntity who, double range) {
        return distance(who) <= range && visible(who) && inView(who);
    }
}
