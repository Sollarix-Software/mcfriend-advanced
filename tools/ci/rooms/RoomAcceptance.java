package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Real flood fill, access decisions, decoration budget and keepsake tracking on a block grid. */
public final class RoomAcceptance {
    private static void require(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static void rejected(SocialWorld w, String reason) {
        PersonalRoom room = new PersonalRoom();
        room.action(w, "life_room");
        require(room.bed() == PersonalRoom.NONE && w.who.assigned == 0, reason);
    }

    private static PersonalRoom reload(PersonalRoom room) {
        PersonalRoom restored = new PersonalRoom();
        restored.read(room.write());
        return restored;
    }

    public static void main(String[] args) {
        BoryaEntity who = new BoryaEntity();
        SocialWorld w = who.world;
        w.width = 2;
        rejected(w, "2x3 room");
        w.width = 3;
        w.door = false;
        rejected(w, "no door");
        w.door = true;
        w.roofHole = true;
        rejected(w, "open roof");
        w.roofHole = false;
        w.floorHole = true;
        rejected(w, "open floor");
        w.floorHole = false;
        w.unloaded = SocialWorld.GIFTS;
        rejected(w, "unloaded corner");
        w.unloaded = PersonalRoom.NONE;
        w.foreign = SocialWorld.BED;
        rejected(w, "foreign room");
        w.foreign = PersonalRoom.NONE;
        PersonalRoom room = new PersonalRoom();
        room.action(w, "life_room");
        require(room.bed() == SocialWorld.BED && who.assigned == 1 && room.guestFloor(w).size() == 9, "3x3 room");

        w.aim = SocialWorld.GIFTS;
        w.foreign = w.aim;
        room.action(w, "life_chest");
        require(!room.storeGift(w) && who.personal == PersonalRoom.NONE, "other companion's chest");
        w.foreign = PersonalRoom.NONE;
        w.doubleOutside = true;
        room.action(w, "life_chest");
        require(who.personal == PersonalRoom.NONE, "second half outside");
        w.doubleOutside = false;
        room.action(w, "life_chest");
        require(who.personal == SocialWorld.GIFTS, "dedicated gifts chest");
        room.action(w, "life_decor");
        require(who.supplies == PersonalRoom.NONE, "one chest used twice");
        w.locked = SocialWorld.GIFTS;
        require(!room.storeGift(w), "locked gifts chest");
        w.locked = PersonalRoom.NONE;
        require(room.storeGift(w) && w.gifts[1].count == 1 && w.gifts[0].count == 4, "one gift in empty slot");
        require(!room.storeGift(w), "full chest");
        room = reload(room);
        require(!room.take(SocialWorld.SUPPLIES, 1) && !room.take(SocialWorld.GIFTS, 0)
                && !room.take(SocialWorld.GIFTS, -1) && !room.take(SocialWorld.GIFTS, 65), "wrong slot or container");
        require(room.take(SocialWorld.GIFTS, 1) && !room.take(SocialWorld.GIFTS, 1), "withdrawal counted twice");
        room = reload(room);
        require(!room.take(SocialWorld.GIFTS, 1), "withdrawal after save");

        w.aim = SocialWorld.SUPPLIES;
        room.tick(who, 0);
        require(w.placed.isEmpty(), "decorated without consent");
        room.action(w, "life_decor");
        require(who.supplies == SocialWorld.SUPPLIES, "decorations chest");
        w.griefing = false;
        room.tick(who, 600);
        w.griefing = true;
        w.nearby = false;
        room.tick(who, 1200);
        w.nearby = true;
        w.foreign = w.aim;
        room.tick(who, 1800);
        w.foreign = PersonalRoom.NONE;
        w.locked = w.aim;
        room.tick(who, 2400);
        w.locked = PersonalRoom.NONE;
        require(w.placed.isEmpty() && w.supplies[1].count == 3, "decoration bypassed permission");
        room.tick(who, 3000);
        require(w.placed.size() == 1 && w.supplies[1].count == 2 && w.supplies[0].count == 8,
            "single decoration and exact debit");
        require(!w.placed.containsKey(w.offset(SocialWorld.DOOR, 0, 0, 1)) && who.messages == 1, "door clearance");
        w.supplies[1] = new Stack("minecraft:lantern", 2);
        room = reload(room);
        room.tick(who, 3600);
        require(room.comfort >= 4 && w.supplies[1].count == 2, "saved cooldown");
        room.action(w, "life_decor_off");
        room = reload(room);
        room.tick(who, 6000);
        require(w.placed.size() == 1 && w.supplies[1].count == 2, "revoked decorating permission");
        room.action(w, "life_decor");
        w.refusePlacement = true;
        room.tick(who, 6600);
        require(w.supplies[1].count == 2 && who.messages == 1, "failed placement charged");
        w.noBed = true;
        room.tick(who, 7200);
        require(room.bed() == PersonalRoom.NONE && who.personal == PersonalRoom.NONE
                && who.supplies == PersonalRoom.NONE && !room.storeGift(w), "removed bed kept claims");
        System.out.println("CI_ROOMS_OK");
    }
}

final class Stack {
    final String item;
    int count;
    Stack(String item, int count) { this.item = item; this.count = count; }
    boolean isEmpty() { return count == 0; }
}

final class SocialWorld {
    static final long BED = at(11, 0, 11), GIFTS = at(10, 0, 12), SUPPLIES = at(12, 0, 12), DOOR = at(11, 0, 9);
    final BoryaEntity who;
    final Object player = new Object();
    final Map<Long,String> placed = new HashMap<>();
    final Stack[] gifts = {new Stack("minecraft:stone", 4), new Stack("", 0)};
    final Stack[] supplies = {new Stack("minecraft:diamond", 8), new Stack("minecraft:red_carpet", 3)};
    int width = 3;
    boolean door = true, nearby = true, griefing = true;
    boolean doubleOutside, roofHole, floorHole, noBed, refusePlacement;
    long aim, foreign = PersonalRoom.NONE, locked = PersonalRoom.NONE, unloaded = PersonalRoom.NONE;

