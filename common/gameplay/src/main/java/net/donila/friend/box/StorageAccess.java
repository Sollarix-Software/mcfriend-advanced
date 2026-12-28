package net.donila.friend.box;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory.Home;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wheel.Wheel;

/** Double chests are a single permission boundary. Both halves must still belong to this home. */
abstract class StorageAccess<W, P, U> {
    abstract boolean loaded(W level, P pos);
    abstract boolean trapped(W level, P pos);
    abstract boolean storage(W level, P pos);
    abstract boolean inHome(Home home, P pos);
    abstract P other(W level, P pos);
    abstract U online(W level, UUID owner);
    abstract boolean mayEdit(W level, U player, P pos);
    abstract boolean permits(W level, Home home, P pos);
    abstract W world(U player);
    abstract UUID id(U player);
    abstract boolean active(U player);
    abstract boolean visible(W level, U player, P pos);
    abstract double distanceSquared(U player, P pos);
    abstract void record(W level, P pos, P other, UUID owner, boolean allow);
    abstract void indicate(U player, P pos, boolean allow);
    abstract void clear(U player);
    abstract P hit(U player);
    abstract BoryaEntity nearest(U player);

    private boolean eligible(W level, P pos, Home home) {
        return home != null && home.whose() != null && loaded(level, pos) && inHome(home, pos)
            && storage(level, pos) && !trapped(level, pos);
    }

    final boolean allowed(W level, P pos, Home home) {
        if (!loaded(level, pos) || trapped(level, pos)) return false;
        P second = other(level, pos);
        if (!permits(level, home, pos) || !loaded(level, second) || !permits(level, home, second)) return false;
        if (home != null && (!inHome(home, pos) || !inHome(home, second))) return false;
        if (!second.equals(pos) && !other(level, second).equals(pos)) return false;
        U owner = home == null || home.whose() == null ? null : online(level, home.whose());
        return owner == null || mayEdit(level, owner, pos) && mayEdit(level, owner, second);
    }

    private boolean editable(U player, Home home, P pos) {
        W level = world(player);
        if (pos == null || !active(player) || !eligible(level, pos, home) || !id(player).equals(home.whose())
                || distanceSquared(player, pos) > 36 || !visible(level, player, pos)) return false;
        P second = other(level, pos);
        return eligible(level, second, home) && other(level, second).equals(pos)
            && mayEdit(level, player, pos) && mayEdit(level, player, second);
    }

    final WheelShow.Answer action(U player, Home home, P pos) {
        if (!editable(player, home, pos)) return null;
        boolean allowed = allowed(world(player), pos, home);
        return new WheelShow.Answer(allowed ? "storage_deny" : "storage_allow",
            allowed ? "Запретить доступ" : "Разрешить доступ", true, "", Wheel.HOME_FOLDER);
    }

    final boolean choose(U player, Home home, P pos, String id) {
        WheelShow.Answer answer = action(player, home, pos);
        if (answer == null || !answer.id().equals(id)) return false;
        W level = world(player);
        boolean allow = id.equals("storage_allow");
        record(level, pos, other(level, pos), home.whose(), allow);
        indicate(player, pos, allow);
        return true;
    }

    final void tick(int ticks, Iterable<U> players) {
        if (ticks % 10 != 0) return;
        for (U player : players) {
            P pos = hit(player);
            if (pos != null) {
                BoryaEntity who = nearest(player);
                Home home = who == null ? null : who.home().home();
                if (editable(player, home, pos)) {
                    indicate(player, pos, allowed(world(player), pos, home));
                    continue;
                }
            }
            clear(player);
        }
    }
}
