package net.donila.friend.platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class EntityCompat {
    private EntityCompat() {}

    public static Entity createForReplay(ServerLevel world, String id) {
        return EntityType.byString(id).map(type -> type.create(world)).orElse(null);
    }

    public static void writeBag(Entity owner, SimpleContainer bag, CompoundTag nbt) {
        nbt.put("Bag", bag.createTag(owner.registryAccess()));
    }

    public static void readBag(Entity owner, SimpleContainer bag, CompoundTag nbt) {
        bag.fromTag(NbtCompat.list(nbt, "Bag", 10), owner.registryAccess());
    }
}
