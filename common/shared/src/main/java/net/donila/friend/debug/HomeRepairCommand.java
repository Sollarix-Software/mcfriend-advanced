package net.donila.friend.debug;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.donila.friend.task.HomeRepair;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Server-only hooks for the GitHub Actions home-repair scenarios. */
public final class HomeRepairCommand extends RepairScenario {
    private final CommandSourceStack source;

    private HomeRepairCommand(CommandSourceStack source) {
        this.source = source;
    }

    public static void register() {
        if (!Boolean.getBoolean("mcfriend.repairAcceptance")) return;
        Platform.get().events().registerCommands((dispatcher, registry, environment) -> dispatcher.register(
            Commands.literal("mcfriend_repair").requires(source -> source.hasPermission(2))
                .then(Commands.literal("snapshot").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.SNAPSHOT)))
                .then(Commands.literal("scan").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.SCAN)))
                .then(Commands.literal("accept").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.ACCEPT)))
                .then(Commands.literal("pause").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.PAUSE)))
                .then(Commands.literal("resume").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.RESUME)))
                .then(Commands.literal("status").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.STATUS)))
                .then(Commands.literal("give")
                    .then(Commands.argument("item", StringArgumentType.word())
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                            .executes(c -> new HomeRepairCommand(c.getSource()).give(StringArgumentType.getString(c, "item"),
                                IntegerArgumentType.getInteger(c, "count"))))))
        ));
    }

    boolean prepare(BoryaEntity borya, HomeRepair repair) {
        return repair.prepareCi(borya, source.getEntity() instanceof ServerPlayer player ? player : null);
    }

    boolean add(BoryaEntity borya, String itemId, int count) {
        ResourceLocation key = ResourceLocation.tryParse(itemId);
        Item item = key == null ? Items.AIR : BuiltInRegistries.ITEM.get(key);
        if (item == Items.AIR) return false;
        ItemStack stack = new ItemStack(item, count);
        if (borya.bag() instanceof BoryaSack sack) sack.addItem(stack);
        else borya.bag().setItem(0, stack);
        return true;
    }

    void say(String text) {
        McFriend.LOGGER.info(text);
        source.sendSuccess(() -> Component.literal(text), false);
    }

    void fail(String text) {
        McFriend.LOGGER.info(text);
        source.sendFailure(Component.literal(text));
    }

    BoryaEntity borya() {
        ServerLevel world = source.getLevel();
        return world.getEntities(ModEntities.BORYA, entity -> entity.isAlive()).stream().findFirst().orElse(null);
    }
}
