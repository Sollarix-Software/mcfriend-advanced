package net.donila.friend.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

public final class EntityCompat extends BagStorage {
    private EntityCompat() {}

    public static Entity createForReplay(ServerLevel world, String id) {
        return EntityType.byString(id).map(type -> type.create(world, EntitySpawnReason.TRIGGERED)).orElse(null);
    }
}
