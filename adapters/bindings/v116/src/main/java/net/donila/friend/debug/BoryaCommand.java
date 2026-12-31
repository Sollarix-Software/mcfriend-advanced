package net.donila.friend.debug;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.donila.friend.debug.CompanionCommands.Where;
import static net.donila.friend.debug.CompanionCommands.FOR_KIDS;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Random;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.platform.Platform;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Spots;
import net.minecraft.command.argument.EntitySummonArgumentType;
import net.minecraft.command.argument.GameProfileArgumentType;
import net.minecraft.command.suggestion.SuggestionProviders;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.Registry;

public final class BoryaCommand {
    private BoryaCommand() {
    }

    public static void register() {
        Platform.get().events().registerCommands((dispatcher, registry, environment) -> dispatcher.register(
            CommandManager.literal("borya")
                .requires(source -> FOR_KIDS || source.hasPermissionLevel(2) || canManageAi(source))
                .then(CommandManager.literal("wakeup").requires(source -> FOR_KIDS || source.hasPermissionLevel(2))
                    .executes(c -> wakeUp(c.getSource())))
                .then(CommandManager.literal("ai").requires(BoryaCommand::canManageAi)
                    .then(CommandManager.argument("enabled", BoolArgumentType.bool()).executes(c -> {
                        boolean enabled = BoolArgumentType.getBool(c, "enabled");
                        String key = CompanionCommands.setAi(c.getSource().getWorld().getServer(), enabled);
                        c.getSource().sendFeedback(new TranslatableText(key), true);
                        return 1;
                    })))
                .then(CommandManager.literal("owner").requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("set").then(CommandManager.argument("owner", GameProfileArgumentType.gameProfile())
                        .executes(c -> setManager(c.getSource(), GameProfileArgumentType.getProfileArgument(c, "owner"))))))
                .then(CommandManager.literal("assign_legacy").requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.argument("owner", GameProfileArgumentType.gameProfile())
                        .executes(c -> assignLegacy(c.getSource(), GameProfileArgumentType.getProfileArgument(c, "owner")))))
                .then(CommandManager.literal("mob").requires(source -> source.hasPermissionLevel(2))
                    .then(CompanionCommands.placements(CommandManager.argument("entity", EntitySummonArgumentType.entitySummon())
                            .suggests(SuggestionProviders.SUMMONABLE_ENTITIES),
                        CommandManager.argument("blocks", IntegerArgumentType.integer(1, 64)), BoryaCommand::mob)))));
    }

    private static ServerPlayerEntity player(ServerCommandSource source) {
        return source.getEntity() instanceof ServerPlayerEntity ? (ServerPlayerEntity)source.getEntity() : null;
    }

    private static boolean canManageAi(ServerCommandSource source) {
        MinecraftServer server = source.getWorld().getServer();
        ServerPlayerEntity player = player(source);
        return CompanionCommands.canManageAi(server.isDedicated(), player != null, source.hasPermissionLevel(2),
            !server.isDedicated() && player != null && server.isHost(player.getGameProfile()));
    }

    private static int setManager(ServerCommandSource source, java.util.Collection<com.mojang.authlib.GameProfile> owners) {
        if (owners.size() != 1 || !net.donila.friend.entity.SharedAccess.setManager(source.getWorld().getServer(), owners.iterator().next().getId())) {
            source.sendError(new TranslatableText("mcfriend.shared.failed"));
            return 0;
        }
        source.sendFeedback(new TranslatableText("mcfriend.shared.assigned"), true);
        return 1;
    }

    private static int assignLegacy(ServerCommandSource source, java.util.Collection<com.mojang.authlib.GameProfile> owners) {
        if (owners.size() != 1 || !CompanionCommands.assign(source.getWorld().getServer(), owners.iterator().next().getId())) {
            source.sendError(new TranslatableText("mcfriend.companion.legacy_unavailable"));
            return 0;
        }
        source.sendFeedback(new TranslatableText("mcfriend.companion.legacy_assigned"), true);
        return 1;
    }

    private static int wakeUp(ServerCommandSource fromWhere) {
        int all2 = CompanionCommands.wake(fromWhere.getWorld().getServer().getWorlds(),
            world3 -> world3.getEntitiesByType(ModEntities.BORYA, e -> true), b -> b.allowsControl(player(fromWhere)));
        fromWhere.sendFeedback(new LiteralText(tr(fromWhere, CompanionCommands.wakeResult(all2))), false);
        return all2;
    }

    private static int mob(CommandContext<ServerCommandSource> c, boolean withNumber, Where where, boolean helmet) throws CommandSyntaxException {
        ServerCommandSource fromWhere = (ServerCommandSource)c.getSource();
        EntityType<?> type = Registry.ENTITY_TYPE.get(EntitySummonArgumentType.getEntitySummon(c, "entity"));
        int block = withNumber ? IntegerArgumentType.getInteger(c, "blocks") : where.far;
        ServerWorld world3 = fromWhere.getWorld();
        Vec3d ya = fromWhere.getPosition();
        BoryaEntity borya = CompanionCommands.nearest(world3.getEntitiesByType(ModEntities.BORYA, e -> true),
            b -> b.allowsControl(player(fromWhere)), b -> b.squaredDistanceTo(ya));
        String problem = CompanionCommands.cannotSummon(borya, where);
        if (problem != null) {
            fromWhere.sendError(new LiteralText(tr(fromWhere, problem)));
            return 0;
        }

        double growth = type.getHeight();
        Random lot = world3.random;
        BlockPos feet = where == Where.HOME ? inHome(world3, borya, growth, lot) : outside(fromWhere, borya, where, block, growth, lot);
        if (feet == null) {
            fromWhere.sendError(new LiteralText(tr(fromWhere, CompanionCommands.noSpace(where))));
            return 0;
        }

        Entity mob = type.create(world3);
        if (mob == null) return 0;
        mob.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
        boolean wearingHelmet = helmet && mob instanceof MobEntity;
        if (mob instanceof MobEntity) {
            MobEntity living = (MobEntity)mob;
            living.initialize(world3, world3.getLocalDifficulty(feet), SpawnReason.COMMAND, null, null);
            if (wearingHelmet) {
                living.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                living.setEquipmentDropChance(EquipmentSlot.HEAD, 0.0F);
            }
        }
        if (!world3.spawnEntity(mob)) return 0;

        Vec3d offFrom = where.offFromYouDat() ? ya : borya.getPos();
        String say2 = CompanionCommands.placed(where, mob.getX() - offFrom.x, mob.getZ() - offFrom.z, wearingHelmet,
            word -> tr(fromWhere, word));
        fromWhere.sendFeedback(new LiteralText(tr(fromWhere, "Поставил: ")).append(mob.getDisplayName()).append(say2), false);
        return 1;
    }

    private static BlockPos outside(ServerCommandSource fromWhere, BoryaEntity borya, Where where, int block, double growth, Random lot) {
        ServerWorld world3 = fromWhere.getWorld();
        Vec3d ya = fromWhere.getPosition();
        Vec3d middle = where.offFromYouDat() ? ya : borya.getPos();

        return CompanionCommands.outside(where, block, borya.getX() - ya.x, borya.getZ() - ya.z,
            borya.bodyYaw, fromWhere.getRotation().y, lot::nextFloat, lot::nextInt,
            (course, far) -> gettingUp(world3, middle, course, far, growth),
            feet -> CompanionCommands.clear(feet.getX() + 0.5, feet.getZ() + 0.5, borya.getX(), borya.getZ(), ya.x, ya.z));
    }

    private static BlockPos gettingUp(ServerWorld world3, Vec3d middle, float course, int far, double growth) {
        float corner2 = course * (float) (Math.PI / 180.0);
        return Spots.ground(
            world3,
            MathHelper.floor(middle.x - MathHelper.sin(corner2) * far),
            MathHelper.floor(middle.z + MathHelper.cos(corner2) * far),
            MathHelper.floor(middle.y),
            12,
            12,
            growth
        );
    }

    private static BlockPos inHome(ServerWorld world3, BoryaEntity borya, double growth, Random lot) {
        return CompanionCommands.home(Burrow.placeHome(borya, world3, Double.MAX_VALUE), borya.getX(), borya.getZ(),
            BlockPos::getX, BlockPos::getZ, p -> Spots.ground(world3, p.getX(), p.getZ(), p.getY(), 0, 0, growth) != null,
            lot::nextInt);
    }

    private static String tr(ServerCommandSource fromWhere, String russian) {
        return PlayerLanguage.tr(player(fromWhere), russian);
    }
}
