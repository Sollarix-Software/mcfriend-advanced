package net.donila.friend.box;

import java.util.*;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory.Home;
import net.donila.friend.task.StorageVisit;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.TranslatableText;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Server only. Per-dimension decisions belong to the owner of the current home. */
public final class HomeStorage extends net.minecraft.world.PersistentState {
    private final StorageLedger<BlockPos, BoryaEntity, ItemStack, ServerPlayerEntity> ledger = new StorageLedger<>();

    private static final String NAME = "mcfriend_storage";

    public HomeStorage() { super(NAME); }

    private static HomeStorage of(ServerWorld level) {
        return level.getPersistentStateManager().getOrCreate(HomeStorage::new, NAME);
    }

    public static boolean same(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && ItemStack.areTagsEqual(a, b);
    }

    @Override public void fromTag(NbtCompound tag) {
        for (net.minecraft.nbt.NbtElement row : tag.getList("Rules", 10)) {
            NbtCompound rule = (NbtCompound) row;
            if (rule.containsUuid("Owner")) ledger.put(BlockPos.fromLong(rule.getLong("Pos")), rule.getUuid("Owner"), rule.getBoolean("Allow"));
        }
    }

    @Override public NbtCompound writeNbt(NbtCompound tag) {
        NbtList rows = new NbtList();
        ledger.write((pos, owner, allowed) -> {
            NbtCompound row = new NbtCompound();
            row.putLong("Pos", pos.asLong());
            row.putUuid("Owner", owner);
            row.putBoolean("Allow", allowed);
            rows.add(row);
        });
        tag.put("Rules", rows);
        return tag;
    }

    public static void replaced(ServerWorld level, BlockPos pos) {
        HomeStorage data = of(level);
        if (data.ledger.replaced(pos)) data.markDirty();
    }

    public static BlockPos other(ServerWorld level, BlockPos pos) {
        net.minecraft.block.BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ChestBlock && state.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE
            ? pos.offset(ChestBlock.getFacing(state)) : pos;
    }

    private static final StorageAccess<ServerWorld, BlockPos, ServerPlayerEntity> ACCESS =
        new StorageAccess<ServerWorld, BlockPos, ServerPlayerEntity>() {
            boolean loaded(ServerWorld level, BlockPos pos) { return level.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4); }
            boolean trapped(ServerWorld level, BlockPos pos) { return Box.trapped(level, pos); }
            boolean storage(ServerWorld level, BlockPos pos) {
                net.minecraft.block.Block block = level.getBlockState(pos).getBlock();
                return block instanceof ChestBlock || block instanceof BarrelBlock || StorageVisit.supported(level, pos);
            }
            boolean inHome(Home home, BlockPos pos) { return BoryaBed.inHome(home, pos); }
            BlockPos other(ServerWorld level, BlockPos pos) { return HomeStorage.other(level, pos); }
            ServerPlayerEntity online(ServerWorld level, UUID owner) { return level.getServer().getPlayerManager().getPlayer(owner); }
            boolean mayEdit(ServerWorld level, ServerPlayerEntity player, BlockPos pos) { return level.canPlayerModifyAt(player, pos); }
            boolean permits(ServerWorld level, Home home, BlockPos pos) {
                return of(level).ledger.permits(pos, home == null ? null : home.whose(), StorageVisit.supported(level, pos));
            }
            ServerWorld world(ServerPlayerEntity player) { return player.getServerWorld(); }
            UUID id(ServerPlayerEntity player) { return player.getUuid(); }
            boolean active(ServerPlayerEntity player) { return player.isAlive() && !player.isSpectator(); }
            boolean visible(ServerWorld level, ServerPlayerEntity player, BlockPos pos) {
                return Box.visible(level, player.getCameraPosVec(1.0F), pos);
            }
            double distanceSquared(ServerPlayerEntity player, BlockPos pos) { return net.minecraft.util.math.Vec3d.ofCenter(pos).squaredDistanceTo(player.getCameraPosVec(1.0F)); }
            void record(ServerWorld level, BlockPos pos, BlockPos second, UUID owner, boolean allow) {
                HomeStorage data = of(level);
                data.ledger.put(pos.toImmutable(), owner, allow);
                data.ledger.put(second, owner, allow);
                data.markDirty();
            }
            void indicate(ServerPlayerEntity player, BlockPos pos, boolean allow) {
                if (of(world(player)).ledger.indicate(player, pos, allow)) {
                    player.sendMessage(new TranslatableText(allow ? "mcfriend.storage.allowed" : "mcfriend.storage.denied"), true);
                }
            }
            void clear(ServerPlayerEntity player) { of(world(player)).ledger.clear(player); }
            BlockPos hit(ServerPlayerEntity player) {
                HitResult result = player.raycast(6, 1, false);
                if (result.getType() != HitResult.Type.BLOCK) return null;
                BlockPos pos = ((BlockHitResult)result).getBlockPos();
                return pos;
            }
            BoryaEntity nearest(ServerPlayerEntity player) { return Wheel.nearest2(player); }
        };

    public static boolean allowed(ServerWorld level, BlockPos pos, Home home) {
        return ACCESS.allowed(level, pos, home) && !net.donila.friend.entity.RoomClaims.dedicated(
            level.getServer(), level.getRegistryKey().getValue().toString(), pos.asLong(), other(level, pos).asLong());
    }

    public static boolean roomAccess(ServerWorld level, BlockPos pos, Home home) {
        return ACCESS.allowed(level, pos, home);
    }

    public static WheelShow.Answer action(ServerPlayerEntity player, Home home, BlockPos pos) {
        return ACCESS.action(player, home, pos);
    }

    public static boolean choose(ServerPlayerEntity player, Home home, BlockPos pos, String id) {
        return ACCESS.choose(player, home, pos, id);
    }

    public static void tick(MinecraftServer server) {
        ACCESS.tick(server.getTicks(), server.getPlayerManager().getPlayerList());
    }

    // Only keep recent origins while this companion is loaded. Never change item components.
    public static void remember(BoryaEntity who, BlockPos pos, ItemStack stack) {
        Home home = who.home().home();
        if (home == null || stack.isEmpty() || !(who.getEntityWorld() instanceof ServerWorld)) return;
        ServerWorld level = (ServerWorld)who.getEntityWorld();
        of(level).ledger.remember(who, home.whose(), pos.toImmutable(), net.donila.friend.shim.Stacks.copyWithCount(stack, 1), HomeStorage::same);
    }

    public static boolean origin(BoryaEntity who, BlockPos pos, ItemStack stack) {
        if (!(who.getEntityWorld() instanceof ServerWorld) || who.home().home() == null) return false;
        ServerWorld level = (ServerWorld)who.getEntityWorld();
        return of(level).ledger.origin(who, who.home().home().whose(), pos, other(level, pos), stack, HomeStorage::same);
    }
}
