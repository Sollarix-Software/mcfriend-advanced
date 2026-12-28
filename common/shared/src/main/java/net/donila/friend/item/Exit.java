package net.donila.friend.item;

import java.util.List;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Surface;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class Exit extends Item {
    private static final double SEARCH = 256.0;

    public Exit(Properties properties) {
        super(properties);
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack held = user.getItemInHand(hand);
        if (world.isClientSide) return InteractionResultHolder.success(held);
        List<WalkerEntity> walkers = world.getEntitiesOfClass(WalkerEntity.class, user.getBoundingBox().inflate(256.0));
        ServerLevel level = (ServerLevel) world;
        boolean ok = WalkerControls.exit(WalkerControls.nearest(walkers, user::distanceToSqr), WalkerEntity::blockPosition,
            where -> Surface.outside(level, where), where -> Surface.near(level, where),
            where -> Surface.farLater(level, where), level.getServer(), () -> user.isRemoved(),
            (walker, where, exit) -> go(walker, user, where, exit), text -> say(user, text));
        return ok ? InteractionResultHolder.success(held) : InteractionResultHolder.fail(held);
    }

    private static void go(WalkerEntity walker, Player player, BlockPos where, Surface.Exit exit) {
        BlockPos top = exit.feet();
        walker.sendTo(top, player);
        say(player, "Наверх, до " + top.toShortString() + " (" + (top.getY() - where.getY()) + " блоков вверх, " + exit.how() + ")");
    }

    private static void say(Player player, String text) {
        player.displayClientMessage(Component.literal("[выход] " + text), true);
    }
}
