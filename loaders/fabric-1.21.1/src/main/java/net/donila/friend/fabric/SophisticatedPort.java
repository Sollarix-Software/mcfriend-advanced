package net.donila.friend.fabric;

import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.HomeStorage;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.StorageVisit;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

final class SophisticatedPort implements StorageVisit.Adapter {
    private static final String STORAGE = "sophisticatedstorage";
    private static final String PACK = "sophisticatedbackpacks";
    private static final Set<String> TIERS = Set.of("", "copper_", "iron_", "gold_", "diamond_", "netherite_");
    private boolean disabled;

    static void install() { StorageVisit.register(new SophisticatedPort()); }

    @Override public boolean supports(ServerLevel level, BlockPos pos) {
        if (disabled) return false;
        var id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        String path = id.getPath();
        for (String tier : TIERS) {
            if (id.getNamespace().equals(STORAGE) && (path.equals(tier + "barrel") || path.equals(tier + "chest"))) return true;
            if (id.getNamespace().equals(PACK) && path.equals(tier + "backpack")) return true;
        }
        return false;
    }

    private boolean unlocked(ServerLevel level, BlockPos pos) throws ReflectiveOperationException {
        var be = level.getBlockEntity(pos);
        if (be == null || !supports(level, pos)) return false;
        if (BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).getNamespace().equals(PACK)) {
            return be.getClass().getName().equals("net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity");
        }
        // Public mod methods keep their names in intermediary. Reject unknown versions.
        return Boolean.FALSE.equals(be.getClass().getMethod("isLocked").invoke(be))
            && Boolean.FALSE.equals(be.getClass().getMethod("isPacked").invoke(be));
    }

    private Storage<ItemVariant> open(BoryaEntity who, ServerPlayer player, BlockPos pos) throws ReflectiveOperationException {
        var level = player.serverLevel();
        var home = who.home().home();
        if (disabled || who.level() != level || !who.allowsControl(player) || home == null || !player.getUUID().equals(home.whose())
                || player.isSpectator() || !player.isAlive() || !who.isAlive() || !level.isLoaded(pos)
                || pos.distToCenterSqr(who.position()) > 6.25 || !HomeStorage.allowed(level, pos, home)) return null;
        var other = HomeStorage.other(level, pos);
        if (!level.mayInteract(player, pos) || !level.mayInteract(player, other)
                || !unlocked(level, pos) || !unlocked(level, other)) return null;
        return ItemStorage.SIDED.find(level, pos, Direction.UP);
    }

    @Override public int put(BoryaEntity who, ServerPlayer player, BlockPos pos, int slot, int limit) {
        if (slot < 0 || slot >= 27 || limit <= 0) return 0;
        try {
            var storage = open(who, player, pos);
            var stack = who.bag().getItem(slot);
            if (storage == null || stack.isEmpty() || backpack(stack)) return 0;
            var bagSlot = InventoryStorage.of(who.bag(), null).getSlot(slot);
            return transfer(bagSlot, storage, ItemVariant.of(stack), Math.min(limit, stack.getCount()));
        } catch (LinkageError | ReflectiveOperationException | RuntimeException incompatible) {
            return disable(incompatible);
        }
    }

    @Override public int take(BoryaEntity who, ServerPlayer player, BlockPos pos, Predicate<ItemStack> wanted, int limit) {
        if (limit <= 0) return 0;
        try {
            var storage = open(who, player, pos);
            if (storage == null) return 0;
            var bag = InventoryStorage.of(who.bag(), null);
            for (var view : storage) {
                if (view.isResourceBlank() || view.getAmount() <= 0) continue;
                ItemVariant variant = view.getResource();
                ItemStack sample = variant.toStack();
                if (backpack(sample) || !wanted.test(sample)) continue;
                for (int i = 0; i < who.bag().getContainerSize(); i++) {
                    if (!who.bag().canPlaceItem(i, sample)) continue;
                    int moved = transfer(storage, bag.getSlot(i), variant, Math.min(limit, sample.getMaxStackSize()));
                    if (moved > 0) {
                        HomeStorage.remember(who, pos, sample);
                        return moved;
                    }
                }
            }
            return 0;
        } catch (LinkageError | ReflectiveOperationException | RuntimeException incompatible) {
            return disable(incompatible);
        }
    }

    private static boolean backpack(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals(PACK) && id.getPath().endsWith("backpack");
    }

    private static int transfer(Storage<ItemVariant> source, Storage<ItemVariant> destination, ItemVariant item, int limit) {
        try (var tx = Transaction.openOuter()) {
            long available;
            try (var simulation = tx.openNested()) {
                available = source.extract(item, limit, simulation);
            }
            if (available <= 0) return 0;
            long accepted = destination.insert(item, available, tx);
            if (accepted <= 0 || source.extract(item, accepted, tx) != accepted) return 0;
            tx.commit();
            return Math.toIntExact(accepted);
        }
    }

    private int disable(Throwable cause) {
        disabled = true;
        McFriend.LOGGER.warn("Sophisticated storage transfer unavailable", cause);
        return 0;
    }
}
