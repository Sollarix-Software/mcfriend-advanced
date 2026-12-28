package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** Daylight, supervision and exhaustion limits shared by construction stock and tool stone. */
abstract class Worksite<W,U> implements Task {
    U you;
    boolean ended;
    abstract W world(BoryaEntity who);
    abstract U nearbyPlayer(BoryaEntity who);
    abstract boolean lostPlayer(BoryaEntity who);
    final boolean finishedForDay(BoryaEntity who) {
        return BlockStock.sunset(MinePort.server(who)) || Sleep.youLayDown(MinePort.server(who), who)
            || who.meters().value("энергия") < 3.0;
    }
    static boolean expired(boolean digging, long elapsed) {
        return elapsed > (digging ? 600L : 1200L);
    }
}
