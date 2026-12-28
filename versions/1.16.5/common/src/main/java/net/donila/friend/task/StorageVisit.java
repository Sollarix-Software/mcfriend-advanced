package net.donila.friend.task;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;

import net.donila.friend.wheel.WheelShow;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.block.entity.BlockEntity;

/** A single visit to a placed, explicitly shared inventory. Never exposes mutable mod slots. */
public final class StorageVisit extends StockOrder<BlockEntity> {
    public interface Adapter {
        boolean supports(ServerWorld level, BlockPos pos);
        int take(BoryaEntity who, ServerPlayerEntity player, BlockPos pos, Predicate<ItemStack> wanted, int limit);
        int put(BoryaEntity who, ServerPlayerEntity player, BlockPos pos, int slot, int limit);
    }
    static Adapter adapter;
    public static void register(Adapter backend) { adapter = backend; }

    public static boolean supported(ServerWorld level, BlockPos pos) {
        return adapter != null && Excess.ACCESS.loaded(level, pos) && adapter.supports(level, pos);
    }

    @Override int age(BoryaEntity who) { return who.age; }
    @Override boolean removed(BlockEntity entity) { return entity.isRemoved(); }

    static boolean vanilla(ServerWorld level, BlockPos pos) {
        return Excess.ACCESS.chestBlock(level, pos) || Excess.ACCESS.barrel(level, pos);
    }

    public void actions(List<WheelShow.Answer> answers, ServerPlayerEntity player, BoryaEntity who, BlockPos pos) {
        options(answers, who, new Stop(player, pos));
    }

    public boolean choose(ServerPlayerEntity player, BoryaEntity who, BlockPos pos, String id) {
        return choose(new Stop(player, pos), who, id, () -> player.getServerWorld().getBlockEntity(pos));
    }

    @Override Stop locate(BoryaEntity who) {
        ServerWorld level = HouseholdAccess.world(who);
        ServerPlayerEntity player = level.getServer().getPlayerManager().getPlayer(owner);
        return player == null || player.getServerWorld() != level ? null : new Stop(player, selected.getPos());
    }
    static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.item.ToolItem || stack.getItem() == net.minecraft.item.Items.SHEARS;
    }
    static boolean reserved(BoryaEntity who, ItemStack stack) { return false; }

    static final class Stop {
        final ServerPlayerEntity player;
        final BlockPos pos;

        Stop(ServerPlayerEntity player, BlockPos pos) { this.player = player; this.pos = pos; }
        ServerWorld level() { return player.getServerWorld(); }
        java.util.UUID id() { return player.getUuid(); }
        double distance(BoryaEntity who) { return net.minecraft.util.math.Vec3d.ofCenter(pos).squaredDistanceTo(who.getPos()); }
        void report(int moved) {
            player.sendMessage(new net.minecraft.text.TranslatableText("mcfriend.stock.moved", moved), true);
        }
    }

    static final Adapter VANILLA = new Adapter() {
        public boolean supports(ServerWorld level, BlockPos pos) { return vanilla(level, pos); }

        public int take(BoryaEntity who, ServerPlayerEntity player, BlockPos pos, Predicate<ItemStack> wanted, int limit) {
            return Excess.ACCESS.take(who, player.getServerWorld(), pos, wanted, limit);
        }

        public int put(BoryaEntity who, ServerPlayerEntity player, BlockPos pos, int slot, int limit) {
            return Excess.ACCESS.put(who, player.getServerWorld(), pos, slot, limit);
        }
    };
}
