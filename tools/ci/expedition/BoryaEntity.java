package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.task.OwnMine;

public final class BoryaEntity {
    public final UUID owner = UUID.randomUUID();
    public boolean online = true, rain, food, pick, homeFood, homeIron;
    public int iron, torches, donation, visits;
    public long now;
    public OwnMine.Goal departed;
    public boolean underground, tired, full, follow, house;
    public int health = 20, hunger = 10, walks, given;
    public double distance;
    public final java.util.Map<String, Integer> cargo = new java.util.LinkedHashMap<>();
    private final net.donila.friend.task.Pickaxe tool = new net.donila.friend.task.Pickaxe();
    public net.donila.friend.task.Pickaxe pickaxe() { return tool; }
    public boolean existsPickaxe() { return true; }
    public BoryaEntity meters() { return this; }
    public int value(String key) { return hunger; }
    public float getHealth() { return health; }
    public float getMaxHealth() { return 20; }
    public final class Home { public Object home() { return house ? this : null; } }
    public Home home() { return new Home(); }
    public BoryaEntity tasks() { return this; }
    public Object current() { return null; }
    public BoryaEntity mine() { return this; }
    public boolean cannotBehindByYou() { return false; }
    public void flip(String option, boolean value) { follow = value; }
    public void onFoot(boolean value) {}
    private final OwnMine mine = new OwnMine();
    public OwnMine ownMine() { return mine; }
    public BoryaEntity bubble() { return this; }
    public void say2(String text) {}
    public void hurry(boolean hurry) {}
    public void stop() {}
    public void sendTo(Integer target) {}
    public int trip() { return 0; }
    public Integer goalsMove() { return null; }
    public boolean isSleeping() { return false; }
    public boolean inFaint() { return false; }
    public boolean perished() { return false; }
    public boolean ordered() { return false; }
}
