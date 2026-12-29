package net.donila.friend.entity;

/** Which save metadata and spawn location the world originally used. */
enum ArrivalPolicy {
    CREATION_MARKER(true, true),
    ARRIVAL_HISTORY(false, false);

    final boolean useCreationMarker;
    final boolean preferLocalSpawn;

    ArrivalPolicy(boolean marker, boolean local) {
        useCreationMarker = marker;
        preferLocalSpawn = local;
    }
}
