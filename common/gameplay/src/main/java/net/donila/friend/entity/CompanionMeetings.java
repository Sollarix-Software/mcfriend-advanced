package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.entity.PlayerRelations.Greeting;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.mind.Settings;

/** A short scene between idle companions. The regular task remains in place while the scene runs. */
public final class CompanionMeetings {
    private static final int RANGE = 10;
    private static final int COOLDOWN_TICKS = 1200;
    private static final int GREETING_TICKS = 65;
    private static final int SCENE_TICKS = 174;
    private static final Game[] GAMES = {Game.DANCE, Game.TAG, Game.HIDE};
    private long next;
    private long nextSearch;
    private long nextLook;
    private long nextGreeting;
    private int nextGame;
    private Scene scene;

    public boolean tick(BoryaEntity who) {
        long time = MeetingWorld.time(who);
        if (CompanionVisits.busy(who)) return CompanionVisits.guest(who);
        boolean playing = play(who, time);
        if (time >= nextLook && !who.isSleeping() && !who.inFaint() && !who.perished()) {
            nextLook = time + 20;
            boolean available = !playing && enabled() && MeetingWorld.grounded(who) && !who.bubble().say()
                && ready(who, false);
            Appearance.viewers(who).forEach(player -> {
                if (!player.isAlive() || player.isSpectator() || player.distanceTo(who) > RANGE
                        || !MeetingWorld.visible(who, player)) return;
                UUID id = CompanionWorld.id(player);
                Greeting greeting = who.relations().see(id, time);
                if (greeting == null) return;
                if (who.greet() || greeting == Greeting.FIRST && who.ownedById(id)) {
                    who.relations().greeted(id);
                    return;
                }
                if (!available || time < nextGreeting || who.refusesHelp(player)) return;
                if (LivingSocial.greetVisitor(who, id, time)
                        || CompanionInteraction.greet(who, greeting, player.getName().getString(), () -> who.answer4 = player)) {
                    who.relations().greeted(id);
                    LivingSocial.record(who, id, "greeting", "");
                    nextGreeting = time + 160;
                    if (greeting == Greeting.CLOSE) who.startGesture(BoryaGesture.CHEER);
                    else if (greeting != Greeting.WARY && greeting != Greeting.DISTRUST) who.startGesture(BoryaGesture.WAVE);
                }
            });
        }
        return playing;
    }

    private boolean play(BoryaEntity who, long time) {
        if (scene != null) {
            if (!scene.valid()) {
                scene.finish();
                return false;
            }
            if (scene.first == who) scene.play(time);
            return scene != null;
        }
        if (!who.ownerId().isPresent() || time < next || time < nextSearch || !MeetingWorld.grounded(who) || !enabled()) return false;
        nextSearch = time + 5;
        if (!ready(who)) return false;
        BoryaEntity partner = null;
        double best = RANGE * RANGE;
        for (BoryaEntity other : MeetingWorld.nearby(who, RANGE)) {
            if (other == who || CompanionVisits.busy(other) || other.meetings.scene != null || other.meetings.next > time
                    || !MeetingWorld.grounded(other) || !ready(other) || other.bubble().say() || !MeetingWorld.visible(who, other)) continue;
            double distance = MeetingWorld.distanceSquared(who, other);
            if (distance < best) {
                best = distance;
                partner = other;
            }
        }
        if (who.bubble().say()) return false;
        if (partner == null) {
            nextSearch = time + 40;
            return false;
        }
        next = time + COOLDOWN_TICKS;
        Game game = GAMES[nextGame];
        nextGame = (nextGame + 1) % GAMES.length;
        Scene meeting = new Scene(who, partner, time, CompanionVisits.scene(who, partner, time, game));
        scene = meeting;
        partner.meetings.scene = meeting;
        partner.meetings.next = time + COOLDOWN_TICKS;
        who.startGesture(BoryaGesture.WAVE);
        partner.startGesture(BoryaGesture.WAVE);
        who.bubble().say2(LivingSocial.meeting(who, partner, "Привет, поиграем?"), "спокойно", this);
        partner.bubble().say2(LivingSocial.meeting(partner, who, "Давай, только недолго."), "спокойно", partner.meetings);
        return true;
    }

