package net.donila.friend.entity;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.JukeboxBlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.chunk.WorldChunk;

final class MusicReaction extends MusicResponse<BlockEntity, BlockPos> {
    @Override BlockPos feet(BoryaEntity who) { return who.getBlockPos(); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int y(BlockPos pos) { return pos.getY(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }

    @Override Iterable<BlockEntity> loaded(BoryaEntity who, int x, int z) {
        WorldChunk chunk = ((ServerWorld)who.getEntityWorld()).getChunkManager().getWorldChunk(x, z);
        return chunk == null ? java.util.Collections.emptyList() : chunk.getBlockEntities().values();
    }

    @Override BlockPos playingAt(BlockEntity entity) {
        if (!(entity instanceof JukeboxBlockEntity)) return null;
        JukeboxBlockEntity box = (JukeboxBlockEntity)entity;
        return ((PlayingRecord)box).mcfriend$isPlaying() ? box.getPos() : null;
    }

    @Override String disc(BlockEntity entity) {
        JukeboxBlockEntity nearest = (JukeboxBlockEntity)entity;
        return Registry.ITEM.getId(nearest.getRecord().getItem()).getPath();
    }

    @Override void approach(BoryaEntity who, double x, double y, double z, double speed) {
        if (who.getNavigation().isIdle()) who.getNavigation().startMovingTo(x, y, z, speed);
    }

    @Override void watch(BoryaEntity who, double x, double y, double z) {
        who.getLookControl().lookAt(x, y, z);
    }
}
