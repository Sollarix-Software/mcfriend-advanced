package net.donila.friend.entity;

import java.util.Collections;
import java.util.List;
import net.donila.friend.task.Task;

public final class BoryaEntity {
    public boolean ordered, tired, driven, shield, using, home, stopped;
    public long now;
    public boolean isAlive() { return true; }
    public boolean isSleeping() { return false; }
    public boolean perished() { return false; }
    public boolean ordered() { return ordered; }
    public boolean inPathHome() { return home; }
    public List<Object> burrowOpens() { return Collections.emptyList(); }
    public BoryaEntity tasks() { return this; }
    public Task current() { return null; }
    public BoryaEntity getRoute() { return this; }
    public List<Integer> moves() { return Collections.singletonList(1); }
    public void stop() { stopped = true; }
    public BoryaEntity gear() { return this; }
    public void tookOutBow(BoryaEntity who) {}
    public boolean bowOnlyTake(BoryaEntity who) { return false; }
    public void lowerItShield() { shield = false; }
    public void liftsShield() { shield = true; }
    public boolean isUsingItem() { return using; }
}
