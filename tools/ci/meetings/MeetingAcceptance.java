package net.donila.friend.entity;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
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
        b.ready = true;
        a.life.story.encounter(b.id, "B", true, 3901 - 20 * SocialLife.DAY).points = 80;
        b.life.story.encounter(a.id, "A", true, 3901).points = 80;
        check(tick(a, 3901) && tick(a, 3966) && a.target == b);
        MeetingWorld.distance = 4;
        check(tick(a, 4026) && a.gesture == BoryaGesture.CHEER && b.gesture == a.gesture);
        check(!tick(a, 4075));
        a.life.story.contact(b.id).seen = 3901;
        VisitWorld.lit = true;
        check(tick(a, 5101) && tick(a, 5166) && a.gesture == BoryaGesture.STRETCH);
        check(!tick(a, 5275));
        VisitWorld.lit = false;
        a.life.story.traits[0] = SocialLife.Trait.COMPETITIVE;
        // The next two default scenes are hide-and-seek and dance. A competitive tag becomes a race.
        check(CompanionVisits.scene(a, b, 6301, CompanionMeetings.Game.TAG) == CompanionMeetings.Game.RIVALS);
        check(tick(a, 6301) && !tick(a, 6475) && tick(a, 7501) && !tick(a, 7675));
        check(tick(a, 8701) && tick(a, 8766) && a.target == a && b.target == a);
        check(tick(a, 8846) && b.gesture == BoryaGesture.CHEER);
        Settings.get().companionMeetings = false;
        check(!tick(a, 8847) && !a.say() && !b.say());
        verifyVisits(a, b);
        System.out.println("CI_MEETINGS_OK");
    }

    private static void verifyVisits(BoryaEntity host, BoryaEntity guest) {
        String invite = "life_visit_invite_" + guest.id;
        String accept = "life_visit_accept_" + host.id;
        String stay = "life_visit_stay_" + host.id;
        String night = "life_visit_night_" + guest.id;
        check(!CompanionVisits.choose(host, host.owner, invite));
        Settings.get().companionMeetings = true;
        check(!CompanionVisits.choose(host, guest.owner, invite));
        SocialWorld.visible = false;
        check(!CompanionVisits.choose(host, host.owner, invite));
        SocialWorld.visible = true;
        check(CompanionVisits.choose(host, host.owner, invite));
        check(!CompanionVisits.busy(host) && !CompanionVisits.busy(guest));
        MeetingWorld.partner = host;
        check(!CompanionVisits.choose(guest, host.owner, accept));
        check(!CompanionVisits.choose(guest, guest.owner, stay));
        check(CompanionVisits.choose(guest, guest.owner, accept));
        check(CompanionVisits.guest(guest) && !CompanionVisits.guest(host));
        CompanionVisits.tick(guest);
        check(host.life.story.remembers("visit") && guest.life.story.remembers("visit"));
        check(!CompanionVisits.choose(host, guest.owner, "life_visit_stop"));
        check(CompanionVisits.choose(host, host.owner, "life_visit_stop"));
        check(!CompanionVisits.busy(guest) && !CompanionVisits.choose(guest, guest.owner, accept));
        MeetingWorld.now += 1300;
        MeetingWorld.partner = guest;
        check(!CompanionVisits.choose(host, host.owner, night));
        VisitWorld.night = true;
        RoomClaims.occupied = true;
        check(!CompanionVisits.choose(host, host.owner, night));
        RoomClaims.occupied = false;
        check(CompanionVisits.choose(host, host.owner, night));
        MeetingWorld.partner = host;
        VisitWorld.taken = true;
        check(!CompanionVisits.choose(guest, guest.owner, stay));
        VisitWorld.taken = false;
        check(!CompanionVisits.choose(guest, guest.owner, accept));
        check(CompanionVisits.choose(guest, guest.owner, stay));
        CompanionVisits.tick(guest);
        check(guest.asleep && CompanionVisits.sleeping(guest) && !host.asleep);
        check(host.life.story.remembers("overnight") && guest.life.story.remembers("overnight"));
        VisitWorld.night = false;
        CompanionVisits.tick(guest);
        check(!guest.asleep && !CompanionVisits.busy(host));
        MeetingWorld.partner = guest;
        MeetingWorld.now += 1200;
        check(CompanionVisits.choose(host, host.owner, invite));
        MeetingWorld.partner = host;
        MeetingWorld.now += 1200;
        check(!CompanionVisits.choose(guest, guest.owner, accept));
        int before = SocialWorld.messages;
        host.fainted = true;
        CompanionVisits.tick(guest);
        check(SocialWorld.messages == before + 1);
        host.fainted = false;
        MeetingWorld.now += 20;
        CompanionVisits.tick(guest);
        check(VisitWorld.distractions == 0);
        net.donila.friend.skills.FightProgress.trained = true;
        MeetingWorld.now += 20;
        CompanionVisits.tick(guest);
        check(VisitWorld.distractions == 1 && WorldSkills.active == null);
        check(!CompanionVisits.exchange(guest, host, MeetingWorld.now));
        CompanionVisits.found(host, new net.donila.friend.drop.Drops.Taken());
        check(CompanionVisits.exchange(guest, host, MeetingWorld.now));
        check(!CompanionVisits.exchange(guest, host, MeetingWorld.now) && VisitWorld.gifts == 1);
    }
}

