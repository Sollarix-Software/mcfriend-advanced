package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;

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
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class Underground extends CaveMemory<ServerLevel, BlockPos, Player, Vec3, MutableBlockPos, Mob, Entity, ResourceLocation> {
    BlockPos freeze(BlockPos p) { return p.immutable(); }
    int x(BlockPos p) { return p.getX(); }
    int y(BlockPos p) { return p.getY(); }
    int z(BlockPos p) { return p.getZ(); }
    String label(BlockPos p) { return p.toShortString(); }
    Vec3 eyes(BoryaEntity who) { return ErrandWorld.eyes(who); }
    BlockPos point(Vec3 eye) { return BlockPos.containing(eye); }
    MutableBlockPos cursor() { return new MutableBlockPos(); }
    void set(MutableBlockPos cursor, int x, int y, int z) { cursor.set(x, y, z); }
    Underground.Ore oreAt(ServerLevel level, BlockPos p) { return ore(level.getBlockState(p)); }
    boolean visible(ServerLevel level, BoryaEntity who, BlockPos p) { return saw2(level, who, p); }
    double squared(BlockPos p, Vec3 point) { return ErrandWorld.center(p).distanceToSqr(point); }
    Player player(BoryaEntity who, double range) { return who.nearbyOwner(range); }
    Pickaxe.Decision choice(ServerLevel level, BoryaEntity who, Player player, BlockPos pos) { return Pickaxe.inPlaceShow(level, who, player, pos); }

    String relative(BoryaEntity who, BlockPos p) { return where(who, p); }
    boolean wouldMine(ServerLevel level, BoryaEntity who, BlockPos p) { return Pickaxe.wasWould(who, level.getBlockState(p)); }
    boolean mine(BoryaEntity who, BlockPos p) { return who.pickaxe().myOreVein(p); }
    boolean dim(ServerLevel level, BlockPos p) { return dark(level, p); }
    String needed(ServerLevel level, BlockPos p) { return Pickaxe.whichNeed(level.getBlockState(p)); }
    int roll(BoryaEntity who, int bound) { return who.getRandom().nextInt(bound); }
    Display display(BlockPos pos, Topic topic, Set<String> tags, Map<String, String> words, long tick, String gaze, String voice, BoryaEntity who) {
        ResourceLocation kind;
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
    boolean lavaBelow(ServerLevel level, BlockPos p) { return Pickaxe.oreVeinAboveLava(level, p); }
    void lookOre(BoryaEntity who, BlockPos p) { who.lookForNowSay(ErrandWorld.center(p), this); }
    void showOre(BoryaEntity who, BlockPos p, Underground.Ore ore) { who.pickaxe().show(who, p, ore); }
    Iterable<BlockPos> sides(BlockPos p) {
        List<BlockPos> sides = new java.util.ArrayList<>(6);
        for (Direction side : Direction.values()) sides.add(p.relative(side));
        return sides;
    }
    private final CaveLoot<ServerLevel, BlockPos, ItemEntity, Player, Item> oreDrops = new CaveLoot<ServerLevel, BlockPos, ItemEntity, Player, Item>() {
        long time(ServerLevel level) { return level.getGameTime(); }
        boolean below(ServerLevel level, BoryaEntity who) { return Cramped.underGround(level, ErrandWorld.block(who)); }
        boolean surface(ServerLevel level, Player player) { return !Cramped.underGround(level, player.blockPosition()) && !Where.inMine(level, player.blockPosition()); }
        Player owner(BoryaEntity who, double range) { return who.nearbyOwner(range); }
        UUID id(ItemEntity drop) { return drop.getUUID(); }
        boolean alive(ItemEntity drop) { return drop.isAlive(); }
        boolean lying(ItemEntity drop) { return Pickup.lying(drop); }
        boolean visible(ServerLevel level, BoryaEntity who, ItemEntity drop) { return sawThing(level, who, drop); }
        double ownerDistance(ItemEntity drop, Player player) { return drop.distanceTo(player); }
        double squared(ItemEntity drop, BoryaEntity who) { return drop.distanceToSqr(who); }
        double dx(ItemEntity drop, BlockPos pos) { return drop.getX() - (pos.getX() + 0.5); }
        double dz(ItemEntity drop, BlockPos pos) { return drop.getZ() - (pos.getZ() + 0.5); }
        double dy(ItemEntity drop, BlockPos pos) { return drop.getY() - pos.getY(); }
        Iterable<ItemEntity> drops(ServerLevel level, BoryaEntity who) {
            return level.getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(16.0),
                e -> e.isAlive() && e.getOwner() == null && ore2(e.getItem()));
        }
        String key(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
        Item readItem(String key) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            return id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : null;
        }
        int handOver(BoryaEntity who, Player player, Item item, int count) {
            ItemStack take = Toss.take(who.bag(), new ItemStack(item), Math.min(count, GameCompat.stackLimit(item)));
            if (take.isEmpty()) return 0;
            int amount = take.getCount();
            Toss.toss(who, take, player.position());
            return amount;
        }
    };

    static final double FROM_GIVE_SEARCH = 64.0;
    double playerX(Player you) { return you.getX(); }
    double playerZ(Player you) { return you.getZ(); }
    double mobX(Mob m) { return m.getX(); }
    double mobZ(Mob m) { return m.getZ(); }
    void lookMob(BoryaEntity who, Mob m, Object whose) { who.lookForNowSay(m.getEyePosition(), whose); }
    double chance(BoryaEntity who) { return who.getRandom().nextDouble(); }
    boolean skip(Mob m) { return m.getType() == EntityType.WARDEN; }
    Set<String> attributes(Mob m) { return Enemies.aboutIt(m); }

    ResourceLocation parseKind(String key) { return ResourceLocation.tryParse(key); }
    UUID id(Mob m) { return m.getUUID(); }
    long mobTime(Mob m) { return m.level().getGameTime(); }
    Mob listenUnseen(BoryaEntity who, java.util.function.Predicate<Mob> filter) { return who.enemy().listenUnseen2(who, filter); }
    boolean living(Mob m) { return m.isAlive(); }
    boolean bold(BoryaEntity who, Mob m) { return notAfraid(who, m); }
    boolean alert(BoryaEntity who, Mob m, Object task, boolean bold) { return sayAboutItAngry(who, m, task, true, bold); }
    double range(BoryaEntity who, Mob m) { return toYouAll(who, m); }
    String enemyKey(Mob m) { return kindAngry(m); }
    Iterable<Mob> enemies(Enemies enemy) { return enemy.angry2(); }
    boolean noticed(Enemies enemy, Mob m) { return enemy.noticed2(m); }
    boolean saw(Enemies enemy, Mob m) { return enemy.saw2(m); }
    boolean darkMob(BoryaEntity who, Mob m) { return inDark(who, m); }
    Mob angry(BoryaEntity who) { return who.enemy().angryNearby(who, 16.0); }
    String mobName(Mob m) { return m.getType().getDescription().getString(); }
    double mobDistance(BoryaEntity who, Mob m) { return m.distanceTo(who); }
    ResourceLocation caveKey(ServerLevel level, BoryaEntity who) { return cave(level, ErrandWorld.block(who)); }
    boolean unseen(BoryaEntity who, ResourceLocation key) { return who.met().met2(key) == 0; }
    boolean goals(BoryaEntity who, ResourceLocation key) { return !LooksOver.goalsInCave(who, key).isEmpty(); }
    Meeting meeting(Manner manner, ResourceLocation key, String mark, Entity mob) { return new Meeting(manner, key, mark, mob); }
    Meeting building(ServerLevel level, BoryaEntity who) { return who.building22().met(level, who); }
    Entity beast(ServerLevel level, BoryaEntity who) { return sawBeast(level, who); }
    ResourceLocation kind(Entity beast) { return Lines.name(beast); }
    boolean may(BoryaEntity who, ResourceLocation key, long tick) { return who.said().may(key, tick); }
    String mark(ResourceLocation key) { return markRecall(key); }
    String path(ResourceLocation key) { return key.getPath(); }
    boolean still(ServerLevel level, BoryaEntity who, ResourceLocation key) { return sawStill(level, who, key); }
    Vec3 ceiling(BlockPos p) { return new Vec3(p.getX() + 0.5, p.getY() - 0.05, p.getZ() + 0.5); }
    Vec3 center(BlockPos p) { return ErrandWorld.center(p); }
    void lookAt(BoryaEntity who, Vec3 point) { who.lookForNowSay(point, this); }
    void lookBehind(BoryaEntity who) { who.eyes().lookedAround2(who.getEyePosition().add(who.getLookAngle().scale(-4.0)), 30); }
    boolean lavaHeard(ServerLevel level, BoryaEntity who) { return lavaBehindWall(level, who); }
    boolean sawLava(ServerLevel level, BoryaEntity who) { return lavaYouDatSaw(level, who); }

    public static Underground.Ore ore(BlockState state) {
        if (state.is(BlockTags.COAL_ORES)) {
            return Underground.Ore.COAL;
        } else if (state.is(BlockTags.IRON_ORES)) {
            return Underground.Ore.IRON;
        } else if (state.is(BlockTags.REDSTONE_ORES)) {
            return Underground.Ore.RED;
        } else if (state.is(BlockTags.LAPIS_ORES)) {
            return Underground.Ore.LAPIS;
        } else if (state.is(BlockTags.GOLD_ORES)) {
            return Underground.Ore.GOLD;
        } else if (state.is(BlockTags.EMERALD_ORES)) {
            return Underground.Ore.EMERALD;
        } else {
            return state.is(BlockTags.DIAMOND_ORES) ? Underground.Ore.DIAMOND : null;
        }
    }

    static final CaveEvents<ServerLevel, BlockPos, Player, BlockState, ItemStack, ItemEntity, Mob, Entity> EVENTS = new CaveEvents<ServerLevel, BlockPos, Player, BlockState, ItemStack, ItemEntity, Mob, Entity>() {
        boolean spectator(Player player) { return player.isSpectator(); }
        boolean controls(BoryaEntity who, Player player) { return who.allowsControl(player); }
        boolean privateGravelWarning() { return false; }
        Iterable<BoryaEntity> nearPlayer(ServerLevel w, Player player, double radius) {
            return w.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(radius));
        }
        Iterable<BoryaEntity> nearOre(ServerLevel w, BlockPos p, double radius) {
            return w.getEntitiesOfClass(BoryaEntity.class, new AABB(p).inflate(radius));
        }
        BlockPos above(BlockPos p) { return p.above(); }
        boolean gravel(ServerLevel w, BlockPos p) { return w.getBlockState(p).is(Blocks.GRAVEL); }
        Ore veinType(ServerLevel w, BlockPos p) { return ore(w.getBlockState(p)); }
        Ore type(BlockState state) { return ore(state); }
        Set<BlockPos> vein(ServerLevel w, BlockPos p, Ore kind) { return oreVein(w, p, kind); }
        void warn(BoryaEntity who, BlockPos p) { who.underGround().gravelAbove(who, p); }
        void breaking(BoryaEntity who, BlockPos p, Set<BlockPos> blocks) { who.underGround().youBreaks(who, p, blocks); }
        void broken(BoryaEntity who, Player player, BlockPos p) { who.underGround().youBroke(who, player, p); }
        void mined(Underground memory, ServerLevel world, BlockPos p) { memory.oreDrops.mined(p.immutable(), memory.oreDrops.time(world)); }
        boolean raw(ItemStack stack) { return stack.is(Items.RAW_IRON) || stack.is(Items.RAW_GOLD); }
        boolean mineral(ItemStack stack) {
            Item item = stack.getItem();
            return item == Items.COAL || item == Items.REDSTONE || item == Items.LAPIS_LAZULI || item == Items.EMERALD || item == Items.DIAMOND;
        }
        boolean oreBlock(ItemStack stack) {
            return stack.getItem() instanceof BlockItem && ore(((BlockItem)stack.getItem()).getBlock().defaultBlockState()) != null;
        }
        ItemStack item(Drops.Taken take) { return take.what(); }
        void recordPickup(Underground memory, BoryaEntity who, ItemStack stack) {
            memory.oreDrops.pickedUp(who, stack.getItem(), stack.getCount(), stack.getHoverName().getString());
        }
        boolean stone(ItemEntity item) { return stone2(item.getItem()); }
        boolean below(ItemEntity item) { return Cramped.underGround(item.level(), item.blockPosition()); }
        boolean underground(BoryaEntity who) { return Cramped.underGround(who.level(), who.blockPosition()); }
        Player owner(BoryaEntity who) { return Underground.you(who); }
        boolean peaceful(BoryaEntity who) { return who.getTags().contains("mcfriend.без_драки"); }
        boolean manageable(BoryaEntity who, Mob mob) { return Confidence.RULES.canManage(who, mob); }
        boolean dim(BoryaEntity who, Mob mob) { return darkIn(who.level(), BlockPos.containing(mob.getEyePosition())); }
        boolean warned(BoryaEntity who, Mob mob, Object whose) { return who.underGround().warned2(who, mob, whose); }
        double selfRange(BoryaEntity who, Mob mob) { return mob.distanceTo(who); }
        double ownerRange(Player player, Mob mob) { return mob.distanceTo(player); }
        String recognizeMob(Mob mob) { return whoThis(mob); }
        String group(Mob mob) { return Enemies.group(mob); }
        String key(Mob mob) { return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath(); }
        boolean known(Entity beast) { return Lines.know(beast); }
        boolean unseen(BoryaEntity who, Entity beast) { return who.met().met2(Lines.name(beast)) == 0; }
    };

    public static void underKey() {
        Platform.get().events().attackBlock((you, world3, hand, where, sides) -> {
            if (world3 instanceof ServerLevel) EVENTS.attack((ServerLevel)world3, you, where);
            return InteractionResult.PASS;
        });
        Platform.get().events().blockBroken((world3, you, where, what, block) -> {
            if (world3 instanceof ServerLevel) EVENTS.blockBroken((ServerLevel)world3, you, where, what);
        });
    }

    static Set<BlockPos> oreVein(Level world3, BlockPos where, Underground.Ore which) {
        return connected(where.immutable(), (p, x, y, z) -> p.offset(x, y, z),
            ErrandWorld::distanceSquared, p -> ore(world3.getBlockState(p)) == which);
    }

    @Override ServerLevel world(BoryaEntity who) { return MinePort.server(who); }
    @Override double distance(BlockPos pos, BlockPos other) { return ErrandWorld.distanceSquared(pos, other); }
    @Override boolean far(BoryaEntity who, BlockPos pos) { return distance(pos, ErrandWorld.block(who)) > 4096.0; }

    void cannotReach(ItemEntity e) {
        oreDrops.cannotReach(e);
    }

    static boolean ore2(ItemStack s) {
        return EVENTS.ore2(s);
    }

    void youDiggingOut(ServerLevel world3, BlockPos where, BlockState what) {
        EVENTS.digging(this, world3, where, what);
    }

    public ItemEntity droppedItem() {
        return oreDrops.target();
    }

    @Override void searchDroppedItem(ServerLevel world3, BoryaEntity who) {
        oreDrops.search(world3, who);
    }

    private static boolean sawThing(Level world3, BoryaEntity who, ItemEntity e) {
        Vec3 thing2 = e.position().add(0.0, 0.2, 0.0);
        return world3.clip(new ClipContext(who.getEyePosition(), thing2, Block.COLLIDER, Fluid.NONE, who)).getType() == Type.MISS;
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

    static Player youForOre(BoryaEntity who) {
        return who.nearbyOwner(64.0);
    }

    @Override void trackUp(ServerLevel world3, BoryaEntity who) {
        oreDrops.track(world3, who);
    }

    public boolean timeToFromGive(BoryaEntity who) {
        return oreDrops.ready(who);
    }

    int fromGive(BoryaEntity who, Player you) {
        return oreDrops.give(who, you);
    }

    public void save(CompoundTag tag) {
        CompanionTag data = new CompanionTag(tag);
        oreDrops.save(data);
        saveMemory(data);
    }

    public void load(CompoundTag tag) {
        CompanionTag data = new CompanionTag(tag);
        oreDrops.load(data);
        loadMemory(data);
    }

    static Player you(BoryaEntity who) {
        return who.nearbyOwner(16.0);
    }

    public static boolean listenSelf(BoryaEntity who) {
        return EVENTS.listenSelf(who);
    }

    static boolean notAfraid(BoryaEntity who, Mob m) {
        return EVENTS.notAfraid(who, m);
    }

    static String whoThis(Mob m) {
        return recognize(Enemies.aboutIt(m));
    }

    static boolean sayAboutItAngry(BoryaEntity who, Mob m, Object whose, boolean inDark, boolean notAfraid) {
        return who.underGround().warnMob(who, m, whose, inDark, notAfraid);
    }

    static boolean inDark(BoryaEntity who, Mob m) {
        return EVENTS.inDark(who, m);
    }

    static boolean inDarkWillSay(BoryaEntity who, Mob m, Object whose) {
        return EVENTS.inDarkWillSay(who, m, whose);
    }

    private static double toYouAll(BoryaEntity who, Mob m) {
        return EVENTS.toYouAll(who, m);
    }

    static String kindAngry(Mob m) {
        return EVENTS.kindAngry(m);
    }

    public static boolean firstLeftBehind(BoryaEntity who, Entity beast) {
        return EVENTS.firstLeftBehind(who, beast);
    }

    static String markRecall(ResourceLocation kind) {
        return recallLabel(kind.getPath());
    }

    static ResourceLocation cave(Level world3, BlockPos where) {
        Holder<Biome> biome = world3.getBiome(where);
        if (biome.is(Biomes.LUSH_CAVES)) {
            return Lines.MINE_LUSH;
        } else {
            return biome.is(Biomes.DRIPSTONE_CAVES) ? Lines.MINE_KARST : null;
        }
    }

    static Entity sawBeast(ServerLevel world3, BoryaEntity who) {
        return nearestBeast(world3.getEntitiesOfClass( Mob.class, who.getBoundingBox().inflate(12.0), mX -> mX.isAlive() && !(mX instanceof Enemy) && Lines.know(mX) ),
            candidate -> candidate.distanceToSqr(who),
            candidate -> sawHis(world3, who, candidate),
            candidate -> who.met().met2(Lines.name(candidate)) == 0);
    }

    static boolean sawHis(Level world3, BoryaEntity who, Entity who2) {
        Vec3 eye2 = who.getEyePosition();
        AABB box = who2.getBoundingBox();
        Vec3 middle = box.getCenter();

        for (Vec3 point : List.of(middle, new Vec3(middle.x, box.maxY - 0.05, middle.z), who2.getEyePosition())) {
            if (world3.clip(new ClipContext(eye2, point, Block.COLLIDER, Fluid.NONE, who)).getType() == Type.MISS) {
                return true;
            }
        }

        return false;
    }

    private static boolean sawStill(ServerLevel world3, BoryaEntity who, ResourceLocation kind) {
        return stillVisible(kind, () -> cave(world3, who.blockPosition()),
            () -> world3.getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(16.0), mX -> mX.isAlive() && kind.equals(Lines.name(mX))).stream()
                .anyMatch(candidate -> sawHis(world3, who, candidate)));
    }

    @Override Lines.Phrase about(BoryaEntity who, Entity beast) {
        return Lines.aboutIt(beast, who.met(), who.getRandom());
    }
    @Override void remember(BoryaEntity who, ResourceLocation kind, long now) {
        who.said().willSay(kind, now);
        who.met().met(kind);
    }
    @Override void face(BoryaEntity who, Entity beast) {
        who.eyes().look(beast.getEyePosition());
    }

    static final CaveSight<Level, BlockPos, Direction, Vec3, MutableBlockPos, Player, BlockState> SIGHT = new CaveSight<Level, BlockPos, Direction, Vec3, MutableBlockPos, Player, BlockState>() {
        BlockPos foot(BoryaEntity who) { return who.blockPosition(); }
        Level world(BoryaEntity who) { return who.level(); }
        boolean here(Player player, Level world) { return player.level() == world; }
        Vec3 eye(BoryaEntity who) { return who.getEyePosition(); }
        Vec3 eyes(Player player) { return player.getEyePosition(); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
        BlockPos above(BlockPos p) { return p.above(); }
        BlockPos below(BlockPos p) { return p.below(); }
        Direction[] directions() { return Direction.values(); }
        BlockPos side(BlockPos p, Direction f) { return p.relative(f); }
        Vec3 normal(Direction f) { return new Vec3(f.getStepX(), f.getStepY(), f.getStepZ()); }
        Iterable<BlockPos> between(BlockPos min, BlockPos max) { return BlockPos.betweenClosed(min, max); }
        BlockState state(Level world, BlockPos p) { return world.getBlockState(p); }
        boolean clear(Level world, BlockPos p) { return world.getBlockState(p).getCollisionShape(world, p).isEmpty(); }
        boolean air(BlockState s) { return s.isAir(); }
        boolean dry(BlockState s) { return s.getFluidState().isEmpty(); }
        boolean impermeable(BlockState s) { return s.is(BlockTags.IMPERMEABLE); }
        boolean full(Level world, BlockPos p, BlockState s) { return s.isCollisionShapeFullBlock(world, p); }
        boolean lava(Level world, BlockPos p) { return world.getFluidState(p).is(FluidTags.LAVA); }
        boolean water(Level world, BlockPos p) { return world.getFluidState(p).is(FluidTags.WATER); }
        boolean waterlogged(BlockState s) { return s.getFluidState().is(FluidTags.WATER); }
        Vec3 point(BlockPos p, double dy) { return new Vec3(p.getX() + 0.5, p.getY() + dy, p.getZ() + 0.5); }
        Vec3 toward(Vec3 v, Vec3 dir, double scale) { return v.add(dir.scale(scale)); }
        Vec3 difference(Vec3 a, Vec3 b) { return a.subtract(b); }
        double dot(Vec3 a, Vec3 b) { return a.dot(b); }
        double length(Vec3 v) { return v.length(); }
        double distance(Vec3 a, Vec3 b) { return a.distanceTo(b); }
        double squared(Vec3 a, Vec3 b) { return a.distanceToSqr(b); }
        MutableBlockPos cursor() { return new MutableBlockPos(); }
        void interpolate(MutableBlockPos at, Vec3 a, Vec3 b, double t) {
            Vec3 v = a.lerp(b, t);
            at.set(Mth.floor(v.x), Mth.floor(v.y), Mth.floor(v.z));
        }
        boolean visible(Level world, BoryaEntity who, Vec3 a, Vec3 b) {
            return world.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, who)).getType() == Type.MISS;
        }
        boolean visibleToPlayer(Level world, Player player, Vec3 a, Vec3 b) {
            return world.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.NONE, player)).getType() == Type.MISS;
        }
        int blockLight(Level world, BlockPos p) { return world.getBrightness(LightLayer.BLOCK, p); }
        int skyLight(Level world, BlockPos p) { return world.getBrightness(LightLayer.SKY, p); }
    };

    @Override BlockPos dripped(ServerLevel world3, BoryaEntity who, boolean lava) {
        return SIGHT.dripped(world3, who, lava, drippedWhere);
    }

    private static boolean lavaBehindWall(ServerLevel world3, BoryaEntity who) {
        return SIGHT.lavaBehindWall(world3, who);
    }

    private static boolean lavaYouDatSaw(ServerLevel world3, BoryaEntity who) {
        return SIGHT.lavaYouDatSaw(world3, who, you(who));
    }

    public static boolean stone2(ItemStack s) {
        return s.is(Items.COBBLESTONE)
            || s.is(Items.STONE)
            || s.is(Items.DIORITE)
            || s.is(Items.ANDESITE)
            || s.is(Items.GRANITE)
            || s.is(Items.TUFF)
            || s.is(Items.COBBLED_DEEPSLATE)
            || s.is(Items.DEEPSLATE)
            || s.is(Items.GRAVEL)
            || s.is(Items.DIRT);
    }

    public static boolean judgmentStone(ItemEntity e) {
        return EVENTS.judgmentStone(e);
    }

    public static boolean excessStone(BoryaEntity who, ItemEntity e) {
        return EVENTS.excessStone(who, e);
    }

    static boolean saw2(Level world3, BoryaEntity who, BlockPos ore) {
        return SIGHT.saw2(world3, who, ore);
    }

    static boolean lavaOnPrepRay(Level world3, Vec3 offFrom, Vec3 to) {
        return SIGHT.lavaOnPrepRay(world3, offFrom, to);
    }

    static boolean darkIn(Level world3, BlockPos where) {
        return SIGHT.darkIn(world3, where);
    }

    static boolean dark(Level world3, BlockPos ore) {
        return SIGHT.dark(world3, ore);
    }

    static String where(BoryaEntity who, BlockPos ore) {
        return SIGHT.where(who, ore);
    }

    static boolean topOpens(Level world3, BlockPos ore) {
        return SIGHT.topOpens(world3, ore);
    }

    private static BlockPos nearest2(List<BlockPos> what, Vec3 toward) {
        return SIGHT.nearest2(what, toward);
    }

    public record Meeting(Underground.Manner how, ResourceLocation kind, String mark, Entity mob, Set<String> exists, Set<String> need) {
        public Meeting(Underground.Manner how, ResourceLocation kind, String mark, Entity mob) {
            this(how, kind, mark, mob, Set.of(), Set.of());
        }
    }

    public enum Manner {
        FIRST,
        STANDS,
        RECALL;
    }

    public record Display(
        BlockPos where, Vec3 point, ResourceLocation kind, Set<String> need, Map<String, String> word, long whenName, String gaze, String voice, Vec3 fromWhere
    ) {
    }

    public enum Ore {
        COAL("УГОЛЬ", "уголь", 1, "уголь", "обычный", "спокойно"),
        IRON("ЖЕЛЕЗО", "железо", 3, "железо", "радость", "радость"),
        RED("КРАСНАЯ", "красная пыль", 4, "красная руда", "обычный", "спокойно"),
        LAPIS("ЛАЗУРИТ", "лазурит", 4, "лазурит", "обычный", "спокойно"),
        GOLD("ЗОЛОТО", "золото", 5, "золото", "радость", "радость"),
        EMERALD("ИЗУМРУД", "изумруд", 8, "изумруд", "удивление", "радость"),
        DIAMOND("АЛМАЗ", "алмаз", 9, "алмазы", "удивление", "радость");

        public final String savedName;

        public static Ore fromSavedName(String name) {
            for (Ore value : values()) {
                if (value.savedName.equals(name)) {
                    return value;
                }
            }
            return valueOf(name);
        }

        public final String mark;
        final int price;
        public final String name;
        public final String gaze;
        public final String voice;

        Ore(String savedName, String mark, int price, String name, String gaze, String voice) {
            this.savedName = savedName;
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
}
