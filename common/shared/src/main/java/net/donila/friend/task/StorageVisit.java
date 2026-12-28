package net.donila.friend.task;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;

import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** A single visit to a placed, explicitly shared inventory. Never exposes mutable mod slots. */
public final class StorageVisit extends StockOrder<BlockEntity> {
    public interface Adapter {
        boolean supports(ServerLevel level, BlockPos pos);
        int take(BoryaEntity who, ServerPlayer player, BlockPos pos, Predicate<ItemStack> wanted, int limit);
        int put(BoryaEntity who, ServerPlayer player, BlockPos pos, int slot, int limit);
    }
    static Adapter adapter;
    public static void register(Adapter backend) { adapter = backend; }

    public static boolean supported(ServerLevel level, BlockPos pos) {
        return adapter != null && Excess.ACCESS.loaded(level, pos) && adapter.supports(level, pos);
    }

    @Override int age(BoryaEntity who) { return who.tickCount; }
    @Override boolean removed(BlockEntity entity) { return entity.isRemoved(); }

    static boolean vanilla(ServerLevel level, BlockPos pos) {
        return Excess.ACCESS.chestBlock(level, pos) || Excess.ACCESS.barrel(level, pos);
    }

    public void actions(List<WheelShow.Answer> answers, ServerPlayer player, BoryaEntity who, BlockPos pos) {
        options(answers, who, new Stop(player, pos));
    }

    public boolean choose(ServerPlayer player, BoryaEntity who, BlockPos pos, String id) {
        return choose(new Stop(player, pos), who, id, () -> player.serverLevel().getBlockEntity(pos));
    }

    @Override Stop locate(BoryaEntity who) {
        return HouseholdAccess.world(who).getPlayerByUUID(owner) instanceof ServerPlayer player
                ? new Stop(player, selected.getBlockPos()) : null;
    }
    static boolean tool(ItemStack stack) { return StockTools.tool(stack); }
    static boolean reserved(BoryaEntity who, ItemStack stack) {
        return who.tasks().reservesCarcass(stack) || Butchercraft.meat(stack);
    }

    static final class Stop {
        final ServerPlayer player;
        final BlockPos pos;

        Stop(ServerPlayer player, BlockPos pos) { this.player = player; this.pos = pos; }
        ServerLevel level() { return player.serverLevel(); }
        java.util.UUID id() { return player.getUUID(); }
        double distance(BoryaEntity who) { return pos.distToCenterSqr(who.position()); }
        void report(int moved) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("mcfriend.stock.moved", moved), true);
        }
    }

    static final Adapter VANILLA = new Adapter() {
        public boolean supports(ServerLevel level, BlockPos pos) { return vanilla(level, pos); }

        public int take(BoryaEntity who, ServerPlayer player, BlockPos pos, Predicate<ItemStack> wanted, int limit) {
            return Excess.ACCESS.take(who, player.serverLevel(), pos, wanted, limit);
        }

        public int put(BoryaEntity who, ServerPlayer player, BlockPos pos, int slot, int limit) {
            return Excess.ACCESS.put(who, player.serverLevel(), pos, slot, limit);
        }
    };
}
