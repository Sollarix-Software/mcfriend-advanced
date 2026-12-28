package net.donila.friend.item;

import java.util.List;

import net.donila.friend.platform.Platform;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class Marker extends Item {
    public static final int CHANNEL = 2;
    private static final RouteMarkers<Player, BlockPos> MARKS = new RouteMarkers<Player, BlockPos>() {
        @Override String label(BlockPos point) { return point.toShortString(); }
        @Override void say(Player player, String text) { Marker.say(player, text); }
        @Override void draw(Player player, List<BlockPos> points) { Marker.draw(player, points); }
        @Override Route find(Player player, BlockPos from, BlockPos to, Moves.Body body) {
            return Router.find(player.level(), from, to, body);
        }
    };

    public Marker(Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos spot = Terrain.footing(context.getLevel(), context.getClickedPos().relative(context.getClickedFace()), 1.8);
        boolean ok = player.isShiftKeyDown() ? MARKS.finish(player, player.getUUID()) : MARKS.add(player, spot, player.getUUID());
        return ok ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    private static void draw(Player player, List<BlockPos> points) {
        if (player instanceof ServerPlayer server) {
            Platform.get().sendToPlayer(server, new RouteReport(player.getId(), List.copyOf(points), List.of(), -1, null, 2));
        }
    }

    private static void say(Player player, String text) {
        player.displayClientMessage(Component.literal("[разметка] " + text), true);
    }
}
