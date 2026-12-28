package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.function.BiConsumer;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

public final class DigsStone extends StoneLadder<ServerLevel,BlockPos,Player,Direction,BlockState,ItemStack> {
    public static BiConsumer<BlockPos, BlockState> dig;
    @Override ServerLevel world(BoryaEntity who) { return MinePort.server(who); }
    @Override Player nearbyPlayer(BoryaEntity who) { return who.stockTree().youStands(); }

    @Override void announce(BoryaEntity who) { who.answer2(Lines.STONE_NEARBY, you); }

    @Override boolean air(ServerLevel level, BlockPos pos) { return empty(level, pos); }
    @Override boolean stone(ServerLevel level, BlockPos pos) { return giveStone(level.getBlockState(pos)); }
    @Override void clearCracks(BoryaEntity who, ServerLevel level, BlockPos pos) { level.destroyBlockProgress(who.getId(), pos, -1); }

    @Override boolean occupied(ServerLevel level, BlockPos pos) {
        for (Player player : level.players()) {
            if (player.getBoundingBox().intersects(new AABB(pos).inflate(0.0, 1.0, 0.0))) return true;
        }
        return false;
    }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override boolean reachable(BoryaEntity who, ServerLevel level, BlockPos pos) {
        return net.donila.friend.task.Blocks.tookOut(level, who.position(), who.getEyePosition(), pos);
    }
    @Override boolean alive(Player player) { return player.isAlive(); }
    @Override boolean spectator(Player player) { return player.isSpectator(); }
    @Override BlockState state(ServerLevel level, BlockPos pos) { return level.getBlockState(pos); }
    @Override ItemStack held(BoryaEntity who) { return who.getMainHandItem(); }
    @Override boolean pickBlock(BlockState was) { return was.is(BlockTags.MINEABLE_WITH_PICKAXE); }
    @Override boolean pick(ItemStack hand) { return hand.getItem() instanceof PickaxeItem; }
    @Override void wear(ItemStack hand, BoryaEntity who) { GameCompat.wearMainHand(hand, who); }
    @Override void observe(BlockPos pos, BlockState was) { if (dig != null) dig.accept(pos.immutable(), was); }
    @Override boolean remove(BoryaEntity who, ServerLevel level, BlockPos pos) { return Burrow.diggingOut(who, level, pos, this); }

    static boolean giveStone(BlockState s) {
        return s.is(Blocks.STONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.DEEPSLATE) || s.is(Blocks.COBBLED_DEEPSLATE) || s.is(Blocks.BLACKSTONE);
    }

    private static boolean empty(ServerLevel world3, BlockPos toward) {
        BlockState s = world3.getBlockState(toward);
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty() && s.getCollisionShape(world3, toward).isEmpty();
    }

    double distance(BoryaEntity who, BlockPos pos) { return who.distanceToSqr(ErrandWorld.center(pos)); }
    boolean send(BoryaEntity who, BlockPos pos) { return ErrandWorld.send(who, pos); }
    BlockPos frozen(BlockPos pos) { return pos.immutable(); }
    String label(BlockPos pos) { return pos.toShortString(); }

    void leftBehind(BoryaEntity who) { who.answer2(Lines.STONE_BY_RUN, you); }
    BlockPos point(int x,int y,int z) { return new BlockPos(x,y,z); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    long pack(BlockPos p) { return p.asLong(); }
    boolean loaded(ServerLevel w,BlockPos p) { return w.isLoaded(p); }
    boolean chunk(ServerLevel w,BlockPos p) { return w.hasChunkAt(p); }
    int surface(ServerLevel w,int x,int z) { return w.getHeight(Types.MOTION_BLOCKING_NO_LEAVES,x,z); }
    boolean dry(ServerLevel w,BlockPos p) { return w.getFluidState(p).isEmpty(); }
    boolean falling(ServerLevel w,BlockPos p) { return w.getBlockState(p).getBlock() instanceof FallingBlock; }
    boolean infested(ServerLevel w,BlockPos p) { return w.getBlockState(p).getBlock() instanceof InfestedBlock; }
    boolean special(ServerLevel w,BlockPos p) { return w.getBlockState(p).hasBlockEntity(); }
    boolean suitable(ServerLevel w,BlockPos p) {
        BlockState s = w.getBlockState(p);
        return s.is(BlockTags.MINEABLE_WITH_PICKAXE) || s.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }
    boolean surfaceSoil(ServerLevel w,BlockPos p) {
        BlockState s = w.getBlockState(p);
        return s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.SNOW_BLOCK);
    }
    Object block(ServerLevel w,BlockPos p) { return w.getBlockState(p).getBlock(); }
    boolean solid(ServerLevel w,BlockPos p) { return !w.getBlockState(p).getCollisionShape(w,p).isEmpty(); }
    float strength(ServerLevel w,BlockPos p) { return w.getBlockState(p).getDestroySpeed(w,p); }
    boolean home(HomeMemory.Home home,BlockPos p) { return BoryaBed.inHome(home,p); }
    boolean stands(ServerLevel w,BlockPos p) { return Terrain.standable(w,p.above(),1.8); }
    Placed placed(ServerLevel w) { return Placed.of(w); }
    boolean exists(Placed set,BlockPos p) { return set.exists(p); }
    boolean built(ServerLevel w,BlockPos p,int r) { return Placed.of(w).existsNearby(p,r); }
    BlockPos next(BlockPos p,Direction f) { return p.relative(f); }
    BlockPos up(BlockPos p) { return p.above(); }
    Direction[] directions() { return Direction.values(); }
    Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
    int dx(Direction f) { return f.getStepX(); }
    int dz(Direction f) { return f.getStepZ(); }
    BlockPos ladder(WoodStock stock) { return stock.ladder(); }
    Direction facing(WoodStock stock) { return stock.ladderWhereTo(); }
    void save(WoodStock stock,BlockPos p,Direction f,int n) { stock.ladder(p,f,n); }
    void forget(WoodStock stock) { stock.ladder(null,Direction.NORTH,0); }
    void reject(WoodStock stock,BlockPos p) { stock.withoutStone.add(p); }
    Iterable<BlockPos> failed(WoodStock stock) { return stock.withoutStone; }
    void unavailable(WoodStock stock,ServerLevel w) { stock.stoneNoNearby(w); }
    BlockPos site(ServerLevel world,BoryaEntity who,HomeMemory.Home home) {
        BlockStock.Pit pit = who.stockBlock().place3(who,world,home);
        return pit == null ? null : pit.center;
    }
    BlockPos owner(Player player) { return player.blockPosition(); }
    double px(Player u) { return u.getX(); }
    double pz(Player u) { return u.getZ(); }
    double away(BoryaEntity who,Player u) { return who.distanceTo(u); }
    double ownerRange(Player u,BlockPos p) { return ErrandWorld.position(u).distanceTo(ErrandWorld.bottom(p)); }
    double squared(BlockPos a,BlockPos b) { return ErrandWorld.distanceSquared(a,b); }
    void face(BoryaEntity who,BlockPos p,Object sign) { who.lookForNowSay(ErrandWorld.center(p.above()),sign); }
}
