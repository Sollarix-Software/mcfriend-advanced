package net.donila.friend.box;

import java.util.*;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory.Home;
import net.donila.friend.task.StorageVisit;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Server only. Per-dimension decisions belong to the owner of the current home. */
public final class HomeStorage extends SavedData {
    private static final Factory<HomeStorage> FACTORY = new Factory<>(HomeStorage::new, HomeStorage::read, null);
    private final Map<BlockPos, Map<UUID, Boolean>> rules = new HashMap<>();
    private final Map<BoryaEntity, Deque<Source>> sources = new WeakHashMap<>();
    private record Source(BlockPos pos, UUID owner, ItemStack stack) {}
    private record Focus(BlockPos pos, boolean allowed) {}
    private final Map<ServerPlayer, Focus> focus = new WeakHashMap<>();

    private static HomeStorage of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_storage");
    }

    private static HomeStorage read(CompoundTag tag, HolderLookup.Provider lookups) {
        HomeStorage data = new HomeStorage();
        for (Tag row : tag.getList("Rules", Tag.TAG_COMPOUND)) {
            CompoundTag rule = (CompoundTag) row;
            if (rule.hasUUID("Owner")) data.put(BlockPos.of(rule.getLong("Pos")), rule.getUUID("Owner"), rule.getBoolean("Allow"));
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookups) {
        ListTag rows = new ListTag();
        rules.forEach((pos, owners) -> owners.forEach((owner, allowed) -> {
            CompoundTag row = new CompoundTag();
            row.putLong("Pos", pos.asLong());
            row.putUUID("Owner", owner);
            row.putBoolean("Allow", allowed);
            rows.add(row);
        }));
        tag.put("Rules", rows);
        return tag;
    }

    private void put(BlockPos pos, UUID owner, boolean allow) {
        rules.computeIfAbsent(pos.immutable(), p -> new HashMap<>()).put(owner, allow);
    }

    public static void replaced(ServerLevel level, BlockPos pos) {
        HomeStorage data = of(level);
        if (data.rules.remove(pos) != null) data.setDirty();
        data.sources.values().forEach(entries -> entries.removeIf(entry -> entry.pos.equals(pos)));
    }

    public static BlockPos other(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.hasProperty(ChestBlock.TYPE) && state.hasProperty(ChestBlock.FACING) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
            ? pos.relative(ChestBlock.getConnectedDirection(state)) : pos;
    }

    private static boolean eligible(ServerLevel level, BlockPos pos, Home home) {
        if (home == null || home.whose() == null || !level.isLoaded(pos) || !BoryaBed.inHome(home, pos)) return false;
        var block = level.getBlockState(pos).getBlock();
        return (block instanceof ChestBlock || block instanceof BarrelBlock || StorageVisit.supported(level, pos)) && !Box.trapped(level, pos);
    }

    private boolean permits(ServerLevel level, Home home, BlockPos pos) {
        if (StorageVisit.supported(level, pos)) {
            return home != null && home.whose() != null && Boolean.TRUE.equals(rules.getOrDefault(pos, Map.of()).get(home.whose()));
        }
        var owners = rules.get(pos);
        if (owners == null) return true;
        if (home == null || home.whose() == null || !BoryaBed.inHome(home, pos)) return false;
        return owners.getOrDefault(home.whose(), true);
    }

    public static boolean allowed(ServerLevel level, BlockPos pos, Home home) {
        if (!level.isLoaded(pos) || Box.trapped(level, pos)) return false;
        BlockPos second = other(level, pos);
        HomeStorage data = of(level);
        if (!data.permits(level, home, pos) || !level.isLoaded(second) || !data.permits(level, home, second)) return false;
        if (home != null && (!BoryaBed.inHome(home, pos) || !BoryaBed.inHome(home, second))) return false;
        if (!second.equals(pos) && !other(level, second).equals(pos)) return false;
        ServerPlayer owner = home == null || home.whose() == null ? null : level.getServer().getPlayerList().getPlayer(home.whose());
        return owner == null || (level.mayInteract(owner, pos) && level.mayInteract(owner, second));
    }

    private static boolean editable(ServerPlayer player, Home home, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (pos == null || player.isSpectator() || !player.isAlive() || !eligible(level, pos, home)
                || !player.getUUID().equals(home.whose()) || pos.distToCenterSqr(player.getEyePosition()) > 36
                || !Box.visible(level, player.getEyePosition(), pos)) return false;
        BlockPos second = other(level, pos);
        return eligible(level, second, home) && level.mayInteract(player, pos) && level.mayInteract(player, second);
    }

    public static WheelShow.Answer action(ServerPlayer player, Home home, BlockPos pos) {
        if (!editable(player, home, pos)) return null;
        boolean allowed = allowed(player.serverLevel(), pos, home);
        return new WheelShow.Answer(allowed ? "storage_deny" : "storage_allow",
            allowed ? "Запретить доступ" : "Разрешить доступ", true, "", Wheel.HOME_FOLDER);
    }

    public static boolean choose(ServerPlayer player, Home home, BlockPos pos, String id) {
        var action = action(player, home, pos);
        if (action == null || !action.id().equals(id)) return false;
        ServerLevel level = player.serverLevel();
        HomeStorage data = of(level);
        boolean allow = id.equals("storage_allow");
        data.put(pos, home.whose(), allow);
        data.put(other(level, pos), home.whose(), allow);
        data.setDirty();
        indicate(player, pos, allow);
        return true;
    }

    private static void indicate(ServerPlayer player, BlockPos pos, boolean allow) {
        var previous = of(player.serverLevel()).focus.put(player, new Focus(pos, allow));
        if (previous == null || !previous.pos.equals(pos) || previous.allowed != allow) {
            player.displayClientMessage(Component.translatable(allow ? "mcfriend.storage.allowed" : "mcfriend.storage.denied"), true);
        }
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerLevel level = player.serverLevel();
            if (player.pick(6, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                    && level.getBlockState(hit.getBlockPos()).hasBlockEntity()) {
                var who = Wheel.nearest2(player);
                Home home = who == null ? null : who.home().home();
                if (editable(player, home, hit.getBlockPos())) {
                    indicate(player, hit.getBlockPos(), allowed(level, hit.getBlockPos(), home));
                    continue;
                }
            }
            of(level).focus.remove(player);
        }
    }

    // Only keep recent origins while this companion is loaded. Never change item components.
    public static void remember(BoryaEntity who, BlockPos pos, ItemStack stack) {
        Home home = who.home().home();
        if (home == null || stack.isEmpty() || !(who.level() instanceof ServerLevel level)) return;
        var entries = of(level).sources.computeIfAbsent(who, ignored -> new ArrayDeque<>());
        entries.removeIf(e -> ItemStack.isSameItemSameComponents(e.stack, stack));
        entries.addFirst(new Source(pos.immutable(), home.whose(), stack.copyWithCount(1)));
        if (entries.size() > 36) entries.removeLast();
    }

    public static boolean origin(BoryaEntity who, BlockPos pos, ItemStack stack) {
        if (!(who.level() instanceof ServerLevel level) || who.home().home() == null) return false;
        var entries = of(level).sources.get(who);
        if (entries == null) return false;
        for (Source e : entries) {
            if (Objects.equals(e.owner, who.home().home().whose()) && ItemStack.isSameItemSameComponents(e.stack, stack)
                    && (pos.equals(e.pos) || other(level, pos).equals(e.pos))) return true;
        }
        return false;
    }
}
