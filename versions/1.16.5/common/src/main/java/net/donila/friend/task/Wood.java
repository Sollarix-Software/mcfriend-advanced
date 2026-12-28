/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import java.util.Set;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Vecs;
import net.donila.friend.shim.ServerValues;
import net.minecraft.text.TranslatableText;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.WoodenThings;
import net.donila.friend.task.Workshop;
import net.donila.friend.task.Grove;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.Trees;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.biome.Biome;

public final class Wood extends LoggingTask<ServerWorld, BlockPos, Vec3d, ItemEntity, ServerPlayerEntity, BlockState, ItemStack> {
    static final Terrain TERRAIN = new Terrain();
    static final class Terrain extends ForestTerrain<ServerWorld, BlockPos, Direction, Inventory, BlockState, ServerPlayerEntity> {
        @Override boolean built(ServerWorld world, BlockPos p) { return Placed.of(world).exists(p); }
        @Override boolean foliage(BlockState state) { return state.getBlock() instanceof LeavesBlock; }
        @Override boolean replaceable(BlockState state) { return state.getMaterial().isReplaceable(); }
        @Override boolean smallPlant(BlockState state) {
            return state.isOf(Blocks.COCOA);
        }
        @Override boolean snow(BlockState state) { return state.isOf(Blocks.SNOW); }
        @Override ServerPlayerEntity findPlayer(ServerWorld world, java.util.UUID id) {
            PlayerEntity player = world.getPlayerByUuid(id);
            return player instanceof ServerPlayerEntity ? (ServerPlayerEntity)player : null;
        }
        @Override boolean living(ServerPlayerEntity player) { return player.isAlive(); }
        @Override double range(ServerPlayerEntity player, BoryaEntity who) { return player.distanceTo(who); }
        @Override BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override long pack(BlockPos p) { return p.asLong(); }
        @Override BlockPos copy(BlockPos p) { return p.toImmutable(); }
        @Override BlockPos off(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
        @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        @Override BlockPos side(BlockPos p, Direction d) { return p.offset(d); }
        @Override BlockPos foot(BoryaEntity who) { return who.getBlockPos(); }
        @Override double height(BoryaEntity who) { return who.getHeight(); }
        @Override double distance(BoryaEntity who, BlockPos p) { return ErrandWorld.distanceSquared(p, who.getBlockPos()); }
        @Override double centerDistance(BoryaEntity who, BlockPos p) { return who.squaredDistanceTo(ErrandWorld.center(p)); }
        @Override int minimum(ServerWorld world) { return 0; }
        @Override boolean clear(ServerWorld world, BlockPos p) { return world.getBlockState(p).getCollisionShape(world, p).isEmpty(); }
        @Override boolean passable(ServerWorld world, BlockPos p) { return passageWay(world, p); }
        @Override boolean sturdy(ServerWorld world, BlockPos p) { return world.getBlockState(p).isSideSolidFullSquare(world, p, Direction.UP); }
        @Override BlockPos lower(Trees.Tree tree) { return tree.lower(); }
        @Override boolean dynamic(Trees.Tree tree) { return DynamicTreesModule.branch(tree.species().getDefaultState()); }
        @Override boolean canApproach(BoryaEntity who, ServerWorld world, Trees.Tree tree, BlockPos p) {
            return DynamicTreesModule.canApproach(who, world, tree.lower(), p);
        }
        @Override Object block(ServerWorld world, BlockPos p) { return world.getBlockState(p).getBlock(); }
        @Override boolean forest(ServerWorld world, BlockPos p) {
            Biome.Category biome = world.getBiome(p).getCategory();
            return biome == Biome.Category.FOREST || biome == Biome.Category.TAIGA
                || biome == Biome.Category.JUNGLE || biome == Biome.Category.SAVANNA;
        }
        @Override Iterable<BlockPos> box(int x0, int y0, int z0, int x1, int y1, int z1) {
            return BlockPos.iterate(x0, y0, z0, x1, y1, z1);
        }
        @Override boolean protectedFromRain(ServerWorld world, BlockPos p) { return !world.hasRain(p) && !world.isSkyVisible(p); }
        @Override boolean loaded(ServerWorld world, BlockPos p) { return world.canSetBlock(p); }
        @Override boolean storage(ServerWorld world, BlockPos p) {
            Block block = world.getBlockState(p).getBlock();
            return block instanceof ChestBlock;
        }
        @Override boolean chest(ServerWorld world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof ChestBlock; }
        @Override boolean left(ServerWorld world, BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.contains(ChestBlock.CHEST_TYPE) && s.get(ChestBlock.CHEST_TYPE) == net.minecraft.block.enums.ChestType.LEFT;
        }
        @Override boolean trapped(ServerWorld world, BlockPos p) { return net.donila.friend.box.Box.trapped(world, p); }
        @Override boolean inside(HomeMemory.Home home, BlockPos p) { return BoryaBed.inHome(home, p); }
        @Override Inventory at(ServerWorld world, HomeMemory.Home home, BlockPos p) { return net.donila.friend.box.Box.at(world, home, p); }
        @Override boolean space(Inventory chest, BoryaEntity who) { return Wood.existsPlace(chest, who.bag()); }
        @Override int seeds(Inventory chest) { return net.donila.friend.box.Box.count(chest, Grove::sapling); }
        @Override boolean seedSpace(Inventory chest) { return SUPPLIES.placeExists(chest); }
    }

