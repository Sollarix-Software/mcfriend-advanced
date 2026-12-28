package net.donila.friend.task;

import net.donila.friend.platform.CompanionTag;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.wood.Trees;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Grove extends GrovePlan<ServerLevel, BlockPos, Item, RandomSource> {
    @Override ServerLevel world(BoryaEntity who) { return Wood.world(who); }
    @Override long pack(BlockPos p) { return p.asLong(); }
    @Override BlockPos unpack(long pos) { return BlockPos.of(pos); }
    @Override Felled felled(BlockPos lower, long when, boolean own, int visits,
                            double x0, double y0, double z0, double x1, double y1, double z1) {
        return new Felled(lower, new AABB(x0, y0, z0, x1, y1, z1), when, own, visits);
    }
    @Override boolean decay(ServerLevel world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.DISTANCE) >= 7;
    }
    @Override boolean rain(ServerLevel world, BlockPos p) { return pours(world, p); }
    @Override boolean ground(ServerLevel world, BlockPos p) { return BlockStock.Pit.ground(world.getBlockState(p)); }
    @Override boolean exposed(ServerLevel world, BlockPos above) {
        return BlockStock.Pit.withTopMay(world.getBlockState(above)) && world.getFluidState(above).isEmpty()
            && world.canSeeSky(above.above());
    }
    @Override List<BlockPos> locations(SeedHole hole) { return hole.where(); }
    @Override Item species(SeedHole hole) { return hole.what(); }
    @Override int slots(BoryaEntity who) { return who.bag().getContainerSize(); }
    @Override int amount(BoryaEntity who, int slot) { return who.bag().getItem(slot).getCount(); }
    @Override Item seedAt(BoryaEntity who, int slot) {
        ItemStack stack = who.bag().getItem(slot);
        return sapling(stack) ? stack.getItem() : null;
    }

    @Override long time(ServerLevel world) { return world.getGameTime(); }
    @Override int x(BlockPos p) { return p.getX(); }
    @Override int z(BlockPos p) { return p.getZ(); }
    @Override String describe(BlockPos p) { return p.toShortString(); }
    @Override BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
    @Override BlockPos lower(Trees.Tree tree) { return tree.lower(); }
    @Override BlockPos lower(Felled tree) { return tree.lower(); }
    @Override Felled felled(Trees.Tree tree, long time, boolean own) {
        return new Felled(tree.lower().immutable(), tree.frameBox(), time, own, 0);
    }
    @Override boolean loaded(ServerLevel world, BlockPos p) { return world.isLoaded(p); }
    @Override double distanceSquared(BoryaEntity who, Felled tree) {
        return who.distanceToSqr(Vec3.atBottomCenterOf(tree.lower()));
    }
    @Override boolean hasSapling(ServerLevel world, Felled tree) { return saplingLying(world, tree); }
    @Override int elevation(ServerLevel world, int x, int z) { return BlockStock.Pit.topPillar(world, x, z); }
    @Override boolean protectedSite(ServerLevel world, BlockPos p) { return Placed.of(world).existsNearby(p, 16); }
    @Override boolean farmland(ServerLevel world, BlockPos p) { return world.getBlockState(p).is(Blocks.FARMLAND); }
    @Override Iterable<BlockPos> box(int x0, int y0, int z0, int x1, int y1, int z1) {
        return BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1);
    }

    static List<ItemEntity> lying(ServerLevel world3, Grove.Felled with) {
        return world3.getEntitiesOfClass(
            ItemEntity.class, with.frameBox(), e -> e.isAlive() && Wood.fallenWithTree(e.getItem()) && !(e.getOwner() instanceof Player) && onPrepGround(world3, e, with)
        );
    }

    private static boolean onPrepGround(ServerLevel world3, ItemEntity e, Grove.Felled with) {
        return onGround(e.getY(), with.lower().getY(), () -> {
            BlockPos under = BlockPos.containing(e.getX(), e.getY() - 0.2, e.getZ());
            return world3.getBlockState(under).is(BlockTags.LEAVES);
        });
    }

    static boolean saplingLying(ServerLevel world3, Grove.Felled with) {
        return lying(world3, with).stream().anyMatch(e -> e.getItem().is(ItemTags.SAPLINGS));
    }

    static int cellInSack(BoryaEntity who) {
        int dark = net.donila.friend.box.Box.count(who.bag(), s -> s.is(Items.DARK_OAK_SAPLING));
        return cells(inSack(who), dark);
    }

    static List<BlockPos> chest2(ServerLevel world3, HomeMemory.Home home) { return Wood.TERRAIN.chest2(world3, home); }

    static boolean sapling(ItemStack s) {
        return !s.isEmpty() && (DynamicTreesModule.seed(s.getItem()) || s.is(ItemTags.SAPLINGS) && s.getItem() instanceof BlockItem);
    }

    static int inChest(ServerLevel world3, HomeMemory.Home home) { return Wood.TERRAIN.inChest(world3, home); }

    static int inSack(BoryaEntity who) {
        return net.donila.friend.box.Box.count(who.bag(), Grove::sapling);
    }

    static boolean placeExists(Container boxN) { return Wood.SUPPLIES.placeExists(boxN); }

    static BlockPos chestWithPlace(ServerLevel world3, BoryaEntity who, HomeMemory.Home home) { return Wood.TERRAIN.chestWithPlace(world3, who, home); }

    static BlockPos chestSapling(ServerLevel world3, HomeMemory.Home home) { return Wood.TERRAIN.chestSapling(world3, home); }

    static int take2(BoryaEntity who, Container boxN, int cell2) { return Wood.SUPPLIES.take2(who, boxN, cell2); }

    static boolean fit(ServerLevel world3, BlockPos p, BlockState sapling) {
        return world3.isLoaded(p)
            && BlockStock.Pit.withTopMay(world3.getBlockState(p))
            && world3.getFluidState(p).isEmpty()
            && sapling.canSurvive(world3, p)
            && world3.getBlockState(p.above()).getCollisionShape(world3, p.above()).isEmpty();
    }

    static BlockState saplingState(Item item) {
        return DynamicTreesModule.seed(item) ? DynamicTreesModule.sapling(item)
            : ((BlockItem)item).getBlock().defaultBlockState();
    }

    @Override boolean occupied(ServerLevel world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return s.is(BlockTags.SAPLINGS) || s.is(Blocks.MANGROVE_PROPAGULE) || s.is(BlockTags.LOGS);
    }
    @Override boolean darkAt(ServerLevel world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return s.is(Blocks.DARK_OAK_SAPLING) || s.is(Blocks.DARK_OAK_LOG);
    }
    @Override boolean fits(ServerLevel world, BlockPos p, Item sapling) { return fit(world, p, saplingState(sapling)); }
    @Override Item darkOak() { return Items.DARK_OAK_SAPLING; }
    @Override SeedHole seed(BlockPos p, Item item, boolean quad) {
        return new SeedHole(quad ? List.of(p, p.east(), p.south(), p.south().east()) : List.of(p), item);
    }
    @Override int next(RandomSource random, int bound) { return random.nextInt(bound); }
    @Override int count(BoryaEntity who, SeedHole l) {
        return net.donila.friend.box.Box.count(who.bag(), x -> x.getItem() == l.what());
    }
    @Override boolean plantDynamic(ServerLevel world, BoryaEntity who, SeedHole l) {
        return DynamicTreesModule.plant(who, world, l.where().get(0), new ItemStack(l.what()));
    }
    @Override void consume(BoryaEntity who, SeedHole l) {
        Toss.take(who.bag(), new ItemStack(l.what()), l.where().size());
        who.bag().setChanged();
    }
    @Override void plantOne(ServerLevel world3, BoryaEntity who, BlockPos p, Item item) {
        BlockState s = saplingState(item);
        world3.setBlock(p, s, 3);
        world3.gameEvent(GameEvent.BLOCK_PLACE, p, Context.of(who, s));
    }
    @Override void announcePlanting(ServerLevel world3, BoryaEntity who, SeedHole l) {
        BlockState s = saplingState(l.what());

        world3.playSound(null, l.where().get(0), s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        who.swing(InteractionHand.MAIN_HAND);
        Gaze.eye3(who, Vec3.atCenterOf((Vec3i)l.where().get(0)));
        McFriend.LOGGER.info("Боря: роща — посадил {} в {}", BuiltInRegistries.ITEM.getKey(l.what()).getPath(), l.where().get(0).toShortString());
    }

    static boolean mayGo(ServerLevel world3, BoryaEntity who) { return canPlant(BlockStock.day(world3), Sleep.youLayDown(world3, who), who.meters().value("энергия")); }

    static boolean timeToThrow(ServerLevel world3, BoryaEntity who) { return stopPlanting(BlockStock.sunset(world3), Sleep.youLayDown(world3, who), who.meters().value("энергия")); }

    static boolean pours(ServerLevel world3, BlockPos where) {
        return where != null && world3.isRaining() && world3.isRainingAt(where.above(2));
    }

    static boolean youNearby(BoryaEntity who) {
        Player you = who.level().getNearestPlayer(who, YOU_DAT_LISTEN);
        return you != null && !you.isSpectator();
    }

    public void saved(CompoundTag tag) { writeGrove(new CompanionTag(tag)); }

    public void readIt(CompoundTag tag, long now2) { readGrove(new CompanionTag(tag), now2); }

    public void logHouseForCheck(ServerLevel world3, BlockPos lower) {
        AABB frameBox = new AABB(lower).expandTowards(0.0, 6.0, 0.0).inflate(4.0, 3.0, 4.0);
        this.logHouse2.add(new Grove.Felled(lower.immutable(), frameBox, world3.getGameTime() - WITH_TAKE_AFTER, this.inGrove(lower), 0));
    }

    enum Cell {
        EMPTY,
        OCCUPIED,
        CANNOT;
    }

    record SeedHole(List<BlockPos> where, Item what) {
    }

    record Felled(BlockPos lower, AABB frameBox, long whenName, boolean inGrove, int call) {
    }
}
