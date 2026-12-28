/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.minecraft.block.Blocks;
import net.donila.friend.platform.Platform;
import net.donila.friend.shim.Boxes;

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
import net.donila.friend.task.Mines;
import net.donila.friend.task.Underground;
import net.donila.friend.task.AfterSleep;
import net.donila.friend.task.Cramped;
import net.donila.friend.task.LearnsToDig;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.registry.Registry;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;

public final class Pickaxe extends MineProspector<ServerWorld, BlockPos, PlayerEntity, Vec3d, BlockState, Item, BlockPos.Mutable> {
    private static final OreSafety<ServerWorld, BlockPos, PlayerEntity, Vec3d, BlockState, Direction> SAFETY = new OreSafety<ServerWorld, BlockPos, PlayerEntity, Vec3d, BlockState, Direction>() {
        BlockPos freeze(BlockPos p) { return p.toImmutable(); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        String label(BlockPos p) { return PositionText.format(p); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos below(BlockPos p, int dy) { return p.down(dy); }
        BlockPos above(BlockPos p, int dy) { return p.up(dy); }
        Direction[] directions() { return Direction.values(); }
        BlockPos offset(BlockPos p, Direction d) { return p.offset(d); }
        BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
        Vec3d eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
        Vec3d center(BlockPos p) { return ErrandWorld.center(p); }
        Vec3d eyeIn(BoryaEntity who, BlockPos p) { return Pickaxe.eyeIn(who, p); }
        Vec3d vec(double x, double y, double z) { return new Vec3d(x, y, z); }
        Vec3d normal(Direction d) { return new Vec3d(d.getOffsetX(), d.getOffsetY(), d.getOffsetZ()); }
        boolean vertical(Direction d) { return d.getAxis() == Direction.Axis.Y; }
        boolean alongZ(Direction d) { return d.getAxis() == Direction.Axis.Z; }
        Vec3d shift(Vec3d origin, Vec3d axis, double amount) { return origin.add(axis.multiply(amount)); }
        double side(Vec3d eye, Vec3d point, Vec3d normal) { return eye.subtract(point).dotProduct(normal); }
        double distance(BlockPos p, Vec3d point) { return ErrandWorld.center(p).squaredDistanceTo(point); }
        double squared(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
        double box(BlockPos p, Vec3d eye) { return Boxes.squaredDistanceTo(new Box(p), eye); }
        double ownerDistance(BlockPos p, PlayerEntity player) { return ErrandWorld.center(p).distanceTo(ErrandWorld.position(player)); }
        Iterable<BlockPos> area(BlockPos p, int low, int high) { return BlockPos.iterate(p.add(-4, low, -4), p.add(4, high, 4)); }
        BlockState state(ServerWorld w, BlockPos p) { return w.getBlockState(p); }
        boolean empty(ServerWorld w, BlockPos p) { return w.getBlockState(p).getCollisionShape(w, p).isEmpty(); }
        boolean solid(ServerWorld w, BlockPos p) { return Block.isShapeFullCube(w.getBlockState(p).getCollisionShape(w, p)); }
        boolean dry(ServerWorld w, BlockPos p) { return w.getFluidState(p).isEmpty(); }
        boolean water(ServerWorld w, BlockPos p) { return w.getFluidState(p).isIn(FluidTags.WATER); }
        boolean lava(ServerWorld w, BlockPos p) { return Pickaxe.lava(w, p); }
        double fluidHeight(ServerWorld w, BlockPos p) { return w.getFluidState(p).getHeight(w, p); }
        boolean spillsWithTop(ServerWorld w, BlockPos p) { return Pickaxe.spillsWithTop(w, p); }
        boolean sawPoint(ServerWorld w, BoryaEntity who, Vec3d eye, Vec3d point) { return Pickaxe.sawPoint(w, who, eye, point); }
        boolean supportsPlayer(ServerWorld w, BlockPos p) { return Pickaxe.supportsPlayer(w, p); }
        boolean built(ServerWorld w, BlockPos p) { return Placed.of(w).exists(p); }
        boolean floor(BoryaEntity who, BlockPos p) { return who.ownMine().floor2(p); }
        boolean natural(BlockState s) { return Terrain.natural(s); }
        float hardness(ServerWorld w, BlockState s, BlockPos p) { return s.getHardness(w, p); }
        boolean skilled(BlockState s) { return Pickaxe.alongSkill(s); }
        boolean tool(BoryaEntity who, BlockState s) { return Pickaxe.existsThan(who, s); }
        Underground.Ore kind(BlockState s) { return Underground.ore(s); }
        Set<BlockPos> vein(ServerWorld w, BlockPos p, Underground.Ore ore) { return Underground.oreVein(w, p, ore); }
        Set<BlockPos> cells(Pickaxe.Vein vein) { return vein.block2; }
        Heat heat(ServerWorld w) { return Heat.of(w); }
        int danger(Heat heat, BlockPos p) { return heat.body(p); }
        int height(BoryaEntity who) { return (int)Math.ceil(who.getHeight()); }
        boolean stand(ServerWorld w, BoryaEntity who, BlockPos p) { return Terrain.standable(w, p, who.getHeight()); }
        BlockPos hit(ServerWorld w, BoryaEntity who, Vec3d eye, Vec3d point) {
            BlockHitResult ray = w.raycast(new RaycastContext(eye, point, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who));
            return ray.getType() == HitResult.Type.MISS ? null : ray.getBlockPos();
        }
    };

    private static final MineTools<ServerWorld,BlockPos,PlayerEntity,BlockState,Item,ItemStack> TOOLS = new MineTools<ServerWorld,BlockPos,PlayerEntity,BlockState,Item,ItemStack>() {
        ItemStack main(BoryaEntity who) { return who.getMainHandStack(); }
        int size(BoryaEntity who) { return who.bag().size(); }
        ItemStack stack(BoryaEntity who, int i) { return who.bag().getStack(i); }
        Item item(ItemStack stack) { return stack.getItem(); }
        int count(ItemStack stack) { return stack.getCount(); }
        boolean is(ItemStack stack, Item item) { return stack.getItem() == item; }
        boolean pick(ItemStack toward) { return toward.getItem() instanceof PickaxeItem; }
        boolean hidden(ItemStack stack) { return FormerOwnerPickaxe.hid(stack); }
        boolean durable(ItemStack stack) { return BoryaSack.alongStrength(stack); }
        boolean suitable(ItemStack stack, BlockState s) { return stack.isSuitableFor(s); }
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
        boolean controls(BoryaEntity who, PlayerEntity player) { return who.allowsControl(player); }
        MineProspector<ServerWorld,BlockPos,PlayerEntity,?,?,?,?> memory(BoryaEntity who) { return who.pickaxe(); }
        void teach(ServerWorld world, BoryaEntity who, PlayerEntity player, BlockPos pos, BlockState state) { who.pickaxe().youMines(world, who, player, pos, state); }
        boolean inMine(ServerWorld w, BoryaEntity who) { return Where.inMine(w, who.getBlockPos()); }
        boolean playerMining(ServerWorld w, PlayerEntity owner) { return Where.inMine(w, owner.getBlockPos()); }
        double distance(BoryaEntity who, PlayerEntity owner) { return who.distanceTo(owner); }
    };

    boolean isPick(Item what) { return what instanceof PickaxeItem; }
    PlayerEntity findOwner(BoryaEntity who, java.util.UUID id) { return who.getEntityWorld().getPlayerByUuid(id); }
    boolean available(PlayerEntity player) { return player.isAlive() && !player.isSpectator(); }
    double ownerDistance(BoryaEntity who, PlayerEntity player) { return who.distanceTo(player); }
    ServerWorld current(BoryaEntity who) { return MinePort.server(who); }
    Iterable<BlockPos> placed(ServerWorld level, BlockPos origin, int radius, long since) { return Placed.of(level).fresh(origin, radius, since); }
    boolean bed(BlockState state) { return state.getBlock() instanceof BedBlock; }
    BlockPos headboard(BlockPos pos, BlockState state) { return AfterSleep.headboard(pos, state); }
    void lesson(PlayerEntity player) { LearnsToDig.sentOffWindow(player); }
    Item offhand(BoryaEntity who) { return who.getOffHandStack().getItem(); }
    boolean showing(BoryaEntity who) { return show3(who.getOffHandStack()); }
    boolean displayed(BoryaEntity who, Item item) { return who.getOffHandStack().getItem() == item; }
    void clearDisplay(BoryaEntity who) {
        who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085F);
    }

    long pack(BlockPos pos) { return pos.asLong(); }
    BlockPos unpack(long key) { return BlockPos.fromLong(key); }
    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    BlockPos freeze(BlockPos p) { return p.toImmutable(); }
    double squared(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
    String label(BlockPos p) { return PositionText.format(p); }
    long time(ServerWorld level) { return level.getTime(); }
    BlockPos here(BoryaEntity who) { return ErrandWorld.block(who); }
    PlayerEntity player(ServerWorld level, BoryaEntity who, double range) { return you(level, who, range); }
    boolean together(ServerWorld level, BoryaEntity who, PlayerEntity player) { return inPlace(level, who, player); }
    boolean underground(ServerWorld level, BoryaEntity who) { return Cramped.underGround(level, ErrandWorld.block(who)); }
    Vec3d eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
    BlockPos point(Vec3d eye) { return new BlockPos(eye); }
    double distance(BlockPos p, Vec3d point) { return ErrandWorld.center(p).squaredDistanceTo(point); }
    double playerDistance(BlockPos p, PlayerEntity player) { return ErrandWorld.center(p).distanceTo(ErrandWorld.position(player)); }
    double away(BlockPos p, BoryaEntity who) { return ErrandWorld.distanceHome(who, p); }
    BlockPos.Mutable cursor() { return new BlockPos.Mutable(); }
    void set(BlockPos.Mutable cursor, int x, int y, int z) { cursor.set(x, y, z); }
    BlockState state(ServerWorld level, BlockPos pos) { return level.getBlockState(pos); }
    boolean loaded(ServerWorld level, BlockPos pos) { return level.isChunkLoaded(pos); }
    Underground.Ore kind(BlockState state) { return Underground.ore(state); }
    boolean skilled(BlockState state) { return alongSkill(state); }
    boolean canMine(BoryaEntity who, BlockState state) { return existsThan(who, state); }
    boolean visible(ServerWorld level, BoryaEntity who, BlockPos p) { return Underground.saw2(level, who, p); }
    boolean shownLava(ServerWorld level, BoryaEntity who, BlockPos p, Decision decision) { return who.underGround().lavaShow(level, who, p, decision); }
    boolean playerMining(BoryaEntity who, BlockPos p) { return who.underGround().youBreaksOreVein(p); }
    boolean playerOn(ServerWorld level, BlockPos p) { return supportsPlayer(level, p); }
    boolean built(ServerWorld level, BlockPos p) { return Placed.of(level).exists(p); }
    boolean oreAt(ServerWorld level, BlockPos p, Underground.Ore ore) { return oreWhether(level, p, ore); }
    boolean open(ServerWorld level, BlockPos p) { return opens(level, p); }
    boolean hot(ServerWorld level, BoryaEntity who, BlockPos p) { return lavaBy(level, who, p) != null; }
    boolean wet(ServerWorld level, BlockPos p) { return waterBy(level, p); }
    Set<BlockPos> vein(ServerWorld level, BlockPos p, Underground.Ore ore) { return Underground.oreVein(level, p, ore); }
    Vein vein(Set<BlockPos> points, Underground.Ore ore, BlockState sample) { return new Vein(points, ore, sample); }
    Set<BlockPos> cells(Vein vein) { return vein.block2; }
    Decision decide(ServerWorld level, BoryaEntity who, BlockPos p) { return decisionOreVein(level, who, p); }
    int carried(BoryaEntity who, Item item) { return howManyByHim(who, item); }
    String key(Item item) { return Registry.ITEM.getId(item).toString(); }
    String key(Underground.Ore ore) { return ore.name(); }
    Underground.Ore readOre(String key) { return Underground.Ore.valueOf(key); }
    Item readItem(String key) { Identifier id = Identifier.tryParse(key); return id != null && Registry.ITEM.getIds().contains(id) ? Registry.ITEM.get(id) : null; }

    static PlayerEntity you(ServerWorld world3, BoryaEntity who, double nearest) {
        return who.nearbyOwner(nearest);
    }

    static boolean inPlace(ServerWorld world3, BoryaEntity who, PlayerEntity you) {
        return TOOLS.inPlace(world3, who, you);
    }

    public static void underKey() {
        Platform.get().events().blockBroken((world3, you, where, what, block) -> {
            if (!(world3 instanceof ServerWorld) || you.isSpectator()) return;
            ServerWorld server = (ServerWorld)world3;
            TOOLS.mined(server, you, where, what, oreAny(what),
                server.getNonSpectatingEntities(BoryaEntity.class, you.getBoundingBox().expand(24.0)));
        });
    }

    static boolean oreAny(BlockState s) {
        return s.getBlock() == Blocks.COAL_ORE || s.getBlock() == Blocks.IRON_ORE || s.getBlock() == Blocks.GOLD_ORE || s.getBlock() == Blocks.REDSTONE_ORE || s.getBlock() == Blocks.LAPIS_ORE || s.getBlock() == Blocks.DIAMOND_ORE || s.getBlock() == Blocks.EMERALD_ORE;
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

    static Decision inPlaceShow(ServerWorld world3, BoryaEntity who, PlayerEntity you, BlockPos b) {
        return SAFETY.inPlaceShow(world3, who, you, b);
    }

    static Decision decisionOreVein(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.decisionOreVein(world3, who, b);
    }

    static Boolean lavaBy(ServerWorld world3, BoryaEntity who, BlockPos ore) {
        return SAFETY.lavaBy(world3, who, ore);
    }

    static List<BlockPos> dangerCell(ServerWorld world3, BlockPos ore) {
        return SAFETY.dangerCell(world3, ore);
    }

    static boolean lava(ServerWorld world3, BlockPos toward) {
        return world3.getFluidState(toward).isIn(FluidTags.LAVA);
    }

    static boolean lavaUnder(ServerWorld world3, BlockPos ore) {
        return SAFETY.lavaUnder(world3, ore);
    }

    static boolean oreVeinAboveLava(ServerWorld world3, BlockPos b) {
        return SAFETY.oreVeinAboveLava(world3, b);
    }

    private static boolean sawPoint(ServerWorld world3, BoryaEntity who, Vec3d eye2, Vec3d point) {
        BlockHitResult ray = world3.raycast(new RaycastContext(eye2, point, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, (Entity)who));
        return ray.getType() != HitResult.Type.MISS && world3.getFluidState(ray.getBlockPos()).isIn(FluidTags.LAVA);
    }

    static boolean waterBy(ServerWorld world3, BlockPos ore) {
        return SAFETY.waterBy(world3, ore);
    }

    static boolean spillsWithTop(ServerWorld world3, BlockPos ore) {
        return world3.getBlockState(ore.up()).getBlock() instanceof FallingBlock;
    }

    static boolean oreWhether(ServerWorld world3, BlockPos b, Underground.Ore which) {
        return Underground.ore(world3.getBlockState(b)) == which;
    }

    static boolean opens(ServerWorld world3, BlockPos b) {
        return SAFETY.opens(world3, b);
    }

    static boolean mayUnderSelf(ServerWorld world3, BlockPos ore) {
        return SAFETY.mayUnderSelf(world3, ore);
    }

    // Vanilla can emit drops before it knows whether the block change succeeded.
    static boolean harvest(ServerWorld level, BoryaEntity who, BlockPos pos, BlockState expected, boolean drops) {
        if (supportsPlayer(level, pos) || level.getBlockState(pos) != expected) return false;
        net.minecraft.block.entity.BlockEntity entity = level.getBlockEntity(pos);
        if (!level.breakBlock(pos, false, who)) return false;
        if (drops) Block.dropStacks(expected, level, pos, entity, who, ItemStack.EMPTY);
        return true;
    }

    static boolean supportsPlayer(ServerWorld level, BlockPos pos) {
        for (PlayerEntity player : level.getPlayers()) {
            if (player.isAlive() && !player.isSpectator() && underByYou(player, pos)) return true;
        }
        return false;
    }

    static boolean underByYou(PlayerEntity you, BlockPos b) {
        if (you == null) {
            return false;
        }
        Box body = you.getBoundingBox();
        Box under = new Box(body.minX, body.minY - 0.6, body.minZ, body.maxX, body.minY, body.maxZ);
        return under.intersects(new Box(b));
    }

    static boolean willReachFor(ServerWorld world3, BoryaEntity who, Vec3d eye2, BlockPos b) {
        return SAFETY.willReachFor(world3, who, eye2, b);
    }

    static boolean willReachFor(ServerWorld world3, BoryaEntity who, Vec3d eye2, BlockPos b, double hand) {
        return SAFETY.willReachFor(world3, who, eye2, b, hand);
    }

    static BlockPos whereStands(ServerWorld world3, BoryaEntity who) {
        BlockPos ya = who.getBlockPos();
        if (!who.isOnGround() || Terrain.standable((BlockView)world3, ya, who.getHeight())) {
            return ya;
        }
        Box box = who.getBoundingBox();
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (int x = MathHelper.floor((double)(box.minX + 0.001)); x <= MathHelper.floor((double)(box.maxX - 0.001)); ++x) {
            for (int z = MathHelper.floor((double)(box.minZ + 0.001)); z <= MathHelper.floor((double)(box.maxZ - 0.001)); ++z) {
                double far;
                BlockPos cell = new BlockPos(x, ya.getY(), z);
                if (!Terrain.standable((BlockView)world3, cell, who.getHeight()) || !((far = who.squaredDistanceTo((double)x + 0.5, who.getY(), (double)z + 0.5)) < nearest)) continue;
                nearest = far;
                best = cell;
            }
        }
        return best != null ? best : ya;
    }

    static Vec3d eyeIn(BoryaEntity who, BlockPos feet) {
        return Vec3d.ofBottomCenter((Vec3i)feet).add(0.0, (double)who.getStandingEyeHeight(), 0.0);
    }

    static BlockPos whereGettingUp(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whereGettingUp(world3, who, b);
    }

    static boolean placeLava2(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.placeLava2(world3, who, b);
    }

    static boolean nearest(BoryaEntity who, BlockPos place3, BlockPos b) {
        return SAFETY.nearest(who, place3, b);
    }

    static BlockPos whereBuilding(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whereBuilding(world3, who, b);
    }

    static BlockPos interference(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.interference(world3, who, b);
    }

    static BlockPos screen(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.screen(world3, who, b);
    }

    static BlockPos whereGettingUpWithoutRay(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whereGettingUpWithoutRay(world3, who, b);
    }

    static String whySoRemained(ServerWorld world3, BoryaEntity who, BlockPos b) {
        return SAFETY.whySoRemained(world3, who, b);
    }

    static int[] remainedOpens(ServerWorld world3, BoryaEntity who, Vein oreVein) {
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

    public void save(NbtCompound tag) { writePickaxe(new CompanionTag(tag)); }

    public void load(NbtCompound tag) { readPickaxe(new CompanionTag(tag)); }

    public static enum Decision {
        WILL_GET,
        LAVA_BEHIND,
        LAVA_BY,
        SILENT;

    }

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
}

