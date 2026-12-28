package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.donila.friend.mind.Mind;
import net.donila.friend.mind.Observation;
import net.donila.friend.mind.Settings;
import net.donila.friend.perception.Eyes;
import net.donila.friend.talk.Language;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.server.MinecraftServer;

/** Ore memory, work selection and speech for the original Friend entity. */
final class FriendWork {
    private final Observation observation = new Observation();
    private int stillTicks;
    private int stuckReports;
    private int sinceReport;
    private int sinceExplain;
    private String lastExplained = "";
    private boolean staying;
    boolean lookRequested;
    private int sinceLastLook;

    boolean wanders(boolean working) { return !staying && !working; }
    boolean searches() { return !staying; }

    String toggle(FriendEntity friend) {
        staying = !staying;
        friend.getNavigation().stop();
        return staying ? "<Друг> Хорошо, стою здесь." : "<Друг> Ладно, пойду побродить.";
    }

    static <P> P nextOre(Set<P> spotted, Set<P> shelved, Predicate<P> ore,
            ToDoubleFunction<P> distance, Predicate<P> reachable) {
        spotted.removeIf(pos -> !ore.test(pos) || distance.applyAsDouble(pos) > 24.0 * 24.0);
        shelved.retainAll(spotted);
        List<P> candidates = new ArrayList<>(spotted);
        candidates.sort(Comparator.comparingDouble(distance));
        int attempts = 0;
        for (P candidate : candidates) {
            if (shelved.contains(candidate)) {
                if (attempts >= 3) continue;
                attempts++;
                if (!reachable.test(candidate)) continue;
                shelved.remove(candidate);
            }
            return candidate;
        }
        return null;
    }

    void update(FriendEntity who, MinecraftServer server, int tick) {
        Mind.Reply reply = observation.poll(server, tick);
        if (reply != null) {
            who.listener(reply.recipient()).ifPresent(player -> {
                if (player.isAlive() && !player.isSpectator() && who.distanceTo(player) <= Settings.get().hearingRange) {
                    observation.delivered();
                    who.speak(player, reply.text());
                }
            });
        }
        if (++sinceLastLook < 5 && !lookRequested) return;
        sinceLastLook = 0;
        lookRequested = false;
        List<Eyes.Sighting> seen = Eyes.look(who);
        Eyes.Sighting fresh = null;
        for (Eyes.Sighting sighting : seen) {
            who.spotted.add(sighting.pos());
            if (!who.known.contains(sighting.block()) && (fresh == null || sighting.distance() < fresh.distance())) {
                fresh = sighting;
            }
        }
        who.miningTarget = nextOre(who.spotted, who.shelved, who::isOreAt, who::oreDistance, who::canWalkTo);
        explain(who, seen);
        if (fresh != null && Settings.get().hearingRange > 0) announce(who, server, fresh);
    }

    private void announce(FriendEntity who, MinecraftServer server, Eyes.Sighting fresh) {
        who.listener(null).ifPresent(player -> {
            if (!player.isAlive() || player.isSpectator() || !observation.available(server)) return;
            who.known.add(fresh.block());
            boolean english = !Language.isRussian(PlayerLanguage.code(player));
            String fallback = observation.notice(server, CompanionWorld.id(player), player.getName().getString(),
                fresh, who.lightAtFeet() >= 8, english);
            if (fallback != null) who.speak(player, fallback);
        });
    }

    String interaction(FriendEntity who, boolean pickaxe, Runnable equip) {
        if (!pickaxe) return toggle(who);
        equip.run();
        return "<Друг> Дай сюда. Я попробую этой штукой.";
    }

    boolean reportFreeze(boolean still) {
        stillTicks = still ? stillTicks + 1 : 0;
        if (stillTicks < 60 || stillTicks % 60 != 0 || stuckReports > 12) return false;
        stuckReports++;
        return true;
    }

    int stillSeconds() { return stillTicks / 20; }

    boolean reportPaths() {
        if (!Settings.get().showPaths || ++sinceReport < 10) return false;
        sinceReport = 0;
        return true;
    }

    static <P> P nearest(Set<P> rejected, ToDoubleFunction<P> distance) {
        P nearest = null;
        double best = Double.MAX_VALUE;
        for (P pos : rejected) {
            double d = distance.applyAsDouble(pos);
            if (d < best) {
                best = d;
                nearest = pos;
            }
        }
        return nearest;
    }

    static <P> List<P> queued(Set<P> spotted, Set<P> rejected, P target) {
        List<P> result = new ArrayList<>();
        for (P pos : spotted) {
            if (!rejected.contains(pos) && !pos.equals(target)) result.add(pos);
        }
        return result;
    }

    static boolean showTo(double distanceSquared) { return distanceSquared < 4096.0; }

    static void received(int count, int left, java.util.function.IntConsumer announce, Runnable remove, Runnable reduce) {
        if (count == left) return;
        announce.accept(count - left);
        if (left == 0) remove.run();
        else reduce.run();
    }

    private void explain(FriendEntity who, List<Eyes.Sighting> seen) {
        if (!Settings.get().explain || ++sinceExplain < 20) return;
        sinceExplain = 0;
        if (seen.isEmpty()) {
            lastExplained = "";
            return;
        }
        StringBuilder text = new StringBuilder();
        if (!who.hasPickaxe()) text.append("нет кирки — не копает вообще. ");
        for (Eyes.Sighting sighting : seen) {
            text.append(System.lineSeparator()).append("  ").append(who.oreName(sighting))
                .append(' ').append(PositionText.format(sighting.pos())).append(" в ")
                .append(String.format("%.1f", sighting.distance())).append(" бл — ");
            if (who.shelved.contains(sighting.pos())) text.append("ОТЛОЖЕНА: дороги не было, жду появления");
            else if (!who.canWalkTo(sighting.pos())) text.append("НЕ ДОЙТИ: путь не строится");
            else if (sighting.pos().equals(who.miningTarget)) text.append("ЦЕЛЬ — иду копать");
            else text.append("годна, но есть ближе");
        }
        if (!lastExplained.equals(text.toString())) {
            lastExplained = text.toString();
            net.donila.friend.McFriend.LOGGER.info("ВИЖУ РУДУ: {}", lastExplained);
        }
    }
}
