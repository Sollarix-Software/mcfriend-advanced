package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class Blocks extends GatherBlocks<ServerLevel,Player,BlockPos> {
    @Override ServerLevel world(BoryaEntity who) { return MinePort.server(who); }
    @Override Player nearbyPlayer(BoryaEntity who) { return who.stockBlock().youNearest(); }
    @Override boolean lostPlayer(BoryaEntity who) { return !you.isAlive() || you.isSpectator() || who.distanceTo(you) > 24.0; }
    @Override boolean wetPit(ServerLevel level, BlockStock.Pit pit) { return level.isRaining() && level.isRainingAt(pit.center.above(2)); }
    @Override boolean wetPlayer() { return ErrandWorld.rainingAbove(you); }

    boolean acceptsDirt(BoryaSack sack) { return sack.canAddItem(new ItemStack(Items.DIRT)); }
    BlockPos center(BlockStock.Pit at) { return at.center; }
    BlockPos above(BlockPos pos) { return pos.above(); }
    BlockPos freeze(BlockPos pos) { return pos.immutable(); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    String label(BlockPos pos) { return pos.toShortString(); }
    double distance(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
    double distance(BoryaEntity who, BlockPos p) { return who.distanceToSqr(ErrandWorld.center(p)); }
    BlockPos chestAt(BoryaEntity who, ServerLevel world, HomeMemory.Home home, boolean deposit) {
        return chestHome(who, world, home, deposit);
    }
    boolean available(BoryaEntity who, ServerLevel world) { return Box.at(world, who.home().home(), chest) != null; }
    void open(ServerLevel world) { Box.open(world, chest); }
    void close(BoryaEntity who) { Box.close(ErrandWorld.level(who), opens); }
    void face(BoryaEntity who) { Gaze.eye3(who, ErrandWorld.center(chest)); }
    void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }
    int transfer(BoryaEntity who, ServerLevel world, boolean take, int count) {
        Container box = Box.at(world, who.home().home(), chest);
        if (box == null || !(who.bag() instanceof BoryaSack)) return 0;
        BoryaSack sack = (BoryaSack) who.bag();
        return TRANSFER.move(box, sack, take, count);
    }
    void depart(BoryaEntity who, ServerLevel world, boolean moving) {
        Player player = world.getNearestPlayer(who, 16.0);
        if (player != null && !player.isSpectator() && ErrandWorld.visible(who, player))
            who.answer2(moving ? Lines.BLOCK_MOVE_HOUSE : Lines.BLOCK_GO, player);
    }
    void answer(BoryaEntity who, boolean leaving) { who.answer2(leaving ? Lines.BLOCK_BY_RUN : Lines.BLOCK_NEARBY, you); }
    BlockStock.Pit nearby(BoryaEntity who, ServerLevel world, BlockStock stock) {
        BlockPos at = you != null ? ErrandWorld.block(you) : stock.thereWhere() != null ? stock.thereWhere() : ErrandWorld.block(who);
        return BlockStock.Pit.nearby(world, at);
    }
    boolean valid(ServerLevel world, BlockPos p, HomeMemory.Home home) { return BlockStock.Pit.mayDig(world, p, home, you); }
    BlockPos next(BoryaEntity who, ServerLevel world, HomeMemory.Home home) { return pit.next(world, who, home, you); }
    boolean reachable(BoryaEntity who, ServerLevel world, BlockPos p) {
        return tookOut(world, ErrandWorld.position(who), ErrandWorld.eyes(who), p);
    }
    boolean dig(BoryaEntity who, ServerLevel world, BlockPos p) { return Burrow.diggingOut(who, world, p, this); }
    void skip(BlockPos p) { pit.skipped.add(p.asLong()); }
    void clearCracks(BoryaEntity who, BlockPos p) { who.level().destroyBlockProgress(who.getId(), p, -1); }
    boolean send(BoryaEntity who, BlockPos pos) { return ErrandWorld.send(who, pos); }

    private static final BlockTransfer<Container, ItemStack> TRANSFER = new BlockTransfer<Container, ItemStack>() {
        Container inventory(BoryaSack sack) { return sack; }
        int size(Container box) { return box.getContainerSize(); }
        ItemStack get(Container box, int slot) { return box.getItem(slot); }
        int count(ItemStack item) { return item.getCount(); }
        int limit(ItemStack item) { return item.getMaxStackSize(); }
        boolean block(ItemStack item) { return BoryaSack.block(item); }
        ItemStack copy(ItemStack item, int n) { return item.copyWithCount(n); }
        ItemStack add(BoryaSack sack, ItemStack item) { return sack.addItem(item); }
        ItemStack store(Container box, ItemStack item) { return Excess.inBoxN(box, item); }
        void remove(Container box, int slot, ItemStack item, int n) {
            item.shrink(n);
            if (item.isEmpty()) box.setItem(slot, ItemStack.EMPTY);
        }
        void dirty(Container box) { box.setChanged(); }
    };

    static BlockPos chestHome(BoryaEntity who, ServerLevel world, HomeMemory.Home home, boolean deposit) {
        return HouseholdChests.STOCK.closest(who, world, home, Double.MAX_VALUE,
            pos -> TRANSFER.accepts(Box.at(world, home, pos), deposit));
    }

    BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.offset(x, y, z); }

    double workDistance(ServerLevel world, BoryaEntity who, BlockPos spot, BlockPos target) {
        if (!world.hasChunkAt(spot) || Terrain.wet(world, spot) || !Terrain.standable(world, spot, who.getBbHeight()))
            return Double.POSITIVE_INFINITY;
        Vec3 feet = Vec3.atBottomCenterOf(spot);
        return tookOut(world, feet, feet.add(0, who.getEyeHeight(), 0), target)
            ? who.position().distanceToSqr(feet) : Double.POSITIVE_INFINITY;
    }

    static boolean tookOut(ServerLevel world, Vec3 feet, Vec3 eye, BlockPos b) {
        return exposed(eye.distanceTo(Vec3.atCenterOf(b)), BlockPos.containing(feet.x, feet.y - 0.01, feet.z).equals(b),
            (x, y, z) -> {
                Vec3 point = new Vec3(b.getX() + x, b.getY() + y, b.getZ() + z);
                BlockHitResult ray = world.clip(GameCompat.blockRay(eye, point));
                return ray.getType() == Type.MISS || ray.getBlockPos().equals(b);
            });
    }
}
