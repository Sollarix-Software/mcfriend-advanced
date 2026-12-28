package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import net.donila.friend.platform.CompanionTag;

public final class Mine extends SharedDescent<BlockPos,Player> {
    @Override BlockPos pos(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override Player companion(BoryaEntity who) { return who.nearbyOwner(-1.0); }
    @Override BlockPos playerPos(Player player) { return ErrandWorld.block(player); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int y(BlockPos pos) { return pos.getY(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos unpack(long value) { return BlockPos.of(value); }
    @Override boolean underground(BoryaEntity who, BlockPos p) { return Where.inMine(MinePort.server(who), p); }
    @Override boolean stalactite(BoryaEntity who, BlockPos p) { return Cramped.underStalactite(ErrandWorld.level(who), p); }
    @Override boolean roof(BoryaEntity who, BlockPos p) { return Where.underRoof(MinePort.server(who), p); }
    @Override boolean grounded(Player player) { return player.onGround(); }
    @Override int depth(BoryaEntity who, BlockPos p) { return Where.lowerTerrain(MinePort.server(who), p); }
    @Override void remember(BoryaEntity who, Player player, long now) { who.behindMeFromHere(playerPos(player), now); }
    @Override void greet(BoryaEntity who, Player player) { who.willSayWhenYouWillCome(Lines.MINE_LEFT_PLACE, player, 24000L); }
    @Override void notify(Player player, String key) { player.displayClientMessage(Component.translatable(key), false); }
    @Override double distance(BoryaEntity who, Player player) { return player.distanceTo(who); }

    public void save(CompoundTag tag) { writeMine(new CompanionTag(tag)); }
    public void load(CompoundTag tag) { readMine(new CompanionTag(tag)); }
}
