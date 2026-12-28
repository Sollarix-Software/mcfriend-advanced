/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.donila.friend.shim.Vecs;
import net.donila.friend.shim.ItemOwner;
import net.donila.friend.platform.Platform;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Blocks;
import net.donila.friend.task.Pickaxe;
import net.donila.friend.task.LooksOver;
import net.donila.friend.task.Cramped;
import net.donila.friend.task.Confidence;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.registry.Registry;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Underground extends CaveMemory<ServerWorld, BlockPos, PlayerEntity, Vec3d, BlockPos.Mutable, MobEntity, Entity, Identifier> {
    BlockPos freeze(BlockPos p) { return p.toImmutable(); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    String label(BlockPos p) { return PositionText.format(p); }
    Vec3d eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
    BlockPos point(Vec3d eye) { return new BlockPos(eye); }
    BlockPos.Mutable cursor() { return new BlockPos.Mutable(); }
    void set(BlockPos.Mutable cursor, int x, int y, int z) { cursor.set(x, y, z); }
    Underground.Ore oreAt(ServerWorld level, BlockPos p) { return ore(level.getBlockState(p)); }
    boolean visible(ServerWorld level, BoryaEntity who, BlockPos p) { return saw2(level, who, p); }
    double squared(BlockPos p, Vec3d point) { return ErrandWorld.center(p).squaredDistanceTo(point); }
    PlayerEntity player(BoryaEntity who, double range) { return who.nearbyOwner(range); }
    Pickaxe.Decision choice(ServerWorld level, BoryaEntity who, PlayerEntity player, BlockPos pos) { return Pickaxe.inPlaceShow(level, who, player, pos); }

    String relative(BoryaEntity who, BlockPos p) { return where(who, p); }
    boolean wouldMine(ServerWorld level, BoryaEntity who, BlockPos p) { return Pickaxe.wasWould(who, level.getBlockState(p)); }
    boolean mine(BoryaEntity who, BlockPos p) { return who.pickaxe().myOreVein(p); }
    boolean dim(ServerWorld level, BlockPos p) { return dark(level, p); }
    String needed(ServerWorld level, BlockPos p) { return Pickaxe.whichNeed(level.getBlockState(p)); }
    int roll(BoryaEntity who, int bound) { return who.getEntityWorld().random.nextInt(bound); }
    Display display(BlockPos pos, Topic topic, Set<String> tags, Map<String, String> words, long tick, String gaze, String voice, BoryaEntity who) {
        Identifier kind;
        switch (topic) {
            case LAVA_BY: kind = Lines.MINE_LAVA_BY; break;
            case LAVA_BEHIND: kind = Lines.MINE_LAVA_BEHIND; break;
            case NEED_PICK: kind = Lines.MINE_NOT_TAKE2; break;
            default: kind = Lines.MINE_NOTICED;
        }
        return new Display(pos, ErrandWorld.center(pos), kind, tags, words, tick, gaze, voice, ErrandWorld.position(who));
    }

    static final double FAR = 16.0;
    static final double YOU_FAR = 16.0;
    static final long KIND_TIME_N_IN = 2400L;
    static final long COAL_TIME_N_IN = 3600L;
    static final long MANY_TIME_N_IN = 2400L;
    static final double ORE_VEIN = 3.0;
    static final int FULL = 3;
    static final int LOOK_EVERY = 40;
    static final int DARK = 3;
    static final int ORE_VEIN_FAR = 8;
    static final int ORE_VEIN_BLOCK = 64;
    static final long LAVA_TIME_N_IN = 1200L;
    BlockPos markPosition(Display p) { return p.where(); }
    double moved(BoryaEntity who, Display p) { return p.fromWhere() == null ? 0.0 : ErrandWorld.position(who).distanceTo(p.fromWhere()); }
    Display relocate(Display p, BlockPos block, Map<String, String> words) {
        return new Display(block, ErrandWorld.center(block), p.kind(), p.need(), Map.copyOf(words), p.whenName(), p.gaze(), p.voice(), p.fromWhere());
    }
    boolean lavaBelow(ServerWorld level, BlockPos p) { return Pickaxe.oreVeinAboveLava(level, p); }
    void lookOre(BoryaEntity who, BlockPos p) { who.lookForNowSay(ErrandWorld.center(p), this); }
    void showOre(BoryaEntity who, BlockPos p, Underground.Ore ore) { who.pickaxe().show(who, p, ore); }
    Iterable<BlockPos> sides(BlockPos p) {
        List<BlockPos> sides = new java.util.ArrayList<>(6);
        for (Direction side : Direction.values()) sides.add(p.offset(side));
        return sides;
    }
    private final CaveLoot<ServerWorld, BlockPos, ItemEntity, PlayerEntity, Item> oreDrops = new CaveLoot<ServerWorld, BlockPos, ItemEntity, PlayerEntity, Item>() {
        long time(ServerWorld level) { return level.getTime(); }
        boolean below(ServerWorld level, BoryaEntity who) { return Cramped.underGround(level, ErrandWorld.block(who)); }
        boolean surface(ServerWorld level, PlayerEntity player) { return !Cramped.underGround(level, player.getBlockPos()) && !Where.inMine(level, player.getBlockPos()); }
        PlayerEntity owner(BoryaEntity who, double range) { return who.nearbyOwner(range); }
        UUID id(ItemEntity drop) { return drop.getUuid(); }
        boolean alive(ItemEntity drop) { return drop.isAlive(); }
        boolean lying(ItemEntity drop) { return Pickup.lying(drop); }
        boolean visible(ServerWorld level, BoryaEntity who, ItemEntity drop) { return sawThing(level, who, drop); }
        double ownerDistance(ItemEntity drop, PlayerEntity player) { return drop.distanceTo(player); }
        double squared(ItemEntity drop, BoryaEntity who) { return drop.squaredDistanceTo(who); }
        double dx(ItemEntity drop, BlockPos pos) { return drop.getX() - (pos.getX() + 0.5); }
        double dz(ItemEntity drop, BlockPos pos) { return drop.getZ() - (pos.getZ() + 0.5); }
        double dy(ItemEntity drop, BlockPos pos) { return drop.getY() - pos.getY(); }
        Iterable<ItemEntity> drops(ServerWorld level, BoryaEntity who) {
            return level.getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(16.0),
                e -> e.isAlive() && ItemOwner.of(e) == null && ore2(e.getStack()));
        }
        String key(Item item) { return Registry.ITEM.getId(item).toString(); }
        Item readItem(String key) {
            Identifier id = Identifier.tryParse(key);
            return id != null && Registry.ITEM.getIds().contains(id) ? Registry.ITEM.get(id) : null;
        }
        int handOver(BoryaEntity who, PlayerEntity player, Item item, int count) {
            ItemStack take = Toss.take(who.bag(), new ItemStack(item), Math.min(count, item.getMaxCount()));
            if (take.isEmpty()) return 0;
            int amount = take.getCount();
            Toss.toss(who, take, player.getPos());
            return amount;
        }
    };

    static final double FROM_GIVE_SEARCH = 64.0;
    double playerX(PlayerEntity you) { return you.getX(); }
    double playerZ(PlayerEntity you) { return you.getZ(); }
    double mobX(MobEntity m) { return m.getX(); }
    double mobZ(MobEntity m) { return m.getZ(); }
    void lookMob(BoryaEntity who, MobEntity m, Object whose) { who.lookForNowSay(new Vec3d(m.getX(), m.getEyeY(), m.getZ()), whose); }
    double chance(BoryaEntity who) { return who.getEntityWorld().random.nextDouble(); }
    boolean skip(MobEntity m) { return false; }
    Set<String> attributes(MobEntity m) { return Enemies.aboutIt(m); }

    Identifier parseKind(String key) { return Identifier.tryParse(key); }
    UUID id(MobEntity m) { return m.getUuid(); }
    long mobTime(MobEntity m) { return m.getEntityWorld().getTime(); }
    MobEntity listenUnseen(BoryaEntity who, java.util.function.Predicate<MobEntity> filter) { return who.enemy().listenUnseen2(who, filter); }
    boolean living(MobEntity m) { return m.isAlive(); }
    boolean bold(BoryaEntity who, MobEntity m) { return notAfraid(who, m); }
    boolean alert(BoryaEntity who, MobEntity m, Object task, boolean bold) { return sayAboutItAngry(who, m, task, true, bold); }
    double range(BoryaEntity who, MobEntity m) { return toYouAll(who, m); }
    String enemyKey(MobEntity m) { return kindAngry(m); }
    Iterable<MobEntity> enemies(Enemies enemy) { return enemy.angry2(); }
    boolean noticed(Enemies enemy, MobEntity m) { return enemy.noticed2(m); }
    boolean saw(Enemies enemy, MobEntity m) { return enemy.saw2(m); }
    boolean darkMob(BoryaEntity who, MobEntity m) { return inDark(who, m); }
    MobEntity angry(BoryaEntity who) { return who.enemy().angryNearby(who, 16.0); }
    String mobName(MobEntity m) { return m.getType().getName().getString(); }
    double mobDistance(BoryaEntity who, MobEntity m) { return m.distanceTo(who); }
    Identifier caveKey(ServerWorld level, BoryaEntity who) { return cave(level, ErrandWorld.block(who)); }
    boolean unseen(BoryaEntity who, Identifier key) { return who.met().met2(key) == 0; }
    boolean goals(BoryaEntity who, Identifier key) { return !LooksOver.goalsInCave(who, key).isEmpty(); }
    Meeting meeting(Manner manner, Identifier key, String mark, Entity mob) { return new Meeting(manner, key, mark, mob); }
    Meeting building(ServerWorld level, BoryaEntity who) { return who.building22().met(level, who); }
    Entity beast(ServerWorld level, BoryaEntity who) { return sawBeast(level, who); }
    Identifier kind(Entity beast) { return Lines.name(beast); }
    boolean may(BoryaEntity who, Identifier key, long tick) { return who.said().may(key, tick); }
    String mark(Identifier key) { return markRecall(key); }
    String path(Identifier key) { return key.getPath(); }
    boolean still(ServerWorld level, BoryaEntity who, Identifier key) { return sawStill(level, who, key); }
    Vec3d ceiling(BlockPos p) { return new Vec3d(p.getX() + 0.5, p.getY() - 0.05, p.getZ() + 0.5); }
    Vec3d center(BlockPos p) { return ErrandWorld.center(p); }
    void lookAt(BoryaEntity who, Vec3d point) { who.lookForNowSay(point, this); }
    void lookBehind(BoryaEntity who) { who.eyes().lookedAround2(new Vec3d(who.getX(), who.getEyeY(), who.getZ()).add(who.getRotationVector().multiply(-4.0)), 30); }
    boolean lavaHeard(ServerWorld level, BoryaEntity who) { return lavaBehindWall(level, who); }
    boolean sawLava(ServerWorld level, BoryaEntity who) { return lavaYouDatSaw(level, who); }

    public static Ore ore(BlockState state) {
        if (state.getBlock() == net.minecraft.block.Blocks.COAL_ORE) {
            return Ore.COAL;
        }
        if (state.getBlock() == net.minecraft.block.Blocks.IRON_ORE) {
            return Ore.IRON;
        }
        if (state.getBlock() == net.minecraft.block.Blocks.REDSTONE_ORE) {
            return Ore.RED;
        }
        if (state.getBlock() == net.minecraft.block.Blocks.LAPIS_ORE) {
            return Ore.LAPIS;
        }
        if (state.getBlock() == net.minecraft.block.Blocks.GOLD_ORE) {
            return Ore.GOLD;
        }
        if (state.getBlock() == net.minecraft.block.Blocks.EMERALD_ORE) {
            return Ore.EMERALD;
        }
        if (state.getBlock() == net.minecraft.block.Blocks.DIAMOND_ORE) {
            return Ore.DIAMOND;
        }
        return null;
    }

    static final CaveEvents<ServerWorld, BlockPos, PlayerEntity, BlockState, ItemStack, ItemEntity, MobEntity, Entity> EVENTS = new CaveEvents<ServerWorld, BlockPos, PlayerEntity, BlockState, ItemStack, ItemEntity, MobEntity, Entity>() {
        boolean spectator(PlayerEntity player) { return player.isSpectator(); }
        boolean controls(BoryaEntity who, PlayerEntity player) { return who.allowsControl(player); }
        boolean privateGravelWarning() { return true; }
        Iterable<BoryaEntity> nearPlayer(ServerWorld w, PlayerEntity player, double radius) {
            return w.getNonSpectatingEntities(BoryaEntity.class, player.getBoundingBox().expand(radius));
        }
        Iterable<BoryaEntity> nearOre(ServerWorld w, BlockPos p, double radius) {
            return w.getNonSpectatingEntities(BoryaEntity.class, new Box(p).expand(radius));
        }
        BlockPos above(BlockPos p) { return p.up(); }
        boolean gravel(ServerWorld w, BlockPos p) { return w.getBlockState(p).isOf(net.minecraft.block.Blocks.GRAVEL); }
        Ore veinType(ServerWorld w, BlockPos p) { return ore(w.getBlockState(p)); }
        Ore type(BlockState state) { return ore(state); }
        Set<BlockPos> vein(ServerWorld w, BlockPos p, Ore kind) { return oreVein(w, p, kind); }
        void warn(BoryaEntity who, BlockPos p) { who.underGround().gravelAbove(who, p); }
        void breaking(BoryaEntity who, BlockPos p, Set<BlockPos> blocks) { who.underGround().youBreaks(who, p, blocks); }
        void broken(BoryaEntity who, PlayerEntity player, BlockPos p) { who.underGround().youBroke(who, player, p); }
        void mined(Underground memory, ServerWorld world, BlockPos p) { memory.oreDrops.mined(p.toImmutable(), memory.oreDrops.time(world)); }
        boolean raw(ItemStack stack) { return false; }
        boolean mineral(ItemStack stack) {
            Item item = stack.getItem();
            return item == Items.COAL || item == Items.REDSTONE || item == Items.LAPIS_LAZULI || item == Items.EMERALD || item == Items.DIAMOND;
        }
        boolean oreBlock(ItemStack stack) {
            return stack.getItem() instanceof BlockItem && ore(((BlockItem)stack.getItem()).getBlock().getDefaultState()) != null;
        }
        ItemStack item(Drops.Taken take) { return take.what(); }
        void recordPickup(Underground memory, BoryaEntity who, ItemStack stack) {
            memory.oreDrops.pickedUp(who, stack.getItem(), stack.getCount(), stack.getName().getString());
        }
        boolean stone(ItemEntity item) { return stone2(item.getStack()); }
        boolean below(ItemEntity item) { return Cramped.underGround(item.getEntityWorld(), item.getBlockPos()); }
        boolean underground(BoryaEntity who) { return Cramped.underGround(who.getEntityWorld(), who.getBlockPos()); }
        PlayerEntity owner(BoryaEntity who) { return Underground.you(who); }
        boolean peaceful(BoryaEntity who) { return who.getScoreboardTags().contains("mcfriend.без_драки"); }
        boolean manageable(BoryaEntity who, MobEntity mob) { return Confidence.RULES.canManage(who, mob); }
        boolean dim(BoryaEntity who, MobEntity mob) { return darkIn(who.getEntityWorld(), new BlockPos(mob.getX(), mob.getEyeY(), mob.getZ())); }
        boolean warned(BoryaEntity who, MobEntity mob, Object whose) { return who.underGround().warned2(who, mob, whose); }
        double selfRange(BoryaEntity who, MobEntity mob) { return mob.distanceTo(who); }
        double ownerRange(PlayerEntity player, MobEntity mob) { return mob.distanceTo(player); }
        String recognizeMob(MobEntity mob) { return whoThis(mob); }
        String group(MobEntity mob) { return Enemies.group(mob); }
        String key(MobEntity mob) { return Registry.ENTITY_TYPE.getId(mob.getType()).getPath(); }
        boolean known(Entity beast) { return Lines.know(beast); }
        boolean unseen(BoryaEntity who, Entity beast) { return who.met().met2(Lines.name(beast)) == 0; }
    };

    public static void underKey() {
        Platform.get().events().attackBlock((you, world3, hand, where, sides) -> {
            if (world3 instanceof ServerWorld) EVENTS.attack((ServerWorld)world3, you, where);
            return ActionResult.PASS;
        });
        Platform.get().events().blockBroken((world3, you, where, what, block) -> {
            if (world3 instanceof ServerWorld) EVENTS.blockBroken((ServerWorld)world3, you, where, what);
        });
    }

    static Set<BlockPos> oreVein(World world3, BlockPos where, Ore which) {
        return connected(where.toImmutable(), (p, x, y, z) -> p.add(x, y, z),
            ErrandWorld::distanceSquared, p -> ore(world3.getBlockState(p)) == which);
    }

    @Override ServerWorld world(BoryaEntity who) { return MinePort.server(who); }
    @Override double distance(BlockPos pos, BlockPos other) { return ErrandWorld.distanceSquared(pos, other); }
    @Override boolean far(BoryaEntity who, BlockPos pos) { return distance(pos, ErrandWorld.block(who)) > 4096.0; }

    void cannotReach(ItemEntity e) {
        oreDrops.cannotReach(e);
    }

    static boolean ore2(ItemStack s) {
        return EVENTS.ore2(s);
    }

    void youDiggingOut(ServerWorld world3, BlockPos where, BlockState what) {
        EVENTS.digging(this, world3, where, what);
    }

    public ItemEntity droppedItem() {
        return oreDrops.target();
    }

    @Override void searchDroppedItem(ServerWorld world3, BoryaEntity who) {
        oreDrops.search(world3, who);
    }

    private static boolean sawThing(World world3, BoryaEntity who, ItemEntity e) {
        Vec3d thing2 = e.getPos().add(0.0, 0.2, 0.0);
        return world3.raycast(new RaycastContext(new Vec3d(who.getX(), who.getEyeY(), who.getZ()), thing2, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() == HitResult.Type.MISS;
    }

    public void pickedUp(BoryaEntity who, Drops.Taken take) {
        EVENTS.pickedUp(this, who, take);
    }

    public int your(Item what) {
        return oreDrops.amount(what);
    }

    public boolean existsYour() {
        return oreDrops.any();
    }

    static PlayerEntity youForOre(BoryaEntity who) {
        return who.nearbyOwner(64.0);
    }

    @Override void trackUp(ServerWorld world3, BoryaEntity who) {
        oreDrops.track(world3, who);
    }

    public boolean timeToFromGive(BoryaEntity who) {
        return oreDrops.ready(who);
    }

    int fromGive(BoryaEntity who, PlayerEntity you) {
        return oreDrops.give(who, you);
    }

    public void save(NbtCompound tag) {
        CompanionTag data = new CompanionTag(tag);
        oreDrops.save(data);
        saveMemory(data);
    }

    public void load(NbtCompound tag) {
        CompanionTag data = new CompanionTag(tag);
        oreDrops.load(data);
        loadMemory(data);
    }

    static PlayerEntity you(BoryaEntity who) {
        return who.nearbyOwner(16.0);
    }

    public static boolean listenSelf(BoryaEntity who) {
        return EVENTS.listenSelf(who);
    }

    static boolean notAfraid(BoryaEntity who, MobEntity m) {
        return EVENTS.notAfraid(who, m);
    }

    static String whoThis(MobEntity m) {
        return recognize(Enemies.aboutIt(m));
    }

    static boolean sayAboutItAngry(BoryaEntity who, MobEntity m, Object whose, boolean inDark, boolean notAfraid) {
        return who.underGround().warnMob(who, m, whose, inDark, notAfraid);
    }

    static boolean inDark(BoryaEntity who, MobEntity m) {
        return EVENTS.inDark(who, m);
    }

    static boolean inDarkWillSay(BoryaEntity who, MobEntity m, Object whose) {
        return EVENTS.inDarkWillSay(who, m, whose);
    }

    private static double toYouAll(BoryaEntity who, MobEntity m) {
        return EVENTS.toYouAll(who, m);
    }

    static String kindAngry(MobEntity m) {
        return EVENTS.kindAngry(m);
    }

    public static boolean firstLeftBehind(BoryaEntity who, Entity beast) {
        return EVENTS.firstLeftBehind(who, beast);
    }

    static String markRecall(Identifier kind) {
        return recallLabel(kind.getPath());
    }

    static Identifier cave(World world3, BlockPos where) {
        // 1.16.5: lush/dripstone caves (1.17+) вырезаны.
        return null;
    }

    static Entity sawBeast(ServerWorld world3, BoryaEntity who) {
        return nearestBeast(world3.getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(12.0), m -> m.isAlive() && !(m instanceof Monster) && Lines.know((Entity)m)),
            candidate -> candidate.squaredDistanceTo(who),
            candidate -> sawHis(world3, who, candidate),
            candidate -> who.met().met2(Lines.name(candidate)) == 0);
    }

    static boolean sawHis(World world3, BoryaEntity who, Entity who2) {
        Vec3d eye2 = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        Box box = who2.getBoundingBox();
        Vec3d middle = box.getCenter();
        for (Vec3d point : List.of(middle, new Vec3d(middle.x, box.maxY - 0.05, middle.z), new Vec3d(who2.getX(), who2.getEyeY(), who2.getZ()))) {
            if (world3.raycast(new RaycastContext(eye2, point, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() != HitResult.Type.MISS) continue;
            return true;
        }
        return false;
    }

    private static boolean sawStill(ServerWorld world3, BoryaEntity who, Identifier kind) {
        return stillVisible(kind, () -> cave(world3, who.getBlockPos()),
            () -> world3.getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(16.0), m -> m.isAlive() && kind.equals(Lines.name((Entity)m))).stream()
                .anyMatch(candidate -> sawHis(world3, who, candidate)));
    }

    @Override Lines.Phrase about(BoryaEntity who, Entity beast) {
        return Lines.aboutIt(beast, who.met(), who.getEntityWorld().random);
    }
    @Override void remember(BoryaEntity who, Identifier kind, long now) {
        who.said().willSay(kind, now);
        who.met().met(kind);
    }
    @Override void face(BoryaEntity who, Entity beast) {
        who.eyes().look(new Vec3d(beast.getX(), beast.getEyeY(), beast.getZ()));
    }

    static final CaveSight<World, BlockPos, Direction, Vec3d, BlockPos.Mutable, PlayerEntity, BlockState> SIGHT = new CaveSight<World, BlockPos, Direction, Vec3d, BlockPos.Mutable, PlayerEntity, BlockState>() {
        BlockPos foot(BoryaEntity who) { return who.getBlockPos(); }
        World world(BoryaEntity who) { return who.getEntityWorld(); }
        boolean here(PlayerEntity player, World world) { return player.getEntityWorld() == world; }
        Vec3d eye(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()); }
        Vec3d eyes(PlayerEntity player) { return new Vec3d(player.getX(), player.getEyeY(), player.getZ()); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
        BlockPos above(BlockPos p) { return p.up(); }
        BlockPos below(BlockPos p) { return p.down(); }
        Direction[] directions() { return Direction.values(); }
        BlockPos side(BlockPos p, Direction f) { return p.offset(f); }
        Vec3d normal(Direction f) { return new Vec3d(f.getOffsetX(), f.getOffsetY(), f.getOffsetZ()); }
        Iterable<BlockPos> between(BlockPos min, BlockPos max) { return BlockPos.iterate(min, max); }
        BlockState state(World world, BlockPos p) { return world.getBlockState(p); }
        boolean clear(World world, BlockPos p) { return world.getBlockState(p).getCollisionShape(world, p).isEmpty(); }
        boolean air(BlockState s) { return s.isAir(); }
        boolean dry(BlockState s) { return s.getFluidState().isEmpty(); }
        boolean impermeable(BlockState s) { return s.getBlock().isIn(BlockTags.IMPERMEABLE); }
        boolean full(World world, BlockPos p, BlockState s) { return s.isFullCube(world, p); }
        boolean lava(World world, BlockPos p) { return world.getFluidState(p).isIn(FluidTags.LAVA); }
        boolean water(World world, BlockPos p) { return world.getFluidState(p).isIn(FluidTags.WATER); }
        boolean waterlogged(BlockState s) { return s.getFluidState().isIn(FluidTags.WATER); }
        Vec3d point(BlockPos p, double dy) { return new Vec3d(p.getX() + 0.5, p.getY() + dy, p.getZ() + 0.5); }
        Vec3d toward(Vec3d v, Vec3d dir, double scale) { return v.add(dir.multiply(scale)); }
        Vec3d difference(Vec3d a, Vec3d b) { return a.subtract(b); }
        double dot(Vec3d a, Vec3d b) { return a.dotProduct(b); }
        double length(Vec3d v) { return v.length(); }
        double distance(Vec3d a, Vec3d b) { return a.distanceTo(b); }
        double squared(Vec3d a, Vec3d b) { return a.squaredDistanceTo(b); }
        BlockPos.Mutable cursor() { return new BlockPos.Mutable(); }
        void interpolate(BlockPos.Mutable at, Vec3d a, Vec3d b, double t) {
            Vec3d v = Vecs.lerp(a, b, t);
            at.set(MathHelper.floor(v.x), MathHelper.floor(v.y), MathHelper.floor(v.z));
        }
        boolean visible(World world, BoryaEntity who, Vec3d a, Vec3d b) {
            return world.raycast(new RaycastContext(a, b, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who)).getType() == HitResult.Type.MISS;
        }
        boolean visibleToPlayer(World world, PlayerEntity player, Vec3d a, Vec3d b) {
            return world.raycast(new RaycastContext(a, b, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
        }
        int blockLight(World world, BlockPos p) { return world.getLightLevel(LightType.BLOCK, p); }
        int skyLight(World world, BlockPos p) { return world.getLightLevel(LightType.SKY, p); }
    };

    @Override BlockPos dripped(ServerWorld world3, BoryaEntity who, boolean lava) {
        return SIGHT.dripped(world3, who, lava, drippedWhere);
    }

    private static boolean lavaBehindWall(ServerWorld world3, BoryaEntity who) {
        return SIGHT.lavaBehindWall(world3, who);
    }

    private static boolean lavaYouDatSaw(ServerWorld world3, BoryaEntity who) {
        return SIGHT.lavaYouDatSaw(world3, who, you(who));
    }

    public static boolean stone2(ItemStack s) {
        return s.getItem() == Items.COBBLESTONE || s.getItem() == Items.STONE || s.getItem() == Items.DIORITE || s.getItem() == Items.ANDESITE || s.getItem() == Items.GRANITE || s.getItem() == Items.GRAVEL || s.getItem() == Items.DIRT;
    }

    public static boolean judgmentStone(ItemEntity e) {
        return EVENTS.judgmentStone(e);
    }

    public static boolean excessStone(BoryaEntity who, ItemEntity e) {
        return EVENTS.excessStone(who, e);
    }

    static boolean saw2(World world3, BoryaEntity who, BlockPos ore) {
        return SIGHT.saw2(world3, who, ore);
    }

    static boolean lavaOnPrepRay(World world3, Vec3d offFrom, Vec3d to) {
        return SIGHT.lavaOnPrepRay(world3, offFrom, to);
    }

    static boolean darkIn(World world3, BlockPos where) {
        return SIGHT.darkIn(world3, where);
    }

    static boolean dark(World world3, BlockPos ore) {
        return SIGHT.dark(world3, ore);
    }

    static String where(BoryaEntity who, BlockPos ore) {
        return SIGHT.where(who, ore);
    }

    static boolean topOpens(World world3, BlockPos ore) {
        return SIGHT.topOpens(world3, ore);
    }

    private static BlockPos nearest2(List<BlockPos> what, Vec3d toward) {
        return SIGHT.nearest2(what, toward);
    }

    public static enum Ore {
        COAL("уголь", 1, "уголь", "обычный", "спокойно"),
        IRON("железо", 3, "железо", "радость", "радость"),
        RED("красная пыль", 4, "красная руда", "обычный", "спокойно"),
        LAPIS("лазурит", 4, "лазурит", "обычный", "спокойно"),
        GOLD("золото", 5, "золото", "радость", "радость"),
        EMERALD("изумруд", 8, "изумруд", "удивление", "радость"),
        DIAMOND("алмаз", 9, "алмазы", "удивление", "радость");

        public final String mark;
        final int price;
        public final String name;
        public final String gaze;
        public final String voice;

        private Ore(String mark, int price, String name, String gaze, String voice) {
            this.mark = mark;
            this.price = price;
            this.name = name;
            this.gaze = gaze;
            this.voice = voice;
        }

        boolean always() {
            return this == DIAMOND || this == EMERALD;
        }
    }

    public record Display(BlockPos where, Vec3d point, Identifier kind, Set<String> need, Map<String, String> word, long whenName, String gaze, String voice, Vec3d fromWhere) {
    }

    public record Meeting(Manner how, Identifier kind, String mark, Entity mob, Set<String> exists, Set<String> need) {
        public Meeting(Manner how, Identifier kind, String mark, Entity mob) {
            this(how, kind, mark, mob, Set.of(), Set.of());
        }
    }

    public static enum Manner {
        FIRST,
        STANDS,
        RECALL;

    }
}

