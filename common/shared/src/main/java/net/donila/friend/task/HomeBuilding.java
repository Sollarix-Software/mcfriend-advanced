package net.donila.friend.task;

import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class HomeBuilding extends BuildingRoutine<ServerLevel, Player, ServerPlayer, BlockPos, Direction, Block> {
    @Override ServerLevel world(BoryaEntity who) { return HouseholdAccess.world(who); }
    @Override ServerPlayer nearby(BoryaEntity who, double range) {
        Player player = HouseholdChests.playerNearby(who, range);
        return player instanceof ServerPlayer ? (ServerPlayer) player : null;
    }
    @Override UUID id(Player player) { return player.getUUID(); }
    @Override boolean sneaking(Player player) { return player.isShiftKeyDown(); }
    @Override boolean propose(BoryaEntity who, ServerPlayer player) { return who.answer2(McFriend.id("build_offer"), player); }
    @Override void tell(Player player, String key, boolean overlay, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), overlay);
    }
    @Override void mark(ServerLevel world, ServerPlayer player) {
        for (BlockPos pos : plan.blocks) {
            world.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false,
                pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 5, 0.2, 0.22, 0.2, 0);
        }
    }

    @Override Iterable<BlockPos> anchors(ServerPlayer player, int h, int v) {
        BlockPos center = player.blockPosition();
        return BlockPos.betweenClosed(center.offset(-h, -v, -h), center.offset(h, v, h));
    }
    @Override Iterable<Direction> directions() {
        return java.util.Arrays.asList(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH);
    }
    @Override BlockPos offset(BlockPos from, Direction direction, int steps) { return from.relative(direction, steps); }
    @Override boolean inHome(ServerLevel world, HomeMemory.Home home, BlockPos pos) {
        return world.isLoaded(pos) && BoryaBed.inHome(home, pos);
    }
    @Override boolean inBorder(ServerLevel world, BlockPos pos) { return world.getWorldBorder().isWithinBounds(pos); }
    @Override Block blockAt(ServerLevel world, BlockPos pos) { return world.getBlockState(pos).getBlock(); }
    @Override boolean same(ServerLevel world, BlockPos pos, Block block) { return world.getBlockState(pos).is(block); }
    @Override boolean fence(Block block) { return block instanceof FenceBlock; }
    @Override boolean supportedGap(ServerLevel world, BlockPos pos) {
        return world.isEmptyBlock(pos) && !world.isEmptyBlock(pos.below());
    }
    @Override Plan proposal(BlockPos start, BlockPos end, Block block, List<BlockPos> gap) {
        return new Plan(start.immutable(), end.immutable(), block, gap);
    }
    @Override boolean masonry(Block block) {
        return block instanceof WallBlock || block == Blocks.BRICKS || block == Blocks.STONE_BRICKS
            || block == Blocks.COBBLESTONE || block == Blocks.MOSSY_STONE_BRICKS;
    }

    @Override ServerPlayer requester(ServerLevel world) {
        Player player = world.getPlayerByUUID(requester);
        return player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }

    @Override boolean endpoints(ServerLevel world, HomeMemory.Home home) {
        return inside(world, home, plan.start) && inside(world, home, plan.end)
            && same(world, plan.start, plan.block) && same(world, plan.end, plan.block);
    }

    @Override boolean available(ServerLevel world, HomeMemory.Home home, Player player, int index) {
        BlockPos pos = plan.blocks.get(index);
        return inside(world, home, pos) && world.mayInteract(player, pos) && supportedGap(world, pos);
    }

    @Override boolean canBuild(BoryaEntity who, Player player) { return HomeRepair.builderAllowed(who, player); }

    @Override Object material() { return plan.block.getName(); }
    @Override boolean occupied(ServerLevel world, int index) {
        BlockPos pos = plan.blocks.get(index);
        return !world.getEntities(null, new AABB(pos)).isEmpty();
    }
    @Override boolean install(ServerLevel world, int index) {
        BlockPos pos = plan.blocks.get(index);
        BlockState state = Block.updateFromNeighbourShapes(plan.block.defaultBlockState(), world, pos);
        return !state.isAir() && state.canSurvive(world, pos) && world.setBlockAndUpdate(pos, state);
    }
    @Override void spend(BoryaEntity who, int slot) {
        who.bag().removeItem(slot, 1);
        who.swing(InteractionHand.MAIN_HAND);
    }

    static final class Plan {
        final BlockPos start;
        final BlockPos end;
        final Block block;
        final List<BlockPos> blocks;

        Plan(BlockPos start, BlockPos end, Block block, List<BlockPos> blocks) {
            this.start = start;
            this.end = end;
            this.block = block;
            this.blocks = blocks;
        }
    }
}
