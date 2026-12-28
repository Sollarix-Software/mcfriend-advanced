/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.ItemOwner;

import net.donila.friend.platform.CompanionTag;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Wood;
import net.donila.friend.task.BlockStock;
import net.donila.friend.wood.Trees;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.registry.Registry;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import java.util.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;

public final class Grove extends GrovePlan<ServerWorld, BlockPos, Item, Random> {
    @Override ServerWorld world(BoryaEntity who) { return Wood.world(who); }
    @Override long pack(BlockPos p) { return p.asLong(); }
    @Override BlockPos unpack(long pos) { return BlockPos.fromLong(pos); }
    @Override Felled felled(BlockPos lower, long when, boolean own, int visits,
                            double x0, double y0, double z0, double x1, double y1, double z1) {
        return new Felled(lower, new Box(x0, y0, z0, x1, y1, z1), when, own, visits);
    }
    @Override boolean decay(ServerWorld world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return s.getBlock() instanceof LeavesBlock && !s.get(LeavesBlock.PERSISTENT) && s.get(LeavesBlock.DISTANCE) >= 7;
    }
    @Override boolean rain(ServerWorld world, BlockPos p) { return pours(world, p); }
    @Override boolean ground(ServerWorld world, BlockPos p) { return BlockStock.Pit.ground(world.getBlockState(p)); }
    @Override boolean exposed(ServerWorld world, BlockPos above) {
        return BlockStock.Pit.withTopMay(world.getBlockState(above)) && world.getFluidState(above).isEmpty()
            && world.isSkyVisible(above.up());
    }
    @Override List<BlockPos> locations(SeedHole hole) { return hole.where(); }
    @Override Item species(SeedHole hole) { return hole.what(); }
    @Override int slots(BoryaEntity who) { return who.bag().size(); }
    @Override int amount(BoryaEntity who, int slot) { return who.bag().getStack(slot).getCount(); }
    @Override Item seedAt(BoryaEntity who, int slot) {
        ItemStack stack = who.bag().getStack(slot);
        return sapling(stack) ? stack.getItem() : null;
    }

    @Override long time(ServerWorld world) { return world.getTime(); }
    @Override int x(BlockPos p) { return p.getX(); }
    @Override int z(BlockPos p) { return p.getZ(); }
    @Override String describe(BlockPos p) { return PositionText.format(p); }
    @Override BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
    @Override BlockPos lower(Trees.Tree tree) { return tree.lower(); }
    @Override BlockPos lower(Felled tree) { return tree.lower(); }
    @Override Felled felled(Trees.Tree tree, long time, boolean own) {
        return new Felled(tree.lower().toImmutable(), tree.frameBox(), time, own, 0);
    }
    @Override boolean loaded(ServerWorld world, BlockPos p) { return world.canSetBlock(p); }
    @Override double distanceSquared(BoryaEntity who, Felled tree) {
        return who.squaredDistanceTo(Vec3d.ofBottomCenter(tree.lower()));
    }
    @Override boolean hasSapling(ServerWorld world, Felled tree) { return saplingLying(world, tree); }
    @Override int elevation(ServerWorld world, int x, int z) { return BlockStock.Pit.topPillar(world, x, z); }
    @Override boolean protectedSite(ServerWorld world, BlockPos p) { return Placed.of(world).existsNearby(p, 16); }
    @Override boolean farmland(ServerWorld world, BlockPos p) { return world.getBlockState(p).getBlock() == Blocks.FARMLAND; }
    @Override Iterable<BlockPos> box(int x0, int y0, int z0, int x1, int y1, int z1) {
        return BlockPos.iterate(x0, y0, z0, x1, y1, z1);
    }

    static List<ItemEntity> lying(ServerWorld world3, Felled with) {
        return world3.getEntitiesByClass(ItemEntity.class, with.frameBox(), e -> e.isAlive() && Wood.fallenWithTree(e.getStack()) && !(ItemOwner.of(e) instanceof PlayerEntity) && Grove.onPrepGround(world3, e, with));
    }

    private static boolean onPrepGround(ServerWorld world3, ItemEntity e, Felled with) {
        return onGround(e.getY(), with.lower().getY(), () -> {
            BlockPos under = new BlockPos((double)e.getX(), (double)(e.getY() - 0.2), (double)e.getZ());
            return world3.getBlockState(under).isIn(BlockTags.LEAVES);
        });
    }

    static boolean saplingLying(ServerWorld world3, Felled with) {
        return Grove.lying(world3, with).stream().anyMatch(e -> e.getStack().getItem().isIn(ItemTags.SAPLINGS));
    }

    static int cellInSack(BoryaEntity who) {
        int dark = net.donila.friend.box.Box.count(who.bag(), s -> s.getItem() == Items.DARK_OAK_SAPLING);
        return cells(inSack(who), dark);
    }

    static List<BlockPos> chest2(ServerWorld world3, HomeMemory.Home home) { return Wood.TERRAIN.chest2(world3, home); }

    static boolean sapling(ItemStack s) {
        return !s.isEmpty() && (DynamicTreesModule.seed(s.getItem()) || s.getItem().isIn(ItemTags.SAPLINGS) && s.getItem() instanceof BlockItem);
    }

