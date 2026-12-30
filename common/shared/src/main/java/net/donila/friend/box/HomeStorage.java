package net.donila.friend.box;
import net.donila.friend.platform.NbtCompat;
import java.util.*;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory.Home;
import net.donila.friend.task.StorageVisit;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Server only. Per-dimension decisions belong to the owner of the current home. */
public final class HomeStorage extends StorageData {
    private final StorageLedger<BlockPos, BoryaEntity, ItemStack, ServerPlayer> ledger = new StorageLedger<>();

    static HomeStorage loadRules(CompoundTag tag) {
        HomeStorage data = new HomeStorage();
        for (Tag row : NbtCompat.list(tag, "Rules", Tag.TAG_COMPOUND)) {
            CompoundTag rule = (CompoundTag) row;
            if (rule.hasUUID("Owner")) data.ledger.put(BlockPos.of(rule.getLong("Pos")), rule.getUUID("Owner"), rule.getBoolean("Allow"));
        }
        return data;
    }

    @Override CompoundTag saveRules(CompoundTag tag) {
        ListTag rows = new ListTag();
        ledger.write((pos, owner, allowed) -> {
            CompoundTag row = new CompoundTag();
            row.putLong("Pos", pos.asLong());
            row.putUUID("Owner", owner);
            row.putBoolean("Allow", allowed);
            rows.add(row);
        });
        tag.put("Rules", rows);
        return tag;
    }

    public static void replaced(ServerLevel level, BlockPos pos) {
        HomeStorage data = of(level);
        if (data.ledger.replaced(pos)) data.setDirty();
    }

    public static BlockPos other(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.hasProperty(ChestBlock.TYPE) && state.hasProperty(ChestBlock.FACING) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
            ? pos.relative(ChestBlock.getConnectedDirection(state)) : pos;
    }

    private static final StorageAccess<ServerLevel, BlockPos, ServerPlayer> ACCESS =
        new StorageAccess<ServerLevel, BlockPos, ServerPlayer>() {
            boolean loaded(ServerLevel level, BlockPos pos) { return level.isLoaded(pos); }
            boolean trapped(ServerLevel level, BlockPos pos) { return Box.trapped(level, pos); }
            boolean storage(ServerLevel level, BlockPos pos) {
                var block = level.getBlockState(pos).getBlock();
                return block instanceof ChestBlock || block instanceof BarrelBlock || StorageVisit.supported(level, pos);
            }
            boolean inHome(Home home, BlockPos pos) { return BoryaBed.inHome(home, pos); }
            BlockPos other(ServerLevel level, BlockPos pos) { return HomeStorage.other(level, pos); }
            ServerPlayer online(ServerLevel level, UUID owner) { return level.getServer().getPlayerList().getPlayer(owner); }
            boolean mayEdit(ServerLevel level, ServerPlayer player, BlockPos pos) { return level.mayInteract(player, pos); }
            boolean permits(ServerLevel level, Home home, BlockPos pos) {
                return of(level).ledger.permits(pos, home == null ? null : home.whose(), StorageVisit.supported(level, pos));
            }
            ServerLevel world(ServerPlayer player) { return player.serverLevel(); }
            UUID id(ServerPlayer player) { return player.getUUID(); }
            boolean active(ServerPlayer player) { return player.isAlive() && !player.isSpectator(); }
            boolean visible(ServerLevel level, ServerPlayer player, BlockPos pos) {
                return Box.visible(level, player.getEyePosition(), pos);
            }
            double distanceSquared(ServerPlayer player, BlockPos pos) { return pos.distToCenterSqr(player.getEyePosition()); }
            void record(ServerLevel level, BlockPos pos, BlockPos second, UUID owner, boolean allow) {
                HomeStorage data = of(level);
                data.ledger.put(pos.immutable(), owner, allow);
                data.ledger.put(second, owner, allow);
                data.setDirty();
            }
            void indicate(ServerPlayer player, BlockPos pos, boolean allow) {
                if (of(world(player)).ledger.indicate(player, pos, allow)) {
                    player.displayClientMessage(Component.translatable(allow ? "mcfriend.storage.allowed" : "mcfriend.storage.denied"), true);
                }
            }
            void clear(ServerPlayer player) { of(world(player)).ledger.clear(player); }
            BlockPos hit(ServerPlayer player) {
                HitResult result = player.pick(6, 1, false);
                if (result.getType() != HitResult.Type.BLOCK) return null;
                BlockPos pos = ((BlockHitResult)result).getBlockPos();
                return world(player).getBlockState(pos).hasBlockEntity() ? pos : null;
            }
            BoryaEntity nearest(ServerPlayer player) { return Wheel.nearest2(player); }
        };

    public static boolean allowed(ServerLevel level, BlockPos pos, Home home) {
        return ACCESS.allowed(level, pos, home) && !net.donila.friend.entity.RoomClaims.dedicated(
            level.getServer(), level.dimension().location().toString(), pos.asLong(), other(level, pos).asLong());
    }

    public static boolean roomAccess(ServerLevel level, BlockPos pos, Home home) {
        return ACCESS.allowed(level, pos, home);
    }

    public static WheelShow.Answer action(ServerPlayer player, Home home, BlockPos pos) {
        return ACCESS.action(player, home, pos);
    }

    public static boolean choose(ServerPlayer player, Home home, BlockPos pos, String id) {
        return ACCESS.choose(player, home, pos, id);
    }

    public static void tick(MinecraftServer server) {
        ACCESS.tick(server.getTickCount(), server.getPlayerList().getPlayers());
    }

    // Only keep recent origins while this companion is loaded. Never change item components.
    public static void remember(BoryaEntity who, BlockPos pos, ItemStack stack) {
        Home home = who.home().home();
        if (home == null || stack.isEmpty() || !(who.level() instanceof ServerLevel level)) return;
        of(level).ledger.remember(who, home.whose(), pos.immutable(), stack.copyWithCount(1), HomeStorage::same);
    }

    public static boolean origin(BoryaEntity who, BlockPos pos, ItemStack stack) {
        if (!(who.level() instanceof ServerLevel level) || who.home().home() == null) return false;
        return of(level).ledger.origin(who, who.home().home().whose(), pos, other(level, pos), stack, HomeStorage::same);
    }
}
