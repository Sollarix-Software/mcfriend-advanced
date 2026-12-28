package net.donila.friend.debug;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.donila.friend.task.HomeRepair;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

/** Server-only hooks for the GitHub Actions home-repair scenarios. */
public final class HomeRepairCommand extends RepairScenario {
    private final ServerCommandSource source;

    private HomeRepairCommand(ServerCommandSource source) {
        this.source = source;
    }

    public static void register() {
        if (!Boolean.getBoolean("mcfriend.repairAcceptance")) return;
        Platform.get().events().registerCommands((dispatcher, dedicated, integrated) -> dispatcher.register(
            CommandManager.literal("mcfriend_repair").requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("snapshot").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.SNAPSHOT)))
                .then(CommandManager.literal("scan").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.SCAN)))
                .then(CommandManager.literal("accept").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.ACCEPT)))
                .then(CommandManager.literal("pause").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.PAUSE)))
                .then(CommandManager.literal("resume").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.RESUME)))
                .then(CommandManager.literal("status").executes(c -> new HomeRepairCommand(c.getSource()).run(Operation.STATUS)))
                .then(CommandManager.literal("give")
                    .then(CommandManager.argument("item", StringArgumentType.word())
                        .then(CommandManager.argument("count", IntegerArgumentType.integer(1, 64))
                            .executes(c -> new HomeRepairCommand(c.getSource()).give(StringArgumentType.getString(c, "item"),
                                IntegerArgumentType.getInteger(c, "count"))))))
        ));
    }

    boolean prepare(BoryaEntity borya, HomeRepair repair) {
        ServerPlayerEntity player = source.getEntity() instanceof ServerPlayerEntity ? (ServerPlayerEntity) source.getEntity() : null;
        return repair.prepareCi(borya, player);
    }

    boolean add(BoryaEntity borya, String itemId, int count) {
        Identifier key = Identifier.tryParse(itemId);
        Item item = key == null ? Items.AIR : Registry.ITEM.get(key);
        if (item == Items.AIR) return false;
        ItemStack stack = new ItemStack(item, count);
        if (borya.bag() instanceof BoryaSack) ((BoryaSack) borya.bag()).addStack(stack);
        return true;
    }

    void say(String text) {
        McFriend.LOGGER.info(text);
        source.sendFeedback(new LiteralText(text), false);
    }

    void fail(String text) {
        McFriend.LOGGER.info(text);
        source.sendError(new LiteralText(text));
    }

    BoryaEntity borya() {
        ServerWorld world = source.getWorld();
        return (BoryaEntity) world.getEntitiesByType(ModEntities.BORYA, entity -> entity.isAlive()
            && (((BoryaEntity)entity).sharedCompanion() || source.getEntity() instanceof ServerPlayerEntity
                && ((BoryaEntity)entity).allowsControl((ServerPlayerEntity)source.getEntity()))).stream().findFirst().orElse(null);
    }
}
