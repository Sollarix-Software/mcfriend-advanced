/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import net.donila.friend.platform.PositionText;
import net.donila.friend.platform.Platform;
import net.minecraft.text.LiteralText;

import java.util.List;

import net.donila.friend.debug.RouteReport;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.donila.friend.net.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

public class Marker
extends Item {
    public static final int CHANNEL = 2;
    private static final RouteMarkers<PlayerEntity, BlockPos> MARKS = new RouteMarkers<PlayerEntity, BlockPos>() {
        @Override String label(BlockPos point) { return PositionText.format(point); }
        @Override void say(PlayerEntity player, String text) { Marker.say(player, text); }
        @Override void draw(PlayerEntity player, List<BlockPos> points) { Marker.draw(player, points); }
        @Override Route find(PlayerEntity player, BlockPos from, BlockPos to, Moves.Body body) {
            return Router.find((BlockView)player.getEntityWorld(), from, to, body);
        }
    };

    public Marker(Item.Settings properties) {
        super(properties);
    }

    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getWorld().isClient) {
            return ActionResult.SUCCESS;
        }
        PlayerEntity player = context.getPlayer();
        if (player == null) {
            return ActionResult.PASS;
        }
        BlockPos spot = Terrain.footing((BlockView)context.getWorld(), context.getBlockPos().offset(context.getSide()), 1.8);
        boolean ok = player.isSneaking() ? MARKS.finish(player, player.getUuid()) : MARKS.add(player, spot, player.getUuid());
        return ok ? ActionResult.CONSUME : ActionResult.FAIL;
    }

    private static void draw(PlayerEntity player, List<BlockPos> points) {
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity server = (ServerPlayerEntity)player;
        Platform.get().sendToPlayer((ServerPlayerEntity)server, (CustomPayload)new RouteReport(player.getEntityId(), List.copyOf(points), List.of(), -1, null, 2));
    }

    private static void say(PlayerEntity player, String text) {
        player.sendMessage((Text)new LiteralText((String)("[разметка] " + text)), true);
    }
}
