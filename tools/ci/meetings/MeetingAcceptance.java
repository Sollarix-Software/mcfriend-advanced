package net.donila.friend.entity;

import java.util.Collections;
import java.util.Optional;
import net.donila.friend.mind.Settings;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.skills.WorldSkills;

/** Exercise the production scene on a deterministic clock with no Minecraft runtime. */
public final class MeetingAcceptance {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static boolean tick(BoryaEntity who, long now) {
        MeetingWorld.now = now;
        boolean playing = who.meetings.tick(who);
        check(WorldSkills.active == null);
        return playing;
    }

    public static void main(String[] args) {
        BoryaEntity a = new BoryaEntity(), b = new BoryaEntity();
        MeetingWorld.partner = b;
        check(!tick(a, 0));
        Settings.get().companionMeetings = true;
        a.owned = false;
        check(!tick(a, 1));
        a.owned = true;
        b.ready = false;
        check(!tick(a, 2));
        b.ready = true;
        check(tick(a, 100) && tick(b, 100));
        check(a.gesture == BoryaGesture.WAVE && b.gesture == a.gesture);
        check(tick(a, 165) && a.gesture == BoryaGesture.DANCE && b.gesture == a.gesture);
        check(!tick(a, 274) && !a.say() && !b.say() && a.stopped && b.stopped);
        check(!tick(a, 1299) && tick(a, 1300));
        check(tick(a, 1365) && a.target == a && b.target == a);
        check(tick(a, 1405) && a.target == b && b.target == b);
        b.speaker = b;
        b.meetings.cancel();
        check(!tick(a, 1406) && b.say() && !a.say());
        b.fallSilent();
        check(tick(a, 2500) && tick(a, 2565) && a.hidden);
        check(tick(a, 2605) && b.target == a);
        b.ready = false;
        check(!tick(a, 2606) && !b.say());
        MeetingWorld.visitor = true;
        check(!tick(a, 3700) && a.say());
        a.fallSilent();
        check(!tick(a, 3800) && !a.say());
        System.out.println("CI_MEETINGS_OK");
    }
}

final class BoryaEntity {
    final CompanionMeetings meetings = new CompanionMeetings();
    boolean owned = true, ready = true, stopped, hidden;
    Object speaker;
    BoryaGesture gesture;
    BoryaEntity target;
    Optional<Boolean> ownerId() { return owned ? Optional.of(true) : Optional.empty(); }
    Object nearbyOwner(double radius) { return owned && radius == 24.0 ? this : null; }
    boolean freeForMeeting() {
        if (WorldSkills.active != this) throw new AssertionError();
        return ready;
    }
    void startGesture(BoryaGesture value) { gesture = value; }
    void stop() { stopped = true; }
    BoryaEntity bubble() { return this; }
    boolean say() { return speaker != null; }
    void say2(String text, String mood, Object source) { speaker = source; }
    boolean my(Object source) { return speaker == source; }
    void fallSilent() { speaker = null; }
}

final class MeetingWorld {
    static long now;
    static boolean visitor;
    static BoryaEntity partner;
    static long time(BoryaEntity who) { return now; }
    static boolean aiEnabled(BoryaEntity who) { return true; }
    static boolean grounded(BoryaEntity who) { return true; }
    static boolean visible(BoryaEntity a, BoryaEntity b) { return true; }
    static boolean together(BoryaEntity a, BoryaEntity b) { return true; }
    static boolean hasVisitor(BoryaEntity who, int range) { return visitor; }
    static double distanceSquared(BoryaEntity a, BoryaEntity b) { return 16; }
    static Iterable<BoryaEntity> nearby(BoryaEntity who, int range) { return Collections.singleton(partner); }
    static void move(BoryaEntity who, BoryaEntity center, int inner, int outer) { who.target = center; }
    static boolean hide(BoryaEntity first, BoryaEntity second, int inner, int outer) {
        if (inner != 4 || outer != 7) throw new AssertionError("hide radius");
        first.hidden = true;
        return true;
    }
}
