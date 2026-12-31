package net.donila.friend.entity;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.drop.Drops;

final class CompanionWorld {
    static UUID id(Visitor visitor) { return visitor.id; }
    static UUID id(BoryaEntity who) { return who.id; }
}

final class CompanionLife {
    final CompanionVisits visits = new CompanionVisits();
    final PersonalRoom room = new PersonalRoom();
    final SocialLife story = new SocialLife();
}

final class PersonalRoom {
    static final long NONE = Long.MIN_VALUE;
    long bed() { return 1; }
    static int category(String item) { return 1; }
    Set<Long> guestFloor(SocialWorld w) { return new LinkedHashSet<>(Arrays.asList(1L, 2L, 3L)); }
}

final class RoomClaims {
    static boolean occupied;
    static boolean reservedBed(BoryaEntity who, long bed) { return occupied; }
}

final class VisitWorld {
    static boolean lit, night, taken;
    static int distractions, gifts;
    static Object find(BoryaEntity who, Drops.Taken pickup) { return pickup; }
    static boolean give(BoryaEntity a, BoryaEntity b, Object item, int count) { ++gifts; return count == 1; }
    static boolean campfire(SocialWorld w, long cell) { return lit; }
    static boolean distract(BoryaEntity a, BoryaEntity b) { ++distractions; return true; }
    static boolean night(SocialWorld w) { return night; }
    static boolean freeBed(SocialWorld w, long cell) { return !taken && cell == 2; }
    static void walk(BoryaEntity who, long pos) { throw new AssertionError("already near"); }
    static void sleep(BoryaEntity who, long pos) { who.asleep = true; }
}

final class SocialWorld {
    final Object player;
    static boolean visible = true;
    static int messages;
    SocialWorld(BoryaEntity who, Object player) { this.player = player; }
    static SocialWorld visit(BoryaEntity who, UUID id) { return new SocialWorld(who, id); }
    static String dimension(BoryaEntity who) { return "test"; }
    static long position(BoryaEntity who) { return 0; }
    UUID id() { return (UUID)player; }
    boolean close(double range) { return visible; }
    long bed() { return 1; }
    long offset(long pos, int x, int y, int z) { return pos + x + y + z; }
    boolean loaded(long p) { return true; }
    boolean allowed(long p) { return true; }
    long distance(long p) { return 1; }
    boolean bedroom(long p) { return p == 1 || p == 2; }
    boolean air(long p) { return p >= 3; }
    String block(long p) { return "lantern"; }
    void tell(String text) { ++messages; }
}
