/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.ServerValues;
import net.donila.friend.shim.Boxes;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Outing;
import net.donila.friend.task.AngryInMine;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.Underground;
import net.donila.friend.task.OwnMine;
import net.donila.friend.task.Route;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.registry.Registry;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class HimselfIntoMine extends MineFieldwork<ServerWorld, BlockPos, Direction, Vec3d, MobEntity, BlockState, Item, ItemStack, PlayerEntity> {
    static final int RANK = 2;
    public static final String NAME = "в своей шахте";
    private static final int WILL_REACH = 300;
    private static final double OFF_FROM_HOME = 36.0;
    private static final double HUNGER = 3.0;

    public static volatile boolean withoutMinesOnPrepWall;
    public static volatile boolean WITHOUT_MANY_ANGRY;
    static final int TURNED = 30;
    static final long TURNED_NOT_OFTEN = 400L;
    static final int LOOK = 20;
    private static final int WITHOUT_DOES = 400;
    public static volatile boolean WITHOUT_GUARDS_LIFTS;
    public static volatile boolean UP_ALONG_OLD;

    @Override ServerWorld server(BoryaEntity who) { return who.getEntityWorld() instanceof ServerWorld ? (ServerWorld)who.getEntityWorld() : null; }
    @Override void clearCracks(ServerWorld level, BoryaEntity who, BlockPos pos) { level.setBlockBreakingInfo(who.getEntityId(), pos, -1); }
    @Override BlockPos feet(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override BlockPos freeze(BlockPos pos) { return pos.toImmutable(); }
    @Override int height(BlockPos pos) { return pos.getY(); }
    @Override boolean close(BlockPos pos, BlockPos from) { return pos.isWithinDistance(from, 1.5); }

    @Override Direction facing(BoryaEntity who) { return who.getHorizontalFacing(); }
    @Override Direction compass(int x, int z) { return x != 0 ? (x > 0 ? Direction.EAST : Direction.WEST) : (z > 0 ? Direction.SOUTH : Direction.NORTH); }
    @Override Direction right(Direction side) { return side.rotateYClockwise(); }
    @Override BlockPos aboveStep(BlockPos from, Direction side) { return from.offset(side).up(); }
    @Override boolean send(BoryaEntity who, BlockPos dest) { return ErrandWorld.send(who, dest); }
    @Override void sendExact(BoryaEntity who, BlockPos dest) { who.sendToExact(dest); }

    static final ExpeditionSurvey<ServerWorld, BlockPos, Entity, ItemStack> SURVEY = new ExpeditionSurvey<ServerWorld, BlockPos, Entity, ItemStack>() {
        int slots(BoryaEntity who) { return net.donila.friend.skills.BoryaSkills.bagSlots(); }
        ItemStack stack(BoryaEntity who, int i) { return who.bag().getStack(i); }
        boolean edible(ItemStack s) { return s.getItem().isFood(); }
        boolean golden(ItemStack s) { return s.getItem() == Items.GOLDEN_APPLE; }
        boolean enchanted(ItemStack s) { return s.getItem() == Items.ENCHANTED_GOLDEN_APPLE; }
        boolean regularGoldenCounts() { return true; }
        BlockPos feet(BoryaEntity who) { return who.getBlockPos(); }
        boolean grounded(BoryaEntity who) { return who.isOnGround(); }
        String label(BlockPos p) { return PositionText.format(p); }
        BlockPos offset(BlockPos p, int x, int y, int z) { return p.add(x,y,z); }
        String block(ServerWorld w, BlockPos p) {
            BlockState s = w.getBlockState(p);
            return s.isAir() ? "." : Registry.BLOCK.getId(s.getBlock()).getPath();
        }
        boolean planned(OwnMine mine, BlockPos p) { return mine.place3(p); }
        Iterable<Entity> nearby(ServerWorld world, BoryaEntity who, double r) { return world.getOtherEntities(who, who.getBoundingBox().expand(r)); }
        BlockPos position(Entity entity) { return entity.getBlockPos(); }
        String type(Entity entity) { return Registry.ENTITY_TYPE.getId(entity.getType()).getPath(); }
        Entity vehicle(BoryaEntity who) { return who.getVehicle(); }
    };

    @Override boolean underground(BoryaEntity who, ServerWorld world) {
        return Where.underGround(world, who.getBlockPos());
    }

    @Override boolean natural(BlockState ground) { return Terrain.natural(ground) || (ground.isOf(Blocks.TERRACOTTA)) || ground.isOf(Blocks.SANDSTONE) || ground.isOf(Blocks.RED_SANDSTONE); }
    @Override boolean leaves(BlockState ground) { return ground.getBlock().isIn(BlockTags.LEAVES); }
    @Override boolean openSky(ServerWorld world, BlockPos p) { return world.isSkyVisible(p); }
    @Override boolean built(ServerWorld world, BlockPos p, int radius) { return Placed.of(world).existsNearby(p, radius); }
    @Override Iterable<BlockPos> between(BlockPos min, BlockPos max) { return BlockPos.iterate(min, max); }
    @Override boolean dry(ServerWorld world, BlockPos p) { return world.getFluidState(p).isEmpty(); }
    @Override boolean climbing(BoryaEntity who) { return who.isClimbing(); }
    @Override boolean nearEntrance(BlockPos p, OwnMine sh, double radius) { return p.isWithinDistance(sh.entrance(), radius); }

    @Override int routeHeat(ServerWorld world3, BlockPos feet, BlockPos head) {
        Heat heat = Heat.of((BlockView)world3);
        return Math.min(Route.heatAfter(world3, heat, feet), Route.heatAfter(world3, heat, head));
    }

    static String around(ServerWorld world3, BoryaEntity who, OwnMine sh) { return SURVEY.around(world3, who, sh); }

    static void inTallyTrip(BoryaEntity who, BlockPos b, Underground.Ore which) {
        tallyOre(who, b.getY(), net.donila.friend.platform.PositionText.format(b), which);
    }

    private static boolean blockForBuilding(BlockState s) {
        return s.getBlock().isIn(BlockTags.BASE_STONE_OVERWORLD) || s.isOf(Blocks.COBBLESTONE) || s.isOf(Blocks.DIRT) || s.isOf(Blocks.GRASS_BLOCK) || s.isOf(Blocks.COARSE_DIRT);
    }

    @Override BlockPos step(OwnMine mine, int index) { return mine.step().get(index); }
    @Override BlockPos platform(OwnMine mine, int belt) { return mine.storey(belt).platform(); }
    @Override boolean onRoute(OwnMine mine, BlockPos pos) { return mine.place3(pos); }

    @Override boolean sky(ServerWorld world, BlockPos pos) { return WalkerEntity.choice(world, pos); }
    @Override int ground(ServerWorld world, BlockPos pos) {
        return Where.terrain(world, pos.getX(), pos.getZ(), Heightmap.Type.OCEAN_FLOOR_WG);
    }
    @Override boolean climb(BoryaEntity who, BlockPos edge) { return who.choiceUp(edge); }

    @Override List<BlockPos> path(Passage search) { return search.path(); }

    @Override int sides(BlockPos a, BlockPos b) { return Route.sides(a, b); }

    @Override void rememberStart(Pickaxe tool, BlockPos pos) { tool.selfOffFrom = freeze(pos); }
    @Override BlockPos findOre(BoryaEntity who, ServerWorld world) { return who.pickaxe().found(world, who); }
    @Override BlockPos nextOre(BoryaEntity who, ServerWorld world) { return who.pickaxe().next(world, who, null); }

    @Override void reject(BoryaEntity who, ServerWorld world, BlockPos pos) { who.pickaxe().cannotReach2(world, pos); }
    @Override MobEntity hostile(BoryaEntity who, BlockPos pos, double radius) { return AngryInMine.angryBy(who, pos, radius); }
    @Override String describe(MobEntity mob) { return mob.getType().getName().getString() + " в " + PositionText.format(ErrandWorld.block(mob)); }
    @Override boolean dangerous(OwnMine mine, BlockPos pos, double radius) { return mine.dangerousNearest(pos, radius); }
    @Override Iterable<BlockPos> blocks(Pickaxe.Vein vein) { return vein.block2; }
    @Override boolean oreMatches(ServerWorld world, BlockPos pos, Pickaxe.Vein vein) { return Pickaxe.oreWhether(world, pos, vein.which); }
    @Override boolean exposed(ServerWorld world, BlockPos pos) { return Pickaxe.opens(world, pos); }
    @Override String reason(ServerWorld world, BoryaEntity who, BlockPos pos) {
        return Pickaxe.whySoRemained(world, who, pos);
    }

    @Override BlockPos surface(ServerWorld world, BlockPos from, int dx, int dz) {
        int x = from.getX() + dx;
        int z = from.getZ() + dz;
        int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }
    @Override int lowerTerrain(ServerWorld world, BlockPos pos) { return Where.lowerTerrain(world, pos); }

    @Override boolean whole(BoryaEntity who, ServerWorld world, BlockPos pos) { return Terrain.standable(world, pos, who.getHeight()); }
    @Override double distance(BoryaEntity who, BlockPos pos) { return who.squaredDistanceTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5); }
    @Override double distance(BlockPos a, BlockPos b) { return a.getSquaredDistance(b); }

    @Override boolean outside(BoryaEntity who, ServerWorld world) { return Surface.outside(world, feet(who)); }
    @Override boolean under(ServerWorld world, BlockPos pos) { return Where.underGround(world, pos); }
    @Override BlockPos cavePoint(BoryaEntity who, ServerWorld world, OwnMine sh, BlockPos pos, boolean start) {
        return Outing.far2(world, who, sh, pos, steppedTo2, start);
    }
    @Override Outing explore(BlockPos pos, int tick) { return new Outing(pos, tick); }
    @Override BlockPos window(Outing outing) { return outing.window; }
    @Override List<BlockPos> trail(Outing outing) { return outing.path; }
    @Override void mark(OwnMine mine, BlockPos pos) { mine.crumbs(pos); }
    @Override Route route(ServerWorld world, BoryaEntity who, OwnMine mine, BlockPos lower, int direction, int bottom) {
        return new Route(world, who, mine, lower, direction, bottom);
    }
    @Override List<BlockPos> routePath(Route route) { return route.path(); }
    @Override void addStep(OwnMine mine, BlockPos pos) { mine.add(pos); }
    @Override BlockPos lower(OwnMine mine) { return mine.lower(); }

    @Override BlockPos above(BlockPos pos, int amount) { return pos.up(amount); }
    @Override BlockPos below(BlockPos pos) { return pos.down(); }
    @Override BlockPos target(OwnMine.WorkingFace face) { return face.toward(); }
    @Override BlockPos origin(OwnMine.WorkingFace face) { return face.offFrom(); }
    @Override BlockState state(ServerWorld world, BlockPos pos) { return world.getBlockState(pos); }
    @Override boolean solid(ServerWorld world, BlockPos pos, BlockState s) { return s.isSideSolidFullSquare(world, pos, Direction.UP); }
    @Override boolean liquid(BlockState s) { return !s.getFluidState().isEmpty(); }
    @Override boolean empty(ServerWorld world, BlockPos pos, BlockState s) { return Route.empty(world, pos, s); }
    @Override boolean ore(BlockState s) { return Underground.ore(s) != null; }
    @Override boolean harmful(BlockState s) { return Route.harms(s); }
    @Override boolean breaks(ServerWorld world, BoryaEntity who, OwnMine sh, Placed placed, BlockPos pos, BlockState s, boolean ownFloor) {
        return Route.breaks(world, who, sh, placed, pos, s, ownFloor);
    }
    @Override boolean place(BoryaEntity who, ServerWorld world, BlockPos pos) { return Burrow.setDown2(who, world, pos); }
    @Override boolean falling(ServerWorld world, BlockPos pos) {
        return !world.getNonSpectatingEntities(FallingBlockEntity.class,
            new Box(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 16.0, pos.getZ() + 1.0)).isEmpty();
    }
    @Override boolean fallsThrough(BlockState state) { return FallingBlock.canFallThrough(state); }
    @Override boolean intersects(BoryaEntity who, BlockPos pos) { return who.getBoundingBox().intersects(new Box(pos)); }
    @Override void center(BoryaEntity who, BlockPos pos) {
        who.setVelocity(0.0, who.getVelocity().y, 0.0);
        who.refreshPositionAndAngles(pos.getX() + 0.5, who.getY(), pos.getZ() + 0.5, who.getYaw(0.0f), who.getPitch(0.0f));
    }

    @Override BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }
    @Override long key(BlockPos pos) { return pos.asLong(); }
    @Override boolean loaded(ServerWorld world, BlockPos pos) { return world.isChunkLoaded(pos); }
    @Override boolean canCheck(ServerWorld world, BlockPos pos) { return world.canSetBlock(pos); }
    @Override boolean wet(ServerWorld world, BlockPos pos) { return Terrain.wet(world, pos); }
    @Override boolean clear(ServerWorld world, BlockPos pos) { return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty(); }
    @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    @Override BlockPos neighbor(BlockPos from, Direction side, int dy) { return from.offset(side).up(dy); }
    @Override void foundOn(OwnMine mine, BlockPos pos) { mine.foundOn(pos); }

    @Override boolean aliveIn(ServerWorld world, MobEntity mob) { return mob.isAlive() && mob.getEntityWorld() == world; }
    @Override double mobDistanceSquared(BoryaEntity who, MobEntity mob) { return mob.squaredDistanceTo(who); }
    @Override boolean behindWall(BoryaEntity who, MobEntity mob) { return AngryInMine.behindWall(who, mob); }
    @Override MobEntity many(BoryaEntity who, ServerWorld world) { return AngryInMine.manyAngry(who, world); }
    @Override boolean seal(BoryaEntity who, ServerWorld world, MobEntity mob) { return AngryInMine.filledIn(who, world, mob); }
    @Override BlockPos escape(BoryaEntity who, ServerWorld world, MobEntity mob) { return AngryInMine.whereToRun(who, world, mob, true); }
    @Override BlockPos threatPosition(MobEntity mob) { return ErrandWorld.block(mob); }
    @Override void markThreat(OwnMine mine, BlockPos pos) { mine.dangerous(pos); }
    @Override void rememberThreat(OwnMine mine, BlockPos pos, long now) { mine.droveAway(pos, java.util.Collections.emptyList(), now); }
    @Override double range(BoryaEntity who, MobEntity mob) { return mob.distanceTo(who); }
    @Override MobEntity sound(BoryaEntity who) { return who.enemy().heard(who); }
    @Override void noticed(BoryaEntity who, MobEntity mob) { who.enemy().lookedAround2(mob); }
    @Override UUID id(MobEntity mob) { return mob.getUuid(); }
    @Override Vec3d eyes(MobEntity mob) { return new Vec3d(mob.getX(), mob.getEyeY(), mob.getZ()); }

    @Override void release(BoryaEntity who, Vec3d look) { Gaze.release2(who, look); }
    @Override void flinch(BoryaEntity who, Vec3d look, int ticks) { who.eyes().flinch(look, ticks); }
    @Override void lookAround(BoryaEntity who, Vec3d look, int ticks) { who.eyes().lookedAround2(look, ticks); }
    @Override Vec3d glance(BoryaEntity who, Vec3d look) {
        Vec3d target = Gaze.inBoundPupil(who, look);
        who.eyes().look(target);
        return target;
    }

    @Override boolean protectPick(BoryaEntity who, BlockState state) { return Pickaxe.masterNNotTake(who, state); }
    @Override void equip(BoryaEntity who, BlockState state) { who.toolFor(state); }
    @Override ItemStack held(BoryaEntity who) { return who.getMainHandStack(); }
    @Override boolean suitable(ItemStack stack, BlockState s) { return stack.isSuitableFor(s); }
    @Override boolean wears(ItemStack stack) { return stack.isDamageable(); }
    @Override void wear(BoryaEntity who, ItemStack stack) { stack.damage(1, who.getEntityWorld().random, null); }
    @Override Map<Item, Integer> inventory(BoryaEntity who) { return Pickaxe.oreByHim(who); }
    @Override boolean harvest(ServerWorld world, BoryaEntity who, BlockPos pos, BlockState s, boolean drops) {
        return Pickaxe.harvest(world, who, pos, s, drops);
    }
    @Override double random(BoryaEntity who) { return who.getEntityWorld().random.nextDouble(); }
    @Override void bonus(ServerWorld world3, BoryaEntity who, BlockPos b, BlockState s) {
        Vec3d middle = Vec3d.ofCenter(b);
        for (ItemStack itemStack : Block.getDroppedStacks((BlockState)s, (ServerWorld)world3, (BlockPos)b, null, (Entity)who, (ItemStack)ItemStack.EMPTY)) {
            Block.dropStack((World)world3, (BlockPos)b, (ItemStack)itemStack);
        }
        world3.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, middle.x, middle.y, middle.z, 14, 0.45, 0.45, 0.45, 0.0);
    }
    @Override void collect(BoryaEntity who, BlockPos pos) { who.underBack(pos); }
    @Override void gained(BoryaEntity who, Item item, int count) { who.pickaxe().mines(item, count); }
    @Override Underground.Ore kind(BlockState state) { return Underground.ore(state); }
    @Override float hardness(ServerWorld world, BlockPos pos, BlockState state) { return state.getHardness(world, pos); }
    @Override boolean building(BlockState state) { return blockForBuilding(state); }
    @Override double strike(BoryaEntity who, ServerWorld world3, BlockPos where, BlockState s, boolean swing) {
        Vec3d middle = Vec3d.ofCenter((Vec3i)where);
        Gaze.eye3(who, middle);
        who.digDoes();
        if (swing) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup sound = s.getSoundGroup();
            world3.playSound(null, where, ServerValues.hit(sound), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
            world3.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
        }
        return Breaking.ticksHowOnPrepGround((BlockView)world3, where, s, (LivingEntity)who);
    }
    @Override void cracks(BoryaEntity who, ServerWorld world, BlockPos pos, int stage) {
        world.setBlockBreakingInfo(who.getEntityId(), pos, stage);
    }

    @Override Vec3d position(BoryaEntity who) { return who.getPos(); }
    @Override double moved(BoryaEntity who, Vec3d from) { return position(who).distanceTo(from); }
    @Override BlockPos startOf(Pickaxe tool) { return tool.selfOffFrom; }
    @Override void setStart(Pickaxe tool, BlockPos pos) { tool.selfOffFrom = pos; }
    @Override void rejectVein(Pickaxe tool, ServerWorld world, String reason) { tool.throwName2(world, reason); }
    @Override List<BlockPos> wall(OwnMine.DroveOff danger) { return danger.wall(); }
    @Override int corridor(OwnMine.Storey level, BlockPos pos) { return level.corridorWhere(pos); }
    @Override int manhattan(BlockPos a, BlockPos b) { return a.getManhattanDistance(b); }
    @Override boolean nearDanger(BlockPos pos, OwnMine.DroveOff danger) { return pos.isWithinDistance(danger.angry(), 8.0); }

    @Override PlayerEntity player(ServerWorld world, UUID owner) { return world.getPlayerByUuid(owner); }
    @Override boolean present(PlayerEntity player) { return player.isAlive() && !player.isSpectator(); }
    @Override double playerRange(BoryaEntity who, PlayerEntity player) { return player.distanceTo(who); }
    @Override double playerMoved(PlayerEntity player, Vec3d previous) { return playerPosition(player).distanceTo(previous); }
    @Override BlockPos playerFeet(PlayerEntity player) { return ErrandWorld.block(player); }
    @Override Vec3d playerPosition(PlayerEntity player) { return player.getPos(); }
    @Override void answer(BoryaEntity who, PlayerEntity player, boolean arrived) {
        who.answer2(arrived ? Lines.SELF_IN_MINE_YOU_ARRIVED_HE : Lines.SELF_IN_MINE_I_WITH_BY_YOU, player);
    }
    @Override Set<BlockPos> holes(BoryaEntity who) { return who.pickaxe().floorKnockedOut; }
    @Override BlockPos standing(ServerWorld world, BoryaEntity who) { return Pickaxe.whereStands(world, who); }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override Vec3d eye(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()); }
    @Override Vec3d eyeAt(BoryaEntity who, BlockPos pos) { return Pickaxe.eyeIn(who, pos); }
    @Override double reach(BlockPos pos, Vec3d eye) { return Boxes.squaredDistanceTo(new Box(pos), eye); }
    @Override Iterable<BlockPos> aroundHole(BlockPos p) {
        return BlockPos.iterate(p.add(-4, -3, -4), p.add(4, 4, 4));
    }

    @Override boolean air(ServerWorld world, BlockPos p) {
        return world.getBlockState(p).isAir() && world.getFluidState(p).isEmpty();
    }
    @Override int blockLight(ServerWorld world, BlockPos p) { return world.getLightLevel(net.minecraft.world.LightType.BLOCK, p); }
    @Override int skyLight(ServerWorld world, BlockPos p) { return world.getLightLevel(net.minecraft.world.LightType.SKY, p); }
    @Override boolean planned(OwnMine mine, BlockPos p) { return mine.storeyPlanned(p); }
    @Override boolean owned(OwnMine mine, BlockPos p) { return mine.own2(p); }
    @Override boolean reserved(OwnMine mine, BlockPos p) { return mine.notDig().contains(p); }
    @Override boolean floorBlock(OwnMine mine, BlockPos p) { return mine.floor2(p); }
    @Override boolean loose(BlockState state) { return state.getBlock() instanceof FallingBlock; }
    @Override BlockState torch(Direction side) {
        return side == null ? Blocks.TORCH.getDefaultState()
            : Blocks.WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, side.getOpposite());
    }
    @Override boolean supported(ServerWorld world, BlockPos p, BlockState torch) { return torch.canPlaceAt(world, p); }
    @Override boolean putTorch(ServerWorld world, BlockPos p, BlockState torch) { return world.setBlockState(p, torch, 3); }
    @Override void lit(BoryaEntity who, ServerWorld world3, BlockPos torchWhere, BlockState torch) {
        world3.playSound(null, torchWhere, torch.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 0.8F, 1.0F);
        who.swingHand(Hand.MAIN_HAND);
    }
}
