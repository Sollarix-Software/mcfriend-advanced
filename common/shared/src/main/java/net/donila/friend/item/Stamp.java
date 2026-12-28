package net.donila.friend.item;
import net.donila.friend.platform.ResourceIds;

import com.google.gson.JsonObject;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class Stamp extends Item {
    private static final TraceStamp<Level, Player, BlockPos, BlockState> TRACE =
        new TraceStamp<Level, Player, BlockPos, BlockState>() {
            @Override UUID id(Player player) { return player.getUUID(); }
            @Override BlockState state(JsonObject block) { return Stamp.state(block); }
            @Override void set(Level level, BlockPos point, BlockState block) { level.setBlock(point, block, 3); }
            @Override void glass(Level level, BlockPos point, boolean start) {
                if (level.getBlockState(point).isAir()) {
                    Block block = start ? Blocks.LIME_STAINED_GLASS : Blocks.RED_STAINED_GLASS;
                    set(level, point, block.defaultBlockState());
                }
            }
            @Override int x(BlockPos point) { return point.getX(); }
            @Override int y(BlockPos point) { return point.getY(); }
            @Override int z(BlockPos point) { return point.getZ(); }
            @Override BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
            @Override void say(Player player, String text, Colour colour) {
                Stamp.say(player, text, ChatFormatting.valueOf(colour.name()));
            }
        };

    public Stamp(Properties properties) {
        super(properties);
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (!level.isClientSide && player != null) TRACE.use(level, player, context.getClickedPos().above(), player.isShiftKeyDown());
        return InteractionResult.SUCCESS;
    }

    public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack held = user.getItemInHand(hand);
        if (world.isClientSide) {
            return InteractionResultHolder.success(held);
        }

        TRACE.list(user);
        return InteractionResultHolder.success(held);
    }

    private static BlockState state(JsonObject block) {
        if (block.has("состояние")) {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), block.get("состояние").getAsString(), false).blockState();
            } catch (Exception e) {
                return null;
            }
        } else {
            if (!block.has("id")) {
                return null;
            }

            Optional<Block> found = BuiltInRegistries.BLOCK.getOptional(ResourceIds.parse(block.get("id").getAsString()));
            return found.<BlockState>map(Block::defaultBlockState).orElse(null);
        }
    }

    private static void say(Player player, String what, ChatFormatting colour) {
        player.displayClientMessage(Component.literal(what).withStyle(colour), false);
    }
}