    void cancel() {
        if (scene != null) scene.finish();
    }

    private static boolean enabled() {
        return Settings.get().companionMeetings;
    }

    static boolean ready(BoryaEntity who) {
        return ready(who, true);
    }

    private static boolean ready(BoryaEntity who, boolean requireOwner) {
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(who)) {
            return MeetingWorld.aiEnabled(who) && (!requireOwner || who.ownerId().isPresent()
                && who.nearbyOwner(24.0) != null) && who.freeForMeeting();
        }
    }

    enum Game {
        DANCE("Смотри, какой танец!"), TAG("Догоняй!"), HIDE("Я спрячусь, а ты ищи!"),
        REUNION("Давай больше так надолго не расставаться!"), FIRE("Погреемся у костра?"),
        RIVALS("Спорим, ты меня не догонишь?");
        final String line;
        Game(String line) { this.line = line; }
    }

    private static final class Scene {
        final BoryaEntity first, second;
        final long start;
        final Game game;

        Scene(BoryaEntity first, BoryaEntity second, long start, Game game) {
            this.first = first;
            this.second = second;
            this.start = start;
            this.game = game;
        }

        boolean valid() {
            return MeetingWorld.together(first, second)
                && MeetingWorld.distanceSquared(first, second) <= 20 * 20 && ready(first) && ready(second) && enabled();
        }

        void play(long now) {
            long elapsed = now - start;
            if (elapsed >= SCENE_TICKS) {
                finish();
                return;
            }
            if (elapsed == GREETING_TICKS) {
                first.bubble().fallSilent();
                boolean gift = CompanionVisits.exchange(first, second, now);
                first.bubble().say2(gift ? "Друзья делятся находками!" : game.line, "спокойно", first.meetings);
            }
            if (elapsed < GREETING_TICKS || (elapsed - GREETING_TICKS) % 20 != 0) return;
            switch (game) {
                case DANCE:
                    first.startGesture(BoryaGesture.DANCE);
                    second.startGesture(BoryaGesture.DANCE);
                    break;
                case REUNION:
                    if (MeetingWorld.distanceSquared(first, second) > 6) MeetingWorld.move(first, second, 1, 2);
                    else if (elapsed == GREETING_TICKS || elapsed == GREETING_TICKS + 60) {
                        first.startGesture(BoryaGesture.CHEER);
                        second.startGesture(BoryaGesture.CHEER);
                    }
                    break;
                case FIRE:
                    if (elapsed == GREETING_TICKS) {
                        first.startGesture(BoryaGesture.STRETCH);
                        second.startGesture(BoryaGesture.STRETCH);
                    }
                    break;
                case RIVALS:
                    if (elapsed >= GREETING_TICKS + 80) {
                        if (elapsed == GREETING_TICKS + 80) {
                            BoryaEntity winner = MeetingWorld.distanceSquared(first, second) <= 6 ? second : first;
                            winner.startGesture(BoryaGesture.CHEER);
                        }
                        break;
                    }
                    MeetingWorld.move(first, first, 3, 5);
                    MeetingWorld.move(second, first, 1, 2);
                    break;
                case TAG:
                    boolean switchRoles = elapsed >= GREETING_TICKS + 40;
                    BoryaEntity runner = switchRoles ? second : first;
                    BoryaEntity chaser = switchRoles ? first : second;
                    MeetingWorld.move(runner, runner, 3, 5);
                    MeetingWorld.move(chaser, runner, 1, 2);
                    break;
                case HIDE:
                    if (elapsed == GREETING_TICKS && !MeetingWorld.hide(first, second, 4, 7)) {
                        MeetingWorld.move(first, first, 4, 7);
                    }
                    if (elapsed >= GREETING_TICKS + 40) MeetingWorld.move(second, first, 1, 2);
                    break;
            }
        }

        void finish() {
            first.meetings.scene = null;
            second.meetings.scene = null;
            first.stop();
            second.stop();
            if (first.bubble().my(first.meetings)) first.bubble().fallSilent();
            if (second.bubble().my(second.meetings)) second.bubble().fallSilent();
        }
    }
}
