package net.donila.friend.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class EntityCompat extends BagStorage {
    private EntityCompat() {}

    public static Entity createForReplay(ServerLevel world, String id) {
        return java.util.Optional.ofNullable(Identifier.tryParse(id))
            .flatMap(BuiltInRegistries.ENTITY_TYPE::getOptional)
            .map(type -> type.create(world, EntitySpawnReason.TRIGGERED)).orElse(null);
    }
}
