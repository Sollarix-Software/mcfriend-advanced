package net.donila.friend.debug;

import net.donila.friend.shim.ServerValues;
import net.donila.friend.platform.Platform;
import net.minecraft.text.LiteralText;

import net.donila.friend.McFriend;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.move.Breaking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.donila.friend.net.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class ChiselTest extends ChiselTrial {
    private static final Item[] SAMPLE;

    private ChiselTest() {
    }

    public static boolean toggle(PlayerEntity player) {
        boolean measuring = ChiselTrial.toggle(line -> say(player, line));
        if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity server = (ServerPlayerEntity)player;
            Platform.get().sendToPlayer((ServerPlayerEntity)server, (CustomPayload)new ChiselMode(measuring));
        }
        return measuring;
    }

    private static void tell(PlayerEntity player, String line) {
        McFriend.LOGGER.info(line);
        player.sendMessage((Text)new LiteralText((String)line), false);
    }

    private static void say(PlayerEntity player, String text) {
        player.sendMessage((Text)new LiteralText((String)("[" + text + "]")), true);
    }

    public static void began(PlayerEntity player, World level, BlockPos pos) {
        if (measuring() && !level.isClient) start(player.getUuid(), pos.asLong(), level.getTime());
    }

    public static void broke(PlayerEntity player, World level, BlockPos pos, BlockState state) {
        if (!measuring() || level.isClient) return;
        long actual = elapsed(player.getUuid(), pos.asLong(), level.getTime());
        ItemStack tool = player.getMainHandStack();
        double hardness = state.getHardness((BlockView)level, pos);
        double speed = tool.isEmpty() ? 1.0 : (double)tool.getMiningSpeedMultiplier(state);
        boolean needs = state.isToolRequired();
        boolean suitable = !needs || !tool.isEmpty() && tool.isSuitableFor(state);
        double predicted = Breaking.ticks((BlockView)level, pos, state, (LivingEntity)player);
        double bonus = net.donila.friend.item.Enchantments.efficiency(tool);
        report(line -> tell(player, line), actual, ServerValues.blockName(state.getBlock()).getString(),
            tool.isEmpty() ? null : tool.getName().getString(), hardness, speed, bonus, needs, suitable, predicted,
            SAMPLE, item -> item == null ? ItemStack.EMPTY : new ItemStack(item), stack -> stack.getName().getString(),
            stack -> Breaking.ticks(level, pos, state, stack));
    }

    static {
        SAMPLE = new Item[]{null, Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_AXE};
    }
}

