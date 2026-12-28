package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

/** Largest eligible head cuboid in model space. Native poses transform its centre to world space. */
@ClientOnly
abstract class HeadTarget {
    float volume = -1.0F;
    float x, y, z;

    final boolean choose(boolean onlyHead, String path, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        if (onlyHead && !path.contains("head")) return false;
        float size = (maxX - minX) * (maxY - minY) * (maxZ - minZ);
        if (size <= volume) return false;
        volume = size;
        x = (minX + maxX) / 32.0F;
        y = (minY + maxY) / 32.0F;
        z = (minZ + maxZ) / 32.0F;
        return true;
    }
}
