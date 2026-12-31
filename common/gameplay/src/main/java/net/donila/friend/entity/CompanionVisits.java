package net.donila.friend.entity;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.SocialLife.Contact;
import net.donila.friend.entity.SocialLife.Trait;
import net.donila.friend.mind.Settings;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.wheel.WheelShow.Answer;

/** Temporary invitations, guests and found items belong to a live entity, never a global player map. */
final class CompanionVisits {
    private static final int OFFER_TICKS = 1200;
    private static final int OFFER_COOLDOWN = 100;
    private UUID invited;
    private long offeredUntil;
    private long room;
    private boolean overnight;
    private Visit visit;
    private long checkAt;
    private long helpAt;
    private long callAt;
    private long giveAt;
    private Object found;
    private int count;

    private static CompanionVisits of(BoryaEntity who) { return who.life.visits; }

    private static boolean present(BoryaEntity who) {
        return who.ownerId().isPresent() && who.isAlive() && !who.perished()
            && MeetingWorld.aiEnabled(who) && who.nearbyOwner(24) != null;
    }

    private static boolean together(BoryaEntity who, BoryaEntity other, int range) {
        return who != other && MeetingWorld.together(who, other)
            && !who.ownerId().equals(other.ownerId()) && MeetingWorld.distanceSquared(who, other) <= range * range
            && present(who) && present(other);
    }

    private static boolean knows(BoryaEntity who, BoryaEntity other, int level) {
        Contact c = who.life.story.contact(CompanionWorld.id(other));
        return c != null && c.companion && c.level() >= level;
    }

    static void found(BoryaEntity who, Drops.Taken pickup) {
        if (!Settings.get().companionMeetings || !who.ownerId().isPresent() || who.ordered) return;
        Object item = VisitWorld.find(who, pickup);
        if (item != null) {
            of(who).found = item;
            of(who).count = pickup.what().getCount();
        }
    }

    private static boolean give(BoryaEntity who, BoryaEntity other, long now) {
        CompanionVisits state = of(who);
        if (state.found == null || state.giveAt > now || !knows(who, other, 3) || other.hasBagOverflow()) return false;
        Object item = state.found;
        state.found = null;
        if (!VisitWorld.give(who, other, item, state.count)) return false;
        state.giveAt = now + SocialLife.DAY;
        who.startGesture(BoryaGesture.WAVE);
        other.earReaction(EarStyle.JOY, 45);
        other.life.story.change(CompanionWorld.id(who), "gift", now);
        other.life.story.remember(now, "gift", who.getName().getString(), other.ownerId().orElse(null),
            SocialWorld.dimension(other), SocialWorld.position(other));
        return true;
    }

    static boolean exchange(BoryaEntity first, BoryaEntity second, long now) {
        if (MeetingWorld.distanceSquared(first, second) > 9 || !MeetingWorld.visible(first, second)) return false;
        boolean one = give(first, second, now);
        return give(second, first, now) || one;
    }

    private static boolean missed(BoryaEntity who, BoryaEntity other, long now) {
        Contact c = who.life.story.contact(CompanionWorld.id(other));
        return c != null && c.companion && c.level() == 5 && now - c.seen >= SocialLife.DAY * 20;
    }

