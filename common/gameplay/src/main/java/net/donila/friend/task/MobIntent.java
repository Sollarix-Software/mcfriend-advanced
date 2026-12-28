package net.donila.friend.task;

/** Prefer a live direct target, then combat memory. A ram or persistent anger can target us independently. */
abstract class MobIntent<E, L extends E, M extends L> {
    abstract boolean alive(E entity);
    abstract boolean dangerous(M mob);
    abstract L direct(M mob);
    abstract L remembered(M mob);
    abstract boolean friendlyTarget(E entity);
    abstract boolean angryWithUs(M mob);
    abstract boolean ram(M mob, boolean checkVictim);

    final L target(M mob) {
        L direct = direct(mob);
        if (direct != null && alive(direct)) return direct;
        L memory = remembered(mob);
        return memory != null && alive(memory) ? memory : null;
    }

    final boolean alert(M mob) {
        return alive(mob) && (dangerous(mob) || friendlyTarget(target(mob))
            || angryWithUs(mob) || ram(mob, true));
    }

    final boolean busy(M mob) { return target(mob) != null || ram(mob, false); }
}
