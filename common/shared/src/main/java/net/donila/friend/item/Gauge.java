package net.donila.friend.item;

import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class Gauge extends Item {
    private static final RouteGauge<ServerPlayer, BlockPos> TRIAL = new RouteGauge<ServerPlayer, BlockPos>() {
        @Override String label(BlockPos point) { return point.toShortString(); }
        @Override double distance(BlockPos from, BlockPos to) { return Math.sqrt(from.distSqr(to)); }
        @Override void say(ServerPlayer player, String text) { Gauge.say(player, text); }
        @Override void start(ServerPlayer player, BlockPos from, BlockPos to, boolean jump) {
            if (jump) JumpTest.start(player, from, to);
            else SpeedTest.start(player, from, to);
        }
    };

    public Gauge(Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        } else if (context.getPlayer() instanceof ServerPlayer player) {
            BlockPos spot = Terrain.footing(context.getLevel(), context.getClickedPos().relative(context.getClickedFace()), 1.8);
            boolean ok = player.isShiftKeyDown() ? TRIAL.begin(player, player.getUUID(), false) : TRIAL.mark(player, player.getUUID(), spot);
            return ok ? InteractionResult.CONSUME : InteractionResult.FAIL;
        } else {
            return InteractionResult.PASS;
        }
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack held = user.getItemInHand(hand);
        if (!world.isClientSide && user instanceof ServerPlayer server) {
            return TRIAL.jump(server, user.getUUID(), user.isShiftKeyDown()) ? InteractionResultHolder.consume(held) : InteractionResultHolder.fail(held);
        } else {
            return InteractionResultHolder.success(held);
        }
    }

    private static void say(Player player, String text) {
        player.displayClientMessage(Component.literal("[мерка] " + text), true);
    }
}
