package net.donila.friend.debug;

import net.donila.friend.platform.Platform;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.donila.friend.debug.CompanionCommands.Where;
import static net.donila.friend.debug.CompanionCommands.FOR_KIDS;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.talk.PlayerLanguage;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Spots;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class BoryaCommand {
    private BoryaCommand() {
    }

    public static void register() {
        Platform.get().events().registerCommands((dispatcher, registry, environment) -> dispatcher.register(
            Commands.literal("borya").requires(BoryaCommand::canUseRoot)
                .then(Commands.literal("wakeup").requires(who2 -> FOR_KIDS || who2.hasPermission(2))
                    .executes(c -> wakeUp(c.getSource())))
                .then(Commands.literal("ai").requires(BoryaCommand::canManageAi)
                    .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(c -> {
                        boolean enabled = BoolArgumentType.getBool(c, "enabled");
                        String key = CompanionCommands.setAi(c.getSource().getServer(), enabled);
                        c.getSource().sendSuccess(() -> Component.translatable(key), true);
                        return 1;
                    })))
                .then(Commands.literal("owner").requires(source -> source.hasPermission(2))
                    .then(Commands.literal("set").then(Commands.argument("owner", GameProfileArgument.gameProfile())
                        .executes(c -> setManager(c.getSource(), GameProfileArgument.getGameProfiles(c, "owner"))))))
                .then(Commands.literal("assign_legacy").requires(source -> source.hasPermission(2))
                    .then(Commands.argument("owner", GameProfileArgument.gameProfile())
                        .executes(c -> assignLegacy(c.getSource(), GameProfileArgument.getGameProfiles(c, "owner")))))
                .then(Commands.literal("mob").requires(source -> source.hasPermission(2))
                    .then(CompanionCommands.placements(Commands.argument("entity", ResourceArgument.resource(registry, Registries.ENTITY_TYPE))
                            .suggests(SuggestionProviders.SUMMONABLE_ENTITIES),
                        Commands.argument("blocks", IntegerArgumentType.integer(1, 64)), BoryaCommand::mob)))));
    }

    // The host may manage world AI even when cheats are off. Child permissions remain independent.
    static boolean canUseRoot(CommandSourceStack source) {
        return rootAllowed(source.hasPermission(2), canManageAi(source));
    }

    static boolean rootAllowed(boolean operator, boolean managesAi) {
        return FOR_KIDS || operator || managesAi;
    }

    static boolean canManageAi(CommandSourceStack source) {
        var server = source.getServer();
        boolean operator = source.hasPermission(2);
        // Minecraft probes command restrictions during login with a serverless compilation context.
        // Only its explicit permission level applies, just as for other non-player sources.
        if (server == null) return operator;
        return CompanionCommands.canManageAi(server.isDedicatedServer(), source.getPlayer() != null, operator,
            !server.isDedicatedServer() && source.getPlayer() != null && server.isSingleplayerOwner(source.getPlayer().getGameProfile()));
    }

    private static int setManager(CommandSourceStack source, java.util.Collection<com.mojang.authlib.GameProfile> owners) {
        if (owners.size() != 1 || !net.donila.friend.entity.SharedAccess.setManager(source.getServer(), owners.iterator().next().getId())) {
            source.sendFailure(Component.translatable("mcfriend.shared.failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("mcfriend.shared.assigned"), true);
        return 1;
    }

    private static int assignLegacy(CommandSourceStack source, java.util.Collection<com.mojang.authlib.GameProfile> owners) {
        if (owners.size() != 1 || !CompanionCommands.assign(source.getServer(), owners.iterator().next().getId())) {
            source.sendFailure(Component.translatable("mcfriend.companion.legacy_unavailable"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("mcfriend.companion.legacy_assigned"), true);
        return 1;
    }

    private static int wakeUp(CommandSourceStack fromWhere) {
        int all2 = CompanionCommands.wake(fromWhere.getServer().getAllLevels(),
            world3 -> world3.getEntities(ModEntities.BORYA, e -> true), b -> b.allowsControl(fromWhere.getPlayer()));
        fromWhere.sendSuccess(() -> Component.literal(tr(fromWhere, CompanionCommands.wakeResult(all2))), false);
        return all2;
    }

    private static int mob(CommandContext<CommandSourceStack> c, boolean withNumber, Where where, boolean helmet) throws CommandSyntaxException {
        CommandSourceStack fromWhere = (CommandSourceStack)c.getSource();
        Reference<EntityType<?>> who2 = ResourceArgument.getSummonableEntityType(c, "entity");
        int block = withNumber ? IntegerArgumentType.getInteger(c, "blocks") : where.far;
        ServerLevel world3 = fromWhere.getLevel();
        Vec3 ya = fromWhere.getPosition();
        BoryaEntity borya = CompanionCommands.nearest(world3.getEntities(ModEntities.BORYA, e -> true),
            b -> b.allowsControl(fromWhere.getPlayer()), b -> b.distanceToSqr(ya));
        String problem = CompanionCommands.cannotSummon(borya, where);
        if (problem != null) {
            fromWhere.sendFailure(Component.literal(tr(fromWhere, problem)));
            return 0;
        }

        double growth = SceneItems.height(who2.value());
        RandomSource lot = world3.getRandom();
        BlockPos feet = where == Where.HOME ? inHome(world3, borya, growth, lot) : outside(fromWhere, borya, where, block, growth, lot);
        if (feet == null) {
            fromWhere.sendFailure(Component.literal(tr(fromWhere, CompanionCommands.noSpace(where))));
            return 0;
        }

        Entity mob = SummonCommand.createEntity(fromWhere, who2, Vec3.atBottomCenterOf(feet), new CompoundTag(), true);
        boolean wearingHelmet = helmet && mob instanceof Mob;
        if (wearingHelmet) {
            SceneItems.equipHelmet((Mob)mob);
        }

        Vec3 offFrom = where.offFromYouDat() ? ya : borya.position();
        String say2 = CompanionCommands.placed(where, mob.getX() - offFrom.x, mob.getZ() - offFrom.z, wearingHelmet,
            word -> tr(fromWhere, word));
        fromWhere.sendSuccess(() -> Component.literal(tr(fromWhere, "Поставил: ")).append(mob.getDisplayName()).append(say2), false);
        return 1;
    }

    private static BlockPos outside(CommandSourceStack fromWhere, BoryaEntity borya, Where where, int block, double growth, RandomSource lot) {
        ServerLevel world3 = fromWhere.getLevel();
        Vec3 ya = fromWhere.getPosition();
        Vec3 middle = where.offFromYouDat() ? ya : borya.position();

        return CompanionCommands.outside(where, block, borya.getX() - ya.x, borya.getZ() - ya.z,
            borya.yBodyRot, fromWhere.getRotation().y, lot::nextFloat, lot::nextInt,
            (course, far) -> gettingUp(world3, middle, course, far, growth),
            feet -> CompanionCommands.clear(feet.getX() + 0.5, feet.getZ() + 0.5, borya.getX(), borya.getZ(), ya.x, ya.z));
    }

    private static BlockPos gettingUp(ServerLevel world3, Vec3 middle, float course, int far, double growth) {
        float corner2 = course * (float) (Math.PI / 180.0);
        return Spots.ground(
            world3,
            Mth.floor(middle.x - Mth.sin(corner2) * far),
            Mth.floor(middle.z + Mth.cos(corner2) * far),
            Mth.floor(middle.y),
            12,
            12,
            growth
        );
    }

    private static BlockPos inHome(ServerLevel world3, BoryaEntity borya, double growth, RandomSource lot) {
        return CompanionCommands.home(Burrow.placeHome(borya, world3, Double.MAX_VALUE), borya.getX(), borya.getZ(),
            BlockPos::getX, BlockPos::getZ, p -> Spots.ground(world3, p.getX(), p.getZ(), p.getY(), 0, 0, growth) != null,
            lot::nextInt);
    }

    private static String tr(CommandSourceStack fromWhere, String russian) {
        return PlayerLanguage.tr(fromWhere.getPlayer(), russian);
    }
}
