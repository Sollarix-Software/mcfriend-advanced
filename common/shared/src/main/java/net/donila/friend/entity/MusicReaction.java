package net.donila.friend.entity;

import net.donila.friend.platform.GameCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

final class MusicReaction extends MusicResponse<BlockEntity, BlockPos> {
    @Override BlockPos feet(BoryaEntity who) { return who.blockPosition(); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int y(BlockPos pos) { return pos.getY(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }

    @Override Iterable<BlockEntity> loaded(BoryaEntity who, int x, int z) {
        LevelChunk chunk = ((ServerLevel)who.level()).getChunkSource().getChunkNow(x, z);
        return chunk == null ? java.util.Collections.emptyList() : chunk.getBlockEntities().values();
    }

    @Override BlockPos playingAt(BlockEntity entity) {
        if (!(entity instanceof JukeboxBlockEntity)) return null;
        JukeboxBlockEntity box = (JukeboxBlockEntity)entity;
        return GameCompat.playing(box) ? box.getBlockPos() : null;
    }

    @Override String disc(BlockEntity entity) {
        JukeboxBlockEntity nearest = (JukeboxBlockEntity)entity;
        return BuiltInRegistries.ITEM.getKey(nearest.getItem(0).getItem()).getPath();
    }

    @Override void approach(BoryaEntity who, double x, double y, double z, double speed) {
        if (who.getNavigation().isDone()) who.getNavigation().moveTo(x, y, z, speed);
    }

    @Override void watch(BoryaEntity who, double x, double y, double z) {
        who.getLookControl().setLookAt(x, y, z);
    }
}
