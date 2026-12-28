package net.donila.friend.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.world.World;

abstract class WalkerBase extends PathAwareEntity {
    WalkerBase(EntityType<? extends WalkerEntity> type, World level) {
        super(type, level);
    }
}
