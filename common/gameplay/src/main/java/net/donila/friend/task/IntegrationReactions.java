package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.WildlifeModule;
import net.donila.friend.module.ZombieAwarenessModule;

/** Optional mods can report threats, but the decision to retreat belongs to Borya. */
public abstract class IntegrationReactions<E, M extends E> {
    abstract M mob(Object entity);
    abstract Iterable<M> enemies(BoryaEntity who);
    abstract Iterable<M> around(BoryaEntity who, double radius, Predicate<M> filter);
    abstract Iterable<E> sounds(BoryaEntity who, double radius, Class<?> scent);
    abstract Iterable<BoryaEntity> inFire(M dragon, double x, double y, double z, double radius, double height);
    abstract boolean serverSide(M dragon);
    abstract boolean sameWorld(BoryaEntity who, M other);
    abstract boolean alive(M target);
    abstract boolean invisible(M target);
    abstract boolean domesticated(M target);
    abstract boolean visible(BoryaEntity who, M target);
    abstract boolean playerNearby(BoryaEntity who, double radius);
    abstract double distance(BoryaEntity who, E target);
    abstract String namespace(M target);
    abstract String kind(M target);
    abstract String name(M target);

    public static boolean sheltered(BoryaEntity who) {
        if (!who.burrowOpens().isEmpty()) return true;
        Task current = who.tasks().current();
        return current instanceof Foe && IntegrationWorld.interval(who, 20) && ((Foe)current).inClosedShelter(who);
    }

    public static boolean noisyWork(BoryaEntity who) {
        Task work = who.tasks().current();
        return work instanceof Mines || work instanceof DigsStone || work instanceof Wood
            || work instanceof Blocks || work instanceof Dismantle;
    }

    final boolean threat(M target) {
        return target != null && WildlifeModule.enabled() && !domesticated(target)
            && WildlifeModule.dangerous(namespace(target), kind(target));
    }

    final M retreat(BoryaEntity who) {
        if (!WildlifeModule.enabled() && !ZombieAwarenessModule.alarmed(who)) return null;
        M fire = mob(WildlifeModule.fireThreat(who));
        if (fire != null && alive(fire) && sameWorld(who, fire)) return fire;
        M nearest = dragon(who);
        double range = nearest == null ? 12.0 : Math.min(12.0, distance(who, nearest));
        for (M other : enemies(who)) {
            double d = distance(who, other);
            if (!alive(other) || invisible(other) || d >= range) continue;
            if ((d <= 7 && threat(other) || ZombieAwarenessModule.retreat(who, other)) && visible(who, other)) {
                range = d;
                nearest = other;
            }
        }
        return nearest;
    }

    private M dragon(BoryaEntity who) {
        String mod = WildlifeModule.ICE_AND_FIRE;
        if (!FriendModules.enabled(mod) || !FriendModules.option(mod + ".avoidance", true)) return null;
        M nearest = null;
        double range = 18.0;
        for (M other : around(who, range, m -> alive(m) && !invisible(m) && !domesticated(m))) {
            if (!mod.equals(namespace(other)) || !WildlifeModule.dangerous(mod, kind(other))) continue;
            double d = distance(who, other);
            if (d < range && visible(who, other)) {
                range = d;
                nearest = other;
            }
        }
        return nearest;
    }

    final void fire(Object source, double x, double y, double z) {
        M dragon = mob(source);
        if (dragon == null || !serverSide(dragon)) return;
        for (BoryaEntity who : inFire(dragon, x, y, z, 6, 4)) {
            if (who.isAlive() && !who.perished()) WildlifeModule.rememberFire(who, dragon);
        }
    }

    final void watch(BoryaEntity who, WildlifeModule module) {
        if (!playerNearby(who, 16)) return;
        for (M other : around(who, 12, m -> alive(m) && !invisible(m) && module.id().equals(namespace(m)))) {
            if (distance(who, other) <= 12 && visible(who, other)) {
                module.observe(who, kind(other), name(other), domesticated(other));
            }
        }
    }

    final boolean crowded(BoryaEntity who, ZombieAwarenessModule.UpstreamPredicate enhanced)
            throws ReflectiveOperationException {
        int count = 0;
        for (M other : enemies(who)) {
            if (alive(other) && distance(who, other) <= 12 && enhanced.test(other) && ++count >= 3) return true;
        }
        return false;
    }

    final boolean heard(BoryaEntity who, Class<?> scent, ZombieAwarenessModule.UpstreamPredicate sound)
            throws ReflectiveOperationException {
        for (E entity : sounds(who, 10, scent)) {
            if (distance(who, entity) <= 10 && sound.test(entity)) return true;
        }
        return false;
    }
}