    static int inChest(ServerWorld world3, HomeMemory.Home home) { return Wood.TERRAIN.inChest(world3, home); }

    static int inSack(BoryaEntity who) {
        return net.donila.friend.box.Box.count(who.bag(), Grove::sapling);
    }

    static boolean placeExists(Inventory boxN) { return Wood.SUPPLIES.placeExists(boxN); }

    static BlockPos chestWithPlace(ServerWorld world3, BoryaEntity who, HomeMemory.Home home) { return Wood.TERRAIN.chestWithPlace(world3, who, home); }

    static BlockPos chestSapling(ServerWorld world3, HomeMemory.Home home) { return Wood.TERRAIN.chestSapling(world3, home); }

    static int take2(BoryaEntity who, Inventory boxN, int cell2) { return Wood.SUPPLIES.take2(who, boxN, cell2); }

    static boolean fit(ServerWorld world3, BlockPos p, BlockState sapling) {
        return world3.canSetBlock(p) && BlockStock.Pit.withTopMay(world3.getBlockState(p)) && world3.getFluidState(p).isEmpty() && sapling.canPlaceAt((WorldView)world3, p) && world3.getBlockState(p.up()).getCollisionShape((BlockView)world3, p.up()).isEmpty();
    }

    static BlockState saplingState(Item item) {
        return DynamicTreesModule.seed(item) ? DynamicTreesModule.sapling(item)
            : ((BlockItem)item).getBlock().getDefaultState();
    }

    @Override boolean occupied(ServerWorld world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return s.getBlock().isIn(BlockTags.SAPLINGS) || s.getBlock().isIn(BlockTags.LOGS);
    }
    @Override boolean darkAt(ServerWorld world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return s.getBlock() == Blocks.DARK_OAK_SAPLING || s.getBlock() == Blocks.DARK_OAK_LOG;
    }
    @Override boolean fits(ServerWorld world, BlockPos p, Item sapling) { return fit(world, p, saplingState(sapling)); }
    @Override Item darkOak() { return Items.DARK_OAK_SAPLING; }
    @Override SeedHole seed(BlockPos p, Item item, boolean quad) {
        return new SeedHole(quad ? List.of(p, p.east(), p.south(), p.south().east()) : List.of(p), item);
    }
    @Override int next(Random random, int bound) { return random.nextInt(bound); }
    @Override int count(BoryaEntity who, SeedHole l) {
        return net.donila.friend.box.Box.count(who.bag(), x -> x.getItem() == l.what());
    }
    @Override boolean plantDynamic(ServerWorld world, BoryaEntity who, SeedHole l) {
        return DynamicTreesModule.plant(who, world, l.where().get(0), new ItemStack(l.what()));
    }
    @Override void consume(BoryaEntity who, SeedHole l) {
        Toss.take(who.bag(), new ItemStack(l.what()), l.where().size());
        who.bag().markDirty();
    }
    @Override void plantOne(ServerWorld world3, BoryaEntity who, BlockPos p, Item item) {
        BlockState s = saplingState(item);
        world3.setBlockState(p, s, 3);
    }
    @Override void announcePlanting(ServerWorld world3, BoryaEntity who, SeedHole l) {
        BlockState s = saplingState(l.what());
        world3.playSound(null, l.where().get(0), s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
        who.swingHand(Hand.MAIN_HAND);
        Gaze.eye3(who, Vec3d.ofCenter((Vec3i)((Vec3i)l.where().get(0))));
        McFriend.LOGGER.info("Боря: роща — посадил {} в {}", Registry.ITEM.getId(l.what()).getPath(), PositionText.format(l.where().get(0)));
    }

    static boolean mayGo(ServerWorld world3, BoryaEntity who) { return canPlant(BlockStock.day(world3), Sleep.youLayDown(world3, who), who.meters().value("энергия")); }

    static boolean timeToThrow(ServerWorld world3, BoryaEntity who) { return stopPlanting(BlockStock.sunset(world3), Sleep.youLayDown(world3, who), who.meters().value("энергия")); }

    static boolean pours(ServerWorld world3, BlockPos where) {
        return where != null && world3.isRaining() && world3.hasRain(where.up(2));
    }

    static boolean youNearby(BoryaEntity who) {
        PlayerEntity you = who.getEntityWorld().getClosestPlayer((Entity)who, YOU_DAT_LISTEN);
        return you != null && !you.isSpectator();
    }

    public void saved(NbtCompound tag) { writeGrove(new CompanionTag(tag)); }

    public void readIt(NbtCompound tag, long now2) { readGrove(new CompanionTag(tag), now2); }

    public void logHouseForCheck(ServerWorld world3, BlockPos lower) {
        Box frameBox = new Box(lower).stretch(0.0, 6.0, 0.0).expand(4.0, 3.0, 4.0);
        this.logHouse2.add(new Felled(lower.toImmutable(), frameBox, world3.getTime() - WITH_TAKE_AFTER, this.inGrove(lower), 0));
    }

    record Felled(BlockPos lower, Box frameBox, long whenName, boolean inGrove, int call) {
    }

    static enum Cell {
        EMPTY,
        OCCUPIED,
        CANNOT;

    }

    record SeedHole(List<BlockPos> where, Item what) {
    }
}