    SocialWorld(BoryaEntity who) { this.who = who; }
    static long at(int x, int y, int z) { return x + (z * 64L) + (y * 4096L); }
    long offset(long p, int x, int y, int z) { return p + at(x, y, z); }
    static SocialWorld visit(BoryaEntity who, UUID player) { return who.world; }
    static String dimension(BoryaEntity who) { return "test"; }
    UUID id() { return SharedAccess.owner(who); }
    long bed() { return noBed ? PersonalRoom.NONE : BED; }
    boolean bedroom(long pos) { return bedBlock(pos); }
    boolean bedBlock(long pos) { return !noBed && pos == BED; }
    boolean loaded(long p) { return p != unloaded; }
    boolean allowed(long p) { return loaded(p) && p != locked; }
    boolean door(long p) { return door && p == DOOR; }
    boolean solid(long p) {
        int x = (int)(p & 63), y = (int)(p >> 12), z = (int)((p >> 6) & 63);
        if (x < 10 || x >= 10 + width || z < 10 || z > 12) return p != DOOR || !door;
        boolean corner = x == 10 && z == 10;
        return y == -1 && !(corner && floorHole) || y == 3 && !(corner && roofHole);
    }
    boolean air(long p) { return !bedBlock(p) && !solid(p) && chest(p) == null && !placed.containsKey(p); }
    long target() { return aim; }
    long other(long pos) { return doubleOutside ? at(9, 0, 12) : pos; }
    int light(long p) { return 12; }
    double distance(long p) { return 4; }
    String block(long p) { return placed.getOrDefault(p, "air"); }
    boolean close(double range) { return nearby; }
    boolean griefing() { return griefing; }
    Stack[] chest(long p) { return !allowed(p) ? null : p == GIFTS ? gifts : p == SUPPLIES ? supplies : null; }
    int size(Stack[] chest) { return chest.length; }
    Stack slot(Stack[] chest, int index) { return chest[index]; }
    String itemId(Stack stack) { return stack.item; }
    boolean storeOne(Stack[] chest, int index) {
        if (!chest[index].isEmpty()) return false;
        chest[index] = new Stack("minecraft:poppy", 1);
        return true;
    }
    boolean place(Stack[] chest, int index, long pos) {
        if (refusePlacement || !air(pos) || chest[index].isEmpty()) return false;
        chest[index].count--;
        placed.put(pos, chest[index].item.substring(10));
        return true;
    }
}

final class BoryaEntity {
    final SocialWorld world = new SocialWorld(this);
    final BoryaEntity life = this;
    final SocialLife story = new SocialLife();
    int assigned, messages;
    long personal, supplies;
    BoryaEntity home() { return this; }
    Object primaryHome() { return this; }
    BoryaEntity bed() { return this; }
    long where() { return world.bed(); }
    void assigned2(BoryaEntity who, long bed) { assigned++; }
    boolean byHome() { return true; }
    boolean freeForMeeting() { return true; }
}

final class SharedAccess {
    static UUID owner(BoryaEntity who) { return new UUID(0, 1); }
}

final class RoomClaims {
    static boolean taken(BoryaEntity who, Set<Long> cells) { return cells.contains(who.world.foreign); }
    static void update(BoryaEntity who, String dimension, long bed, long personal, long supplies) {
        who.personal = personal;
        who.supplies = supplies;
    }
}

final class LivingSocial {
    static void record(BoryaEntity who, UUID actor, String event, String detail) {}
    static void tell(SocialWorld w, String message) { w.who.messages++; }
}
