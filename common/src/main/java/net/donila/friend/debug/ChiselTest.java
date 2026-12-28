package net.donila.friend.debug;

import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.move.Breaking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class ChiselTest extends ChiselTrial {
    private static final Item[] SAMPLE = new Item[]{
        null,
        Items.WOODEN_PICKAXE,
        Items.STONE_PICKAXE,
        Items.IRON_PICKAXE,
        Items.DIAMOND_PICKAXE,
        Items.NETHERITE_PICKAXE,
        Items.DIAMOND_SHOVEL,
        Items.DIAMOND_AXE
    };

    private ChiselTest() {
    }

    public static boolean toggle(Player player) {
        boolean measuring = ChiselTrial.toggle(line -> say(player, line));
        if (player instanceof ServerPlayer server) {
            Platform.get().sendToPlayer(server, new ChiselMode(measuring));
        }

        return measuring;
    }

    private static void tell(Player player, String line) {
        McFriend.LOGGER.info(line);
        player.sendSystemMessage(Component.literal(line));
    }

    private static void say(Player player, String text) {
        player.displayClientMessage(Component.literal("[" + text + "]"), true);
    }

    public static void began(Player player, Level level, BlockPos pos) {
        if (measuring() && !level.isClientSide) start(player.getUUID(), pos.asLong(), level.getGameTime());
    }

    public static void broke(Player player, Level level, BlockPos pos, BlockState state) {
        if (!measuring() || level.isClientSide) return;
        long actual = elapsed(player.getUUID(), pos.asLong(), level.getGameTime());
        ItemStack tool = player.getMainHandItem();
        double hardness = state.getDestroySpeed(level, pos);
        double speed = tool.isEmpty() ? 1.0 : tool.getDestroySpeed(state);
        boolean needs = state.requiresCorrectToolForDrops();
        boolean suitable = !needs || !tool.isEmpty() && tool.isCorrectToolForDrops(state);
        double predicted = Breaking.ticks(level, pos, state, player);
        double bonus = player.getAttributeValue(Attributes.MINING_EFFICIENCY);
        report(line -> tell(player, line), actual, state.getBlock().getName().getString(),
            tool.isEmpty() ? null : tool.getHoverName().getString(), hardness, speed, bonus, needs, suitable, predicted,
            SAMPLE, item -> item == null ? ItemStack.EMPTY : new ItemStack(item), stack -> stack.getHoverName().getString(),
            stack -> Breaking.ticks(level, pos, state, stack));
    }

}
