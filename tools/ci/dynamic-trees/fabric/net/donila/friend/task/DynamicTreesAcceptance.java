package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.donila.friend.wood.Trees;
import net.donila.friend.wood.Request;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.tags.ItemTags;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class DynamicTreesAcceptance implements ModInitializer {
    private static BlockPos trunk;

    private static BoryaEntity cutter;
    private static Wood work;
    private static Request request;
    private static long started;
    private static boolean fallen;

    private static void observe(ServerLevel level) {
        if (cutter == null || cutter.level() != level) return;
        long age = level.getGameTime() - started;
        if (!fallen) {
            require(age < 1200, "tree was not felled within one minute");
            BlockState branch = level.getBlockState(trunk);
            require(DynamicTreesModule.branch(branch), "trunk vanished before the last swing");
            if (!work.hit(cutter, level, trunk, branch)) return;
            require(!DynamicTreesModule.branch(level.getBlockState(trunk)), "lower trunk must be gone after felling");
            cutter.firewood(null);
            cutter.setNoAi(false);
            cutter.setNoGravity(false);
            fallen = true;
            started = level.getGameTime();
            return;
        }
        work.collectDynamicLogs(cutter, level, request);
        if (age < 300) return;
        int logs = 0;
        for (int i = 0; i < cutter.bag().getContainerSize(); i++) {
            ItemStack stack = cutter.bag().getItem(i);
            if (stack.is(ItemTags.LOGS)) logs += stack.getCount();
        }
        System.out.println("CI_DYNAMIC_BAG logs=" + logs + " at=" + cutter.blockPosition());
        if (logs > 0) System.out.println("CI_DYNAMIC_HARVEST_OK_" + trunk.getX() + " logs=" + logs);
        cutter.discard();
        cutter = null;
        work = null;
        request = null;
    }

    @Override
    public void onInitialize() {
        ServerTickEvents.END_WORLD_TICK.register(DynamicTreesAcceptance::observe);
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
            dispatcher.register(Commands.literal("mcfriend_test_dynamic_trees")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    try {
                        verifyFelling(context.getSource().getLevel());
                    } catch (RuntimeException e) {
                        context.getSource().sendFailure(Component.literal(String.valueOf(e.getMessage())));
                        throw e;
                    }
                    context.getSource().sendSuccess(() -> Component.literal("CI_FABRIC_DYNAMIC_TREES_OK"), false);
                    return 1;
                }))
        );
    }

    private static void verifyFelling(ServerLevel level) {
        var companions = level.getEntities(ModEntities.BORYA, entity -> entity.getTags().contains("ci_dynamic_trees"));
        require(companions.size() == 1, "expected one test companion");
        BoryaEntity borya = companions.get(0);
        trunk = borya.blockPosition().east(4);
        borya.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));

        require(DynamicTreesModule.active(), "Dynamic Trees integration must be active");
        Trees.Tree tree = Trees.lookOver(level, trunk, null);
        require(tree != null && tree.lower().equals(trunk), "fixture must be a rooted Dynamic Trees trunk");
        BlockPos first = Wood.whereStands(level, tree, borya, new LongOpenHashSet());
        require(first != null, "wood task must find an initial position");
        moveTo(borya, first);
        require(DynamicTreesModule.canStartFelling(borya, level, trunk), "initial position must allow felling");

        BlockPos close = closeStand(first);
        int growth = (int) Math.ceil(borya.getBbHeight());
        // У этой ёлки над соседней клеткой висят листья, поэтому ближняя стойка
        // бывает занята. Проверяем близкий удар только там, где Боря реально встаёт.
        if (!close.equals(first) && Wood.mayStands(level, close, growth)) {
            moveTo(borya, close);
            require(DynamicTreesModule.canStartFelling(borya, level, trunk),
                "close stand must allow felling even when the sight ray hits the top of the trunk");
            moveTo(borya, first);
        }

        Direction side = standingSide(first, trunk);
        level.setBlockAndUpdate(first.relative(side.getClockWise()), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(first.relative(side.getCounterClockWise()), Blocks.STONE.defaultBlockState());
        require(!DynamicTreesModule.canStartFelling(borya, level, trunk), "blocked sideways escape must prevent the first swing");

        BlockPos alternate = Wood.whereStands(level, tree, borya, new LongOpenHashSet());
        require(alternate != null && !alternate.equals(first), "wood task must choose another position for the same tree");
        moveTo(borya, alternate);
        require(DynamicTreesModule.canStartFelling(borya, level, trunk), "alternate position must allow felling with both barriers still in place");
        if (borya.getTags().contains("ci_stand_only")) {
            require(DynamicTreesModule.fell(borya, level, trunk, level.getBlockState(trunk)), "felling must finish");
            require(!DynamicTreesModule.branch(level.getBlockState(trunk)), "trunk must be gone");
            borya.discard();
            return;
        }

        // One swing tick at a time, then observe the actual dropped items and the companion's bag.
        request = new Request(UUID.randomUUID(), trunk);
        work = new Wood();
        borya.firewood(request);
        work.begin(borya);
        cutter = borya;
        fallen = false;
        started = level.getGameTime();
    }

    private static void moveTo(BoryaEntity borya, BlockPos feet) {
        Vec3 position = Vec3.atBottomCenterOf(feet);
        borya.setPos(position.x, position.y, position.z);
    }

    private static BlockPos closeStand(BlockPos first) {
        int dx = Integer.signum(first.getX() - trunk.getX());
        int dz = Integer.signum(first.getZ() - trunk.getZ());
        if (dx == 0 && dz == 0) {
            return first;
        }
        if (Math.abs(first.getX() - trunk.getX()) >= Math.abs(first.getZ() - trunk.getZ())) {
            return new BlockPos(trunk.getX() + dx, first.getY(), trunk.getZ());
        }
        return new BlockPos(trunk.getX(), first.getY(), trunk.getZ() + dz);
    }

    private static Direction standingSide(BlockPos feet, BlockPos cut) {
        int dx = feet.getX() - cut.getX();
        int dz = feet.getZ() - cut.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static void require(boolean passed, String message) {
        if (!passed) {
            throw new IllegalStateException(message);
        }
    }
}
