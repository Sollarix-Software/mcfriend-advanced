package net.donila.friend.task;

import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class WoodStock extends WoodOrders<ServerWorld, BlockPos, Direction> {
    static final class Offer {
        final ItemStack stack;
        Offer(ItemStack stack) { this.stack = stack; }
    }

    static class Observation {
        PlayerEntity player;
        PlayerEntity nearest;
        Vec3d where;
        Vec3d empty;
        void locate(BoryaEntity who, double range) { nearest = HouseholdAccess.world(who).getClosestPlayer(who, range); }
    }

    public WoodStock() { super(Direction.NORTH); }

    @Override long time(ServerWorld world) { return world.getTime(); }
    @Override BlockPos immutable(BlockPos pos) { return pos.toImmutable(); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos position(long packed) { return BlockPos.fromLong(packed); }
    @Override int directionId(Direction direction) { return direction.getHorizontal(); }
    @Override Direction direction(int id) { return Direction.fromHorizontal(id); }

    PlayerEntity youStands() { return observer.player; }

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) update((ServerWorld) who.getEntityWorld(), who, who.age);
    }

    public boolean asked3(BoryaEntity who, ItemStack stack) {
        return requested(who, new Offer(stack));
    }

    public void saved(NbtCompound t) { write(new CompanionTag(t)); }
    public void readIt(NbtCompound t, long now) { read(new CompanionTag(t), now); }
}
