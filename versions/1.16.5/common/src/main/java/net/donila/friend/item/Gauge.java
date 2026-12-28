/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import net.donila.friend.platform.PositionText;
import net.minecraft.text.LiteralText;

import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class Gauge
extends Item {
    private static final RouteGauge<ServerPlayerEntity, BlockPos> TRIAL = new RouteGauge<ServerPlayerEntity, BlockPos>() {
        @Override String label(BlockPos point) { return PositionText.format(point); }
        @Override double distance(BlockPos from, BlockPos to) { return Math.sqrt(from.getSquaredDistance(to)); }
        @Override void say(ServerPlayerEntity player, String text) { Gauge.say(player, text); }
        @Override void start(ServerPlayerEntity player, BlockPos from, BlockPos to, boolean jump) {
            if (jump) JumpTest.start(player, from, to);
            else SpeedTest.start(player, from, to);
        }
    };

    public Gauge(Item.Settings properties) {
        super(properties);
    }

    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getWorld().isClient) {
            return ActionResult.SUCCESS;
        }
        PlayerEntity playerEntity = context.getPlayer();
        if (!(playerEntity instanceof ServerPlayerEntity)) {
            return ActionResult.PASS;
        }
        ServerPlayerEntity player = (ServerPlayerEntity)playerEntity;
        BlockPos spot = Terrain.footing((BlockView)context.getWorld(), context.getBlockPos().offset(context.getSide()), 1.8);
        boolean ok = player.isSneaking() ? TRIAL.begin(player, player.getUuid(), false) : TRIAL.mark(player, player.getUuid(), spot);
        return ok ? ActionResult.CONSUME : ActionResult.FAIL;
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack held = user.getStackInHand(hand);
        if (world.isClient || !(user instanceof ServerPlayerEntity)) {
            return TypedActionResult.success(held);
        }
        ServerPlayerEntity server = (ServerPlayerEntity)user;
        return TRIAL.jump(server, user.getUuid(), user.isSneaking()) ? TypedActionResult.consume(held) : TypedActionResult.fail(held);
    }

    private static void say(PlayerEntity player, String text) {
        player.sendMessage((Text)new LiteralText((String)("[мерка] " + text)), true);
    }
}
