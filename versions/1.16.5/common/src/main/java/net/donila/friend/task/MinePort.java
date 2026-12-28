package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;

import net.donila.friend.task.MinePreparation.Supply;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;

final class MinePort extends MinePacking<BlockPos, Inventory, ItemStack> {
    private final ServerWorld level;

    MinePort(BoryaEntity who) {
        super(who, who.ownMine());
        level = (ServerWorld)who.getEntityWorld();
    }

    static ServerPlayerEntity player(BoryaEntity who, UUID owner) {
        if (owner == null || !(who.getEntityWorld() instanceof ServerWorld)) return null;
        return who.getEntityWorld().getServer().getPlayerManager().getPlayer(owner);
    }

    static final class Owner {
        final ServerPlayerEntity value;
        Owner(BoryaEntity who, UUID id) { value = player(who, id); }
        boolean sameWorld(BoryaEntity who) { return value.getEntityWorld() == who.getEntityWorld(); }
        Inventory inventory() { return value.inventory; }
    }

    static ServerWorld server(BoryaEntity who) { return (ServerWorld)who.getEntityWorld(); }
    static long now(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    static boolean raining(BoryaEntity who) { return Wood.rain((ServerWorld)who.getEntityWorld(), who); }

    static void look(BoryaEntity who, UUID owner) {
        ServerPlayerEntity player = player(who, owner);
        if (player != null) Gaze.eye3(who, player);
    }

    @Override Iterable<BlockPos> positions(int x, int z) { return Excess.stockPositions(level, x, z); }

    @Override BlockPos other(BlockPos pos) { return HomeStorage.other(level, pos); }
    @Override Object entity(BlockPos pos) { return level.getBlockEntity(pos); }
    @Override double distance(BlockPos pos) { return net.minecraft.util.math.Vec3d.ofCenter(pos).squaredDistanceTo(who.getPos()); }

    @Override boolean allowed(BlockPos pos) { return HomeStorage.allowed(level, pos, home); }
    @Override boolean storage(Object block) { return block instanceof ChestBlockEntity || block instanceof BarrelBlockEntity; }
    @Override boolean accessible(BlockPos pos) { return Box.mineAccessible(level, pos); }
    @Override Inventory container(BlockPos pos) { return Box.at(level, pos); }
    @Override Inventory bag() { return who.bag(); }

    @Override int size(Inventory source) { return source.size(); }
    @Override ItemStack stack(Inventory source, int index) { return source.getStack(index); }
    @Override int count(ItemStack stack) { return stack.getCount(); }

    @Override Supply kind(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() == Items.TORCH) return Supply.TORCH;
        if (stack.getItem() == Items.IRON_INGOT) return Supply.IRON;
        if (stack.hasTag()) return null;
        if (stack.getItem() == Items.COAL || stack.getItem() == Items.CHARCOAL) return Supply.FUEL;
        if (stack.getItem() == Items.STICK) return Supply.STICK;
        return Eat.maySelf(stack) ? Supply.FOOD : null;
    }

    @Override ItemStack sample(ItemStack stack, int amount) { return net.donila.friend.shim.Stacks.copyWithCount(stack, amount); }
    @Override int insert(ItemStack sample) { return ((BoryaSack)who.bag()).addStack(sample.copy()).getCount(); }
    @Override void debit(Inventory source, int index, int amount) {
        source.removeStack(index, amount);
        source.markDirty();
    }
    @Override void remember(BlockPos pos, ItemStack sample) { HomeStorage.remember(who, pos, sample); }
}
