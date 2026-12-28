package net.donila.friend.task;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

/** World-wide departures and personal departures must survive independently. */
final class DepartureRules {
    static final String NAME = "mcfriend_borya_left";
    static final int PARTICLES = 320;
    final Set<UUID> owners = new HashSet<>();
    boolean shared;

    boolean left(UUID id, BooleanSupplier singleplayerOwner) {
        return owners.contains(id) || shared && singleplayerOwner.getAsBoolean();
    }

    static void loaded(BoryaEntity who, BooleanSupplier sharedLeft, Runnable discard) {
        if (!who.ownerId().isPresent() && sharedLeft.getAsBoolean()) {
            McFriend.LOGGER.info("Боря: он ушёл из этого мира навсегда — не появляется");
            discard.run();
        }
    }

    static void speak(BoryaEntity who, Departure.Listener listener, boolean warn) {
        if (warn) McFriend.LOGGER.info("Боря: замуровал — ты снова заложил проход: предупреждаю");
        who.bubble().fallSilent();
        if (listener.player == null) {
            who.grumblingNotLook(warn ? Lines.WALLED_WARNED : Lines.WALLED_LEAVE);
        } else {
            who.grumbling2(warn ? Lines.WALLED_WARNED : Lines.WALLED_LEAVE, Collections.emptySet(), listener.player);
            if (warn) listener.warn();
        }
    }

    private static <P> void notifyPlayers(UUID owner, Iterable<P> online, java.util.function.Function<UUID,P> find,
                                          java.util.function.Predicate<P> controls, java.util.function.Consumer<P> send) {
        if (IntegrationWorld.legacy()) {
            for (P player : online) if (controls.test(player)) send.accept(player);
        } else if (owner != null) {
            P player = find.apply(owner);
            if (player != null) send.accept(player);
        }
    }

    void leave(BoryaEntity who, Departure.Effects effects) {
        effects.teleport();
        UUID owner = who.ownerId().orElse(null);
        if (owner == null) shared = true;
        else owners.add(owner);
        notifyPlayers(owner, effects.online(), effects::find, who::allowsControl, effects::send);
        effects.persist();
        McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда, у {} {} {}", new Object[]{
                Math.round(effects.where.x), Math.round(effects.where.y), Math.round(effects.where.z)});
        effects.discard();
    }
}
