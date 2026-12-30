package net.donila.friend.home;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.OtherWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.BlockState;

public abstract class HomeAccess extends CampSurvey<BlockPos, ServerPlayerEntity> {
    static String savedTier(HomeGuess.Tier tier) { return tier.name(); }

    long clock(BoryaEntity who) {
        return who.getEntityWorld() instanceof ServerWorld ? who.getEntityWorld().getTime() : Long.MIN_VALUE;
    }
    ServerPlayerEntity nearby(BoryaEntity who, double range) {
        UUID id = net.donila.friend.entity.SharedAccess.owner(who);
        net.minecraft.entity.player.PlayerEntity owner = id == null ? who.nearbyOwner(range) : who.getEntityWorld().getPlayerByUuid(id);
        return owner instanceof ServerPlayerEntity && owner.isAlive() && !owner.isSpectator() && who.distanceTo(owner) <= range ? (ServerPlayerEntity) owner : null;
    }
    UUID id(ServerPlayerEntity player) { return player.getUuid(); }
    boolean accessible(BoryaEntity who, ServerPlayerEntity player) {
        ServerWorld world3 = player.getServerWorld();
        return (net.donila.friend.entity.SharedAccess.unclaimed(who)
            || net.donila.friend.entity.SharedAccess.manager(who, player.getUuid())) && world3 != null && who.getEntityWorld() == world3 && OtherWorld.top(world3);
    }
    List<HomeGuess.Score> rate(ServerPlayerEntity player, int range) {
        return HomeGuess.rate(player.getServerWorld(), player.getBlockPos(), range, player);
    }
    BlockPos center() { return player.getBlockPos(); }
    BlockPos spawn() {
        return player.getSpawnPointDimension() == player.getServerWorld().getRegistryKey() ? player.getSpawnPointPosition() : null;
    }

    Region<BlockPos> region() { return new Scan(player.getServerWorld()); }

    private static final class Scan extends Region<BlockPos> {
        final ServerWorld world;
        Scan(ServerWorld world) { this.world = world; }

        int x(BlockPos pos) { return pos.getX(); }
        int y(BlockPos pos) { return pos.getY(); }
        int z(BlockPos pos) { return pos.getZ(); }
        BlockPos stable(BlockPos pos) { return pos.toImmutable(); }
        Iterable<BlockPos> area(int x0, int y0, int z0, int x1, int y1, int z1) {
            return BlockPos.iterate(x0, y0, z0, x1, y1, z1);
        }
        boolean loaded(BlockPos pos) { return world.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4); }
        boolean base(BlockPos pos) { return loaded(pos) && baseBlock(world.getBlockState(pos)); }
        boolean table(BlockPos pos) {
            return loaded(pos) && world.getBlockState(pos).getBlock() == Blocks.CRAFTING_TABLE && Placed.of(world).exists(pos);
        }
        boolean anchor(BlockPos pos) {
            return loaded(pos) && Placed.of(world).exists(pos) && anchorBlock(world.getBlockState(pos));
        }
    }

    UUID ownerId() { return player.getUuid(); }
    double ownerX() { return player.getX(); }
    double ownerZ() { return player.getZ(); }
    double ownerDistance(BoryaEntity who) { return who.distanceTo(player); }
    long dayTime() { return player.getServerWorld().getTimeOfDay(); }
    long lastVisit() {
        return Presence.of(player.getServerWorld()).last(player.getUuid(), this.home.x(), this.home.z(), this.home.lower(), this.home.top(), 16.0);
    }

    HomeMemory.Home surveyHome() {
        BlockPos center = new BlockPos(this.home.x(), this.home.lower() + 2, this.home.z());
        return clusterArea(
            player.getServerWorld(), center, this.home.whose(), this.home.with(), HomeGuess.Tier.HOME, 1.0
        );
    }

    boolean visible(HomeMemory.Home home) {
        return Math.abs(home.x() - player.getX()) <= 44.0
            && Math.abs(home.z() - player.getZ()) <= 44.0
            && Math.abs(home.lower() - player.getY()) <= 44.0
            && player.getServerWorld().getChunkManager().getWorldChunk((int)Math.floor(home.x()) >> 4, (int)Math.floor(home.z()) >> 4) != null;
    }

    private static boolean baseBlock(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.CRAFTING_TABLE
            || b instanceof ChestBlock
            || b instanceof BarrelBlock
            || b instanceof AbstractFurnaceBlock
            || b instanceof BedBlock;
    }

    private static boolean anchorBlock(BlockState state) {
        Block b = state.getBlock();
        return b instanceof ChestBlock
            || b instanceof BarrelBlock
            || b instanceof BedBlock;
    }

    public static HomeMemory.Home clusterArea(
        ServerWorld world3, BlockPos center, UUID whose, long now2, HomeGuess.Tier tier, double chance
    ) {
        return new Scan(world3).cluster(center, whose, now2, tier, chance);
    }

    public void enablePoint(BlockPos p) {
        HomeMemory.Home d3 = this.home();
        if (d3 == null || BoryaBed.inHome(d3, p)) {
            return;
        }
        expand(d3, p.getX(), p.getY(), p.getZ());
    }
}
