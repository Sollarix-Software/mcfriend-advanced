/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Stacks;

import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.BlockStock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class Blocks extends GatherBlocks<ServerWorld,PlayerEntity,BlockPos> {
    @Override ServerWorld world(BoryaEntity who) { return MinePort.server(who); }
    @Override PlayerEntity nearbyPlayer(BoryaEntity who) { return who.stockBlock().youNearest(); }
    @Override boolean lostPlayer(BoryaEntity who) { return !you.isAlive() || you.isSpectator() || who.distanceTo(you) > 24.0; }
    @Override boolean wetPit(ServerWorld level, BlockStock.Pit pit) { return level.isRaining() && level.hasRain(pit.center.up(2)); }
    @Override boolean wetPlayer() { return ErrandWorld.rainingAbove(you); }

    boolean acceptsDirt(BoryaSack sack) { return sack.canInsert(new ItemStack(Items.DIRT)); }
    BlockPos center(BlockStock.Pit at) { return at.center; }
    BlockPos above(BlockPos pos) { return pos.up(); }
    BlockPos freeze(BlockPos pos) { return pos.toImmutable(); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    String label(BlockPos pos) { return PositionText.format(pos); }
    double distance(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
    double distance(BoryaEntity who, BlockPos p) { return who.squaredDistanceTo(ErrandWorld.center(p)); }
    BlockPos chestAt(BoryaEntity who, ServerWorld world, HomeMemory.Home home, boolean deposit) {
        return chestHome(who, world, home, deposit);
    }
    boolean available(BoryaEntity who, ServerWorld world) { return Box.at(world, who.home().home(), chest) != null; }
    void open(ServerWorld world) { Box.open(world, chest); }
    void close(BoryaEntity who) { Box.close(ErrandWorld.level(who), opens); }
    void face(BoryaEntity who) { Gaze.eye3(who, ErrandWorld.center(chest)); }
    void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }
    int transfer(BoryaEntity who, ServerWorld world, boolean take, int count) {
        Inventory box = Box.at(world, who.home().home(), chest);
        if (box == null || !(who.bag() instanceof BoryaSack)) return 0;
        BoryaSack sack = (BoryaSack) who.bag();
        return TRANSFER.move(box, sack, take, count);
    }
    void depart(BoryaEntity who, ServerWorld world, boolean moving) {
        PlayerEntity player = world.getClosestPlayer(who, 16.0);
        if (player != null && !player.isSpectator() && ErrandWorld.visible(who, player))
            who.answer2(moving ? Lines.BLOCK_MOVE_HOUSE : Lines.BLOCK_GO, player);
    }
    void answer(BoryaEntity who, boolean leaving) { who.answer2(leaving ? Lines.BLOCK_BY_RUN : Lines.BLOCK_NEARBY, you); }
    BlockStock.Pit nearby(BoryaEntity who, ServerWorld world, BlockStock stock) {
        BlockPos at = you != null ? ErrandWorld.block(you) : stock.thereWhere() != null ? stock.thereWhere() : ErrandWorld.block(who);
        return BlockStock.Pit.nearby(world, at);
    }
    boolean valid(ServerWorld world, BlockPos p, HomeMemory.Home home) { return BlockStock.Pit.mayDig(world, p, home, you); }
    BlockPos next(BoryaEntity who, ServerWorld world, HomeMemory.Home home) { return pit.next(world, who, home, you); }
    boolean reachable(BoryaEntity who, ServerWorld world, BlockPos p) {
        return tookOut(world, ErrandWorld.position(who), ErrandWorld.eyes(who), p);
    }
    boolean dig(BoryaEntity who, ServerWorld world, BlockPos p) { return Burrow.diggingOut(who, world, p, this); }
    void skip(BlockPos p) { pit.skipped.add(p.asLong()); }
    void clearCracks(BoryaEntity who, BlockPos p) { who.getEntityWorld().setBlockBreakingInfo(who.getEntityId(), p, -1); }
    boolean send(BoryaEntity who, BlockPos pos) { return ErrandWorld.send(who, pos); }

    private static final BlockTransfer<Inventory, ItemStack> TRANSFER = new BlockTransfer<Inventory, ItemStack>() {
        Inventory inventory(BoryaSack sack) { return sack; }
        int size(Inventory box) { return box.size(); }
        ItemStack get(Inventory box, int slot) { return box.getStack(slot); }
        int count(ItemStack item) { return item.getCount(); }
        int limit(ItemStack item) { return item.getMaxCount(); }
        boolean block(ItemStack item) { return BoryaSack.block(item); }
        ItemStack copy(ItemStack item, int n) { return Stacks.copyWithCount(item, n); }
        ItemStack add(BoryaSack sack, ItemStack item) { return sack.addStack(item); }
        ItemStack store(Inventory box, ItemStack item) { return Excess.inBoxN(box, item); }
        void remove(Inventory box, int slot, ItemStack item, int n) {
            item.decrement(n);
            if (item.isEmpty()) box.setStack(slot, ItemStack.EMPTY);
        }
        void dirty(Inventory box) { box.markDirty(); }
    };

    static BlockPos chestHome(BoryaEntity who, ServerWorld world, HomeMemory.Home home, boolean deposit) {
        return HouseholdChests.STOCK.closest(who, world, home, Double.MAX_VALUE,
            pos -> TRANSFER.accepts(Box.at(world, home, pos), deposit));
    }

    BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.add(x, y, z); }

    double workDistance(ServerWorld world, BoryaEntity who, BlockPos spot, BlockPos target) {
        if (!world.isChunkLoaded(spot) || Terrain.wet(world, spot) || !Terrain.standable(world, spot, who.getHeight()))
            return Double.POSITIVE_INFINITY;
        Vec3d feet = Vec3d.ofBottomCenter(spot);
        return tookOut(world, feet, feet.add(0, who.getStandingEyeHeight(), 0), target)
            ? who.getPos().squaredDistanceTo(feet) : Double.POSITIVE_INFINITY;
    }

    static boolean tookOut(ServerWorld world, Vec3d feet, Vec3d eye, BlockPos b) {
        return exposed(eye.distanceTo(Vec3d.ofCenter(b)), new BlockPos(feet.x, feet.y - 0.01, feet.z).equals(b),
            (x, y, z) -> {
                Vec3d point = new Vec3d(b.getX() + x, b.getY() + y, b.getZ() + z);
                BlockHitResult ray = world.raycast(new RaycastContext(eye, point, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)null));
                return ray.getType() == HitResult.Type.MISS || ray.getBlockPos().equals(b);
            });
    }
}
