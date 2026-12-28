package net.donila.friend.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class EntityCompat {
    private EntityCompat() {}

    public static Entity createForReplay(ServerLevel world, String id) {
        return java.util.Optional.ofNullable(Identifier.tryParse(id))
            .flatMap(BuiltInRegistries.ENTITY_TYPE::getOptional)
            .map(type -> type.create(world, EntitySpawnReason.TRIGGERED)).orElse(null);
    }

    public static void writeBag(Entity owner, SimpleContainer bag, ValueOutput nbt) {
        bag.storeAsItemList(nbt.list("Bag", ItemStack.CODEC));
    }

    public static void readBag(Entity owner, SimpleContainer bag, ValueInput nbt) {
        bag.fromItemList(nbt.listOrEmpty("Bag", ItemStack.CODEC));
    }
}
