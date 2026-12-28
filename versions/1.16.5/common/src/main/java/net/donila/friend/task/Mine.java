/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.minecraft.text.TranslatableText;

import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Cramped;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

import net.donila.friend.platform.CompanionTag;

public final class Mine extends SharedDescent<BlockPos,PlayerEntity> {
    @Override BlockPos pos(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override PlayerEntity companion(BoryaEntity who) { return who.nearbyOwner(-1.0); }
    @Override BlockPos playerPos(PlayerEntity player) { return ErrandWorld.block(player); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int y(BlockPos pos) { return pos.getY(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos unpack(long value) { return BlockPos.fromLong(value); }
    @Override boolean underground(BoryaEntity who, BlockPos p) { return Where.inMine(MinePort.server(who), p); }
    @Override boolean stalactite(BoryaEntity who, BlockPos p) { return Cramped.underStalactite(ErrandWorld.level(who), p); }
    @Override boolean roof(BoryaEntity who, BlockPos p) { return Where.underRoof(MinePort.server(who), p); }
    @Override boolean grounded(PlayerEntity player) { return player.isOnGround(); }
    @Override int depth(BoryaEntity who, BlockPos p) { return Where.lowerTerrain(MinePort.server(who), p); }
    @Override void remember(BoryaEntity who, PlayerEntity player, long now) { who.behindMeFromHere(playerPos(player), now); }
    @Override void greet(BoryaEntity who, PlayerEntity player) { who.willSayWhenYouWillCome(Lines.MINE_LEFT_PLACE, player, 24000L); }
    @Override void notify(PlayerEntity player, String key) { player.sendMessage(new TranslatableText(key), false); }
    @Override double distance(BoryaEntity who, PlayerEntity player) { return player.distanceTo(who); }

    public void save(NbtCompound tag) { writeMine(new CompanionTag(tag)); }
    public void load(NbtCompound tag) { readMine(new CompanionTag(tag)); }
}
