/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.minecraft.block.OreBlock;
import net.minecraft.block.Material;

import java.util.function.BiConsumer;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Blocks;
import net.donila.friend.task.BlockStock;
import net.donila.friend.task.WoodStock;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.InfestedBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;

public final class DigsStone extends StoneLadder<ServerWorld,BlockPos,PlayerEntity,Direction,BlockState,ItemStack> {
    public static BiConsumer<BlockPos, BlockState> dig;
    @Override ServerWorld world(BoryaEntity who) { return MinePort.server(who); }
    @Override PlayerEntity nearbyPlayer(BoryaEntity who) { return who.stockTree().youStands(); }

    @Override void announce(BoryaEntity who) { who.answer2(Lines.STONE_NEARBY, you); }

    @Override boolean air(ServerWorld level, BlockPos pos) { return empty(level, pos); }
    @Override boolean stone(ServerWorld level, BlockPos pos) { return giveStone(level.getBlockState(pos)); }
    @Override void clearCracks(BoryaEntity who, ServerWorld level, BlockPos pos) { level.setBlockBreakingInfo(who.getEntityId(), pos, -1); }

    @Override boolean occupied(ServerWorld level, BlockPos pos) {
        for (PlayerEntity player : level.getPlayers()) {
            if (player.getBoundingBox().intersects(new Box(pos).expand(0.0, 1.0, 0.0))) return true;
        }
        return false;
    }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override boolean reachable(BoryaEntity who, ServerWorld level, BlockPos pos) {
        return net.donila.friend.task.Blocks.tookOut(level, who.getPos(), new Vec3d(who.getX(), who.getEyeY(), who.getZ()), pos);
    }
    @Override boolean alive(PlayerEntity player) { return player.isAlive(); }
    @Override boolean spectator(PlayerEntity player) { return player.isSpectator(); }
    @Override BlockState state(ServerWorld level, BlockPos pos) { return level.getBlockState(pos); }
    @Override ItemStack held(BoryaEntity who) { return who.getMainHandStack(); }
    @Override boolean pickBlock(BlockState was) { return was.getMaterial() == Material.STONE || was.getMaterial() == Material.METAL || was.getBlock() instanceof OreBlock; }
    @Override boolean pick(ItemStack hand) { return hand.getItem() instanceof PickaxeItem; }
    @Override void wear(ItemStack hand, BoryaEntity who) { hand.damage(1, who.getEntityWorld().random, null); }
    @Override void observe(BlockPos pos, BlockState was) { if (dig != null) dig.accept(pos.toImmutable(), was); }
    @Override boolean remove(BoryaEntity who, ServerWorld level, BlockPos pos) { return Burrow.diggingOut(who, level, pos, this); }

    static boolean giveStone(BlockState s) {
        return s.isOf(net.minecraft.block.Blocks.STONE) || s.isOf(net.minecraft.block.Blocks.COBBLESTONE) || s.isOf(net.minecraft.block.Blocks.BLACKSTONE);
    }

    private static boolean empty(ServerWorld world3, BlockPos toward) {
        BlockState s = world3.getBlockState(toward);
        return s.isAir() || s.getMaterial().isReplaceable() && s.getFluidState().isEmpty() && s.getCollisionShape((BlockView)world3, toward).isEmpty();
    }

    double distance(BoryaEntity who, BlockPos pos) { return who.squaredDistanceTo(ErrandWorld.center(pos)); }
    boolean send(BoryaEntity who, BlockPos pos) { return ErrandWorld.send(who, pos); }
    BlockPos frozen(BlockPos pos) { return pos.toImmutable(); }
    String label(BlockPos pos) { return PositionText.format(pos); }

