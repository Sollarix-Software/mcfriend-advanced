package net.donila.friend.entity;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import net.donila.friend.module.PlayerHits;
import net.donila.friend.entity.PlayerRelations.Greeting;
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
        Visitor alice = new Visitor(), bob = new Visitor();
        Appearance.players.add(alice);
        Appearance.players.add(bob);
        check(!tick(a, 3700) && a.say() && a.answer4 == alice && a.greeting == Greeting.FIRST);
        a.fallSilent();
        check(!tick(a, 3800) && !a.say());
        check(!tick(a, 3860) && a.answer4 == bob && a.greeting == Greeting.FIRST);
        a.fallSilent();
        check(!tick(a, 4200) && !a.say());
        check(!tick(a, 4600) && !a.say());
        a.relations.rescued(alice.id);
        a.relations.hit(bob.id, 4500);
        a.relations.hit(bob.id, 4550);
        a.owned = false;
        check(!tick(a, 5200) && a.answer4 == alice && a.greeting == Greeting.CLOSE && a.gesture == BoryaGesture.CHEER);
        a.fallSilent();
        check(!tick(a, 5360) && a.answer4 == bob && a.greeting == Greeting.WARY);
        a.fallSilent();
        Appearance.players.clear();
        Appearance.players.add(alice);
        alice.visible = false;
        Visitor passerby = new Visitor();
        passerby.spectator = true;
        Appearance.players.add(passerby);
        check(!tick(a, 6200) && !a.say());
        alice.visible = true;
        alice.spectator = true;
        check(!tick(a, 6300) && !a.say());
        alice.spectator = false;
        check(!tick(a, 6400) && a.say());
        check(!a.relations.knows(passerby.id));
        check(b.relations.see(alice.id, 6400) == Greeting.FIRST);
        check(b.relations.trust(alice.id).value() == 5);
        relations(alice.id, bob.id);
        System.out.println("CI_MEETINGS_OK");
    }

    private static void relations(UUID alice, UUID bob) {
        PlayerRelations memory = new PlayerRelations();
        check(!memory.friend(alice) && !memory.avoids(alice) && !memory.knows(alice));
        check(memory.trust(alice).value() == 5 && !memory.knows(alice));
        check(memory.see(alice, 0) == Greeting.FIRST);
        memory.greeted(alice);
        check(memory.see(alice, 100) == null && memory.see(alice, 700) == Greeting.KNOWN);
        memory.gift(alice, true, 700);
        memory.gift(alice, true, 701);
        memory.response(alice, 0.5, true, 701);
        memory.gift(bob, false, 701);
        check(memory.see(alice, 702) == Greeting.WARM && memory.trust(alice).value() == 6);
        check(memory.trust(bob).value() == 5.5);
        check(memory.friend(alice) && !memory.friend(bob) && !memory.avoids(alice));
        memory.rescued(alice);
        for (int i = 0; i < 10; i++) memory.hit(bob, 702);
        check(memory.trust(bob).value() == 0 && memory.see(bob, 703) == null);
        check(memory.avoids(bob) && !memory.friend(bob) && memory.friend(alice));
        check(memory.hitThreshold(bob, 3) == 2 && memory.hitThreshold(alice, 3) == 4);
        PlayerHits hits = new PlayerHits();
        for (int i = 1; i <= 4; i++) {
            long now = 703 + i;
            int threshold = hits.threshold(alice, now, memory.hitThreshold(alice, 3));
            check(threshold == 4 && hits.hit(alice, now, threshold) == i);
            memory.hit(alice, now);
            check(hits.refuses(alice, now) == (i == 4) && !hits.refuses(bob, now));
        }
        check(hits.threshold(alice, 2000, memory.hitThreshold(alice, 3)) == 3);
        memory.apologized(alice);
        check(memory.trust(alice).value() == 5.5);
        PlayerRelations copy = new PlayerRelations();
        memory.forEach((id, e) -> copy.restore(id, e.trust.value(), e.lastSeen, e.nextGift, 750));
        copy.gift(alice, true, 1899);
        check(copy.trust(alice).value() == 5.5 && copy.trust(bob).value() == 0);
        check(copy.see(bob, 1899) == Greeting.DISTRUST);
        copy.gift(alice, true, 1900);
        check(copy.trust(alice).value() == 6.5);
        check(copy.friend(alice) && copy.avoids(bob));
        copy.rescued(bob);
        copy.apologized(bob);
        check(copy.avoids(bob));
        copy.apologized(bob);
        check(!copy.avoids(bob) && !copy.friend(bob) && copy.trust(bob).value() == 4);
        copy.hit(alice, 1950);
        check(!copy.friend(alice) && !copy.avoids(alice));
        copy.restore(bob, 500, 3000, 9000, 2000);
        check(copy.trust(bob).value() == 10);
    }
}

final class Visitor {
    final UUID id = UUID.randomUUID();
    boolean visible = true, spectator;
    boolean isAlive() { return true; }
    boolean isSpectator() { return spectator; }
    double distanceTo(BoryaEntity who) { return 3; }
    Visitor getName() { return this; }
    String getString() { return id.toString(); }
}

final class Appearance {
    static final java.util.List<Visitor> players = new java.util.ArrayList<>();
    static java.util.List<Visitor> viewers(BoryaEntity who) { return players; }
}

final class CompanionWorld {
    static UUID id(Visitor visitor) { return visitor.id; }
}

final class CompanionInteraction {
    static boolean greet(BoryaEntity who, Greeting greeting, String name, Runnable look) {
        look.run();
        if (!who.answer4.getString().equals(name)) throw new AssertionError();
        who.speaker = who;
        who.greeting = greeting;
        return true;
    }
}

final class BoryaEntity {
    final PlayerRelations relations = new PlayerRelations();
    Visitor answer4;
    Greeting greeting;
    PlayerRelations relations() { return relations; }
    boolean ownedById(UUID id) { return false; }
    boolean refusesHelp(Visitor player) { return false; }
    boolean isSleeping() { return false; }
    boolean inFaint() { return false; }
    boolean perished() { return false; }
    boolean greet() { return false; }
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
    static BoryaEntity partner;
    static long time(BoryaEntity who) { return now; }
    static boolean aiEnabled(BoryaEntity who) { return true; }
    static boolean grounded(BoryaEntity who) { return true; }
    static boolean visible(BoryaEntity a, BoryaEntity b) { return true; }
    static boolean together(BoryaEntity a, BoryaEntity b) { return true; }
    static boolean visible(BoryaEntity who, Visitor player) { return player.visible; }
    static double distanceSquared(BoryaEntity a, BoryaEntity b) { return 16; }
    static Iterable<BoryaEntity> nearby(BoryaEntity who, int range) { return Collections.singleton(partner); }
    static void move(BoryaEntity who, BoryaEntity center, int inner, int outer) { who.target = center; }
    static boolean hide(BoryaEntity first, BoryaEntity second, int inner, int outer) {
        if (inner != 4 || outer != 7) throw new AssertionError("hide radius");
        first.hidden = true;
        return true;
    }
}
