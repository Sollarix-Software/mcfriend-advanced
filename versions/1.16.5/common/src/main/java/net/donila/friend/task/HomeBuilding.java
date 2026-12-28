package net.donila.friend.task;

import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.TranslatableText;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.Box;

public final class HomeBuilding extends BuildingRoutine<ServerWorld, PlayerEntity, ServerPlayerEntity, BlockPos, Direction, Block> {
    @Override ServerWorld world(BoryaEntity who) { return HouseholdAccess.world(who); }
    @Override ServerPlayerEntity nearby(BoryaEntity who, double range) {
        PlayerEntity player = HouseholdChests.playerNearby(who, range);
        return player instanceof ServerPlayerEntity ? (ServerPlayerEntity) player : null;
    }
    @Override UUID id(PlayerEntity player) { return player.getUuid(); }
    @Override boolean sneaking(PlayerEntity player) { return player.isSneaking(); }
    @Override boolean propose(BoryaEntity who, ServerPlayerEntity player) { return who.answer2(McFriend.id("build_offer"), player); }
    @Override void tell(PlayerEntity player, String key, boolean overlay, Object... args) {
        player.sendMessage(new TranslatableText(key, args), overlay);
    }
    @Override void mark(ServerWorld world, ServerPlayerEntity player) {
        for (BlockPos pos : plan.blocks) {
            world.spawnParticles(player, ParticleTypes.HAPPY_VILLAGER, false,
                pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 5, 0.2, 0.22, 0.2, 0);
        }
    }

    @Override Iterable<BlockPos> anchors(ServerPlayerEntity player, int h, int v) {
        BlockPos center = player.getBlockPos();
        return BlockPos.iterate(center.add(-h, -v, -h), center.add(h, v, h));
    }
    @Override Iterable<Direction> directions() {
        return java.util.Arrays.asList(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH);
    }
    @Override BlockPos offset(BlockPos from, Direction direction, int steps) { return from.offset(direction, steps); }
    @Override boolean inHome(ServerWorld world, HomeMemory.Home home, BlockPos pos) {
        return world.isChunkLoaded(pos) && BoryaBed.inHome(home, pos);
    }
    @Override boolean inBorder(ServerWorld world, BlockPos pos) { return world.getWorldBorder().contains(pos); }
    @Override Block blockAt(ServerWorld world, BlockPos pos) { return world.getBlockState(pos).getBlock(); }
    @Override boolean same(ServerWorld world, BlockPos pos, Block block) { return world.getBlockState(pos).isOf(block); }
    @Override boolean fence(Block block) { return block instanceof FenceBlock; }
    @Override boolean supportedGap(ServerWorld world, BlockPos pos) {
        return world.isAir(pos) && !world.isAir(pos.down());
    }
    @Override Plan proposal(BlockPos start, BlockPos end, Block block, List<BlockPos> gap) {
        return new Plan(start.toImmutable(), end.toImmutable(), block, gap);
    }
    @Override boolean masonry(Block block) {
        return block instanceof WallBlock || block == Blocks.BRICKS || block == Blocks.STONE_BRICKS
            || block == Blocks.COBBLESTONE || block == Blocks.MOSSY_STONE_BRICKS;
    }

    @Override ServerPlayerEntity requester(ServerWorld world) {
        PlayerEntity player = world.getPlayerByUuid(requester);
        return player instanceof ServerPlayerEntity ? (ServerPlayerEntity) player : null;
    }

    @Override boolean endpoints(ServerWorld world, HomeMemory.Home home) {
        return inside(world, home, plan.start) && inside(world, home, plan.end)
            && same(world, plan.start, plan.block) && same(world, plan.end, plan.block);
    }

    @Override boolean available(ServerWorld world, HomeMemory.Home home, PlayerEntity player, int index) {
        BlockPos pos = plan.blocks.get(index);
        return inside(world, home, pos) && world.canPlayerModifyAt(player, pos) && supportedGap(world, pos);
    }

    @Override boolean canBuild(BoryaEntity who, PlayerEntity player) { return HomeRepair.builderAllowed(who, player); }

    @Override Object material() { return new TranslatableText(plan.block.getTranslationKey()); }
    @Override boolean occupied(ServerWorld world, int index) {
        BlockPos pos = plan.blocks.get(index);
        return !world.getOtherEntities(null, new Box(pos)).isEmpty();
    }
    @Override boolean install(ServerWorld world, int index) {
        BlockPos pos = plan.blocks.get(index);
        BlockState state = Block.postProcessState(plan.block.getDefaultState(), world, pos);
        return !state.isAir() && state.canPlaceAt(world, pos) && world.setBlockState(pos, state, 3);
    }
    @Override void spend(BoryaEntity who, int slot) {
        who.bag().removeStack(slot, 1);
        who.swingHand(Hand.MAIN_HAND);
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
