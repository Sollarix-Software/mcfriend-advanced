package net.donila.friend.task;
import java.util.Set;

import net.donila.friend.platform.GameCompat;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.module.dynamictrees.DynamicTreesModule;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.talk.Lines;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.Trees;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class Wood extends LoggingTask<ServerLevel, BlockPos, Vec3, ItemEntity, ServerPlayer, BlockState, ItemStack> {
    static final Terrain TERRAIN = new Terrain();
    static final class Terrain extends ForestTerrain<ServerLevel, BlockPos, Direction, Container, BlockState, ServerPlayer> {
        @Override boolean built(ServerLevel world, BlockPos p) { return Placed.of(world).exists(p); }
        @Override boolean foliage(BlockState state) { return state.getBlock() instanceof LeavesBlock; }
        @Override boolean replaceable(BlockState state) { return state.canBeReplaced(); }
        @Override boolean smallPlant(BlockState state) {
            return state.is(Blocks.COCOA) || state.is(Blocks.MANGROVE_PROPAGULE) || state.is(Blocks.MANGROVE_ROOTS)
                || state.is(Blocks.MUDDY_MANGROVE_ROOTS) || state.is(Blocks.MOSS_CARPET);
        }
        @Override boolean snow(BlockState state) { return state.is(Blocks.SNOW); }
        @Override ServerPlayer findPlayer(ServerLevel world, java.util.UUID id) {
            net.minecraft.world.entity.player.Player player = world.getPlayerByUUID(id);
            return player instanceof ServerPlayer ? (ServerPlayer)player : null;
        }
        @Override boolean living(ServerPlayer player) { return player.isAlive(); }
        @Override double range(ServerPlayer player, BoryaEntity who) { return player.distanceTo(who); }
        @Override BlockPos position(int x, int y, int z) { return new BlockPos(x, y, z); }
        @Override int x(BlockPos p) { return p.getX(); }
        @Override int y(BlockPos p) { return p.getY(); }
        @Override int z(BlockPos p) { return p.getZ(); }
        @Override long pack(BlockPos p) { return p.asLong(); }
        @Override BlockPos copy(BlockPos p) { return p.immutable(); }
        @Override BlockPos off(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
        @Override Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
        @Override BlockPos side(BlockPos p, Direction d) { return p.relative(d); }
        @Override BlockPos foot(BoryaEntity who) { return who.blockPosition(); }
        @Override double height(BoryaEntity who) { return who.getBbHeight(); }
        @Override double distance(BoryaEntity who, BlockPos p) { return ErrandWorld.distanceSquared(p, who.blockPosition()); }
        @Override double centerDistance(BoryaEntity who, BlockPos p) { return who.distanceToSqr(ErrandWorld.center(p)); }
        @Override int minimum(ServerLevel world) { return world.getMinBuildHeight(); }
        @Override boolean clear(ServerLevel world, BlockPos p) { return world.getBlockState(p).getCollisionShape(world, p).isEmpty(); }
        @Override boolean passable(ServerLevel world, BlockPos p) { return passageWay(world, p); }
        @Override boolean sturdy(ServerLevel world, BlockPos p) { return world.getBlockState(p).isFaceSturdy(world, p, Direction.UP); }
        @Override BlockPos lower(Trees.Tree tree) { return tree.lower(); }
        @Override boolean dynamic(Trees.Tree tree) { return DynamicTreesModule.branch(tree.species().defaultBlockState()); }
        @Override boolean canApproach(BoryaEntity who, ServerLevel world, Trees.Tree tree, BlockPos p) {
            return DynamicTreesModule.canApproach(who, world, tree.lower(), p);
        }
        @Override Object block(ServerLevel world, BlockPos p) { return world.getBlockState(p).getBlock(); }
        @Override boolean forest(ServerLevel world, BlockPos p) {
            Holder<Biome> terrain = world.getBiome(p);
            return terrain.is(BiomeTags.IS_FOREST) || terrain.is(BiomeTags.IS_TAIGA)
                || terrain.is(BiomeTags.IS_JUNGLE) || terrain.is(BiomeTags.IS_SAVANNA);
        }
        @Override Iterable<BlockPos> box(int x0, int y0, int z0, int x1, int y1, int z1) {
            return BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1);
        }
        @Override boolean protectedFromRain(ServerLevel world, BlockPos p) { return !world.isRainingAt(p) && !world.canSeeSky(p); }
        @Override boolean loaded(ServerLevel world, BlockPos p) { return world.isLoaded(p); }
        @Override boolean storage(ServerLevel world, BlockPos p) {
            Block block = world.getBlockState(p).getBlock();
            return block instanceof ChestBlock || block instanceof BarrelBlock;
        }
        @Override boolean chest(ServerLevel world, BlockPos p) { return world.getBlockState(p).getBlock() instanceof ChestBlock; }
        @Override boolean left(ServerLevel world, BlockPos p) {
            BlockState s = world.getBlockState(p);
            return s.hasProperty(ChestBlock.TYPE) && s.getValue(ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.LEFT;
        }
        @Override boolean trapped(ServerLevel world, BlockPos p) { return net.donila.friend.box.Box.trapped(world, p); }
        @Override boolean inside(HomeMemory.Home home, BlockPos p) { return BoryaBed.inHome(home, p); }
        @Override Container at(ServerLevel world, HomeMemory.Home home, BlockPos p) { return net.donila.friend.box.Box.at(world, home, p); }
        @Override boolean space(Container chest, BoryaEntity who) { return Wood.existsPlace(chest, who.bag()); }
        @Override int seeds(Container chest) { return net.donila.friend.box.Box.count(chest, Grove::sapling); }
        @Override boolean seedSpace(Container chest) { return SUPPLIES.placeExists(chest); }
    }

    static final Supplies SUPPLIES = new Supplies();
    static final class Supplies extends TimberSupplies<Container, ItemStack, ServerPlayer, ItemEntity> {
        @Override Container bag(BoryaEntity who) { return who.bag(); }
        @Override int size(Container bag) { return bag.getContainerSize(); }
        @Override ItemStack get(Container bag, int index) { return bag.getItem(index); }
        @Override void set(Container bag, int index, ItemStack stack) { bag.setItem(index, stack); }
        @Override void changed(Container bag) { bag.setChanged(); }
        @Override ItemStack hand(BoryaEntity who) { return who.getMainHandItem(); }
        @Override void hand(BoryaEntity who, ItemStack stack) { who.setItemInHand(InteractionHand.MAIN_HAND, stack); }
        @Override ItemStack empty() { return ItemStack.EMPTY; }
        @Override boolean empty(ItemStack stack) { return stack.isEmpty(); }
        @Override int count(ItemStack stack) { return stack.getCount(); }
        @Override int limit(ItemStack stack) { return stack.getMaxStackSize(); }
        @Override ItemStack split(ItemStack stack, int n) { return stack.split(n); }
        @Override ItemStack copy(ItemStack stack) { return stack.copy(); }
        @Override ItemStack stow(BoryaEntity who, ItemStack stack) { return who.stow(stack); }
        @Override void drop(BoryaEntity who, ItemStack stack) {
            who.spawnAtLocation(stack);
        }
        @Override boolean same(ItemStack a, ItemStack b) { return GameCompat.same(a, b); }
        @Override boolean log(ItemStack stack) { return stack.is(ItemTags.LOGS); }
        @Override boolean stick(ItemStack stack) { return WoodenThings.stick(stack); }
        @Override boolean wood(ItemStack stack) { return WoodenThings.log(stack); }
        @Override boolean placeable(ItemStack stack) { return Moves.canLayWith(stack); }
        @Override boolean seed(ItemStack stack) { return DynamicTreesModule.seed(stack.getItem()); }
        @Override boolean taggedSapling(ItemStack stack) { return stack.is(ItemTags.SAPLINGS); }
        @Override boolean apple(ItemStack stack) { return stack.getItem() == Items.APPLE; }
        @Override boolean plainStick(ItemStack stack) { return stack.getItem() == Items.STICK; }
        @Override boolean tool(ItemStack stack) { return stack.getItem() instanceof TieredItem; }
        @Override boolean food(ItemStack stack) { return Food.edible(stack); }
        @Override boolean fits(ServerPlayer you, ItemStack stack) { return Wood.fits(you, stack); }
        @Override ItemEntity underFeet(BoryaEntity who, ItemStack stack, ServerPlayer you) { return Toss.underFeet(who, stack, ErrandWorld.position(you)); }
        @Override ItemEntity up(BoryaEntity who, ItemStack stack, ServerPlayer you) { return Toss.up(who, stack, ErrandWorld.position(you)); }
        @Override int tier(ItemStack stack) { return Axes.tier(stack); }
        @Override boolean allowed(ItemStack stack) { return Axes.fit(stack); }
        @Override ItemStack best(BoryaEntity who) { return Axes.best2(who); }
        @Override boolean sapling(ItemStack stack) { return Grove.sapling(stack); }
        @Override boolean darkOak(ItemStack stack) { return stack.getItem() == Items.DARK_OAK_SAPLING; }
        @Override int transfer(Container from, Container to, Predicate<ItemStack> what, int n) {
            return net.donila.friend.box.Box.move(from, to, what, n);
        }
        @Override int takeSaplings(Container from, Container to, ItemStack stack, int n) {
            net.minecraft.world.item.Item type = stack.getItem();
            return net.donila.friend.box.Box.move(from, to, other -> other.getItem() == type, n);
        }
    }

    @Override BlockPos tableNearby(ServerLevel world, BoryaEntity who) { return WoodenThings.craftingTableNearby(world, who.blockPosition()); }
    @Override BlockPos tableSite(ServerLevel world, BoryaEntity who) { return WoodenThings.whereSetDown(world, who, who.blockPosition()); }
    @Override boolean putTable(BoryaEntity who, ServerLevel world, BlockPos p) { return WoodenThings.setDownCraftingTable(who, world, p); }
    @Override Workshop workshop(BlockPos p, WoodenThings.Order order) { return new Workshop(p, java.util.Collections.singletonList(order)); }
    @Override boolean table(ServerLevel world, BlockPos p) { return world.getBlockState(p).is(Blocks.CRAFTING_TABLE); }
    @Override double tableRange(BoryaEntity who, BlockPos p) { return p.distToCenterSqr(who.position()); }
    @Override boolean removeTable(BoryaEntity who, ServerLevel world, BlockPos p) { return WoodenThings.tookAwayCraftingTable(who, world, p); }
    @Override void rememberTable(BoryaEntity who, BlockPos p) { who.stockTree().streetCraftingTable(p); }
    @Override Vec3 forward(BoryaEntity who, double range) { return who.getEyePosition().add(Vec3.directionFromRotation(0.0F, who.getYRot()).scale(range)); }
    @Override void lookOrderAt(BoryaEntity who, Vec3 point, Object sign) { who.lookForNowSay(point, sign); }
    @Override boolean apple(BoryaEntity.PickedUp pickup) { return pickup.what().is(Items.APPLE); }
    @Override boolean holdAxe(BoryaEntity who, BoryaEntity.PickedUp p, ServerPlayer you) { return who.gear().alongHoldAndReturn(who, p.what(), you); }
    @Override void rejectAxe(ServerPlayer you) {
        you.displayClientMessage(Component.translatable("mcfriend.gear.no_axe").withStyle(ChatFormatting.GRAY), false);
    }
    @Override boolean lineOfSight(BoryaEntity who, ServerPlayer you) { return who.hasLineOfSight(you); }
    @Override double movedSince(BoryaEntity who, Vec3 from) { return ErrandWorld.position(who).distanceTo(from); }
    @Override BlockPos foot(BoryaEntity who) { return who.blockPosition(); }
    @Override BlockPos pillarSite(ServerLevel world, BoryaEntity who, ServerPlayer you) { return placeForPillar(world, who, you); }
    @Override BlockPos homePoint(HomeMemory.Home home) { return BlockPos.containing(home.x(), home.lower(), home.z()); }
    @Override BlockPos chest(ServerLevel world, HomeMemory.Home home, BoryaEntity who) { return chestInHome(world, home, who); }
    @Override void open(ServerLevel world, BlockPos p) { net.donila.friend.box.Box.open(world, p); }
    @Override void close(ServerLevel world, BlockPos p) { net.donila.friend.box.Box.close(world, p); }
    @Override Vec3 center(BlockPos p) { return ErrandWorld.center(p); }
    @Override void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }
    @Override int deposit(ServerLevel world, BoryaEntity who, Request order, BlockPos p) {
        return SUPPLIES.deposit(who, order, net.donila.friend.box.Box.at(world, who.home().home(), p));
    }
    @Override void rememberChest(Request order, BlockPos p) { order.chest = p; }
    @Override BlockPos chestPosition(Request order) { return order.chest; }
    @Override double rangeToChest(ServerPlayer you, Request order) { return you.distanceToSqr(ErrandWorld.center(order.chest)); }
    @Override double rangeBetween(BlockPos first, BlockPos second) { return ErrandWorld.distanceSquared(first, second); }
    @Override boolean send(BoryaEntity who, BlockPos p) { return ErrandWorld.send(who, p); }
    @Override BlockPos copy(BlockPos p) { return p.immutable(); }

    @Override int growth(BoryaEntity who) { return (int)Math.ceil(who.getBbHeight()); }
    @Override BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
    @Override boolean leaves(BlockState state) { return state.getBlock() instanceof LeavesBlock; }
    @Override boolean clear(ServerLevel world, BlockPos p) { return TERRAIN.clear(world, p); }
    @Override boolean sturdy(ServerLevel world, BlockPos p) { return TERRAIN.sturdy(world, p); }
    @Override boolean replaceable(BlockState state) { return state.canBeReplaced(); }
    @Override Object block(BlockState state) { return state.getBlock(); }
    @Override boolean breakBlock(BoryaEntity who, ServerLevel world, BlockPos p, boolean drops) { return world.destroyBlock(p, drops, who); }
    @Override void move(BoryaEntity who, double x, double y, double z) { who.moveTo(x, y, z, who.getYRot(), who.getXRot()); }
    @Override void jumpNow(BoryaEntity who) { who.getJumpControl().jump(); }
    @Override void verticalOnly(BoryaEntity who) { who.setDeltaMovement(0.0, who.getDeltaMovement().y, 0.0); }
    @Override List<BlockPos> pillar(Request order) { return order.pillar2; }
    @Override List<BlockPos> bridge(Request order) { return order.bridge; }
    @Override List<BlockPos> logs(Trees.Tree tree) { return tree.log2(); }
    @Override Vec3 eyes(BoryaEntity who) { return who.getEyePosition(); }
    @Override double distanceBetween(Vec3 from, Vec3 to) { return from.distanceTo(to); }

    @Override Vec3 add(Vec3 point, Vec3 shift) { return point.add(shift); }
    @Override BlockPos nearby(ServerLevel world, BlockPos p, BoryaEntity who) { return nearbyFromBelow(world, p, who); }
    @Override boolean branch(BlockState s) { return DynamicTreesModule.branch(s); }
    @Override boolean log(BlockState s) { return Trees.log(s); }
    @Override boolean base(ServerLevel world, BlockPos p, BlockState s) { return DynamicTreesModule.trunkBase(world, p, s); }
    @Override boolean canStart(BoryaEntity who, ServerLevel world, BlockPos p) { return DynamicTreesModule.canStartFelling(who, world, p); }
    @Override boolean fell(BoryaEntity who, ServerLevel world, BlockPos p, BlockState s) { return DynamicTreesModule.fell(who, world, p, s); }
    @Override double yaw(BoryaEntity who) { return who.getYHeadRot(); }
    @Override void faceFeet(BoryaEntity who, Vec3 point) { who.eyes().feet(point, true); }
    @Override double ticks(ServerLevel world, BlockPos p, BlockState s, BoryaEntity who) { return Breaking.ticks(world, p, s, who); }
    @Override void progress(ServerLevel world, BoryaEntity who, BlockPos p, int stage) { world.destroyBlockProgress(who.getId(), p, stage); }
    @Override void underBack(BoryaEntity who, BlockPos p) { who.underBack(p); }
    @Override void rememberLog(Request order, BlockPos p) { order.tree = p; }
    @Override void wear(BoryaEntity who) { GameCompat.wearMainHand(who.getMainHandItem(), who); }
    @Override boolean emptyHand(BoryaEntity who) { return who.getMainHandItem().isEmpty(); }
    @Override int axeTier(BoryaEntity who) { return Axes.tier(who.getMainHandItem()); }
    @Override BlockPos unpack(long pos) { return BlockPos.of(pos); }
    @Override Trees.Tree survey(ServerLevel world, Request order, boolean begun) { return Trees.lookOver(world, order.tree, null, begun); }
    @Override Trees.Tree restored(List<BlockPos> stand, BlockState s, Request order) {
        return new Trees.Tree(stand.get(0), s.getBlock(), java.util.Collections.unmodifiableList(stand), order.treeGiant, order.treeYour);
    }
    @Override Trees.Tree withLogs(Trees.Tree old, List<BlockPos> logs) {
        return new Trees.Tree(old.lower(), old.species(), java.util.Collections.unmodifiableList(logs), old.giant(), old.your());
    }
    @Override List<ItemEntity> fallen(ServerLevel world, Grove.Felled site) { return Grove.lying(world, site); }
    @Override boolean droppedLog(ItemEntity item) { return SUPPLIES.log(item.getItem()); }
    @Override double dropRange(BoryaEntity who, ItemEntity item) { return who.distanceToSqr(item); }
    @Override Grove.Felled dropSite(BlockPos p, long time) { return new Grove.Felled(p, new net.minecraft.world.phys.AABB(p).inflate(16, 6, 16), time, false, 0); }
    @Override void axeSound(ServerLevel world3, BlockPos where, BlockState s, Vec3 middle) {
        SoundType sound = s.getSoundType();
        world3.playSound(null, where, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
        world3.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
    }
    @Override void answer(BoryaEntity who, ServerPlayer you, boolean far) { who.answer2(far ? Lines.FIREWOOD_FAR : Lines.FIREWOOD_HELP, you); }
    @Override double chopRange(ServerPlayer you, Chops.Chop chop) { return you.distanceToSqr(ErrandWorld.center(chop.where())); }
    @Override Trees.Tree inspect(ServerLevel world, BlockPos p) { return Trees.lookOver(world, p.immutable(), null, true); }
    @Override Iterable<BlockPos> around(BlockPos center, int side, int up) {
        return TERRAIN.box(center.getX() - side, center.getY() - side, center.getZ() - side,
            center.getX() + side, center.getY() + up, center.getZ() + side);
    }

    static final class Watch extends PillarWatch<Mob> {
        @Override Mob hissing(BoryaEntity who) { return who.enemy().hisses(who, 8.0); }
        @Override Mob arrow(BoryaEntity who) { return who.enemy().arrow2(who); }
        @Override Mob target(BoryaEntity who) { return who.enemy().aim(who); }
        @Override boolean spider(Mob m) { return m instanceof Spider; }
        @Override double height(Mob m) { return m.getBbHeight(); }
        @Override double vertical(BoryaEntity who, Mob m) { return who.getY() - m.getY(); }
        @Override double horizontal(BoryaEntity who, Mob m) { return Math.hypot(who.getX() - m.getX(), who.getZ() - m.getZ()); }
    }
    static final Watch WATCH = new Watch();
    private Mob belowPillar;
    @Override boolean hasTargetBelow(BoryaEntity who) {
        belowPillar = who.enemy().aim(who);
        return belowPillar != null;
    }
    @Override String targetName() { return belowPillar.getType().getDescription().getString(); }
    @Override Set<String> targetDetails() { return Enemies.aboutIt(belowPillar); }
    @Override void faceTarget(BoryaEntity who) {
        Gaze.eye3(who, belowPillar);
        belowPillar = null;
    }
    @Override boolean spotted(BoryaEntity who, ServerPlayer you) { return Sights.sawYouDat(who, you); }
    @Override BlockPos vantage(BoryaEntity who, ServerPlayer you) { return Sights.fromWhereSaw(who, you); }
    static java.util.stream.Stream<java.util.UUID> players(BoryaEntity who) {
        return world(who).players().stream().map(player -> player.getUUID());
    }
    static double distanceToChop(BoryaEntity who, Chops.Chop chop) {
        return who.distanceToSqr(ErrandWorld.center(chop.where()));
    }

    @Override BlockPos bridgeBlock(Request order, int fromEnd) { return order.bridge.get(order.bridge.size() - fromEnd); }
    @Override BlockPos lastPillar(Request order) { return order.pillar2.get(order.pillar2.size() - 1); }
    @Override BlockPos shelter(ServerLevel world, BoryaEntity who) { return whereDry(world, who); }
    @Override BlockPos forest(ServerLevel world, Request order) { return forestAlongMap(world, order.fromWhere); }
    @Override void recordChop(ServerLevel world, Request order, Chops.Chop chop) { yourNow(world, order, chop.where()); }
    @Override long time(ServerLevel world) { return world.getGameTime(); }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override boolean noPlayerNearby(ServerLevel world, BoryaEntity who) { return world.getNearestPlayer(who, 48.0) == null; }
    @Override ServerPlayer owner(ServerLevel world, Request order) { return player(world, order); }
    @Override ServerPlayer recipientPlayer(BoryaEntity who, ServerLevel world, Request order) { return whomDat(who, world, order); }
    @Override double distance(ServerPlayer you, BoryaEntity who) { return you.distanceTo(who); }
    @Override BlockPos playerBlock(ServerPlayer you) { return you.blockPosition(); }
    @Override Vec3 playerEyes(ServerPlayer you) { return you.getEyePosition(); }
    @Override void lookAt(BoryaEntity who, ServerPlayer you) { lookOnPrep(who, you); }
    @Override boolean atHome(HomeMemory.Home home, ServerPlayer you) { return BoryaBed.inHome(home, you.blockPosition()); }
    @Override int px(BlockPos p) { return p.getX(); }
    @Override int py(BlockPos p) { return p.getY(); }
    @Override int pz(BlockPos p) { return p.getZ(); }
    @Override long pack(BlockPos p) { return p.asLong(); }
    @Override double rangeSquared(BoryaEntity who, BlockPos p) { return ErrandWorld.distanceSquared(p, ErrandWorld.block(who)); }
    @Override String describe(BlockPos p) { return p.toShortString(); }
    @Override boolean dynamicTrunk() { return DynamicTreesModule.branch(tree.species().defaultBlockState()); }
    @Override Vec3 trunkPoint() { return ErrandWorld.center(tree.lower()).add(0.0, 1.0, 0.0); }
    @Override double angle(BoryaEntity who, Vec3 point) { return Gaze.asideTo(who, point); }
    @Override BlockPos stand(ServerLevel world, BoryaEntity who) { return whereStands(world, tree, who, badPlace); }
    @Override BlockState state(ServerLevel world, BlockPos p) { return world.getBlockState(p); }
    @Override boolean sameSpecies(BlockState s) { return s.is(tree.species()); }
    @Override void clearProgress(ServerLevel world, BoryaEntity who) { world.destroyBlockProgress(who.getId(), choppedWood2, -1); }
    @Override boolean softBlock(ServerLevel world, BlockPos p, BlockState s) { return soft(world, p, s); }
    @Override boolean air(BlockState s) { return s.isAir(); }
    @Override BlockPos pillarTop(Request order) { return order.pillar2.get(order.pillar2.size() - 1).above(); }
    @Override Vec3 point(double x, double y, double z) { return new Vec3(x, y, z); }
    @Override Vec3 origin(BoryaEntity who) { return ErrandWorld.position(who); }
    @Override double vx(Vec3 v) { return v.x; }
    @Override double vy(Vec3 v) { return v.y; }
    @Override double vz(Vec3 v) { return v.z; }
    @Override void stepTo(BoryaEntity who, double x, double y, double z) {
        who.setDeltaMovement(Vec3.ZERO);
        who.setPos(x, y, z);
    }
    @Override void turn(BoryaEntity who, float angle) {
        who.setYRot(angle);
        who.setYBodyRot(angle);
        who.setYHeadRot(angle);
    }
    @Override boolean alive(ItemEntity item) { return item.isAlive(); }
    @Override boolean fitsDrop(ServerPlayer you, ItemEntity item) { return fits(you, item.getItem()); }
    @Override double moved(ServerPlayer you, Vec3 from) { return ErrandWorld.position(you).distanceTo(from); }
    @Override BlockPos dropBlock(ItemEntity item) { return ErrandWorld.block(item); }
    @Override boolean canGive(BoryaEntity who, ServerPlayer you) { return fitsWhatCarry(who, you); }
    @Override boolean teleport(BoryaEntity who, ServerPlayer you) { return Teleport.alongNearest(who, you); }
    @Override boolean mayThrowUp(BoryaEntity who, ServerPlayer you) { return Toss.mayUp(who, ErrandWorld.position(you)); }
    @Override Vec3 playerPoint(ServerPlayer you) { return ErrandWorld.position(you); }
    @Override double playerX(ServerPlayer you) { return you.getX(); }
    @Override double playerY(ServerPlayer you) { return you.getY(); }
    @Override double playerZ(ServerPlayer you) { return you.getZ(); }
    @Override int giveLogs(BoryaEntity who, Request order, ServerPlayer you, boolean up) { return SUPPLIES.give(who, order, you, up, throwName3); }
    @Override ItemStack droppedStack(ItemEntity item) { return item.getItem(); }

    static ServerLevel world(BoryaEntity who) { return (ServerLevel)who.level(); }
    @Override ServerLevel level(BoryaEntity who) { return world(who); }
    @Override BlockPos below(BoryaEntity who) { return who.blockPosition().below(); }
    @Override boolean populated(ServerLevel world) { return !world.players().isEmpty(); }

    static double recipient(BoryaEntity who, Request order) { return TERRAIN.recipientDistance(who, world(who), order); }

    static Mob tookOut2(BoryaEntity who) { return WATCH.threat(who); }

    @Override
    int returnNotCan(BoryaEntity who, ServerPlayer you) { return SUPPLIES.returnNotCan(who, you); }

    static void byTakeAxe(BoryaEntity who) { SUPPLIES.byTakeAxe(who); }

    public static boolean rain(ServerLevel world3, BoryaEntity who) {
        BlockPos where = who.blockPosition().above();
        return world3.isRaining() && ((Biome)world3.getBiome(where).value()).getPrecipitationAt(where) == Precipitation.RAIN;
    }

    static boolean useful(ItemStack s) { return SUPPLIES.useful(s); }

    public static void oneselfIntoYours(BoryaEntity who, Request r2, ServerPlayer you, int choice) {
        r2.whose = you.getUUID();
        r2.fromWhere = ErrandWorld.block(you);
        switchOrder(who, r2, choice);
    }

    static int carryYour(BoryaEntity who, Request r2) { return SUPPLIES.carryYour(who, r2); }

    static BlockPos forestAlongMap(ServerLevel world3, BlockPos fromWhere) { return TERRAIN.forestAlongMap(world3, fromWhere); }

    static BlockPos whereStands(ServerLevel world3, Trees.Tree d3, BoryaEntity who, LongOpenHashSet bad) { return TERRAIN.whereStands(world3, d3, who, bad); }

    static String whySoNotClose(ServerLevel world3, List<BlockPos> trunk, int growth) { return TERRAIN.whySoNotClose(world3, trunk, growth); }

    static boolean mayStands(ServerLevel world3, BlockPos feet, int growth) { return TERRAIN.mayStands(world3, feet, growth); }

    @Override
    void watchDrops(BoryaEntity who, ServerLevel world3, long lifetime) {
        net.minecraft.world.phys.AABB frameBox = this.tree.frameBox();
        who.wanted("дерево", lying -> frameBox.contains(lying.position()) && fallenWithTree(lying.getItem()), world3.getGameTime() + lifetime);
    }

    static boolean fallenWithTree(ItemStack s) { return SUPPLIES.fallen(s); }

    @Override BlockPos hit(BoryaEntity who, ServerLevel world3, Vec3 whereTo) {
        BlockHitResult ray = world3.clip(new ClipContext(who.getEyePosition(), whereTo, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, who));
        return ray.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? null : ray.getBlockPos();
    }

    static boolean soft(ServerLevel world3, BlockPos where, BlockState s) { return TERRAIN.soft(world3, where, s); }

    @Override
    void takeAxe(BoryaEntity who) { SUPPLIES.takeAxe(who); }

    static ItemStack thanPlaces(BoryaEntity who) {
        return thanPlaces(who, true);
    }

    static ItemStack thanPlaces(BoryaEntity who, boolean log2) { return SUPPLIES.thanPlaces(who, log2); }

    static int howManyNotLog(BoryaEntity who) { return SUPPLIES.howManyNotLog(who); }

    @Override ItemStack supportStack(BoryaEntity who, boolean useLogs) { return thanPlaces(who, useLogs); }
    @Override boolean supportItem(ItemStack stack) { return !stack.isEmpty() && stack.getItem() instanceof BlockItem; }
    @Override void putSupport(ServerLevel world3, BlockPos where, ItemStack stack, BoryaEntity who) {
        BlockState s = ((BlockItem)stack.getItem()).getBlock().defaultBlockState();
        world3.setBlock(where, s, 3);
        world3.playSound(null, where, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        world3.gameEvent(GameEvent.BLOCK_PLACE, where, Context.of(who, s));
    }
    @Override void spendSupport(ItemStack stack) { stack.shrink(1); }

    private static BlockPos nearbyFromBelow(ServerLevel world3, BlockPos lower, BoryaEntity who) { return TERRAIN.nearbyFromBelow(world3, lower, who); }

    @Override
    void look2(BoryaEntity who, Vec3 whereTo) {
        Gaze.eye3(who, whereTo);
        this.gaze = whereTo;
    }

    private void lookOnPrep(BoryaEntity who, Entity who2) {
        Gaze.eye3(who, who2);
        this.gaze = who2;
    }

    static BlockPos placeForPillar(ServerLevel world3, BoryaEntity who, ServerPlayer you) { return TERRAIN.placeForPillar(world3, who, ErrandWorld.block(you).getY(), you.getX(), you.getZ()); }

    private static boolean passageWay(ServerLevel world3, BlockPos p) {
        BlockState s = world3.getBlockState(p);
        return s.getCollisionShape(world3, p).isEmpty() && s.getFluidState().isEmpty();
    }

    static boolean fitsWhatCarry(BoryaEntity who, ServerPlayer you) { return SUPPLIES.fitsWhatCarry(who, you); }

    private static boolean fits(ServerPlayer you, ItemStack s) {
        return you.getInventory().getFreeSlot() >= 0 || you.getInventory().getSlotWithRemainingSpace(s) >= 0;
    }

    static BlockPos chestInHome(ServerLevel world3, HomeMemory.Home home, BoryaEntity who) { return TERRAIN.chestInHome(world3, home, who); }

    static boolean existsPlace(Container boxN, Container sack) { return SUPPLIES.existsPlace(boxN, sack); }

    static int logIntoChest(BoryaEntity who, ServerLevel world3, Request r2) {
        return SUPPLIES.logs(r2.chest == null ? null : net.donila.friend.box.Box.at(world3, who.home().home(), r2.chest));
    }

    static BlockPos whereDry(ServerLevel world3, BoryaEntity who) { return TERRAIN.whereDry(world3, who); }

    static ServerPlayer player(ServerLevel world3, Request r2) { return TERRAIN.player(world3, r2); }

    static ServerPlayer whomDat(BoryaEntity who, ServerLevel world3, Request r2) { return TERRAIN.recipient(who, world3, r2); }
}
