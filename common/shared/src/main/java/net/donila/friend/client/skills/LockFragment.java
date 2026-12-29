package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;

/** The caller translates the pose to the moving fragment. Only its source varies. */
@ClientOnly
public record LockFragment(int u, int v) {
    public static final int WIDTH = 10, HEIGHT = 14, SIZE = 2;
    public static final int X = 0, Y = 0;
}
