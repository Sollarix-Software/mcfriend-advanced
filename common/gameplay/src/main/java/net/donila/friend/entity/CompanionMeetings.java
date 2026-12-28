package net.donila.friend.entity;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.mind.Settings;

/** A short scene between idle companions. The regular task remains in place while the scene runs. */
public final class CompanionMeetings {
    private static final int RANGE = 10;
    private static final int COOLDOWN_TICKS = 1200;
    private static final int GREETING_TICKS = 65;
    private static final int SCENE_TICKS = 174;
    private long next;
    private long nextSearch;
    private long nextVisitor;
    private int nextGame;
    private Scene scene;

    public boolean tick(BoryaEntity who) {
        long time = MeetingWorld.time(who);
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
            if (other == who || other.meetings.scene != null || other.meetings.next > time
                    || !MeetingWorld.grounded(other) || !ready(other) || other.bubble().say() || !MeetingWorld.visible(who, other)) continue;
            double distance = MeetingWorld.distanceSquared(who, other);
            if (distance < best) {
                best = distance;
                partner = other;
            }
        }
        if (who.bubble().say()) return false;
        if (partner == null) {
            nextSearch = time + 20;
            if (time < nextVisitor) return false;
            if (MeetingWorld.hasVisitor(who, RANGE)) {
                nextVisitor = time + COOLDOWN_TICKS;
                who.startGesture(BoryaGesture.WAVE);
                who.bubble().say2("О, привет! Ты к нам в гости?", "спокойно", this);
            } else {
                nextSearch = time + 40;
            }
            return false;
        }
        next = time + COOLDOWN_TICKS;
        Scene meeting = new Scene(who, partner, time, Game.values()[nextGame++ % Game.values().length]);
        scene = meeting;
        partner.meetings.scene = meeting;
        partner.meetings.next = time + COOLDOWN_TICKS;
        who.startGesture(BoryaGesture.WAVE);
        partner.startGesture(BoryaGesture.WAVE);
        who.bubble().say2("Привет, поиграем?", "спокойно", this);
        partner.bubble().say2("Давай, только недолго.", "спокойно", partner.meetings);
        return true;
    }

    void cancel() {
        if (scene != null) scene.finish();
    }

    private static boolean enabled() {
        return Settings.get().companionMeetings;
    }

    private static boolean ready(BoryaEntity who) {
        try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(who)) {
            return MeetingWorld.aiEnabled(who) && who.ownerId().isPresent()
                && who.nearbyOwner(24.0) != null && who.freeForMeeting();
        }
    }

    private enum Game {
        DANCE("Смотри, какой танец!"), TAG("Догоняй!"), HIDE("Я спрячусь, а ты ищи!");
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
                first.bubble().say2(game.line, "спокойно", first.meetings);
            }
            if (elapsed < GREETING_TICKS || (elapsed - GREETING_TICKS) % 20 != 0) return;
            switch (game) {
                case DANCE:
                    first.startGesture(BoryaGesture.DANCE);
                    second.startGesture(BoryaGesture.DANCE);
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
