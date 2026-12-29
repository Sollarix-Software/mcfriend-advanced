package net.donila.friend.entity;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Departure;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Teleport;

/** One decision per shared world. Personal companions use the owner registry instead. */
final class FirstAppearance {
    static final Set<UUID> LOADED = ConcurrentHashMap.newKeySet();

    private FirstAppearance() {}

    static boolean firstDay(boolean enabled, long time, long daylight) {
        return enabled && time < 24000L && daylight < 24000L;
    }

    static boolean fresh(long time, boolean inOverworld) {
        return time < 1200L && inOverworld;
    }

    // Never register a new personal companion in a dimension it must leave on its first tick.
    static <W> W destination(W current, W overworld, boolean preferLocal, java.util.function.Predicate<W> supported) {
        return preferLocal && supported.test(current) ? current : overworld;
    }

    static void entered(Appearance.Arrival arrival) {
        LOADED.remove(CompanionWorld.id(arrival.player));
        if (Appearance.testWorld() || Companions.personal(arrival.server)) return;
        Appearance memory = arrival.memory();
        if (memory.decision) return;
        boolean overworld = arrival.worldOfPlayer() == arrival.overworld;
        if (memory.retry && !overworld) return;
        // A cancelled insertion is retried on the next overworld join, even after day one.
        // Old saves with no retry marker still use the original freshness rule.
        boolean eligible = (memory.retry || fresh(arrival.time(), overworld)) && !arrival.hasCompanion();
        memory.decision = resolve(eligible, () -> {
            BoryaEntity who = spawn(arrival);
            if (who == null) return false;
            who.greet(true);
            return true;
        });
        memory.retry = !memory.decision;
        memory.changed();
    }

    static boolean resolve(boolean eligible, java.util.function.BooleanSupplier insert) {
        return !eligible || insert.getAsBoolean();
    }

    static BoryaEntity spawn(Appearance.Arrival arrival) {
        boolean personal = Companions.personal(arrival.server);
        if (personal && !CompanionWorld.shouldSpawn(arrival.player)) return null;
        if (personal ? Departure.left(arrival.player) : Departure.leave2(arrival.world3)) return null;
        BoryaEntity who = arrival.create();
        if (who == null) return null;
        if (personal) {
            who.setOwnerId(CompanionWorld.id(arrival.player));
            who.prepareNewCoat();
        }
        arrival.dirt(who, 35, 64);
        arrival.dirt(who, 36, 64);
        arrival.pickaxe(who, 27);
        arrival.place = Spots.near(arrival.world3, Spots.of(arrival.world3), arrival.origin,
            2, 4, 4, 3, arrival.origin, arrival.height(who));
        if (arrival.place == null) arrival.place = arrival.origin;
        return arrival.add(who);
    }

    static float yaw(double dx, double dz) {
        return (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
    }

    static void greet(BoryaEntity who) {
        if (!Lines.know(Lines.FIRST_PHRASE)) {
            who.greet(false);
        } else if (Appearance.viewers(who).stream().anyMatch(player ->
            who.allowsControl(player) && player.isAlive() && !player.isSpectator()
            && Appearance.loaded(player) && Teleport.onPrepScreenN(player, who)
            && Remark.say2(who, Lines.FIRST_PHRASE, null))) {
            who.greet(false);
            McFriend.LOGGER.info("Боря: новый мир — ты меня увидел, первая фраза");
        }
    }
}