    void leftBehind(BoryaEntity who) { who.answer2(Lines.STONE_BY_RUN, you); }
    BlockPos point(int x,int y,int z) { return new BlockPos(x,y,z); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    long pack(BlockPos p) { return p.asLong(); }
    boolean loaded(ServerWorld w,BlockPos p) { return w.canSetBlock(p); }
    boolean chunk(ServerWorld w,BlockPos p) { return w.isChunkLoaded(p); }
    int surface(ServerWorld w,int x,int z) { return w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z); }
    boolean dry(ServerWorld w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
    boolean falling(ServerWorld w,BlockPos p) { return w.getBlockState(p).getBlock() instanceof FallingBlock; }
    boolean infested(ServerWorld w,BlockPos p) { return w.getBlockState(p).getBlock() instanceof InfestedBlock; }
    boolean special(ServerWorld w,BlockPos p) { return w.getBlockState(p).getBlock().hasBlockEntity(); }
    boolean suitable(ServerWorld w,BlockPos p) {
        BlockState s = w.getBlockState(p);
        return s.getMaterial() == Material.STONE || s.getMaterial() == Material.METAL || s.getBlock() instanceof OreBlock
            || s.getMaterial() == Material.SOIL || s.getMaterial() == Material.AGGREGATE
            || s.getMaterial() == Material.SOLID_ORGANIC || s.getMaterial() == Material.ORGANIC_PRODUCT;
    }
    boolean surfaceSoil(ServerWorld w,BlockPos p) {
        BlockState s = w.getBlockState(p);
        return s.isOf(net.minecraft.block.Blocks.DIRT) || s.isOf(net.minecraft.block.Blocks.GRASS_BLOCK)
            || s.isOf(net.minecraft.block.Blocks.COARSE_DIRT) || s.isOf(net.minecraft.block.Blocks.PODZOL)
            || s.getBlock().isIn(BlockTags.BASE_STONE_OVERWORLD) || s.isOf(net.minecraft.block.Blocks.COBBLESTONE)
            || s.isOf(net.minecraft.block.Blocks.SNOW_BLOCK);
    }
    Object block(ServerWorld w,BlockPos p) { return w.getBlockState(p).getBlock(); }
    boolean solid(ServerWorld w,BlockPos p) { return !w.getBlockState(p).getCollisionShape(w,p).isEmpty(); }
    float strength(ServerWorld w,BlockPos p) { return w.getBlockState(p).getHardness(w,p); }
    boolean home(HomeMemory.Home home,BlockPos p) { return BoryaBed.inHome(home,p); }
    boolean stands(ServerWorld w,BlockPos p) { return Terrain.standable(w,p.up(),1.8); }
    Placed placed(ServerWorld w) { return Placed.of(w); }
    boolean exists(Placed set,BlockPos p) { return set.exists(p); }
    boolean built(ServerWorld w,BlockPos p,int r) { return Placed.of(w).existsNearby(p,r); }
    BlockPos next(BlockPos p,Direction f) { return p.offset(f); }
    BlockPos up(BlockPos p) { return p.up(); }
    Direction[] directions() { return Direction.values(); }
    Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    int dx(Direction f) { return f.getOffsetX(); }
    int dz(Direction f) { return f.getOffsetZ(); }
    BlockPos ladder(WoodStock stock) { return stock.ladder(); }
    Direction facing(WoodStock stock) { return stock.ladderWhereTo(); }
    void save(WoodStock stock,BlockPos p,Direction f,int n) { stock.ladder(p,f,n); }
    void forget(WoodStock stock) { stock.ladder(null,Direction.NORTH,0); }
    void reject(WoodStock stock,BlockPos p) { stock.withoutStone.add(p); }
    Iterable<BlockPos> failed(WoodStock stock) { return stock.withoutStone; }
    void unavailable(WoodStock stock,ServerWorld w) { stock.stoneNoNearby(w); }
    BlockPos site(ServerWorld world,BoryaEntity who,HomeMemory.Home home) {
        BlockStock.Pit pit = who.stockBlock().place3(who,world,home);
        return pit == null ? null : pit.center;
    }
    BlockPos owner(PlayerEntity player) { return player.getBlockPos(); }
    double px(PlayerEntity u) { return u.getX(); }
    double pz(PlayerEntity u) { return u.getZ(); }
    double away(BoryaEntity who,PlayerEntity u) { return who.distanceTo(u); }
    double ownerRange(PlayerEntity u,BlockPos p) { return ErrandWorld.position(u).distanceTo(ErrandWorld.bottom(p)); }
    double squared(BlockPos a,BlockPos b) { return ErrandWorld.distanceSquared(a,b); }
    void face(BoryaEntity who,BlockPos p,Object sign) { who.lookForNowSay(ErrandWorld.center(p.up()),sign); }
}