    static final Supplies SUPPLIES = new Supplies();
    static final class Supplies extends TimberSupplies<Inventory, ItemStack, ServerPlayerEntity, ItemEntity> {
        @Override Inventory bag(BoryaEntity who) { return who.bag(); }
        @Override int size(Inventory bag) { return bag.size(); }
        @Override ItemStack get(Inventory bag, int index) { return bag.getStack(index); }
        @Override void set(Inventory bag, int index, ItemStack stack) { bag.setStack(index, stack); }
        @Override void changed(Inventory bag) { bag.markDirty(); }
        @Override ItemStack hand(BoryaEntity who) { return who.getMainHandStack(); }
        @Override void hand(BoryaEntity who, ItemStack stack) { who.setStackInHand(Hand.MAIN_HAND, stack); }
        @Override ItemStack empty() { return ItemStack.EMPTY; }
        @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
        @Override int count(ItemStack stack) { return stack.getCount(); }
        @Override int limit(ItemStack stack) { return stack.getMaxCount(); }
        @Override ItemStack split(ItemStack stack, int n) { return stack.split(n); }
        @Override ItemStack copy(ItemStack stack) { return stack.copy(); }
        @Override ItemStack stow(BoryaEntity who, ItemStack stack) { return who.stow(stack); }
        @Override void drop(BoryaEntity who, ItemStack stack) {
            who.dropStack(stack);
        }
        @Override boolean same(ItemStack a, ItemStack b) { return ItemStack.areEqual(a, b); }
        @Override boolean log(ItemStack stack) { return stack.getItem().isIn(ItemTags.LOGS); }
        @Override boolean stick(ItemStack stack) { return WoodenThings.stick(stack); }
        @Override boolean wood(ItemStack stack) { return WoodenThings.log(stack); }
        @Override boolean placeable(ItemStack stack) { return Moves.canLayWith(stack); }
        @Override boolean seed(ItemStack stack) { return DynamicTreesModule.seed(stack.getItem()); }
        @Override boolean taggedSapling(ItemStack stack) { return stack.getItem().isIn(ItemTags.SAPLINGS); }
        @Override boolean apple(ItemStack stack) { return stack.getItem() == Items.APPLE; }
        @Override boolean plainStick(ItemStack stack) { return stack.getItem() == Items.STICK; }
        @Override boolean tool(ItemStack stack) { return stack.getItem() instanceof ToolItem; }
        @Override boolean food(ItemStack stack) { return Food.edible(stack); }
        @Override boolean fits(ServerPlayerEntity you, ItemStack stack) { return Wood.fits(you, stack); }
        @Override ItemEntity underFeet(BoryaEntity who, ItemStack stack, ServerPlayerEntity you) { return Toss.underFeet(who, stack, ErrandWorld.position(you)); }
        @Override ItemEntity up(BoryaEntity who, ItemStack stack, ServerPlayerEntity you) { return Toss.up(who, stack, ErrandWorld.position(you)); }
        @Override int tier(ItemStack stack) { return Axes.tier(stack); }
        @Override boolean allowed(ItemStack stack) { return Axes.fit(stack); }
        @Override ItemStack best(BoryaEntity who) { return Axes.best2(who); }
        @Override boolean sapling(ItemStack stack) { return Grove.sapling(stack); }
        @Override boolean darkOak(ItemStack stack) { return stack.getItem() == Items.DARK_OAK_SAPLING; }
        @Override int transfer(Inventory from, Inventory to, Predicate<ItemStack> what, int n) {
            return net.donila.friend.box.Box.move(from, to, what, n);
        }
        @Override int takeSaplings(Inventory from, Inventory to, ItemStack stack, int n) {
            net.minecraft.item.Item type = stack.getItem();
            return net.donila.friend.box.Box.move(from, to, other -> other.getItem() == type, n);
        }
    }

