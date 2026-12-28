package net.donila.friend.task;

import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class WoodStock extends WoodOrders<ServerLevel, BlockPos, Direction> {
    static final class Offer {
        final ItemStack stack;
        Offer(ItemStack stack) { this.stack = stack; }
    }

    static class Observation {
        Player player;
        Player nearest;
        Vec3 where;
        Vec3 empty;
        void locate(BoryaEntity who, double range) { nearest = HouseholdAccess.world(who).getNearestPlayer(who, range); }
    }

    public WoodStock() { super(Direction.NORTH); }

    @Override long time(ServerLevel world) { return world.getGameTime(); }
    @Override BlockPos immutable(BlockPos pos) { return pos.immutable(); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos position(long packed) { return BlockPos.of(packed); }
    @Override int directionId(Direction direction) { return direction.get2DDataValue(); }
    @Override Direction direction(int id) { return Direction.from2DDataValue(id); }

    Player youStands() { return observer.player; }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) update((ServerLevel) who.level(), who, who.tickCount);
    }

    public boolean asked3(BoryaEntity who, ItemStack stack) {
        return requested(who, new Offer(stack));
    }

    public void saved(CompoundTag t) { write(new CompanionTag(t)); }
    public void readIt(CompoundTag t, long now) { read(new CompanionTag(t), now); }
}
