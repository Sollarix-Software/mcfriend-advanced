package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

@ClientOnly
final class EarPreview {
    private EarPreview() {}

    static float age() { return (System.nanoTime() % 3_600_000_000_000L) / 50_000_000F; }
}
