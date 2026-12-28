package net.donila.friend.entity;

/** Enclose the air pocket made by a door before removing it and checking for leaks. */
abstract class DryShaft<P> {
    private enum Phase { DOOR, WALLS, CHECK, READY }
    private Phase phase = Phase.DOOR;
    private P location;
    private int pause;

    abstract boolean air(P at);
    abstract boolean supported(P at);
    abstract void reroute();
    abstract boolean door(P at);
    abstract void approach(P at);
    abstract void hold();
    abstract boolean addWall(P at);
    abstract void removeDoor(P at);
    abstract boolean flooded(P at);

    final boolean tick(P at, int interval) {
        if (!at.equals(location)) {
            location = at;
            phase = Phase.DOOR;
            pause = 0;
        }
        switch (phase) {
            case DOOR:
                if (air(at)) {
                    phase = Phase.READY;
                    return false;
                }
                if (!supported(at)) {
                    reroute();
                    return true;
                }
                if (!door(at)) {
                    approach(at);
                    return true;
                }
                phase = Phase.WALLS;
                pause = 0;
                hold();
                return true;
            case WALLS:
                hold();
                if (++pause < interval) return true;
                pause = 0;
                if (!addWall(at)) {
                    removeDoor(at);
                    phase = Phase.CHECK;
                }
                return true;
            case CHECK:
                if (flooded(at)) {
                    phase = Phase.DOOR;
                    return true;
                }
                phase = Phase.READY;
                return false;
            default:
                return false;
        }
    }
}
