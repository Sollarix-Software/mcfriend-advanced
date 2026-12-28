package net.donila.friend.module;

import java.util.Optional;
import java.util.UUID;

/** Ownership exposed to integrations that also run on versions with a shared companion. */
public interface CompanionOwnership {
    Optional<UUID> ownerId();
    boolean sharedCompanion();

    default boolean ownedById(UUID player) {
        return player != null && ownerId().filter(player::equals).isPresent();
    }

    default boolean permitsControl(UUID player) {
        return player != null && (ownedById(player) || sharedCompanion());
    }

    /** Worlds predating the per-player registry have a single shared companion. */
    interface Shared extends CompanionOwnership {
        @Override
        default Optional<UUID> ownerId() {
            return Optional.empty();
        }

        @Override
        default boolean sharedCompanion() {
            return true;
        }
    }
}
