package net.donila.friend.home;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.OtherWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;

public abstract class HomeAccess extends CampSurvey<BlockPos, ServerPlayer> {
    static String savedTier(HomeGuess.Tier tier) { return tier.savedName; }

    long clock(BoryaEntity who) {
        return who.level() instanceof ServerLevel ? who.level().getGameTime() : Long.MIN_VALUE;
    }
    ServerPlayer nearby(BoryaEntity who, double range) {
        UUID id = net.donila.friend.entity.SharedAccess.owner(who);
        net.minecraft.world.entity.player.Player owner = id == null ? who.nearbyOwner(range) : who.level().getPlayerByUUID(id);
        return owner instanceof ServerPlayer && owner.isAlive() && !owner.isSpectator() && who.distanceTo(owner) <= range ? (ServerPlayer) owner : null;
    }
    UUID id(ServerPlayer player) { return player.getUUID(); }
    boolean accessible(BoryaEntity who, ServerPlayer player) {
        ServerLevel world3 = player.serverLevel();
        return (net.donila.friend.entity.SharedAccess.unclaimed(who)
            || net.donila.friend.entity.SharedAccess.manager(who, player.getUUID())) && world3 != null && who.level() == world3 && OtherWorld.top(world3);
    }
    List<HomeGuess.Score> rate(ServerPlayer player, int range) {
        return HomeGuess.rate(player.serverLevel(), player.blockPosition(), range, player);
    }
    BlockPos center() { return player.blockPosition(); }
    BlockPos spawn() {
        return player.getRespawnDimension() == player.serverLevel().dimension() ? player.getRespawnPosition() : null;
    }

    Region<BlockPos> region() { return new Scan(player.serverLevel()); }

    private static final class Scan extends Region<BlockPos> {
        final ServerLevel world;
        Scan(ServerLevel world) { this.world = world; }

        int x(BlockPos pos) { return pos.getX(); }
        int y(BlockPos pos) { return pos.getY(); }
        int z(BlockPos pos) { return pos.getZ(); }
        BlockPos stable(BlockPos pos) { return pos.immutable(); }
        Iterable<BlockPos> area(int x0, int y0, int z0, int x1, int y1, int z1) {
            return BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1);
        }
        boolean loaded(BlockPos pos) { return world.isLoaded(pos); }
        boolean base(BlockPos pos) { return loaded(pos) && baseBlock(world.getBlockState(pos)); }
        boolean table(BlockPos pos) {
            return loaded(pos) && world.getBlockState(pos).getBlock() == Blocks.CRAFTING_TABLE && Placed.of(world).exists(pos);
        }
        boolean anchor(BlockPos pos) {
            return loaded(pos) && Placed.of(world).exists(pos) && anchorBlock(world.getBlockState(pos));
        }
    }

    UUID ownerId() { return player.getUUID(); }
    double ownerX() { return player.getX(); }
    double ownerZ() { return player.getZ(); }
    double ownerDistance(BoryaEntity who) { return who.distanceTo(player); }
    long dayTime() { return player.serverLevel().getDayTime(); }
    long lastVisit() {
        return Presence.of(player.serverLevel()).last(player.getUUID(), this.home.x(), this.home.z(), this.home.lower(), this.home.top(), 16.0);
    }

    HomeMemory.Home surveyHome() {
        BlockPos center = BlockPos.containing(this.home.x(), this.home.lower() + 2, this.home.z());
        return clusterArea(
            player.serverLevel(), center, this.home.whose(), this.home.with(), HomeGuess.Tier.HOME, 1.0
        );
    }

    boolean visible(HomeMemory.Home home) {
        return Math.abs(home.x() - player.getX()) <= 44.0
            && Math.abs(home.z() - player.getZ()) <= 44.0
            && Math.abs(home.lower() - player.getY()) <= 44.0
            && player.serverLevel().getChunkSource().getChunkNow((int)Math.floor(home.x()) >> 4, (int)Math.floor(home.z()) >> 4) != null;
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
        ServerLevel world3, BlockPos center, UUID whose, long now2, HomeGuess.Tier tier, double chance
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