    @Override BlockPos tableNearby(ServerWorld world, BoryaEntity who) { return WoodenThings.craftingTableNearby(world, who.getBlockPos()); }
    @Override BlockPos tableSite(ServerWorld world, BoryaEntity who) { return WoodenThings.whereSetDown(world, who, who.getBlockPos()); }
    @Override boolean putTable(BoryaEntity who, ServerWorld world, BlockPos p) { return WoodenThings.setDownCraftingTable(who, world, p); }
    @Override Workshop workshop(BlockPos p, WoodenThings.Order order) { return new Workshop(p, java.util.Collections.singletonList(order)); }
    @Override boolean table(ServerWorld world, BlockPos p) { return world.getBlockState(p).isOf(Blocks.CRAFTING_TABLE); }
    @Override double tableRange(BoryaEntity who, BlockPos p) { return p.getSquaredDistance(who.getBlockPos()); }
    @Override boolean removeTable(BoryaEntity who, ServerWorld world, BlockPos p) { return WoodenThings.tookAwayCraftingTable(who, world, p); }
    @Override void rememberTable(BoryaEntity who, BlockPos p) { who.stockTree().streetCraftingTable(p); }
    @Override Vec3d forward(BoryaEntity who, double range) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()).add(Vecs.fromPolar(0.0f, who.getYaw(0.0f)).multiply(range)); }
    @Override void lookOrderAt(BoryaEntity who, Vec3d point, Object sign) { who.lookForNowSay(point, sign); }
    @Override boolean apple(BoryaEntity.PickedUp pickup) { return pickup.what().getItem() == Items.APPLE; }
    @Override boolean holdAxe(BoryaEntity who, BoryaEntity.PickedUp p, ServerPlayerEntity you) { return who.gear().alongHoldAndReturn(who, p.what(), you); }
    @Override void rejectAxe(ServerPlayerEntity you) {
        you.sendMessage(new TranslatableText("mcfriend.gear.no_axe").formatted(Formatting.GRAY), false);
    }
    @Override boolean lineOfSight(BoryaEntity who, ServerPlayerEntity you) { return who.canSee(you); }
    @Override double movedSince(BoryaEntity who, Vec3d from) { return ErrandWorld.position(who).distanceTo(from); }
    @Override BlockPos foot(BoryaEntity who) { return who.getBlockPos(); }
    @Override BlockPos pillarSite(ServerWorld world, BoryaEntity who, ServerPlayerEntity you) { return placeForPillar(world, who, you); }
    @Override BlockPos homePoint(HomeMemory.Home home) { return new BlockPos(home.x(), home.lower(), home.z()); }
    @Override BlockPos chest(ServerWorld world, HomeMemory.Home home, BoryaEntity who) { return chestInHome(world, home, who); }
    @Override void open(ServerWorld world, BlockPos p) { net.donila.friend.box.Box.open(world, p); }
    @Override void close(ServerWorld world, BlockPos p) { net.donila.friend.box.Box.close(world, p); }
    @Override Vec3d center(BlockPos p) { return ErrandWorld.center(p); }
    @Override void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }
    @Override int deposit(ServerWorld world, BoryaEntity who, Request order, BlockPos p) {
        return SUPPLIES.deposit(who, order, net.donila.friend.box.Box.at(world, who.home().home(), p));
    }
    @Override void rememberChest(Request order, BlockPos p) { order.chest = p; }
    @Override BlockPos chestPosition(Request order) { return order.chest; }
    @Override double rangeToChest(ServerPlayerEntity you, Request order) { return you.squaredDistanceTo(ErrandWorld.center(order.chest)); }
    @Override double rangeBetween(BlockPos first, BlockPos second) { return ErrandWorld.distanceSquared(first, second); }
    @Override boolean send(BoryaEntity who, BlockPos p) { return ErrandWorld.send(who, p); }
    @Override BlockPos copy(BlockPos p) { return p.toImmutable(); }

    @Override int growth(BoryaEntity who) { return (int)Math.ceil(who.getHeight()); }
    @Override BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
    @Override boolean leaves(BlockState state) { return state.getBlock() instanceof LeavesBlock; }
    @Override boolean clear(ServerWorld world, BlockPos p) { return TERRAIN.clear(world, p); }
    @Override boolean sturdy(ServerWorld world, BlockPos p) { return TERRAIN.sturdy(world, p); }
    @Override boolean replaceable(BlockState state) { return state.getMaterial().isReplaceable(); }
    @Override Object block(BlockState state) { return state.getBlock(); }
    @Override boolean breakBlock(BoryaEntity who, ServerWorld world, BlockPos p, boolean drops) { return world.breakBlock(p, drops, who); }
    @Override void move(BoryaEntity who, double x, double y, double z) { who.refreshPositionAndAngles(x, y, z, who.getYaw(0.0f), who.getPitch(0.0f)); }
    @Override void jumpNow(BoryaEntity who) { who.getJumpControl().setActive(); }
    @Override void verticalOnly(BoryaEntity who) { who.setVelocity(0.0, who.getVelocity().y, 0.0); }
    @Override List<BlockPos> pillar(Request order) { return order.pillar2; }
    @Override List<BlockPos> bridge(Request order) { return order.bridge; }
    @Override List<BlockPos> logs(Trees.Tree tree) { return tree.log2(); }
    @Override Vec3d eyes(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()); }
    @Override double distanceBetween(Vec3d from, Vec3d to) { return from.distanceTo(to); }

    @Override Vec3d add(Vec3d point, Vec3d shift) { return point.add(shift); }
    @Override BlockPos nearby(ServerWorld world, BlockPos p, BoryaEntity who) { return nearbyFromBelow(world, p, who); }
    @Override boolean branch(BlockState s) { return DynamicTreesModule.branch(s); }
    @Override boolean log(BlockState s) { return Trees.log(s); }
    @Override boolean base(ServerWorld world, BlockPos p, BlockState s) { return DynamicTreesModule.trunkBase(world, p, s); }
    @Override boolean canStart(BoryaEntity who, ServerWorld world, BlockPos p) { return DynamicTreesModule.canStartFelling(who, world, p); }
    @Override boolean fell(BoryaEntity who, ServerWorld world, BlockPos p, BlockState s) { return DynamicTreesModule.fell(who, world, p, s); }
    @Override double yaw(BoryaEntity who) { return who.getHeadYaw(); }
    @Override void faceFeet(BoryaEntity who, Vec3d point) { who.eyes().feet(point, true); }
    @Override double ticks(ServerWorld world, BlockPos p, BlockState s, BoryaEntity who) { return Breaking.ticks(world, p, s, who); }
    @Override void progress(ServerWorld world, BoryaEntity who, BlockPos p, int stage) { world.setBlockBreakingInfo(who.getEntityId(), p, stage); }
    @Override void underBack(BoryaEntity who, BlockPos p) { who.underBack(p); }
    @Override void rememberLog(Request order, BlockPos p) { order.tree = p; }
    @Override void wear(BoryaEntity who) { who.getMainHandStack().damage(1, who.getEntityWorld().random, null); }
    @Override boolean emptyHand(BoryaEntity who) { return who.getMainHandStack().isEmpty(); }
    @Override int axeTier(BoryaEntity who) { return Axes.tier(who.getMainHandStack()); }
    @Override BlockPos unpack(long pos) { return BlockPos.fromLong(pos); }
    @Override Trees.Tree survey(ServerWorld world, Request order, boolean begun) { return Trees.lookOver(world, order.tree, null, begun); }
    @Override Trees.Tree restored(List<BlockPos> stand, BlockState s, Request order) {
        return new Trees.Tree(stand.get(0), s.getBlock(), java.util.Collections.unmodifiableList(stand), order.treeGiant, order.treeYour);
    }
    @Override Trees.Tree withLogs(Trees.Tree old, List<BlockPos> logs) {
        return new Trees.Tree(old.lower(), old.species(), java.util.Collections.unmodifiableList(logs), old.giant(), old.your());
    }
    @Override List<ItemEntity> fallen(ServerWorld world, Grove.Felled site) { return Grove.lying(world, site); }
    @Override boolean droppedLog(ItemEntity item) { return SUPPLIES.log(item.getStack()); }
    @Override double dropRange(BoryaEntity who, ItemEntity item) { return who.squaredDistanceTo(item); }
    @Override Grove.Felled dropSite(BlockPos p, long time) { return new Grove.Felled(p, new net.minecraft.util.math.Box(p).expand(16, 6, 16), time, false, 0); }
    @Override void axeSound(ServerWorld world3, BlockPos where, BlockState s, Vec3d middle) {
        BlockSoundGroup sound = s.getSoundGroup();
        world3.playSound(null, where, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
        world3.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
    }
    @Override void answer(BoryaEntity who, ServerPlayerEntity you, boolean far) { who.answer2(far ? Lines.FIREWOOD_FAR : Lines.FIREWOOD_HELP, you); }
    @Override double chopRange(ServerPlayerEntity you, Chops.Chop chop) { return you.squaredDistanceTo(ErrandWorld.center(chop.where())); }
    @Override Trees.Tree inspect(ServerWorld world, BlockPos p) { return Trees.lookOver(world, p.toImmutable(), null, true); }
    @Override Iterable<BlockPos> around(BlockPos center, int side, int up) {
        return TERRAIN.box(center.getX() - side, center.getY() - side, center.getZ() - side,
            center.getX() + side, center.getY() + up, center.getZ() + side);
    }

    static final class Watch extends PillarWatch<MobEntity> {
        @Override MobEntity hissing(BoryaEntity who) { return who.enemy().hisses(who, 8.0); }
        @Override MobEntity arrow(BoryaEntity who) { return who.enemy().arrow2(who); }
        @Override MobEntity target(BoryaEntity who) { return who.enemy().aim(who); }
        @Override boolean spider(MobEntity m) { return m instanceof SpiderEntity; }
        @Override double height(MobEntity m) { return m.getHeight(); }
        @Override double vertical(BoryaEntity who, MobEntity m) { return who.getY() - m.getY(); }
        @Override double horizontal(BoryaEntity who, MobEntity m) { return Math.hypot(who.getX() - m.getX(), who.getZ() - m.getZ()); }
    }
    static final Watch WATCH = new Watch();
    private MobEntity belowPillar;
    @Override boolean hasTargetBelow(BoryaEntity who) {
        belowPillar = who.enemy().aim(who);
        return belowPillar != null;
    }
    @Override String targetName() { return belowPillar.getType().getName().getString(); }
    @Override Set<String> targetDetails() { return Enemies.aboutIt(belowPillar); }
    @Override void faceTarget(BoryaEntity who) {
        Gaze.eye3(who, belowPillar);
        belowPillar = null;
    }
    @Override boolean spotted(BoryaEntity who, ServerPlayerEntity you) { return Sights.sawYouDat(who, you); }
    @Override BlockPos vantage(BoryaEntity who, ServerPlayerEntity you) { return Sights.fromWhereSaw(who, you); }
    static java.util.stream.Stream<java.util.UUID> players(BoryaEntity who) {
        return world(who).getPlayers().stream().map(player -> player.getUuid());
    }
    static double distanceToChop(BoryaEntity who, Chops.Chop chop) {
        return who.squaredDistanceTo(ErrandWorld.center(chop.where()));
    }

    @Override BlockPos bridgeBlock(Request order, int fromEnd) { return order.bridge.get(order.bridge.size() - fromEnd); }
    @Override BlockPos lastPillar(Request order) { return order.pillar2.get(order.pillar2.size() - 1); }
    @Override BlockPos shelter(ServerWorld world, BoryaEntity who) { return whereDry(world, who); }
    @Override BlockPos forest(ServerWorld world, Request order) { return forestAlongMap(world, order.fromWhere); }
    @Override void recordChop(ServerWorld world, Request order, Chops.Chop chop) { yourNow(world, order, chop.where()); }
    @Override long time(ServerWorld world) { return world.getTime(); }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override boolean noPlayerNearby(ServerWorld world, BoryaEntity who) { return world.getClosestPlayer(who, 48.0) == null; }
    @Override ServerPlayerEntity owner(ServerWorld world, Request order) { return player(world, order); }
    @Override ServerPlayerEntity recipientPlayer(BoryaEntity who, ServerWorld world, Request order) { return whomDat(who, world, order); }
    @Override double distance(ServerPlayerEntity you, BoryaEntity who) { return you.distanceTo(who); }
    @Override BlockPos playerBlock(ServerPlayerEntity you) { return you.getBlockPos(); }
    @Override Vec3d playerEyes(ServerPlayerEntity you) { return ErrandWorld.eyes(you); }
    @Override void lookAt(BoryaEntity who, ServerPlayerEntity you) { lookOnPrep(who, you); }
    @Override boolean atHome(HomeMemory.Home home, ServerPlayerEntity you) { return BoryaBed.inHome(home, you.getBlockPos()); }
    @Override int px(BlockPos p) { return p.getX(); }
    @Override int py(BlockPos p) { return p.getY(); }
    @Override int pz(BlockPos p) { return p.getZ(); }
    @Override long pack(BlockPos p) { return p.asLong(); }
    @Override double rangeSquared(BoryaEntity who, BlockPos p) { return ErrandWorld.distanceSquared(p, ErrandWorld.block(who)); }
    @Override String describe(BlockPos p) { return PositionText.format(p); }
    @Override boolean dynamicTrunk() { return DynamicTreesModule.branch(tree.species().getDefaultState()); }
    @Override Vec3d trunkPoint() { return ErrandWorld.center(tree.lower()).add(0.0, 1.0, 0.0); }
    @Override double angle(BoryaEntity who, Vec3d point) { return Gaze.asideTo(who, point); }
    @Override BlockPos stand(ServerWorld world, BoryaEntity who) { return whereStands(world, tree, who, badPlace); }
    @Override BlockState state(ServerWorld world, BlockPos p) { return world.getBlockState(p); }
    @Override boolean sameSpecies(BlockState s) { return s.isOf(tree.species()); }
    @Override void clearProgress(ServerWorld world, BoryaEntity who) { world.setBlockBreakingInfo(who.getEntityId(), choppedWood2, -1); }
    @Override boolean softBlock(ServerWorld world, BlockPos p, BlockState s) { return soft(world, p, s); }
    @Override boolean air(BlockState s) { return s.isAir(); }
    @Override BlockPos pillarTop(Request order) { return order.pillar2.get(order.pillar2.size() - 1).up(); }
    @Override Vec3d point(double x, double y, double z) { return new Vec3d(x, y, z); }
    @Override Vec3d origin(BoryaEntity who) { return ErrandWorld.position(who); }
    @Override double vx(Vec3d v) { return v.x; }
    @Override double vy(Vec3d v) { return v.y; }
    @Override double vz(Vec3d v) { return v.z; }
    @Override void stepTo(BoryaEntity who, double x, double y, double z) {
        who.setVelocity(Vec3d.ZERO);
        who.setPosition(x, y, z);
    }
    @Override void turn(BoryaEntity who, float angle) {
        who.yaw = angle;
        who.setBodyYaw(angle);
        who.setHeadYaw(angle);
    }
    @Override boolean alive(ItemEntity item) { return item.isAlive(); }
    @Override boolean fitsDrop(ServerPlayerEntity you, ItemEntity item) { return fits(you, item.getStack()); }
    @Override double moved(ServerPlayerEntity you, Vec3d from) { return ErrandWorld.position(you).distanceTo(from); }
    @Override BlockPos dropBlock(ItemEntity item) { return ErrandWorld.block(item); }
    @Override boolean canGive(BoryaEntity who, ServerPlayerEntity you) { return fitsWhatCarry(who, you); }
    @Override boolean teleport(BoryaEntity who, ServerPlayerEntity you) { return Teleport.alongNearest(who, you); }
    @Override boolean mayThrowUp(BoryaEntity who, ServerPlayerEntity you) { return Toss.mayUp(who, ErrandWorld.position(you)); }
    @Override Vec3d playerPoint(ServerPlayerEntity you) { return ErrandWorld.position(you); }
    @Override double playerX(ServerPlayerEntity you) { return you.getX(); }
    @Override double playerY(ServerPlayerEntity you) { return you.getY(); }
    @Override double playerZ(ServerPlayerEntity you) { return you.getZ(); }
    @Override int giveLogs(BoryaEntity who, Request order, ServerPlayerEntity you, boolean up) { return SUPPLIES.give(who, order, you, up, throwName3); }
    @Override ItemStack droppedStack(ItemEntity item) { return item.getStack(); }

    static ServerWorld world(BoryaEntity who) { return (ServerWorld)who.getEntityWorld(); }
    @Override ServerWorld level(BoryaEntity who) { return world(who); }
    @Override BlockPos below(BoryaEntity who) { return who.getBlockPos().down(); }
    @Override boolean populated(ServerWorld world) { return !world.getPlayers().isEmpty(); }

    static double recipient(BoryaEntity who, Request order) { return TERRAIN.recipientDistance(who, world(who), order); }

    static MobEntity tookOut2(BoryaEntity who) { return WATCH.threat(who); }

    @Override
    int returnNotCan(BoryaEntity who, ServerPlayerEntity you) { return SUPPLIES.returnNotCan(who, you); }

    static void byTakeAxe(BoryaEntity who) { SUPPLIES.byTakeAxe(who); }

    public static boolean rain(ServerWorld world3, BoryaEntity who) {
        BlockPos where = who.getBlockPos().up();
        return world3.isRaining() && ((Biome)world3.getBiome(where)).getPrecipitation() == Biome.Precipitation.RAIN;
    }

    static boolean useful(ItemStack s) { return SUPPLIES.useful(s); }

    public static void oneselfIntoYours(BoryaEntity who, Request r2, ServerPlayerEntity you, int choice) {
        r2.whose = you.getUuid();
        r2.fromWhere = ErrandWorld.block(you);
        switchOrder(who, r2, choice);
    }

    static int carryYour(BoryaEntity who, Request r2) { return SUPPLIES.carryYour(who, r2); }

    static BlockPos forestAlongMap(ServerWorld world3, BlockPos fromWhere) { return TERRAIN.forestAlongMap(world3, fromWhere); }

    static BlockPos whereStands(ServerWorld world3, Trees.Tree d3, BoryaEntity who, LongOpenHashSet bad) { return TERRAIN.whereStands(world3, d3, who, bad); }

    static String whySoNotClose(ServerWorld world3, List<BlockPos> trunk, int growth) { return TERRAIN.whySoNotClose(world3, trunk, growth); }

    static boolean mayStands(ServerWorld world3, BlockPos feet, int growth) { return TERRAIN.mayStands(world3, feet, growth); }

    @Override
    void watchDrops(BoryaEntity who, ServerWorld world3, long lifetime) {
        Box frameBox = this.tree.frameBox();
        who.wanted("дерево", lying -> frameBox.contains(lying.getPos()) && Wood.fallenWithTree(lying.getStack()), world3.getTime() + lifetime);
    }

    static boolean fallenWithTree(ItemStack s) { return SUPPLIES.fallen(s); }

    @Override BlockPos hit(BoryaEntity who, ServerWorld world3, Vec3d whereTo) {
        BlockHitResult ray = world3.raycast(new RaycastContext(new Vec3d(who.getX(), who.getEyeY(), who.getZ()), whereTo, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, (Entity)who));
        return ray.getType() == HitResult.Type.MISS ? null : ray.getBlockPos();
    }

    static boolean soft(ServerWorld world3, BlockPos where, BlockState s) { return TERRAIN.soft(world3, where, s); }

    @Override
    void takeAxe(BoryaEntity who) { SUPPLIES.takeAxe(who); }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */

    static ItemStack thanPlaces(BoryaEntity who) {
        return Wood.thanPlaces(who, true);
    }

    static ItemStack thanPlaces(BoryaEntity who, boolean log2) { return SUPPLIES.thanPlaces(who, log2); }

    static int howManyNotLog(BoryaEntity who) { return SUPPLIES.howManyNotLog(who); }

    @Override ItemStack supportStack(BoryaEntity who, boolean useLogs) { return thanPlaces(who, useLogs); }
    @Override boolean supportItem(ItemStack stack) { return !stack.isEmpty() && stack.getItem() instanceof BlockItem; }
    @Override void putSupport(ServerWorld world3, BlockPos where, ItemStack stack, BoryaEntity who) {
        BlockState s = ((BlockItem)stack.getItem()).getBlock().getDefaultState();
        world3.setBlockState(where, s, 3);
        world3.playSound(null, where, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
    }
    @Override void spendSupport(ItemStack stack) { stack.decrement(1); }

    private static BlockPos nearbyFromBelow(ServerWorld world3, BlockPos lower, BoryaEntity who) { return TERRAIN.nearbyFromBelow(world3, lower, who); }

    @Override
    void look2(BoryaEntity who, Vec3d whereTo) {
        Gaze.eye3(who, whereTo);
        this.gaze = whereTo;
    }

    private void lookOnPrep(BoryaEntity who, Entity who2) {
        Gaze.eye3(who, who2);
        this.gaze = who2;
    }

    static BlockPos placeForPillar(ServerWorld world3, BoryaEntity who, ServerPlayerEntity you) { return TERRAIN.placeForPillar(world3, who, ErrandWorld.block(you).getY(), you.getX(), you.getZ()); }

    private static boolean passageWay(ServerWorld world3, BlockPos p) {
        BlockState s = world3.getBlockState(p);
        return s.getCollisionShape((BlockView)world3, p).isEmpty() && s.getFluidState().isEmpty();
    }

    static boolean fitsWhatCarry(BoryaEntity who, ServerPlayerEntity you) { return SUPPLIES.fitsWhatCarry(who, you); }

    private static boolean fits(ServerPlayerEntity you, ItemStack s) {
        return you.inventory.getEmptySlot() >= 0 || you.inventory.getOccupiedSlotWithRoomForStack(s) >= 0;
    }

    static BlockPos chestInHome(ServerWorld world3, HomeMemory.Home home, BoryaEntity who) { return TERRAIN.chestInHome(world3, home, who); }

    static boolean existsPlace(Inventory boxN, Inventory sack) { return SUPPLIES.existsPlace(boxN, sack); }

    static int logIntoChest(BoryaEntity who, ServerWorld world3, Request r2) {
        return SUPPLIES.logs(r2.chest == null ? null : net.donila.friend.box.Box.at(world3, who.home().home(), r2.chest));
    }

    static BlockPos whereDry(ServerWorld world3, BoryaEntity who) { return TERRAIN.whereDry(world3, who); }

    static ServerPlayerEntity player(ServerWorld world3, Request r2) { return TERRAIN.player(world3, r2); }

    static ServerPlayerEntity whomDat(BoryaEntity who, ServerWorld world3, Request r2) { return TERRAIN.recipient(who, world3, r2); }
}
