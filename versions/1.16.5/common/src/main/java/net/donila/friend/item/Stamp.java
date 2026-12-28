/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;
import net.minecraft.text.LiteralText;

import com.google.gson.JsonObject;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class Stamp
extends Item {
    private static final TraceStamp<World, PlayerEntity, BlockPos, BlockState> TRACE =
        new TraceStamp<World, PlayerEntity, BlockPos, BlockState>() {
            @Override UUID id(PlayerEntity player) { return player.getUuid(); }
            @Override BlockState state(JsonObject block) { return Stamp.state(block); }
            @Override void set(World level, BlockPos point, BlockState block) { level.setBlockState(point, block, 3); }
            @Override void glass(World level, BlockPos point, boolean start) {
                if (level.getBlockState(point).isAir()) {
                    Block block = start ? Blocks.LIME_STAINED_GLASS : Blocks.RED_STAINED_GLASS;
                    set(level, point, block.getDefaultState());
                }
            }
            @Override int x(BlockPos point) { return point.getX(); }
            @Override int y(BlockPos point) { return point.getY(); }
            @Override int z(BlockPos point) { return point.getZ(); }
            @Override BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
            @Override void say(PlayerEntity player, String text, Colour colour) {
                Stamp.say(player, text, Formatting.valueOf(colour.name()));
            }
        };

    public Stamp(Item.Settings properties) {
        super(properties);
    }

    public ActionResult useOnBlock(ItemUsageContext context) {
        World level = context.getWorld();
        PlayerEntity player = context.getPlayer();
        if (!level.isClient && player != null) TRACE.use(level, player, context.getBlockPos().up(), player.isSneaking());
        return ActionResult.SUCCESS;
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack held = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(held);
        }
        TRACE.list(user);
        return TypedActionResult.success(held);
    }

    private static BlockState state(JsonObject block) {
        if (block.has("состояние")) {
            try {
                return new BlockArgumentParser(new com.mojang.brigadier.StringReader(block.get("состояние").getAsString()), false).parse(false).getBlockState();
            }
            catch (Exception e) {
                return null;
            }
        }
        if (!block.has("id")) {
            return null;
        }
        Optional<Block> found = Registry.BLOCK.getOrEmpty(new Identifier((String)block.get("id").getAsString()));
        return found.map(Block::getDefaultState).orElse(null);
    }

    private static void say(PlayerEntity player, String what, Formatting colour) {
        player.sendMessage((Text)new LiteralText((String)what).formatted(colour), false);
    }
}
