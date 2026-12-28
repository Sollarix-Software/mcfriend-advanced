package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;

import net.donila.friend.task.MinePreparation.Supply;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class MinePort extends MinePacking<BlockPos, Container, ItemStack> {
    private final ServerLevel level;

    MinePort(BoryaEntity who) {
        super(who, who.ownMine());
        level = (ServerLevel)who.level();
    }

    static ServerPlayer player(BoryaEntity who, UUID owner) {
        if (owner == null || !(who.level() instanceof ServerLevel)) return null;
        return who.level().getServer().getPlayerList().getPlayer(owner);
    }

    static final class Owner {
        final ServerPlayer value;
        Owner(BoryaEntity who, UUID id) { value = player(who, id); }
        boolean sameWorld(BoryaEntity who) { return value.level() == who.level(); }
        Container inventory() { return value.getInventory(); }
    }

    static ServerLevel server(BoryaEntity who) { return (ServerLevel)who.level(); }
    static long now(BoryaEntity who) { return who.level().getGameTime(); }
    static boolean raining(BoryaEntity who) { return Wood.rain((ServerLevel)who.level(), who); }

    static void look(BoryaEntity who, UUID owner) {
        ServerPlayer player = player(who, owner);
        if (player != null) who.getLookControl().setLookAt(player, 30.0F, 30.0F);
    }

    @Override Iterable<BlockPos> positions(int x, int z) { return Excess.stockPositions(level, x, z); }

    @Override BlockPos other(BlockPos pos) { return HomeStorage.other(level, pos); }
    @Override Object entity(BlockPos pos) { return level.getBlockEntity(pos); }
    @Override double distance(BlockPos pos) { return pos.distToCenterSqr(who.position()); }

    @Override boolean allowed(BlockPos pos) { return HomeStorage.allowed(level, pos, home); }
    @Override boolean storage(Object block) { return block instanceof ChestBlockEntity || block instanceof BarrelBlockEntity; }
    @Override boolean accessible(BlockPos pos) { return Box.mineAccessible(level, pos); }
    @Override Container container(BlockPos pos) { return Box.at(level, pos); }
    @Override Container bag() { return who.bag(); }

    @Override int size(Container source) { return source.getContainerSize(); }
    @Override ItemStack stack(Container source, int index) { return source.getItem(index); }
    @Override int count(ItemStack stack) { return stack.getCount(); }

    @Override Supply kind(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() == Items.TORCH) return Supply.TORCH;
        if (stack.getItem() == Items.IRON_INGOT) return Supply.IRON;
        if (stack.getItem() == Items.COAL || stack.getItem() == Items.CHARCOAL) return Supply.FUEL;
        if (stack.getItem() == Items.STICK) return Supply.STICK;
        return Eat.maySelf(stack) ? Supply.FOOD : null;
    }

    @Override ItemStack sample(ItemStack stack, int amount) { return stack.copyWithCount(amount); }
    @Override int insert(ItemStack sample) { return ((BoryaSack)who.bag()).addItem(sample.copy()).getCount(); }
    @Override void debit(Container source, int index, int amount) {
        source.removeItem(index, amount);
        source.setChanged();
    }
    @Override void remember(BlockPos pos, ItemStack sample) { HomeStorage.remember(who, pos, sample); }
}
