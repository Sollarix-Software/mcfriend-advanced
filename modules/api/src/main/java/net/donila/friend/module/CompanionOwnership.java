package net.donila.friend.module;

import java.util.Optional;
import java.util.UUID;

/** Ownership exposed to integrations that also run on versions with a shared companion. */
public interface CompanionOwnership {
    Optional<UUID> ownerId();
    boolean sharedCompanion();
}
