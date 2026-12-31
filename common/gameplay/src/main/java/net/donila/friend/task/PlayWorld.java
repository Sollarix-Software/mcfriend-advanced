package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;

/** The loaded play area, participants and shore are bound to a single dimension. */
final class PlayWorld extends PlayBindings {
    private PlayWorld() {}

    static boolean near(BoryaEntity who, Object player, int blocks) {
        Actor p = new Actor(player);
        return p.active(who) && p.cat == null && p.near(who, blocks);
    }

    static Actor find(BoryaEntity who, UUID id) {
        for (Actor p : guests(who)) if (p.id.equals(id)) return p;
        return null;
    }

    static List<Actor> guests(BoryaEntity who) {
        List<Actor> players = new ArrayList<>();
        for (Object player : CampWorld.guests(who)) {
            if (near(who, player, 16)) players.add(new Actor(player));
        }
        return players;
    }

    static final class Actor extends Body {
        final BoryaEntity cat;
        final UUID id;
        int progress, lastTap, score, group;
        long joined;
        String ownerName;
        boolean found;
        FishingTrip trip;

        Actor(Object participant) {
            super(participant);
            cat = participant instanceof BoryaEntity ? (BoryaEntity)participant : null;
            id = ErrandWorld.id(body);
        }

        boolean active(BoryaEntity who) {
            return validPlayer() && ErrandWorld.active(body) && ErrandWorld.sameLevel(who, body) && !body.isSpectator();
        }

        boolean near(BoryaEntity who, int range) { return who.distanceTo(body) <= range; }
        String name() {
            String name = body.getName().getString();
            return ownerName == null ? name : name + " (" + ownerName + ")";
        }
        String tr(String text) { return Pastimes.tr(id, text); }
        void tell(String text) { message(tr(text)); }
        boolean visibleTo(BoryaEntity who) { return ErrandWorld.visible(who, body); }
        void lookAtMe(BoryaEntity who) { Gaze.eye3(who, ErrandWorld.eyes(body)); }
        double distance(Actor other) { return body.distanceTo(other.body); }
        boolean looking(Actor other) { return sees(other) && alignment(other) > 0.94; }

        void follow(Actor other) {
            if (cat == null) return;
            other.lookAtMe(cat);
            ErrandWorld.send(cat, ErrandWorld.block(other.body));
        }

        void escape(Arena arena, Actor other, boolean hide) {
            if (cat == null) return;
            // Retreat toward the play area before another sprint could cross the boundary.
            if (arena.range(this, false) > (hide ? 14 : 21)) arena.explore(cat);
            else evade(cat, other, hide);
        }

        void shoot(Actor other) {
            if (cat == null) return;
            other.lookAtMe(cat);
            HouseholdAccess.swing(cat);
            throwSnow(cat, other);
        }
    }

    static final class Arena extends Area {
        Arena(BoryaEntity who) { super(who); }
        boolean inside(Actor p) { return range(p, false) <= 32; }
        double distance(Actor p) { return range(p, true); }
        boolean hidePrize(BoryaEntity who) { return prizeSlot(who) >= 0 && choosePlace(); }
        boolean award(BoryaEntity who, Actor player) {
            int slot = prizeSlot(who);
            if (slot < 0 || !player.active(who)) return false;
            handOver(who, slot, player);
            HouseholdAccess.changed(who);
            return true;
        }
    }

    static Site shore(BoryaEntity who, Angling progress, boolean lake, boolean tournament) {
        Site site = new Site(who);
        if (lake && !site.lake(progress)) return null;
        int radius = lake ? 2 : tournament || progress.level() < 4 ? 5 : progress.level() >= 9 ? 18 : 12;
        if (!site.find(radius, progress.level() >= 7) && (progress.level() < 7 || !site.find(radius, false))) return null;
        return site;
    }

    static boolean hasRod(BoryaEntity who) { return !rod(who).isEmpty(); }

    static final class Site extends Water {
        private long nextWalk;
        Site(BoryaEntity who) { super(who); }

        boolean ready(BoryaEntity who) { return ErrandWorld.distanceSquared(ErrandWorld.block(who), bank) <= 2; }
        boolean approach(BoryaEntity who, long now) {
            if (now < nextWalk) return true;
            nextWalk = now + 40;
            return loaded(bank) && ErrandWorld.send(who, bank);
        }
        boolean available(BoryaEntity who) { return loaded(bank) && surface(pool) && safeBank(); }
        void faceWater(BoryaEntity who) {
            who.stop();
            HouseholdAccess.look(who, pool);
        }

        int delay(BoryaEntity who, int tier) {
            return PastimeRules.waitTicks(IdleWorld.random(who).nextInt(501), lure(rod(who)), rain(), tier);
        }

        int reel(BoryaEntity who, Angling progress) {
            if (!available(who) || !hasRod(who) || !space(who)) return -1;
            int points = catchLoot(who, progress);
            if (points >= 0 && progress.level() >= 5) {
                progress.water = dimension();
                progress.x = bank.getX();
                progress.y = bank.getY();
                progress.z = bank.getZ();
            }
            return points;
        }
    }
}