final class BoryaEntity {
    final CompanionMeetings meetings = new CompanionMeetings();
    boolean owned = true, ready = true, stopped, hidden;
    Object speaker;
    BoryaGesture gesture;
    BoryaEntity target;
    final UUID owner = UUID.randomUUID(), id = UUID.randomUUID();
    final CompanionLife life = new CompanionLife();
    boolean ordered, asleep, fainted;
    Optional<UUID> ownerId() { return owned ? Optional.of(owner) : Optional.empty(); }
    boolean ownedById(UUID viewer) { return owned && owner.equals(viewer); }
    boolean isAlive() { return true; }
    boolean perished() { return false; }
    boolean hasBagOverflow() { return false; }
    boolean isSleeping() { return asleep; }
    boolean inFaint() { return fainted; }
    boolean wounded() { return false; }
    boolean justHurt() { return false; }
    boolean isOnFire() { return false; }
    boolean inWater() { return false; }
    boolean ridingVehicle() { return false; }
    boolean withoutDoes() { return true; }
    Object getTarget() { return null; }
    BoryaEntity getName() { return this; }
    String getString() { return "cat"; }
    void earReaction(int reaction, int ticks) {}
    void sleep(boolean state) {}
    void endCompanionSleep() { asleep = false; }
    void cancelMeeting() { meetings.cancel(); }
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

final class LivingSocial {
    static boolean has(BoryaEntity who, SocialLife.Trait trait) { return who.life.story.has(trait); }
    static String tr(UUID viewer, String line) { return line; }
    static String meeting(BoryaEntity who, BoryaEntity other, String fallback) { return fallback; }
}

final class MeetingWorld {
    static long now;
    static double distance = 16;
    static boolean visitor;
    static BoryaEntity partner;
    static long time(BoryaEntity who) { return now; }
    static boolean aiEnabled(BoryaEntity who) { return true; }
    static boolean grounded(BoryaEntity who) { return true; }
    static boolean visible(BoryaEntity a, BoryaEntity b) { return true; }
    static boolean together(BoryaEntity a, BoryaEntity b) { return true; }
    static boolean hasVisitor(BoryaEntity who, int range) { return visitor; }
    static double distanceSquared(BoryaEntity a, BoryaEntity b) { return distance; }
    static Iterable<BoryaEntity> nearby(BoryaEntity who, int range) { return Collections.singleton(partner); }
    static void move(BoryaEntity who, BoryaEntity center, int inner, int outer) { who.target = center; }
    static boolean hide(BoryaEntity first, BoryaEntity second, int inner, int outer) {
        if (inner != 4 || outer != 7) throw new AssertionError("hide radius");
        first.hidden = true;
        return true;
    }
}
