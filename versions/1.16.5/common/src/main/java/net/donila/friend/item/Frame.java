/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import net.donila.friend.platform.PositionText;
import net.donila.friend.platform.Platform;
import net.minecraft.text.LiteralText;
import java.io.IOException;

import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.Cut;
import net.donila.friend.item.ModItems;
import net.donila.friend.move.Moves;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.donila.friend.net.CustomPayload;
import net.minecraft.util.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Frame
extends Item {
    private static final RouteFrame<ServerPlayerEntity, BlockPos> AREA = new RouteFrame<ServerPlayerEntity, BlockPos>() {
        @Override void say(ServerPlayerEntity player, String text) { Frame.say(player, text); }
        @Override void show(ServerPlayerEntity player, BlockPos[] box) { Frame.show(player, box); }
        @Override BlockPos[] route(ServerPlayerEntity player) { return ModItems.Wand.lastPair(player); }
        @Override BlockPos[] empty() { return new BlockPos[2]; }
        @Override String label(BlockPos point) { return PositionText.format(point); }
        @Override int x(BlockPos point) { return point.getX(); }
        @Override int y(BlockPos point) { return point.getY(); }
        @Override int z(BlockPos point) { return point.getZ(); }
        @Override long cells(BlockPos a, BlockPos b) { return Cut.cells(a, b); }
        @Override Cut.Done write(ServerPlayerEntity player, BlockPos[] box, BlockPos[] pair, String name) throws IOException {
            Moves.Body body = ModItems.Wand.bodyFor(player, true);
            String tool = player.getOffHandStack().isEmpty() ? "" : Registry.ITEM.getId(player.getOffHandStack().getItem()).toString();
            return Cut.write(player.getEntityWorld(), box[0], box[1], pair[0], pair[1], body, tool, name);
        }
    };

    public Frame(Item.Settings properties) {
        super(properties);
    }

    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (context.getWorld().isClient || !(player instanceof ServerPlayerEntity)) {
            return ActionResult.SUCCESS;
        }
        ServerPlayerEntity server = (ServerPlayerEntity)player;
        AREA.mark(server, player.getUuid(), player.isSneaking(), context.getBlockPos());
        return ActionResult.CONSUME;
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack held = user.getStackInHand(hand);
        if (world.isClient || !(user instanceof ServerPlayerEntity)) {
            return TypedActionResult.success(held);
        }
        ServerPlayerEntity server = (ServerPlayerEntity)user;
        AREA.save(server, server.getUuid());
        return TypedActionResult.consume(held);
    }

    private static void show(ServerPlayerEntity player, BlockPos[] box) {
        BoxReport report = box == null ? BoxReport.none() : new BoxReport(box[0] != null, box[0] == null ? BlockPos.ORIGIN : box[0], box[1] != null, box[1] == null ? BlockPos.ORIGIN : box[1]);
        Platform.get().sendToPlayer((ServerPlayerEntity)player, (CustomPayload)report);
    }

    private static void say(ServerPlayerEntity player, String text) {
        player.sendMessage((Text)new LiteralText((String)("[рамка] " + text)), true);
    }
}
