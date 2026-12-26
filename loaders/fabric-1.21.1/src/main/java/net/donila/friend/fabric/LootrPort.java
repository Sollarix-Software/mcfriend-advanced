package net.donila.friend.fabric;

import net.donila.friend.task.LootrOrder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;
import noobanidus.mods.lootr.common.block.entity.LootrBarrelBlockEntity;
import noobanidus.mods.lootr.common.block.entity.LootrChestBlockEntity;

final class LootrPort implements LootrOrder.Access {
    static void install() {
        LootrOrder.register(new LootrPort());
    }

    @Override public boolean eligible(ServerPlayer player, BlockEntity target) {
        if (!(target instanceof LootrChestBlockEntity || target instanceof LootrBarrelBlockEntity)) return false;
        // The Fabric barrel subclasses the common abstract block entity. Match the exact
        // registered blocks to keep trapped chests and custom inventories out of the route.
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(target.getBlockState().getBlock());
        if (!id.getNamespace().equals("lootr") || !(id.getPath().equals("lootr_chest") || id.getPath().equals("lootr_barrel"))) return false;
        var level = player.serverLevel();
        var pos = target.getBlockPos();
        if (player.isSpectator() || !player.isAlive() || player.containerMenu != player.inventoryMenu
                || target.getLevel() != level || target.isRemoved() || !level.isLoaded(pos) || level.getBlockEntity(pos) != target
                || pos.distToCenterSqr(player.position()) > 64 || !level.getWorldBorder().isWithinBounds(pos)
                || !level.mayInteract(player, pos) || !(target instanceof BaseContainerBlockEntity chest)
                || !chest.canOpen(player) || !(target instanceof ILootrBlockEntity provider)
                || provider.isPhysicallyOpen() || provider.getPhysicalOpenerCount() > 0) return false;
        if (target instanceof LootrChestBlockEntity && ChestBlock.isChestBlockedAt(level, pos)) return false;
        // Leave expired or refreshable loot to the normal player UI, which handles regeneration.
        return !(provider.canDecay() && LootrAPI.isDecayed(provider))
            && !(provider.canRefresh() && LootrAPI.isRefreshed(provider));
    }

    @Override public Container personal(ServerPlayer player, BlockEntity target) {
        if (!eligible(player, target)) return null;
        ILootrBlockEntity provider = (ILootrBlockEntity) target;
        if (provider.canDecay() && LootrAPI.isDecaying(provider) && LootrAPI.getRemainingDecayValue(provider) == -1)
            LootrAPI.setDecaying(provider);
        if (provider.canRefresh() && LootrAPI.isRefreshing(provider) && LootrAPI.getRemainingRefreshValue(provider) == -1)
            LootrAPI.setRefreshing(provider);
        var inventory = LootrAPI.getInventory(provider, player);
        if (inventory == null || !inventory.stillValid(player)) return null;
        if (provider.addOpener(player)) {
            provider.markChanged();
            provider.performUpdate(player);
        }
        return inventory;
    }
}
