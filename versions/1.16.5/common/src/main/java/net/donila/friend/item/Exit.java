/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import net.donila.friend.platform.PositionText;
import net.minecraft.text.LiteralText;

import java.util.List;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Surface;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Exit
extends Item {
    private static final double SEARCH = 256.0;

    public Exit(Item.Settings properties) {
        super(properties);
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack held = user.getStackInHand(hand);
        if (world.isClient) return TypedActionResult.success(held);
        List<WalkerEntity> walkers = world.getNonSpectatingEntities(WalkerEntity.class, user.getBoundingBox().expand(256.0));
        ServerWorld level = (ServerWorld) world;
        boolean ok = WalkerControls.exit(WalkerControls.nearest(walkers, user::squaredDistanceTo), WalkerEntity::getBlockPos,
            where -> Surface.outside(level, where), where -> Surface.near(level, where),
            where -> Surface.farLater(level, where), level.getServer(), () -> user.removed,
            (walker, where, exit) -> go(walker, user, where, exit), text -> say(user, text));
        return ok ? TypedActionResult.success(held) : TypedActionResult.fail(held);
    }

    private static void go(WalkerEntity walker, PlayerEntity player, BlockPos where, Surface.Exit exit) {
        BlockPos top = exit.feet();
        walker.WalkTo(top, player);
        Exit.say(player, "Наверх, до " + PositionText.format(top) + " (" + (top.getY() - where.getY()) + " блоков вверх, " + exit.how() + ")");
    }

    private static void say(PlayerEntity player, String text) {
        player.sendMessage((Text)new LiteralText((String)("[выход] " + text)), true);
    }
}
