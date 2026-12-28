/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.place;
import net.donila.friend.platform.Platform;

import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public final class Watch extends ContainerWatch {
    private Watch() {
    }

    public static void register() {
        Platform.get().events().useBlock((player, level, hand, hit) -> {
            BlockItem item;
            if (level.isClient || !(level instanceof ServerWorld)) {
                return ActionResult.PASS;
            }
            ServerWorld server = (ServerWorld)level;
            ItemStack held = player.getStackInHand(hand);
            Item patt0$temp = held.getItem();
            if (!(patt0$temp instanceof BlockItem) || !((item = (BlockItem)patt0$temp).getBlock() instanceof BlockEntityProvider)) {
                return ActionResult.PASS;
            }
            Watch.watch(server, hit.getBlockPos(), player);
            Watch.watch(server, hit.getBlockPos().offset(hit.getSide()), player);
            return ActionResult.PASS;
        });
        Platform.get().events().serverTickEnd(server -> Watch.look());
    }

    private static void watch(ServerWorld level, BlockPos where, PlayerEntity who) {
        watch(new Pending(level, where.toImmutable(), who));
    }

    static Inventory box(ServerWorld level, BlockPos where) {
        Inventory container;
        BlockEntity blockEntity = level.getBlockEntity(where);
        return blockEntity instanceof Inventory ? (container = (Inventory)blockEntity) : null;
    }

    record Pending(ServerWorld level, BlockPos where, PlayerEntity who) {
    }
}

