package net.donila.friend.task;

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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.donila.friend.platform.GameCompat;
import net.donila.friend.platform.PositionText;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HimselfIntoMine extends MineFieldwork<ServerLevel, BlockPos, Direction, Vec3, Mob, BlockState, Item, ItemStack, Player> {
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

    @Override ServerLevel server(BoryaEntity who) { return who.level() instanceof ServerLevel ? (ServerLevel)who.level() : null; }
    @Override void clearCracks(ServerLevel level, BoryaEntity who, BlockPos pos) { level.destroyBlockProgress(who.getId(), pos, -1); }
    @Override BlockPos feet(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override BlockPos freeze(BlockPos pos) { return pos.immutable(); }
    @Override int height(BlockPos pos) { return pos.getY(); }
    @Override boolean close(BlockPos pos, BlockPos from) { return pos.closerThan(from, 1.5); }

    @Override Direction facing(BoryaEntity who) { return who.getDirection(); }
    @Override Direction compass(int x, int z) { return x != 0 ? (x > 0 ? Direction.EAST : Direction.WEST) : (z > 0 ? Direction.SOUTH : Direction.NORTH); }
    @Override Direction right(Direction side) { return side.getClockWise(); }
    @Override BlockPos aboveStep(BlockPos from, Direction side) { return from.relative(side).above(); }
    @Override boolean send(BoryaEntity who, BlockPos dest) { return ErrandWorld.send(who, dest); }
    @Override void sendExact(BoryaEntity who, BlockPos dest) { who.sendToExact(dest); }

    static final ExpeditionSurvey<ServerLevel, BlockPos, Entity, ItemStack> SURVEY = new ExpeditionSurvey<ServerLevel, BlockPos, Entity, ItemStack>() {
        int slots(BoryaEntity who) { return who.bag().getContainerSize(); }
        ItemStack stack(BoryaEntity who, int i) { return who.bag().getItem(i); }
        boolean edible(ItemStack s) { return GameCompat.edible(s); }
        boolean golden(ItemStack s) { return s.is(Items.GOLDEN_APPLE); }
        boolean enchanted(ItemStack s) { return s.is(Items.ENCHANTED_GOLDEN_APPLE); }
        boolean regularGoldenCounts() { return false; }
        BlockPos feet(BoryaEntity who) { return who.blockPosition(); }
        boolean grounded(BoryaEntity who) { return who.onGround(); }
        String label(BlockPos p) { return PositionText.format(p); }
        BlockPos offset(BlockPos p, int x, int y, int z) { return p.offset(x,y,z); }
        String block(ServerLevel w, BlockPos p) {
            BlockState s = w.getBlockState(p);
            return s.isAir() ? "." : BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        }
        boolean planned(OwnMine mine, BlockPos p) { return mine.place3(p); }
        Iterable<Entity> nearby(ServerLevel world, BoryaEntity who, double r) { return world.getEntities(who, who.getBoundingBox().inflate(r)); }
        BlockPos position(Entity entity) { return entity.blockPosition(); }
        String type(Entity entity) { return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(); }
        Entity vehicle(BoryaEntity who) { return who.getVehicle(); }
    };

    @Override boolean underground(BoryaEntity who, ServerLevel world) {
        return Where.underGround(world, who.blockPosition());
    }

    @Override boolean natural(BlockState ground) { return Terrain.natural(ground) || ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.SANDSTONE) || ground.is(Blocks.RED_SANDSTONE); }
    @Override boolean leaves(BlockState ground) { return ground.is(BlockTags.LEAVES); }
    @Override boolean openSky(ServerLevel world, BlockPos p) { return world.canSeeSky(p); }
    @Override boolean built(ServerLevel world, BlockPos p, int radius) { return Placed.of(world).existsNearby(p, radius); }
    @Override Iterable<BlockPos> between(BlockPos min, BlockPos max) { return BlockPos.betweenClosed(min, max); }
    @Override boolean dry(ServerLevel world, BlockPos p) { return world.getFluidState(p).isEmpty(); }
    @Override boolean climbing(BoryaEntity who) { return who.onClimbable(); }
    @Override boolean nearEntrance(BlockPos p, OwnMine sh, double radius) { return p.closerThan(sh.entrance(), radius); }

    @Override int routeHeat(ServerLevel world3, BlockPos feet, BlockPos head) {
        Heat heat = Heat.of(world3);
        return Math.min(Route.heatAfter(world3, heat, feet), Route.heatAfter(world3, heat, head));
    }

    static String around(ServerLevel world3, BoryaEntity who, OwnMine sh) { return SURVEY.around(world3, who, sh); }

    static void inTallyTrip(BoryaEntity who, BlockPos b, Underground.Ore which) {
        tallyOre(who, b.getY(), PositionText.format(b), which);
    }

    private static boolean blockForBuilding(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD)
            || s.is(Blocks.COBBLESTONE)
            || s.is(Blocks.COBBLED_DEEPSLATE)
            || s.is(Blocks.DIRT)
            || s.is(Blocks.GRASS_BLOCK)
            || s.is(Blocks.COARSE_DIRT);
    }

    // Сам наверх он выбирается прямой лестницей, а её без кирки не выкопать: если и ходок никуда не ведёт,
    // он ждёт кирку. Ожидание видно в деле, пишется в лог и Боря просит кирку, когда игрок рядом.
    // Ожидание относится к одному походу: если поход кончился без кирки (его подняли наверх), в новом
    // походе ждать заново.

    @Override BlockPos step(OwnMine mine, int index) { return mine.step().get(index); }
    @Override BlockPos platform(OwnMine mine, int belt) { return mine.storey(belt).platform(); }
    @Override boolean onRoute(OwnMine mine, BlockPos pos) { return mine.place3(pos); }

    @Override boolean sky(ServerLevel world, BlockPos pos) { return WalkerEntity.choice(world, pos); }
    @Override int ground(ServerLevel world, BlockPos pos) {
        return Where.terrain(world, pos.getX(), pos.getZ(), net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG);
    }
    @Override boolean climb(BoryaEntity who, BlockPos edge) { return who.choiceUp(edge); }

    @Override List<BlockPos> path(Passage search) { return search.path(); }

    @Override int sides(BlockPos a, BlockPos b) { return Route.sides(a, b); }

    @Override void rememberStart(Pickaxe tool, BlockPos pos) { tool.selfOffFrom = freeze(pos); }
    @Override BlockPos findOre(BoryaEntity who, ServerLevel world) { return who.pickaxe().found(world, who); }
    @Override BlockPos nextOre(BoryaEntity who, ServerLevel world) { return who.pickaxe().next(world, who, null); }

    @Override void reject(BoryaEntity who, ServerLevel world, BlockPos pos) { who.pickaxe().cannotReach2(world, pos); }
    @Override Mob hostile(BoryaEntity who, BlockPos pos, double radius) { return AngryInMine.angryBy(who, pos, radius); }
    @Override String describe(Mob mob) { return mob.getType().getDescription().getString() + " в " + ErrandWorld.block(mob).toShortString(); }
    @Override boolean dangerous(OwnMine mine, BlockPos pos, double radius) { return mine.dangerousNearest(pos, radius); }
    @Override Iterable<BlockPos> blocks(Pickaxe.Vein vein) { return vein.block2; }
    @Override boolean oreMatches(ServerLevel world, BlockPos pos, Pickaxe.Vein vein) { return Pickaxe.oreWhether(world, pos, vein.which); }
    @Override boolean exposed(ServerLevel world, BlockPos pos) { return Pickaxe.opens(world, pos); }
    @Override String reason(ServerLevel world, BoryaEntity who, BlockPos pos) {
        return Pickaxe.whySoRemained(world, who, pos);
    }

    @Override BlockPos surface(ServerLevel world, BlockPos from, int dx, int dz) {
        int x = from.getX() + dx;
        int z = from.getZ() + dz;
        int y = world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }
    @Override int lowerTerrain(ServerLevel world, BlockPos pos) { return Where.lowerTerrain(world, pos); }

    @Override boolean whole(BoryaEntity who, ServerLevel world, BlockPos pos) { return Terrain.standable(world, pos, who.getBbHeight()); }
    @Override double distance(BoryaEntity who, BlockPos pos) { return who.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5); }
    @Override double distance(BlockPos a, BlockPos b) { return a.distSqr(b); }

    @Override boolean outside(BoryaEntity who, ServerLevel world) { return Surface.outside(world, feet(who)); }
    @Override boolean under(ServerLevel world, BlockPos pos) { return Where.underGround(world, pos); }
    @Override BlockPos cavePoint(BoryaEntity who, ServerLevel world, OwnMine sh, BlockPos pos, boolean start) {
        return Outing.far2(world, who, sh, pos, steppedTo2, start);
    }
    @Override Outing explore(BlockPos pos, int tick) { return new Outing(pos, tick); }
    @Override BlockPos window(Outing outing) { return outing.window; }
    @Override List<BlockPos> trail(Outing outing) { return outing.path; }
    @Override void mark(OwnMine mine, BlockPos pos) { mine.crumbs(pos); }
    @Override Route route(ServerLevel world, BoryaEntity who, OwnMine mine, BlockPos lower, int direction, int bottom) {
        return new Route(world, who, mine, lower, direction, bottom);
    }
    @Override List<BlockPos> routePath(Route route) { return route.path(); }
    @Override void addStep(OwnMine mine, BlockPos pos) { mine.add(pos); }
    @Override BlockPos lower(OwnMine mine) { return mine.lower(); }

    @Override BlockPos above(BlockPos pos, int amount) { return pos.above(amount); }
    @Override BlockPos below(BlockPos pos) { return pos.below(); }
    @Override BlockPos target(OwnMine.WorkingFace face) { return face.toward(); }
    @Override BlockPos origin(OwnMine.WorkingFace face) { return face.offFrom(); }
    @Override BlockState state(ServerLevel world, BlockPos pos) { return world.getBlockState(pos); }
    @Override boolean solid(ServerLevel world, BlockPos pos, BlockState s) { return s.isFaceSturdy(world, pos, Direction.UP); }
    @Override boolean liquid(BlockState s) { return !s.getFluidState().isEmpty(); }
    @Override boolean empty(ServerLevel world, BlockPos pos, BlockState s) { return Route.empty(world, pos, s); }
    @Override boolean ore(BlockState s) { return Underground.ore(s) != null; }
    @Override boolean harmful(BlockState s) { return Route.harms(s); }
    @Override boolean breaks(ServerLevel world, BoryaEntity who, OwnMine sh, Placed placed, BlockPos pos, BlockState s, boolean ownFloor) {
        return Route.breaks(world, who, sh, placed, pos, s, ownFloor);
    }
    @Override boolean place(BoryaEntity who, ServerLevel world, BlockPos pos) { return Burrow.setDown2(who, world, pos); }
    @Override boolean falling(ServerLevel world, BlockPos pos) {
        return !world.getEntitiesOfClass(FallingBlockEntity.class,
            new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 16.0, pos.getZ() + 1.0)).isEmpty();
    }
    @Override boolean fallsThrough(BlockState state) { return FallingBlock.isFree(state); }
    @Override boolean intersects(BoryaEntity who, BlockPos pos) { return who.getBoundingBox().intersects(new AABB(pos)); }
    @Override void center(BoryaEntity who, BlockPos pos) {
        who.setDeltaMovement(0.0, who.getDeltaMovement().y, 0.0);
        who.moveTo(pos.getX() + 0.5, who.getY(), pos.getZ() + 0.5, who.getYRot(), who.getXRot());
    }

    @Override BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }
    @Override long key(BlockPos pos) { return pos.asLong(); }
    @Override boolean loaded(ServerLevel world, BlockPos pos) { return world.hasChunkAt(pos); }
    @Override boolean canCheck(ServerLevel world, BlockPos pos) { return world.isLoaded(pos); }
    @Override boolean wet(ServerLevel world, BlockPos pos) { return Terrain.wet(world, pos); }
    @Override boolean clear(ServerLevel world, BlockPos pos) { return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty(); }
    @Override Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
    @Override BlockPos neighbor(BlockPos from, Direction side, int dy) { return from.relative(side).above(dy); }
    @Override void foundOn(OwnMine mine, BlockPos pos) { mine.foundOn(pos); }

    @Override boolean aliveIn(ServerLevel world, Mob mob) { return mob.isAlive() && mob.level() == world; }
    @Override double mobDistanceSquared(BoryaEntity who, Mob mob) { return mob.distanceToSqr(who); }
    @Override boolean behindWall(BoryaEntity who, Mob mob) { return AngryInMine.behindWall(who, mob); }
    @Override Mob many(BoryaEntity who, ServerLevel world) { return AngryInMine.manyAngry(who, world); }
    @Override boolean seal(BoryaEntity who, ServerLevel world, Mob mob) { return AngryInMine.filledIn(who, world, mob); }
    @Override BlockPos escape(BoryaEntity who, ServerLevel world, Mob mob) { return AngryInMine.whereToRun(who, world, mob, true); }
    @Override BlockPos threatPosition(Mob mob) { return ErrandWorld.block(mob); }
    @Override void markThreat(OwnMine mine, BlockPos pos) { mine.dangerous(pos); }
    @Override void rememberThreat(OwnMine mine, BlockPos pos, long now) { mine.droveAway(pos, java.util.Collections.emptyList(), now); }
    @Override double range(BoryaEntity who, Mob mob) { return mob.distanceTo(who); }
    @Override Mob sound(BoryaEntity who) { return who.enemy().heard(who); }
    @Override void noticed(BoryaEntity who, Mob mob) { who.enemy().lookedAround2(mob); }
    @Override UUID id(Mob mob) { return mob.getUUID(); }
    @Override Vec3 eyes(Mob mob) { return mob.getEyePosition(); }

    @Override void release(BoryaEntity who, Vec3 look) { Gaze.release2(who, look); }
    @Override void flinch(BoryaEntity who, Vec3 look, int ticks) { who.eyes().flinch(look, ticks); }
    @Override void lookAround(BoryaEntity who, Vec3 look, int ticks) { who.eyes().lookedAround2(look, ticks); }
    @Override Vec3 glance(BoryaEntity who, Vec3 look) {
        Vec3 target = Gaze.inBoundPupil(who, look);
        who.eyes().look(target);
        return target;
    }

    @Override boolean protectPick(BoryaEntity who, BlockState state) { return Pickaxe.masterNNotTake(who, state); }
    @Override void equip(BoryaEntity who, BlockState state) { who.toolFor(state); }
    @Override ItemStack held(BoryaEntity who) { return who.getMainHandItem(); }
    @Override boolean suitable(ItemStack stack, BlockState s) { return stack.isCorrectToolForDrops(s); }
    @Override boolean wears(ItemStack stack) { return stack.isDamageableItem(); }
    @Override void wear(BoryaEntity who, ItemStack stack) { GameCompat.wearMainHand(stack, who); }
    @Override Map<Item, Integer> inventory(BoryaEntity who) { return Pickaxe.oreByHim(who); }
    @Override boolean harvest(ServerLevel world, BoryaEntity who, BlockPos pos, BlockState s, boolean drops) {
        return Pickaxe.harvest(world, who, pos, s, drops);
    }
    @Override double random(BoryaEntity who) { return who.getRandom().nextDouble(); }
    @Override void bonus(ServerLevel world3, BoryaEntity who, BlockPos b, BlockState s) {
        Vec3 middle = Vec3.atCenterOf(b);
        for (ItemStack thing2 : Block.getDrops(s, world3, b, null, who, ItemStack.EMPTY)) {
            Block.popResource(world3, b, thing2);
        }
        world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, middle.x, middle.y, middle.z, 14, 0.45, 0.45, 0.45, 0.0);
    }
    @Override void collect(BoryaEntity who, BlockPos pos) { who.underBack(pos); }
    @Override void gained(BoryaEntity who, Item item, int count) { who.pickaxe().mines(item, count); }
    @Override Underground.Ore kind(BlockState state) { return Underground.ore(state); }
    @Override float hardness(ServerLevel world, BlockPos pos, BlockState state) { return state.getDestroySpeed(world, pos); }
    @Override boolean building(BlockState state) { return blockForBuilding(state); }
    @Override double strike(BoryaEntity who, ServerLevel world3, BlockPos where, BlockState s, boolean swing) {
        Vec3 middle = Vec3.atCenterOf(where);
        Gaze.eye3(who, middle);
        who.digDoes();
        if (swing) {
            who.swing(InteractionHand.MAIN_HAND);
            SoundType sound = s.getSoundType();
            world3.playSound(null, where, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            world3.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), middle.x, middle.y, middle.z, 6, 0.3, 0.3, 0.3, 0.02);
        }

        return Breaking.ticksHowOnPrepGround(world3, where, s, who);
    }
    @Override void cracks(BoryaEntity who, ServerLevel world, BlockPos pos, int stage) {
        world.destroyBlockProgress(who.getId(), pos, stage);
    }

    @Override Vec3 position(BoryaEntity who) { return who.position(); }
    @Override double moved(BoryaEntity who, Vec3 from) { return position(who).distanceTo(from); }
    @Override BlockPos startOf(Pickaxe tool) { return tool.selfOffFrom; }
    @Override void setStart(Pickaxe tool, BlockPos pos) { tool.selfOffFrom = pos; }
    @Override void rejectVein(Pickaxe tool, ServerLevel world, String reason) { tool.throwName2(world, reason); }
    @Override List<BlockPos> wall(OwnMine.DroveOff danger) { return danger.wall(); }
    @Override int corridor(OwnMine.Storey level, BlockPos pos) { return level.corridorWhere(pos); }
    @Override int manhattan(BlockPos a, BlockPos b) { return a.distManhattan(b); }
    @Override boolean nearDanger(BlockPos pos, OwnMine.DroveOff danger) { return pos.closerThan(danger.angry(), 8.0); }

    @Override Player player(ServerLevel world, UUID owner) { return world.getPlayerByUUID(owner); }
    @Override boolean present(Player player) { return player.isAlive() && !player.isSpectator(); }
    @Override double playerRange(BoryaEntity who, Player player) { return player.distanceTo(who); }
    @Override double playerMoved(Player player, Vec3 previous) { return playerPosition(player).distanceTo(previous); }
    @Override BlockPos playerFeet(Player player) { return ErrandWorld.block(player); }
    @Override Vec3 playerPosition(Player player) { return player.position(); }
    @Override void answer(BoryaEntity who, Player player, boolean arrived) {
        who.answer2(arrived ? Lines.SELF_IN_MINE_YOU_ARRIVED_HE : Lines.SELF_IN_MINE_I_WITH_BY_YOU, player);
    }
    @Override Set<BlockPos> holes(BoryaEntity who) { return who.pickaxe().floorKnockedOut; }
    @Override BlockPos standing(ServerLevel world, BoryaEntity who) { return Pickaxe.whereStands(world, who); }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override Vec3 eye(BoryaEntity who) { return who.getEyePosition(); }
    @Override Vec3 eyeAt(BoryaEntity who, BlockPos pos) { return Pickaxe.eyeIn(who, pos); }
    @Override double reach(BlockPos pos, Vec3 eye) { return new AABB(pos).distanceToSqr(eye); }
    @Override Iterable<BlockPos> aroundHole(BlockPos p) {
        return BlockPos.betweenClosed(p.offset(-4, -3, -4), p.offset(4, 4, 4));
    }

    @Override boolean air(ServerLevel world, BlockPos p) {
        return world.getBlockState(p).isAir() && world.getFluidState(p).isEmpty();
    }
    @Override int blockLight(ServerLevel world, BlockPos p) { return world.getBrightness(LightLayer.BLOCK, p); }
    @Override int skyLight(ServerLevel world, BlockPos p) { return world.getBrightness(LightLayer.SKY, p); }
    @Override boolean planned(OwnMine mine, BlockPos p) { return mine.storeyPlanned(p); }
    @Override boolean owned(OwnMine mine, BlockPos p) { return mine.own2(p); }
    @Override boolean reserved(OwnMine mine, BlockPos p) { return mine.notDig().contains(p); }
    @Override boolean floorBlock(OwnMine mine, BlockPos p) { return mine.floor2(p); }
    @Override boolean loose(BlockState state) { return state.getBlock() instanceof FallingBlock; }
    @Override BlockState torch(Direction side) {
        return side == null ? Blocks.TORCH.defaultBlockState()
            : Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, side.getOpposite());
    }
    @Override boolean supported(ServerLevel world, BlockPos p, BlockState torch) { return torch.canSurvive(world, p); }
    @Override boolean putTorch(ServerLevel world, BlockPos p, BlockState torch) { return world.setBlock(p, torch, 3); }
    @Override void lit(BoryaEntity who, ServerLevel world3, BlockPos torchWhere, BlockState torch) {
        world3.playSound(null, torchWhere, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
        who.swing(InteractionHand.MAIN_HAND);
    }
}
