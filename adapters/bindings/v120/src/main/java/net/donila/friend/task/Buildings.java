package net.donila.friend.task;
import net.donila.friend.task.LandmarkScan.Marker;
import net.donila.friend.platform.CompanionTag;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecartContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class Buildings extends LandmarkInspection<ServerLevel, BlockPos, Vec3, Direction, AbstractMinecartContainer> {
    @Override ServerLevel world(BoryaEntity who) { return MinePort.server(who); }
    @Override BlockPos pos(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override Vec3 center(BlockPos pos) { return ErrandWorld.center(pos); }
    @Override Vec3 railPoint(BlockPos pos) { return ErrandWorld.bottom(pos).add(0, 0.1, 0); }
    @Override Vec3 playerPosition(BoryaEntity who) {
        Player player = Underground.you(who);
        return player == null ? null : ErrandWorld.position(player);
    }
    @Override double distance(Vec3 from, Vec3 to) { return from.distanceTo(to); }
    @Override double goalDistance(BoryaEntity who) { return ErrandWorld.bottom(who.goalsMove()).distanceTo(ErrandWorld.position(who)); }
    @Override void look(BoryaEntity who, Vec3 point) { who.lookForNowSay(point, this); }
    @Override void follow(BoryaEntity who, Vec3 a, Vec3 b, double fraction) { who.lookFar(a.lerp(b, fraction), this); }
    @Override Long site(ServerLevel level, BlockPos pos, Site site) {
        StructureStart start;
        switch (site) {
            case STRONGHOLD: start = building2(level, pos, BuiltinStructures.STRONGHOLD); break;
            case CITY: start = building2(level, pos, BuiltinStructures.ANCIENT_CITY); break;
            case HALL: start = building2(level, pos, "trial_chambers"); break;
            case MINESHAFT: start = building2(level, pos, StructureTags.MINESHAFT); break;
            case PORTAL: start = building2(level, pos, StructureTags.RUINED_PORTAL); break;
            default: return null;
        }
        return start == null ? null : key(start);
    }
    @Override double distanceFromEntrance(BlockPos entrance, BoryaEntity who) {
        return ErrandWorld.bottom(entrance).distanceTo(ErrandWorld.position(who));
    }

    @Override BlockPos bottomOfCanyon(ServerLevel level, BoryaEntity who) { return canyon(level, who); }
    @Override String spawnerType(ServerLevel level, BlockPos pos) { return whoseSpawner(level, pos); }
    @Override String library(ServerLevel level, BoryaEntity who) {
        BlockPos feet = pos(who);
        StructureStart start = building2(level, feet, BuiltinStructures.STRONGHOLD);
        StructurePiece piece = start == null ? null : piece3(start, feet);
        return piece != null && piece.getType() == StructurePieceType.STRONGHOLD_LIBRARY
            ? "l:" + piece.getBoundingBox().getCenter().asLong() : null;
    }
    @Override BlockPos nearbyLava(ServerLevel level, BoryaEntity who) {
        return LandmarkScan.lava(Underground.you(who), player -> player.distanceTo(who),
            player -> player.onGround() && cliff(level, ErrandWorld.block(player)) != null,
            player -> lavaDown(level, ErrandWorld.block(player), ErrandWorld.eyes(player), player),
            () -> lavaDown(level, pos(who), ErrandWorld.eyes(who), who));
    }
    @Override Vec3 midpoint(List<BlockPos> cells) {
        return LandmarkScan.middle(cells, BlockPos::getX, BlockPos::getY, BlockPos::getZ, Vec3::new);
    }
    @Override boolean web(BoryaEntity who) {
        BlockPos feet = pos(who);
        return who.level().getBlockState(feet).is(Blocks.COBWEB) || who.level().getBlockState(feet.above()).is(Blocks.COBWEB);
    }

    static StructureStart building2(ServerLevel world3, BlockPos where, ResourceKey<Structure> which) {
        StructureStart s = world3.structureManager().getStructureWithPieceAt(where, which);
        return s.isValid() ? s : null;
    }

    static StructureStart building2(ServerLevel world3, BlockPos where, TagKey<Structure> genus) {
        StructureStart s = world3.structureManager().getStructureWithPieceAt(where, genus);
        return s.isValid() ? s : null;
    }

    /**
     * Structure by its registry name.
     *
     * <p>Needed for the structures that only exist in later versions: the check stays as written
     * and simply finds nothing when the game has no such structure.
     */
    static StructureStart building2(ServerLevel world3, BlockPos where, String name) {
        for (Structure structure : world3.registryAccess().registryOrThrow(Registries.STRUCTURE)) {
            ResourceLocation key = world3.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure);
            if (key != null && key.getPath().equals(name)) {
                StructureStart s = world3.structureManager().getStructureAt(where, structure);
                if (s.isValid()) {
                    return s;
                }
            }
        }

        return null;
    }

    /** True when the block is the one with this registry name. */
    static boolean block(BlockState state, String name) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals(name);
    }

    /** True when the entity is the one with this registry name. */
    static boolean creature(EntityType<?> type, String name) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath().equals(name);
    }

    /**
     * Value of the block's {@code state} property, or {@code null} when the block has none.
     *
     * <p>Blocks with a multi-step state (trial spawner, vault) describe it as a string property
     * named {@code state}, so tracking works without knowing the block class.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static String state(BlockState state) {
        for (Property propertyValue : state.getProperties()) {
            if (propertyValue.getName().equals("state")) {
                return String.valueOf(state.getValue(propertyValue));
            }
        }

        return null;
    }

    static StructurePiece piece3(StructureStart s, BlockPos where) {
        for (StructurePiece p : s.getPieces()) {
            if (p.getBoundingBox().isInside(where)) {
                return p;
            }
        }

        return null;
    }

    static long key(StructureStart s) {
        return s.getChunkPos().toLong();
    }

    public static boolean inDarkness(Entity who) {
        return who.level().getBiome(who.blockPosition()).is(Biomes.DEEP_DARK);
    }

    public static float quiet(Entity who) {
        return LandmarkScan.quiet(who instanceof BoryaEntity && inDarkness(who));
    }

    @Override boolean hasHallEntrance() { return false; }
    @Override BlockPos unpack(long pos) { return BlockPos.of(pos); }
    @Override double squared(BlockPos a, BlockPos b) { return a.distSqr(b); }
    @Override Vec3 eyes(BoryaEntity who) { return who.getEyePosition(); }
    @Override boolean inSight(ServerLevel world, BoryaEntity who, Vec3 eyes, BlockPos at) {
        return saw22(world, who, eyes, at);
    }
    @Override double squaredToCenter(BlockPos pos, Vec3 eyes) { return center(pos).distanceToSqr(eyes); }

    @Override LandmarkView<BlockPos> inspects(ServerLevel world, BoryaEntity who) {
        BlockPos at = BlockPos.containing(eyes(who));
        MutableBlockPos cursor = new MutableBlockPos();
        Vec3 eye = eyes(who);
        return LandmarkScan.inspect((dx, dy, dz) -> {
            cursor.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
            return marker(world.getBlockState(cursor));
        }, cursor::immutable, Comparator.comparingDouble(pos -> squaredToCenter(pos, eye)));
    }

    private static Marker marker(BlockState s) {
        if (s.isAir()) return null;
        if (s.is(Blocks.SPAWNER)) return Marker.SPAWNER;
        if (s.is(BlockTags.RAILS)) return Marker.RAIL;
        if (s.is(BlockTags.WOODEN_FENCES)) return Marker.SUPPORT;
        if (s.is(Blocks.COBWEB)) return Marker.WEB;
        if (s.is(Blocks.BOOKSHELF)) return Marker.BOOKS;
        if (s.is(Blocks.END_PORTAL_FRAME)) return Marker.FRAME;
        if (s.is(Blocks.SCULK_SHRIEKER)) return Marker.SHRIEKER;
        if (block(s, "trial_spawner")) return Marker.TRIAL;
        if (block(s, "vault")) return Marker.VAULT;
        if (crystal(s)) return Marker.CRYSTAL;
        if (s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.BUDDING_AMETHYST)) return Marker.AMETHYST;
        if (s.is(Blocks.BONE_BLOCK)) return Marker.BONE;
        if (s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN)) return Marker.OBSIDIAN;
        if (s.is(Blocks.MOSSY_COBBLESTONE)) return Marker.MOSS;
        if (s.is(Blocks.SCULK) || s.is(Blocks.SCULK_SENSOR) || s.is(Blocks.SCULK_CATALYST) || s.is(Blocks.SCULK_VEIN)) return Marker.SCULK;
        if (s.is(Blocks.DECORATED_POT)
                || block(s, "waxed_copper_bulb")
                || block(s, "waxed_oxidized_copper_bulb")
                || block(s, "waxed_chiseled_copper")
                || block(s, "chiseled_tuff")
                || block(s, "chiseled_tuff_bricks")) return Marker.HALL;
        return null;
    }

    public static boolean crystal(BlockState s) {
        return s.is(Blocks.AMETHYST_CLUSTER) || s.is(Blocks.LARGE_AMETHYST_BUD) || s.is(Blocks.MEDIUM_AMETHYST_BUD) || s.is(Blocks.SMALL_AMETHYST_BUD);
    }

    static boolean saw22(Level world3, Entity who, Vec3 eye2, BlockPos toward) {
        BlockHitResult hit = world3.clip(new ClipContext(eye2, Vec3.atCenterOf(toward), Block.COLLIDER, Fluid.NONE, who));
        return hit.getType() == Type.MISS || hit.getBlockPos().equals(toward);
    }

    @Override Iterable<AbstractMinecartContainer> carts(ServerLevel world, BoryaEntity who, double radius) {
        return world.getEntitiesOfClass(AbstractMinecartContainer.class, who.getBoundingBox().inflate(radius),
            tr -> tr.isAlive() && tr.getType() == EntityType.CHEST_MINECART);
    }
    @Override double cartDistance(AbstractMinecartContainer cart, BoryaEntity who) { return cart.distanceToSqr(who); }
    @Override boolean unopened(AbstractMinecartContainer tr) { return tr.getLootTable() != null; }
    @Override UUID cartId(AbstractMinecartContainer cart) { return ErrandWorld.id(cart); }
    @Override BlockPos cartPosition(AbstractMinecartContainer cart) { return ErrandWorld.block(cart); }
    @Override boolean cartVisible(ServerLevel world, BoryaEntity who, AbstractMinecartContainer cart) {
        return Underground.sawHis(world, who, cart);
    }
    @Override Underground.Meeting meeting(AbstractMinecartContainer cart, Set<String> tags) {
        return new Underground.Meeting(Underground.Manner.STANDS, Lines.MINE_MINECART, "общее", cart, tags, java.util.Collections.emptySet());
    }
    static Underground.Meeting first(ResourceLocation kind) {
        return new Underground.Meeting(Underground.Manner.FIRST, kind, "общее", null);
    }
    @Override boolean spawner(ServerLevel world, BlockPos pos) { return isSpawner(world.getBlockState(pos)); }
    @Override boolean monsters(ServerLevel world, BlockPos pos, double radius, int maxAge) {
        return !world.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(radius),
            m -> m.isAlive() && m instanceof Enemy && (maxAge < 0 || m.tickCount < maxAge)).isEmpty();
    }

    static BlockPos canyon(ServerLevel world3, BoryaEntity who) {
        return who.onGround() ? canyon(world3, who.blockPosition()) : null;
    }

    public static BlockPos canyon(ServerLevel world3, BlockPos feet) {
        return LandmarkTerrain.canyon((dx, dz) -> bottom(world3, feet.getX() + dx, feet.getY(), feet.getZ() + dz));
    }

    public static BlockPos cliff(ServerLevel world3, BlockPos feet) {
        return LandmarkTerrain.cliff((dx, dz) -> bottom(world3, feet.getX() + dx, feet.getY(), feet.getZ() + dz));
    }

    static BlockPos bottom(ServerLevel world3, int x, int y, int z) {
        MutableBlockPos toward = new MutableBlockPos(x, y - 1, z);
        boolean deep = LandmarkTerrain.deep(() -> {
            if (toward.getY() <= world3.getMinBuildHeight()) return false;
            BlockState state = world3.getBlockState(toward);
            return state.getCollisionShape(world3, toward).isEmpty() && state.getFluidState().isEmpty();
        }, () -> toward.move(0, -1, 0));
        return deep ? toward.immutable() : null;
    }

    private static BlockPos lavaDown(ServerLevel world3, BoryaEntity who) {
        return lavaDown(world3, who.blockPosition(), who.getEyePosition(), who);
    }

    private static BlockPos lavaDown(ServerLevel world3, BlockPos feet, Vec3 eye2, Entity who2) {
        return LandmarkTerrain.lava((dx, dz) -> bottom(world3, feet.getX() + dx, feet.getY(), feet.getZ() + dz),
            bottom -> {
                if (!world3.getFluidState(bottom).is(FluidTags.LAVA)) return false;
                Vec3 top = Vec3.atCenterOf(bottom).add(0.0, 0.6, 0.0);
                return world3.clip(new ClipContext(eye2, top, Block.COLLIDER, Fluid.NONE, who2)).getType() == Type.MISS;
            });
    }

    static boolean huge(ServerLevel world3, BoryaEntity who) {
        return huge(world3, who.getEyePosition(), who);
    }

    public static boolean huge(ServerLevel world3, Vec3 eye2, Entity who) {
        BlockPos ts = BlockPos.containing(eye2);
        MutableBlockPos toward = new MutableBlockPos();
        return LandmarkTerrain.chamber(ray(world3, who, eye2, new Vec3(0.0, 1.0, 0.0), 40.0), (dx, dy, dz) -> {
            toward.set(ts.getX() + dx, ts.getY() + dy, ts.getZ() + dz);
            return world3.getBlockState(toward).isAir();
        });
    }

    private static double ray(ServerLevel world3, Entity who, Vec3 offFrom, Vec3 whereTo, double far) {
        BlockHitResult hit = world3.clip(
            new ClipContext(
                offFrom, offFrom.add(whereTo.scale(far)), Block.COLLIDER, Fluid.NONE, who
            )
        );
        return hit.getType() == Type.MISS ? far : hit.getLocation().distanceTo(offFrom);
    }

    public static String whoseSpawner(Level world3, BlockPos where) {
        return world3.getBlockEntity(where) instanceof SpawnerBlockEntity with ? whose(with) : null;
    }

    static String whose(SpawnerBlockEntity with) {
        CompoundTag tr = with.getSpawner().save(new CompoundTag());
        String id = tr.getCompound("SpawnData").getCompound("entity").getString("id");
        return id.isEmpty() ? null : id;
    }

    @Override Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
    @Override BlockPos adjacent(BlockPos pos, Direction dir, int dy) { return pos.relative(dir).above(dy); }
    @Override boolean rail(ServerLevel world, BlockPos pos) { return world.getBlockState(pos).is(BlockTags.RAILS); }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override boolean amethystUnder(BoryaEntity who) {
        BlockState under = who.level().getBlockState(who.blockPosition().below());
        return under.is(Blocks.AMETHYST_BLOCK) || under.is(Blocks.BUDDING_AMETHYST);
    }
    @Override Boolean active(ServerLevel world, BlockPos pos, boolean isTrial) {
        BlockState s = world.getBlockState(pos);
        if (!block(s, isTrial ? "trial_spawner" : "vault")) return null;
        return (isTrial ? "active" : "unlocking").equals(state(s));
    }
    @Override String positionText(BlockPos pos) { return net.donila.friend.platform.PositionText.format(pos); }

    static boolean inGeode(ServerLevel world, BoryaEntity who) {
        BlockPos feet = ErrandWorld.block(who);
        if (blockGeode(world.getBlockState(feet.below())) || blockGeode(world.getBlockState(feet))) return true;
        BlockPos head = feet.above();
        return LandmarkScan.geode(Direction.values(), (dir, distance) -> {
            BlockState s = world.getBlockState(head.relative(dir, distance));
            return s.isAir() ? null : blockGeode(s);
        });
    }

    static boolean blockGeode(BlockState s) {
        return s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.BUDDING_AMETHYST) || s.is(Blocks.CALCITE) || s.is(Blocks.SMOOTH_BASALT) || crystal(s);
    }

    static final class Encounter {
        final Mob mob;
        final ResourceLocation kind;
        Encounter(Mob mob) {
            this.mob = mob;
            kind = LandmarkScan.warning(mob instanceof Slime, mob instanceof MagmaCube,
                creature(mob.getType(), "breeze"), mob.getType() == EntityType.WARDEN,
                Lines.MINE_SLIME, Lines.MINE_BREEZE, Lines.MINE_WARDEN);
        }
    }

    public static boolean noticed(BoryaEntity who, Mob mob, Object source) {
        return LandmarkEvents.noticed(who, new Encounter(mob), source);
    }

    public static void underKey() { LandmarkEvents.register(); }
    static boolean client(Level world) { return world.isClientSide; }
    static boolean server(Level world) { return world instanceof ServerLevel; }
    static boolean cart(Entity entity) { return entity.getType() == EntityType.CHEST_MINECART; }
    static InteractionResult pass() { return InteractionResult.PASS; }
    static boolean isSpawner(BlockState state) { return state.is(Blocks.SPAWNER); }
    static String spawnerId(net.minecraft.world.level.block.entity.BlockEntity block) {
        return block instanceof SpawnerBlockEntity ? whose((SpawnerBlockEntity)block) : null;
    }
    static boolean infested(Level world, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof InfestedBlock && building2((ServerLevel)world, pos, BuiltinStructures.STRONGHOLD) != null;
    }
    static Iterable<BoryaEntity> near(Level world, BlockPos pos, double radius) {
        return world.getEntitiesOfClass(BoryaEntity.class, new AABB(pos).inflate(radius));
    }
    static boolean eye(Player player, net.minecraft.world.InteractionHand hand) {
        return player.getItemInHand(hand).getItem() == Items.ENDER_EYE;
    }
    static boolean lighter(Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        return held.getItem() == Items.FLINT_AND_STEEL || held.getItem() == Items.FIRE_CHARGE;
    }

    static final class Portal {
        final Level world;
        final BlockHitResult hit;
        BlockPos pos, found;
        boolean edge;
        long expires;

        Portal(Level world, BlockHitResult hit) {
            this.world = world;
            this.hit = hit;
            this.pos = hit.getBlockPos();
        }
        long now() { return world.getGameTime(); }
        void next() { pos = pos.relative(hit.getDirection()); }
        boolean frame() {
            BlockState state = world.getBlockState(pos);
            return state.is(Blocks.END_PORTAL_FRAME) && !state.getValue(EndPortalFrameBlock.HAS_EYE);
        }
        boolean search(int radius) {
            found = LandmarkEvents.firstPortal(BlockPos.betweenClosed(pos.offset(-radius, -radius, -radius), pos.offset(radius, radius, radius)),
                cell -> world.getBlockState(cell).is(edge ? Blocks.END_PORTAL : Blocks.NETHER_PORTAL), BlockPos::immutable);
            return found != null;
        }
    }

    public static boolean bySpawner(BoryaEntity who, BlockPos place) {
        return who.building22().byActiveSpawner(pos -> ErrandWorld.center(pos).distanceTo(ErrandWorld.bottom(place)),
            pos -> isSpawner(who.level().getBlockState(pos)));
    }

    public void save(CompoundTag tag) { saveLandmarks(new CompanionTag(tag)); }
    public void load(CompoundTag tag) { readLandmarks(new CompanionTag(tag)); }
}
