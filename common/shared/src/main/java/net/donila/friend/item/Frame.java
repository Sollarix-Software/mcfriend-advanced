package net.donila.friend.item;
import java.io.IOException;

import net.donila.friend.platform.Platform;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.Cut;
import net.donila.friend.move.Moves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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

public class Frame extends Item {
    private static final RouteFrame<ServerPlayer, BlockPos> AREA = new RouteFrame<ServerPlayer, BlockPos>() {
        @Override void say(ServerPlayer player, String text) { Frame.say(player, text); }
        @Override void show(ServerPlayer player, BlockPos[] box) { Frame.show(player, box); }
        @Override BlockPos[] route(ServerPlayer player) { return ModItems.Wand.lastPair(player); }
        @Override BlockPos[] empty() { return new BlockPos[2]; }
        @Override String label(BlockPos point) { return point.toShortString(); }
        @Override int x(BlockPos point) { return point.getX(); }
        @Override int y(BlockPos point) { return point.getY(); }
        @Override int z(BlockPos point) { return point.getZ(); }
        @Override long cells(BlockPos a, BlockPos b) { return Cut.cells(a, b); }
        @Override Cut.Done write(ServerPlayer player, BlockPos[] box, BlockPos[] pair, String name) throws IOException {
            Moves.Body body = ModItems.Wand.bodyFor(player, true);
            String tool = player.getOffhandItem().isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(player.getOffhandItem().getItem()).toString();
            return Cut.write(player.level(), box[0], box[1], pair[0], pair[1], body, tool, name);
        }
    };

    public Frame(Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (!context.getLevel().isClientSide && player instanceof ServerPlayer server) {
            AREA.mark(server, player.getUUID(), player.isShiftKeyDown(), context.getClickedPos());
            return InteractionResult.CONSUME;
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack held = user.getItemInHand(hand);
        if (!world.isClientSide && user instanceof ServerPlayer server) {
            AREA.save(server, server.getUUID());
            return InteractionResultHolder.consume(held);
        } else {
            return InteractionResultHolder.success(held);
        }
    }

    private static void show(ServerPlayer player, BlockPos[] box) {
        BoxReport report = box == null
            ? BoxReport.none()
            : new BoxReport(box[0] != null, box[0] == null ? BlockPos.ZERO : box[0], box[1] != null, box[1] == null ? BlockPos.ZERO : box[1]);
        Platform.get().sendToPlayer(player, report);
    }

    private static void say(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal("[рамка] " + text), true);
    }
}
