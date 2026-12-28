package net.donila.friend.task;

import net.donila.friend.platform.Platform;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.home.Placed;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class Pickaxe extends MineProspector<ServerLevel, BlockPos, Player, Vec3, BlockState, Item, MutableBlockPos> {
    private static final OreSafety<ServerLevel, BlockPos, Player, Vec3, BlockState, Direction> SAFETY = new OreSafety<ServerLevel, BlockPos, Player, Vec3, BlockState, Direction>() {
        BlockPos freeze(BlockPos p) { return p.immutable(); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        String label(BlockPos p) { return p.toShortString(); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos below(BlockPos p, int dy) { return p.below(dy); }
        BlockPos above(BlockPos p, int dy) { return p.above(dy); }
        Direction[] directions() { return Direction.values(); }
        BlockPos offset(BlockPos p, Direction d) { return p.relative(d); }
        BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
        Vec3 eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
        Vec3 center(BlockPos p) { return ErrandWorld.center(p); }
        Vec3 eyeIn(BoryaEntity who, BlockPos p) { return Pickaxe.eyeIn(who, p); }
        Vec3 vec(double x, double y, double z) { return new Vec3(x, y, z); }
        Vec3 normal(Direction d) { return new Vec3(d.getStepX(), d.getStepY(), d.getStepZ()); }
        boolean vertical(Direction d) { return d.getAxis() == Direction.Axis.Y; }
        boolean alongZ(Direction d) { return d.getAxis() == Direction.Axis.Z; }
        Vec3 shift(Vec3 origin, Vec3 axis, double amount) { return origin.add(axis.scale(amount)); }
        double side(Vec3 eye, Vec3 point, Vec3 normal) { return eye.subtract(point).dot(normal); }
        double distance(BlockPos p, Vec3 point) { return ErrandWorld.center(p).distanceToSqr(point); }
        double squared(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
        double box(BlockPos p, Vec3 eye) { return new AABB(p).distanceToSqr(eye); }
        double ownerDistance(BlockPos p, Player player) { return ErrandWorld.center(p).distanceTo(ErrandWorld.position(player)); }
        Iterable<BlockPos> area(BlockPos p, int low, int high) { return BlockPos.betweenClosed(p.offset(-4, low, -4), p.offset(4, high, 4)); }
        BlockState state(ServerLevel w, BlockPos p) { return w.getBlockState(p); }
        boolean empty(ServerLevel w, BlockPos p) { return w.getBlockState(p).getCollisionShape(w, p).isEmpty(); }
        boolean solid(ServerLevel w, BlockPos p) { return net.minecraft.world.level.block.Block.isShapeFullBlock(w.getBlockState(p).getCollisionShape(w, p)); }
        boolean dry(ServerLevel w, BlockPos p) { return w.getFluidState(p).isEmpty(); }
        boolean water(ServerLevel w, BlockPos p) { return w.getFluidState(p).is(FluidTags.WATER); }
        boolean lava(ServerLevel w, BlockPos p) { return Pickaxe.lava(w, p); }
        double fluidHeight(ServerLevel w, BlockPos p) { return w.getFluidState(p).getHeight(w, p); }
        boolean spillsWithTop(ServerLevel w, BlockPos p) { return Pickaxe.spillsWithTop(w, p); }
        boolean sawPoint(ServerLevel w, BoryaEntity who, Vec3 eye, Vec3 point) { return Pickaxe.sawPoint(w, who, eye, point); }
        boolean supportsPlayer(ServerLevel w, BlockPos p) { return Pickaxe.supportsPlayer(w, p); }
        boolean built(ServerLevel w, BlockPos p) { return Placed.of(w).exists(p); }
        boolean floor(BoryaEntity who, BlockPos p) { return who.ownMine().floor2(p); }
        boolean natural(BlockState s) { return Terrain.natural(s); }
        float hardness(ServerLevel w, BlockState s, BlockPos p) { return s.getDestroySpeed(w, p); }
        boolean skilled(BlockState s) { return Pickaxe.alongSkill(s); }
        boolean tool(BoryaEntity who, BlockState s) { return Pickaxe.existsThan(who, s); }
        Underground.Ore kind(BlockState s) { return Underground.ore(s); }
        Set<BlockPos> vein(ServerLevel w, BlockPos p, Underground.Ore ore) { return Underground.oreVein(w, p, ore); }
        Set<BlockPos> cells(Pickaxe.Vein vein) { return vein.block2; }
        Heat heat(ServerLevel w) { return Heat.of(w); }
        int danger(Heat heat, BlockPos p) { return heat.body(p); }
        int height(BoryaEntity who) { return (int)Math.ceil(who.getBbHeight()); }
        boolean stand(ServerLevel w, BoryaEntity who, BlockPos p) { return Terrain.standable(w, p, who.getBbHeight()); }
        BlockPos hit(ServerLevel w, BoryaEntity who, Vec3 eye, Vec3 point) {
            BlockHitResult ray = w.clip(new ClipContext(eye, point, Block.COLLIDER, Fluid.NONE, who));
            return ray.getType() == Type.MISS ? null : ray.getBlockPos();
        }
    };

    private static final MineTools<ServerLevel,BlockPos,Player,BlockState,Item,ItemStack> TOOLS = new MineTools<ServerLevel,BlockPos,Player,BlockState,Item,ItemStack>() {
        ItemStack main(BoryaEntity who) { return who.getMainHandItem(); }
        int size(BoryaEntity who) { return who.bag().getContainerSize(); }
        ItemStack stack(BoryaEntity who, int i) { return who.bag().getItem(i); }
        Item item(ItemStack stack) { return stack.getItem(); }
        int count(ItemStack stack) { return stack.getCount(); }
        boolean is(ItemStack stack, Item item) { return stack.is(item); }
        boolean pick(ItemStack toward) { return toward.getItem() instanceof PickaxeItem; }
        boolean hidden(ItemStack stack) { return FormerOwnerPickaxe.hid(stack); }
        boolean durable(ItemStack stack) { return BoryaSack.alongStrength(stack); }
        boolean suitable(ItemStack stack, BlockState s) { return stack.isCorrectToolForDrops(s); }
        boolean master(ItemStack stack) { return FormerOwnerPickaxe.she(stack); }
        ItemStack former() { return FormerOwnerPickaxe.newName(); }
        ItemStack empty() { return ItemStack.EMPTY; }
        ItemStack wood() { return new ItemStack(Items.WOODEN_PICKAXE); }
        ItemStack stone() { return new ItemStack(Items.STONE_PICKAXE); }
        ItemStack iron() { return new ItemStack(Items.IRON_PICKAXE); }
        ItemStack diamond() { return new ItemStack(Items.DIAMOND_PICKAXE); }
        ItemStack netherite() { return new ItemStack(Items.NETHERITE_PICKAXE); }
        boolean ore(BlockState s) { return Underground.ore(s) != null; }
        boolean drop(ItemStack stack) { return Underground.ore2(stack); }
        boolean exists(ItemStack stack) { return !stack.isEmpty(); }
        boolean controls(BoryaEntity who, Player player) { return who.allowsControl(player); }
        MineProspector<ServerLevel,BlockPos,Player,?,?,?,?> memory(BoryaEntity who) { return who.pickaxe(); }
        void teach(ServerLevel world, BoryaEntity who, Player player, BlockPos pos, BlockState state) { who.pickaxe().youMines(world, who, player, pos, state); }
        boolean inMine(ServerLevel w, BoryaEntity who) { return Where.inMine(w, who.blockPosition()); }
        boolean playerMining(ServerLevel w, Player owner) { return Where.inMine(w, owner.blockPosition()); }
        double distance(BoryaEntity who, Player owner) { return who.distanceTo(owner); }
    };

    boolean isPick(Item what) { return what instanceof PickaxeItem; }
    Player findOwner(BoryaEntity who, java.util.UUID id) { return who.level().getPlayerByUUID(id); }
    boolean available(Player player) { return player.isAlive() && !player.isSpectator(); }
    double ownerDistance(BoryaEntity who, Player player) { return who.distanceTo(player); }
    ServerLevel current(BoryaEntity who) { return MinePort.server(who); }
    Iterable<BlockPos> placed(ServerLevel level, BlockPos origin, int radius, long since) { return Placed.of(level).fresh(origin, radius, since); }
    boolean bed(BlockState state) { return state.getBlock() instanceof BedBlock; }
    BlockPos headboard(BlockPos pos, BlockState state) { return AfterSleep.headboard(pos, state); }
    void lesson(Player player) { LearnsToDig.sentOffWindow(player); }
    Item offhand(BoryaEntity who) { return who.getOffhandItem().getItem(); }
    boolean showing(BoryaEntity who) { return show3(who.getOffhandItem()); }
    boolean displayed(BoryaEntity who, Item item) { return who.getOffhandItem().is(item); }
    void clearDisplay(BoryaEntity who) {
        who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
    }

    long pack(BlockPos pos) { return pos.asLong(); }
    BlockPos unpack(long key) { return BlockPos.of(key); }
    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    BlockPos freeze(BlockPos p) { return p.immutable(); }
    double squared(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
    String label(BlockPos p) { return p.toShortString(); }
    long time(ServerLevel level) { return level.getGameTime(); }
    BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
    Player player(ServerLevel level, BoryaEntity who, double range) { return you(level, who, range); }
    boolean together(ServerLevel level, BoryaEntity who, Player player) { return inPlace(level, who, player); }
    boolean underground(ServerLevel level, BoryaEntity who) { return Cramped.underGround(level, ErrandWorld.block(who)); }
    Vec3 eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
    BlockPos point(Vec3 eye) { return BlockPos.containing(eye); }
    double distance(BlockPos p, Vec3 point) { return ErrandWorld.center(p).distanceToSqr(point); }
    double playerDistance(BlockPos p, Player player) { return ErrandWorld.center(p).distanceTo(ErrandWorld.position(player)); }
    double away(BlockPos p, BoryaEntity who) { return ErrandWorld.distanceHome(who, p); }
    MutableBlockPos cursor() { return new MutableBlockPos(); }
    void set(MutableBlockPos cursor, int x, int y, int z) { cursor.set(x, y, z); }
    BlockState state(ServerLevel level, BlockPos pos) { return level.getBlockState(pos); }
    boolean loaded(ServerLevel level, BlockPos pos) { return level.isLoaded(pos); }
    Underground.Ore kind(BlockState state) { return Underground.ore(state); }
    boolean skilled(BlockState state) { return alongSkill(state); }
    boolean canMine(BoryaEntity who, BlockState state) { return existsThan(who, state); }
    boolean visible(ServerLevel level, BoryaEntity who, BlockPos p) { return Underground.saw2(level, who, p); }
    boolean shownLava(ServerLevel level, BoryaEntity who, BlockPos p, Decision decision) { return who.underGround().lavaShow(level, who, p, decision); }
    boolean playerMining(BoryaEntity who, BlockPos p) { return who.underGround().youBreaksOreVein(p); }
    boolean playerOn(ServerLevel level, BlockPos p) { return supportsPlayer(level, p); }
    boolean built(ServerLevel level, BlockPos p) { return Placed.of(level).exists(p); }
    boolean oreAt(ServerLevel level, BlockPos p, Underground.Ore ore) { return oreWhether(level, p, ore); }
    boolean open(ServerLevel level, BlockPos p) { return opens(level, p); }
    boolean hot(ServerLevel level, BoryaEntity who, BlockPos p) { return lavaBy(level, who, p) != null; }
    boolean wet(ServerLevel level, BlockPos p) { return waterBy(level, p); }
    Set<BlockPos> vein(ServerLevel level, BlockPos p, Underground.Ore ore) { return Underground.oreVein(level, p, ore); }
    Vein vein(Set<BlockPos> points, Underground.Ore ore, BlockState sample) { return new Vein(points, ore, sample); }
    Set<BlockPos> cells(Vein vein) { return vein.block2; }
    Decision decide(ServerLevel level, BoryaEntity who, BlockPos p) { return decisionOreVein(level, who, p); }
    int carried(BoryaEntity who, Item item) { return howManyByHim(who, item); }
    String key(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    String key(Underground.Ore ore) { return ore.savedName; }
    Underground.Ore readOre(String key) { return Underground.Ore.fromSavedName(key); }
    Item readItem(String key) { ResourceLocation id = ResourceLocation.tryParse(key); return id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : null; }

    static Player you(ServerLevel world3, BoryaEntity who, double nearest) {
        return who.nearbyOwner(nearest);
    }

    static boolean inPlace(ServerLevel world3, BoryaEntity who, Player you) {
        return TOOLS.inPlace(world3, who, you);
    }

    public static void underKey() {
        Platform.get().events().blockBroken((world3, you, where, what, block) -> {
            if (!(world3 instanceof ServerLevel) || you.isSpectator()) return;
            ServerLevel server = (ServerLevel)world3;
            TOOLS.mined(server, you, where, what, oreAny(what),
                server.getEntitiesOfClass(BoryaEntity.class, you.getBoundingBox().inflate(24.0)));
        });
    }

    static boolean oreAny(BlockState s) {
        return s.is(BlockTags.COAL_ORES)
            || s.is(BlockTags.IRON_ORES)
            || s.is(BlockTags.COPPER_ORES)
            || s.is(BlockTags.GOLD_ORES)
            || s.is(BlockTags.REDSTONE_ORES)
            || s.is(BlockTags.LAPIS_ORES)
            || s.is(BlockTags.DIAMOND_ORES)
            || s.is(BlockTags.EMERALD_ORES);
    }

    static int howManyByHim(BoryaEntity who, Item what) {
        return TOOLS.howManyByHim(who, what);
    }

    static boolean masterNNotTake(BoryaEntity who, BlockState s) {
        return TOOLS.masterNNotTake(who, s);
    }

    static ItemStack reference() {
        return TOOLS.reference();
    }

    static boolean alongSkill(BlockState s) {
        return TOOLS.alongSkill(s);
    }

    static boolean existsThan(BoryaEntity who, BlockState s) {
        return TOOLS.existsThan(who, s);
    }

    static String whichNeed(BlockState s) {
        return TOOLS.whichNeed(s);
    }

    static boolean wasWould(BoryaEntity who, BlockState s) {
        return TOOLS.wasWould(who, s);
    }

    static Pickaxe.Decision inPlaceShow(ServerLevel world3, BoryaEntity who, Player you, BlockPos b) {
        return SAFETY.inPlaceShow(world3, who, you, b);
    }

    static Pickaxe.Decision decisionOreVein(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.decisionOreVein(world3, who, b);
    }

    static Boolean lavaBy(ServerLevel world3, BoryaEntity who, BlockPos ore) {
        return SAFETY.lavaBy(world3, who, ore);
    }

    static List<BlockPos> dangerCell(ServerLevel world3, BlockPos ore) {
        return SAFETY.dangerCell(world3, ore);
    }

    static boolean lava(ServerLevel world3, BlockPos toward) {
        return world3.getFluidState(toward).is(FluidTags.LAVA);
    }

    static boolean lavaUnder(ServerLevel world3, BlockPos ore) {
        return SAFETY.lavaUnder(world3, ore);
    }

    static boolean oreVeinAboveLava(ServerLevel world3, BlockPos b) {
        return SAFETY.oreVeinAboveLava(world3, b);
    }

    private static boolean sawPoint(ServerLevel world3, BoryaEntity who, Vec3 eye2, Vec3 point) {
        BlockHitResult ray = world3.clip(new ClipContext(eye2, point, Block.COLLIDER, Fluid.ANY, who));
        return ray.getType() != Type.MISS && world3.getFluidState(ray.getBlockPos()).is(FluidTags.LAVA);
    }

    static boolean waterBy(ServerLevel world3, BlockPos ore) {
        return SAFETY.waterBy(world3, ore);
    }

    static boolean spillsWithTop(ServerLevel world3, BlockPos ore) {
        return world3.getBlockState(ore.above()).getBlock() instanceof FallingBlock;
    }

    static boolean oreWhether(ServerLevel world3, BlockPos b, Underground.Ore which) {
        return Underground.ore(world3.getBlockState(b)) == which;
    }

    static boolean opens(ServerLevel world3, BlockPos b) {
        return SAFETY.opens(world3, b);
    }

    static boolean mayUnderSelf(ServerLevel world3, BlockPos ore) {
        return SAFETY.mayUnderSelf(world3, ore);
    }

    // Vanilla can emit drops before it knows whether the block change succeeded.
    static boolean harvest(ServerLevel level, BoryaEntity who, BlockPos pos, BlockState expected, boolean drops) {
        if (supportsPlayer(level, pos) || level.getBlockState(pos) != expected) return false;
        var entity = level.getBlockEntity(pos);
        if (!level.destroyBlock(pos, false, who)) return false;
        if (drops) net.minecraft.world.level.block.Block.dropResources(expected, level, pos, entity, who, ItemStack.EMPTY);
        return true;
    }

    static boolean supportsPlayer(ServerLevel level, BlockPos block) {
        for (Player player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            AABB body = player.getBoundingBox();
            if (body.maxX > block.getX() && body.minX < block.getX() + 1
                && body.maxZ > block.getZ() && body.minZ < block.getZ() + 1
                && body.minY > block.getY() && body.minY - 0.6 < block.getY() + 1) return true;
        }
        return false;
    }

    static boolean willReachFor(ServerLevel world3, BoryaEntity who, Vec3 eye2, BlockPos b) {
        return SAFETY.willReachFor(world3, who, eye2, b);
    }

    static boolean willReachFor(ServerLevel world3, BoryaEntity who, Vec3 eye2, BlockPos b, double hand) {
        return SAFETY.willReachFor(world3, who, eye2, b, hand);
    }

    static BlockPos whereStands(ServerLevel world3, BoryaEntity who) {
        BlockPos ya = who.blockPosition();
        if (who.onGround() && !Terrain.standable(world3, ya, who.getBbHeight())) {
            AABB box = who.getBoundingBox();
            BlockPos best = null;
            double nearest = Double.MAX_VALUE;

            for (int x = Mth.floor(box.minX + 0.001); x <= Mth.floor(box.maxX - 0.001); x++) {
                for (int z = Mth.floor(box.minZ + 0.001); z <= Mth.floor(box.maxZ - 0.001); z++) {
                    BlockPos cell = new BlockPos(x, ya.getY(), z);
                    if (Terrain.standable(world3, cell, who.getBbHeight())) {
                        double far = who.distanceToSqr(x + 0.5, who.getY(), z + 0.5);
                        if (far < nearest) {
                            nearest = far;
                            best = cell;
                        }
                    }
                }
            }

            return best != null ? best : ya;
        } else {
            return ya;
        }
    }

    static Vec3 eyeIn(BoryaEntity who, BlockPos feet) {
        return Vec3.atBottomCenterOf(feet).add(0.0, who.getEyeHeight(), 0.0);
    }

    static BlockPos whereGettingUp(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whereGettingUp(world3, who, b);
    }

    static boolean placeLava2(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.placeLava2(world3, who, b);
    }

    static boolean nearest(BoryaEntity who, BlockPos place3, BlockPos b) {
        return SAFETY.nearest(who, place3, b);
    }

    static BlockPos whereBuilding(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whereBuilding(world3, who, b);
    }

    static BlockPos interference(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.interference(world3, who, b);
    }

    static BlockPos screen(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.screen(world3, who, b);
    }

    static BlockPos whereGettingUpWithoutRay(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whereGettingUpWithoutRay(world3, who, b);
    }

    static String whySoRemained(ServerLevel world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whySoRemained(world3, who, b);
    }

    static int[] remainedOpens(ServerLevel world3, BoryaEntity who, Pickaxe.Vein oreVein) {
        return SAFETY.remainedOpens(world3, who, oreVein);
    }

    static Map<Item, Integer> oreByHim(BoryaEntity who) {
        return TOOLS.oreByHim(who);
    }

    static boolean show3(ItemStack s) {
        return Mines.show3(s);
    }

    static boolean existsMasterN(BoryaEntity who) {
        return TOOLS.existsMasterN(who);
    }

    public void save(CompoundTag tag) { writePickaxe(new CompanionTag(tag)); }

    public void load(CompoundTag tag) { readPickaxe(new CompanionTag(tag)); }

    static final class Vein {
        final Set<BlockPos> block2;
        final Underground.Ore which;
        final BlockState sample;
        int tick2;
        int withoutYouDat;
        int mines;

        Vein(Set<BlockPos> block2, Underground.Ore which, BlockState sample) {
            this.block2 = block2;
            this.which = which;
            this.sample = sample;
        }

        BlockState ore() {
            return this.sample;
        }
    }

    public enum Decision {
        WILL_GET,
        LAVA_BEHIND,
        LAVA_BY,
        SILENT;
    }

}