    static CompanionMeetings.Game scene(BoryaEntity a, BoryaEntity b, long now, CompanionMeetings.Game fallback) {
        if (missed(a, b, now) || missed(b, a, now)) return CompanionMeetings.Game.REUNION;
        if (!knows(a, b, 2) || !knows(b, a, 2)) return fallback;
        SocialWorld world = SocialWorld.visit(a, a.ownerId().orElse(null));
        long center = SocialWorld.position(a);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -1; y <= 1; y++) {
            long cell = world.offset(center, x, y, z);
            if (world.loaded(cell) && VisitWorld.campfire(world, cell)
                    && SocialWorld.visit(b, b.ownerId().orElse(null)).distance(cell) < 25)
                return CompanionMeetings.Game.FIRE;
        }
        if (fallback == CompanionMeetings.Game.TAG && (LivingSocial.has(a, Trait.COMPETITIVE)
                || LivingSocial.has(b, Trait.COMPETITIVE))) return CompanionMeetings.Game.RIVALS;
        return fallback;
    }

    static void tick(BoryaEntity who) {
        CompanionVisits state = of(who);
        long now = MeetingWorld.time(who);
        if (state.visit != null) {
            state.visit.step(who, now);
            return;
        }
        if (!Settings.get().companionMeetings || now < state.checkAt || who.isSleeping() || who.inFaint()
                || !present(who) || who.ordered || who.getTarget() != null || !who.withoutDoes()) return;
        state.checkAt = now + 20;
        for (BoryaEntity other : MeetingWorld.nearby(who, 10)) {
            if (!together(who, other, 10) || !knows(who, other, 2) || !MeetingWorld.visible(who, other)) continue;
            if (other.inFaint()) {
                if (now < state.callAt) continue;
                state.callAt = now + 600;
                SocialWorld owner = SocialWorld.visit(other, other.ownerId().orElse(null));
                if (owner.player != null) owner.tell(LivingSocial.tr(owner.id(), "Мне нужна помощь! Мой друг зовёт тебя."));
                who.earReaction(EarStyle.ALERT, 40);
                who.startGesture(BoryaGesture.WAVE);
                return;
            }
            if (now < state.helpAt || who.wounded() || who.isOnFire() || who.inWater() || who.ridingVehicle()
                    || MeetingWorld.distanceSquared(who, other) > 36) continue;
            try (WorldSkills.Scope scope = WorldSkills.activate(who)) {
                if (!FightProgress.take("м1") && !FightProgress.take("б1")) continue;
                if (!VisitWorld.distract(who, other)) continue;
            }
            who.cancelMeeting();
            state.helpAt = now + 200;
            other.life.story.change(CompanionWorld.id(who), "protect", now);
            who.earReaction(EarStyle.ALERT, 45);
            return;
        }
    }

    static boolean busy(BoryaEntity who) { return of(who).visit != null; }

    static boolean guest(BoryaEntity who) {
        Visit visit = of(who).visit;
        return visit != null && who == visit.guest;
    }

    static boolean sleeping(BoryaEntity who) {
        return guest(who) && of(who).visit.asleep;
    }

    static boolean wake(BoryaEntity who) {
        if (!sleeping(who)) return false;
        of(who).visit.finish();
        return true;
    }

    private static boolean eligible(BoryaEntity a, BoryaEntity b) {
        return together(a, b, 16) && !busy(a) && !busy(b) && knows(a, b, 2) && knows(b, a, 2)
            && !a.inFaint() && !b.inFaint() && !a.isSleeping() && !b.isSleeping();
    }

    private static SocialWorld owner(BoryaEntity who) { return SocialWorld.visit(who, who.ownerId().orElse(null)); }

    private static boolean offer(BoryaEntity host, BoryaEntity guest, long now) {
        CompanionVisits state = of(host);
        return state.invited != null && state.invited.equals(CompanionWorld.id(guest))
            && now < state.offeredUntil && state.room == host.life.room.bed();
    }

    private static void option(List<Answer> options, UUID viewer, String command, String title, String name) {
        String group = LivingSocial.tr(viewer, "Общение…") + "/" + LivingSocial.tr(viewer, "В гостях…");
        options.add(new Answer("life_visit_" + command, LivingSocial.tr(viewer, title) + name, true, "", group));
    }

    static void options(BoryaEntity who, Object player, List<Answer> options) {
        SocialWorld w = new SocialWorld(who, player);
        if (!Settings.get().companionMeetings || !w.close(6) || !who.ownedById(w.id())) return;
        if (busy(who) || of(who).invited != null && MeetingWorld.time(who) < of(who).offeredUntil) {
            option(options, w.id(), "stop", "Отменить визит", "");
            if (busy(who)) return;
        }
        int shown = 0;
        for (BoryaEntity other : MeetingWorld.nearby(who, 16)) {
            if (!eligible(who, other)) continue;
            UUID id = CompanionWorld.id(other);
            String name = " · " + other.getName().getString();
            if (offer(other, who, MeetingWorld.time(who))) {
                boolean night = of(other).overnight;
                option(options, w.id(), (night ? "stay_" : "accept_") + id, night ? "Принять ночёвку" : "Пойти в гости", name);
            }
            if (who.life.room.bed() != PersonalRoom.NONE) {
                option(options, w.id(), "invite_" + id, "Пригласить в комнату", name);
                if (VisitWorld.night(w)) option(options, w.id(), "night_" + id, "Пригласить на ночёвку", name);
            }
            if (++shown >= 4) break;
        }
    }

    static boolean choose(BoryaEntity who, Object player, String id) {
        SocialWorld w = new SocialWorld(who, player);
        if (!Settings.get().companionMeetings || !w.close(6) || !who.ownedById(w.id())) return false;
        CompanionVisits state = of(who);
        if (id.equals("life_visit_stop")) {
            state.invited = null;
            if (state.visit != null) state.visit.finish();
            return true;
        }
        long now = MeetingWorld.time(who);
        if (busy(who) || !CompanionMeetings.ready(who)) return false;
        for (BoryaEntity other : MeetingWorld.nearby(who, 16)) {
            if (!eligible(who, other) || !CompanionMeetings.ready(other)) continue;
            UUID key = CompanionWorld.id(other);
            boolean night = id.equals("life_visit_night_" + key);
            if (night || id.equals("life_visit_invite_" + key)) {
                if (now < state.offeredUntil - OFFER_TICKS + OFFER_COOLDOWN || destination(who, night) == PersonalRoom.NONE) return false;
                state.invited = key;
                state.room = who.life.room.bed();
                state.offeredUntil = now + OFFER_TICKS;
                state.overnight = night;
                SocialWorld guestOwner = owner(other);
                guestOwner.tell(who.getName().getString() + " · " + LivingSocial.tr(guestOwner.id(),
                    night ? "Зовёт на ночёвку. Ответь через меню своего друга." : "Зовёт в гости. Ответь через меню своего друга."));
                return true;
            }
            CompanionVisits host = of(other);
            if (!id.equals((host.overnight ? "life_visit_stay_" : "life_visit_accept_") + key)
                    || !offer(other, who, now)) continue;
            long goal = destination(other, host.overnight);
            if (goal == PersonalRoom.NONE || owner(other).distance(goal) > 16 * 16 || w.distance(goal) > 20 * 20) return false;
            who.cancelMeeting();
            other.cancelMeeting();
            host.invited = state.invited = null;
            host.visit = state.visit = new Visit(other, who, goal, host.overnight, now);
            return true;
        }
        return false;
    }

    private static long destination(BoryaEntity host, boolean night) {
        SocialWorld world = owner(host);
        if (night && !VisitWorld.night(world)) return PersonalRoom.NONE;
        Set<Long> cells = host.life.room.guestFloor(world);
        if (cells == null) return PersonalRoom.NONE;
        for (long cell : cells) {
            if (cell == host.life.room.bed() || !world.allowed(cell)) continue;
            if (night ? world.bedroom(cell) && !RoomClaims.reservedBed(host, cell) && VisitWorld.freeBed(world, cell)
                    : world.air(cell) && world.air(world.offset(cell, 0, 1, 0))) return cell;
        }
        return PersonalRoom.NONE;
    }

    private static final class Visit {
        final BoryaEntity host;
        final BoryaEntity guest;
        final long room;
        final long goal;
        final boolean overnight;
        final long start;
        boolean arrived;
        boolean asleep;

        Visit(BoryaEntity host, BoryaEntity guest, long goal, boolean overnight, long now) {
            this.host = host;
            this.guest = guest;
            this.room = host.life.room.bed();
            this.goal = goal;
            this.overnight = overnight;
            this.start = now;
        }

        void step(BoryaEntity who, long now) {
            if (!Settings.get().companionMeetings || !together(host, guest, 24) || host.inFaint() || guest.inFaint()
                    || guest.ordered || guest.justHurt() || guest.isOnFire() || guest.getTarget() != null
                    || host.life.room.bed() != room || now - start > (asleep ? SocialLife.DAY : arrived ? 800 : 400)) {
                finish();
                return;
            }
            if (who != guest) return;
            SocialWorld world = owner(host);
            if (!world.allowed(goal) || !world.loaded(room) || !world.bedroom(room) || world.bed() != room
                    || overnight && (!VisitWorld.night(world) || !world.bedroom(goal) || RoomClaims.reservedBed(host, goal))) {
                finish();
                return;
            }
            if (asleep) {
                if (!guest.isSleeping()) finish();
                return;
            }
            if (!CompanionMeetings.ready(guest)) {
                finish();
                return;
            }
            if (owner(guest).distance(goal) > (overnight ? 3 : 1)) {
                if (!arrived) VisitWorld.walk(guest, goal);
                return;
            }
            if (arrived) return;
            Set<Long> cells = host.life.room.guestFloor(world);
            if (cells == null || !cells.contains(goal) || overnight && !VisitWorld.freeBed(world, goal)) {
                finish();
                return;
            }
            arrived = true;
            guest.stop();
            if (overnight) {
                VisitWorld.sleep(guest, goal);
                asleep = guest.isSleeping();
                if (!asleep) {
                    finish();
                    return;
                }
                guest.bubble().sleep(true);
            } else {
                guest.startGesture(BoryaGesture.WAVE);
                for (long cell : cells) {
                    if (PersonalRoom.category(world.block(cell)) == 0) continue;
                    guest.earReaction(EarStyle.INTEREST, 60);
                    host.earReaction(EarStyle.JOY, 45);
                    if (!guest.bubble().say()) guest.bubble().say2("Как у тебя уютно!", "весело", guest.meetings);
                    break;
                }
            }
            remember(guest, host, now);
            remember(host, guest, now);
        }

        private void remember(BoryaEntity who, BoryaEntity other, long now) {
            who.life.story.change(CompanionWorld.id(other), "meeting", now);
            who.life.story.remember(now, overnight ? "overnight" : "visit", other.getName().getString(),
                other.ownerId().orElse(null), SocialWorld.dimension(who), SocialWorld.position(who));
        }

        void finish() {
            of(host).visit = of(guest).visit = null;
            if (asleep && guest.isSleeping()) {
                guest.endCompanionSleep();
                guest.bubble().sleep(false);
            } else if (!guest.ordered && !arrived) guest.stop();
        }
    }
}
