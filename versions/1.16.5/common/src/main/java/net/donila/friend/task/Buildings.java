/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.task.LandmarkScan.Marker;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.shim.Vecs;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Underground;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.EndPortalFrameBlock;
import net.minecraft.block.InfestedBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.StorageMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.StructureFeature;

public final class Buildings extends LandmarkInspection<ServerWorld, BlockPos, Vec3d, Direction, StorageMinecartEntity> {
    @Override ServerWorld world(BoryaEntity who) { return MinePort.server(who); }
    @Override BlockPos pos(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override long pack(BlockPos pos) { return pos.asLong(); }
    @Override Vec3d center(BlockPos pos) { return ErrandWorld.center(pos); }
    @Override Vec3d railPoint(BlockPos pos) { return ErrandWorld.bottom(pos).add(0, 0.1, 0); }
    @Override Vec3d playerPosition(BoryaEntity who) {
        PlayerEntity player = Underground.you(who);
        return player == null ? null : ErrandWorld.position(player);
    }
    @Override double distance(Vec3d from, Vec3d to) { return from.distanceTo(to); }
    @Override double goalDistance(BoryaEntity who) { return ErrandWorld.bottom(who.goalsMove()).distanceTo(ErrandWorld.position(who)); }
    @Override void look(BoryaEntity who, Vec3d point) { who.lookForNowSay(point, this); }
    @Override void follow(BoryaEntity who, Vec3d a, Vec3d b, double fraction) { who.lookFar(Vecs.lerp(a, b, fraction), this); }
    @Override Long site(ServerWorld level, BlockPos pos, Site site) {
        StructureStart start;
        switch (site) {
            case STRONGHOLD: start = building2(level, pos, StructureFeature.STRONGHOLD); break;
            case MINESHAFT: start = building2(level, pos, StructureFeature.MINESHAFT); break;
            case PORTAL: start = building2(level, pos, StructureFeature.RUINED_PORTAL); break;
            default: return null;
        }
        return start == null ? null : key(start);
    }
    @Override double distanceFromEntrance(BlockPos entrance, BoryaEntity who) {
        return ErrandWorld.bottom(entrance).distanceTo(ErrandWorld.position(who));
    }

    @Override BlockPos bottomOfCanyon(ServerWorld level, BoryaEntity who) { return canyon(level, who); }
    @Override String spawnerType(ServerWorld level, BlockPos pos) { return whoseSpawner(level, pos); }
    @Override String library(ServerWorld level, BoryaEntity who) {
        BlockPos feet = pos(who);
        StructureStart start = building2(level, feet, StructureFeature.STRONGHOLD);
        StructurePiece piece = start == null ? null : piece3(start, feet);
        return piece != null && piece.getType() == StructurePieceType.STRONGHOLD_LIBRARY
            ? "l:" + new BlockPos(piece.getBoundingBox().getCenter()).asLong() : null;
    }
    @Override BlockPos nearbyLava(ServerWorld level, BoryaEntity who) {
        return LandmarkScan.lava(Underground.you(who), player -> player.distanceTo(who),
            player -> player.isOnGround() && cliff(level, ErrandWorld.block(player)) != null,
            player -> lavaDown(level, ErrandWorld.block(player), ErrandWorld.eyes(player), player),
            () -> lavaDown(level, pos(who), ErrandWorld.eyes(who), who));
    }
    @Override Vec3d midpoint(List<BlockPos> cells) {
        return LandmarkScan.middle(cells, BlockPos::getX, BlockPos::getY, BlockPos::getZ, Vec3d::new);
    }
    @Override boolean web(BoryaEntity who) {
        BlockPos feet = pos(who);
        return who.getEntityWorld().getBlockState(feet).isOf(Blocks.COBWEB) || who.getEntityWorld().getBlockState(feet.up()).isOf(Blocks.COBWEB);
    }

    static StructureStart building2(ServerWorld world3, BlockPos where, StructureFeature<?> which) {
        if (which == null) {
            return null;
        }
        StructureStart<?> s = world3.getStructureAccessor().getStructureAt(where, true, which);
        return s != null && s.hasChildren() ? s : null;
    }

    static StructurePiece piece3(StructureStart s, BlockPos where) {
        for (Object o : s.getChildren()) {
            StructurePiece p = (StructurePiece)o;
            if (!p.getBoundingBox().contains((Vec3i)where)) continue;
            return p;
        }
        return null;
    }

    static long key(StructureStart s) {
        return new net.minecraft.util.math.ChunkPos(s.getChunkX(), s.getChunkZ()).toLong();
    }

    public static boolean inDarkness(Entity who) {
        // 1.16.5: биома deep_dark нет.
        return false;
    }

    public static float quiet(Entity who) {
        return LandmarkScan.quiet(who instanceof BoryaEntity && inDarkness(who));
    }

    @Override boolean hasHallEntrance() { return false; }
    @Override BlockPos unpack(long pos) { return BlockPos.fromLong(pos); }
    @Override double squared(BlockPos a, BlockPos b) { return a.getSquaredDistance(b); }
    @Override Vec3d eyes(BoryaEntity who) { return new Vec3d(who.getX(), who.getEyeY(), who.getZ()); }
    @Override boolean inSight(ServerWorld world, BoryaEntity who, Vec3d eyes, BlockPos at) {
        return saw22(world, who, eyes, at);
    }
    @Override double squaredToCenter(BlockPos pos, Vec3d eyes) { return center(pos).squaredDistanceTo(eyes); }

    @Override LandmarkView<BlockPos> inspects(ServerWorld world, BoryaEntity who) {
        BlockPos at = new BlockPos(eyes(who));
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        Vec3d eye = eyes(who);
        return LandmarkScan.inspect((dx, dy, dz) -> {
            cursor.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
            return marker(world.getBlockState(cursor));
        }, cursor::toImmutable, Comparator.comparingDouble(pos -> squaredToCenter(pos, eye)));
    }

    private static Marker marker(BlockState s) {
        if (s.isAir()) return null;
        if (s.isOf(Blocks.SPAWNER)) return Marker.SPAWNER;
        if (s.getBlock().isIn(BlockTags.RAILS)) return Marker.RAIL;
        if (s.getBlock().isIn(BlockTags.WOODEN_FENCES)) return Marker.SUPPORT;
        if (s.isOf(Blocks.COBWEB)) return Marker.WEB;
        if (s.isOf(Blocks.BOOKSHELF)) return Marker.BOOKS;
        if (s.isOf(Blocks.END_PORTAL_FRAME)) return Marker.FRAME;
        if (s.isOf(Blocks.BONE_BLOCK)) return Marker.BONE;
        if (s.isOf(Blocks.OBSIDIAN) || s.isOf(Blocks.CRYING_OBSIDIAN)) return Marker.OBSIDIAN;
        if (s.isOf(Blocks.MOSSY_COBBLESTONE)) return Marker.MOSS;
        return null;
    }

    public static boolean crystal(BlockState s) {
        // 1.16.5: аметистовых кристаллов/почек нет — вырезано.
        return false;
    }

    static boolean saw22(World world3, Entity who, Vec3d eye2, BlockPos toward) {
        BlockHitResult hit = world3.raycast(new RaycastContext(eye2, Vec3d.ofCenter((Vec3i)toward), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(toward);
    }

    @Override Iterable<StorageMinecartEntity> carts(ServerWorld world, BoryaEntity who, double radius) {
        return world.getEntitiesByClass(StorageMinecartEntity.class, who.getBoundingBox().expand(radius),
            tr -> tr.isAlive() && tr.getType() == EntityType.CHEST_MINECART);
    }
    @Override double cartDistance(StorageMinecartEntity cart, BoryaEntity who) { return cart.squaredDistanceTo(who); }
    @Override boolean unopened(StorageMinecartEntity tr) { return true; }
    @Override UUID cartId(StorageMinecartEntity cart) { return ErrandWorld.id(cart); }
    @Override BlockPos cartPosition(StorageMinecartEntity cart) { return ErrandWorld.block(cart); }
    @Override boolean cartVisible(ServerWorld world, BoryaEntity who, StorageMinecartEntity cart) {
        return Underground.sawHis(world, who, cart);
    }
    @Override Underground.Meeting meeting(StorageMinecartEntity cart, Set<String> tags) {
        return new Underground.Meeting(Underground.Manner.STANDS, Lines.MINE_MINECART, "общее", cart, tags, java.util.Collections.emptySet());
    }
    static Underground.Meeting first(Identifier kind) {
        return new Underground.Meeting(Underground.Manner.FIRST, kind, "общее", null);
    }
    @Override boolean spawner(ServerWorld world, BlockPos pos) { return isSpawner(world.getBlockState(pos)); }
    @Override boolean monsters(ServerWorld world, BlockPos pos, double radius, int maxAge) {
        return !world.getEntitiesByClass(MobEntity.class, new Box(pos).expand(radius),
            m -> m.isAlive() && m instanceof Monster && (maxAge < 0 || m.age < maxAge)).isEmpty();
    }

    static BlockPos canyon(ServerWorld world3, BoryaEntity who) {
        return who.isOnGround() ? Buildings.canyon(world3, who.getBlockPos()) : null;
    }

    public static BlockPos canyon(ServerWorld world3, BlockPos feet) {
        return LandmarkTerrain.canyon((dx, dz) -> bottom(world3, feet.getX() + dx, feet.getY(), feet.getZ() + dz));
    }

    public static BlockPos cliff(ServerWorld world3, BlockPos feet) {
        return LandmarkTerrain.cliff((dx, dz) -> bottom(world3, feet.getX() + dx, feet.getY(), feet.getZ() + dz));
    }

    static BlockPos bottom(ServerWorld world3, int x, int y, int z) {
        BlockPos.Mutable toward = new BlockPos.Mutable(x, y - 1, z);
        boolean deep = LandmarkTerrain.deep(() -> {
            if (toward.getY() <= 0) return false;
            BlockState state = world3.getBlockState(toward);
            return state.getCollisionShape(world3, toward).isEmpty() && state.getFluidState().isEmpty();
        }, () -> toward.move(0, -1, 0));
        return deep ? toward.toImmutable() : null;
    }

    private static BlockPos lavaDown(ServerWorld world3, BoryaEntity who) {
        return Buildings.lavaDown(world3, who.getBlockPos(), new Vec3d(who.getX(), who.getEyeY(), who.getZ()), (Entity)who);
    }

    private static BlockPos lavaDown(ServerWorld world3, BlockPos feet, Vec3d eye2, Entity who2) {
        return LandmarkTerrain.lava((dx, dz) -> bottom(world3, feet.getX() + dx, feet.getY(), feet.getZ() + dz),
            bottom -> {
                if (!world3.getFluidState(bottom).isIn(FluidTags.LAVA)) return false;
                Vec3d top = Vec3d.ofCenter(bottom).add(0.0, 0.6, 0.0);
                return world3.raycast(new RaycastContext(eye2, top, RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE, who2)).getType() == HitResult.Type.MISS;
            });
    }

    static boolean huge(ServerWorld world3, BoryaEntity who) {
        return Buildings.huge(world3, new Vec3d(who.getX(), who.getEyeY(), who.getZ()), (Entity)who);
    }

    public static boolean huge(ServerWorld world3, Vec3d eye2, Entity who) {
        BlockPos ts = new BlockPos(eye2);
        BlockPos.Mutable toward = new BlockPos.Mutable();
        return LandmarkTerrain.chamber(ray(world3, who, eye2, new Vec3d(0.0, 1.0, 0.0), 40.0), (dx, dy, dz) -> {
            toward.set(ts.getX() + dx, ts.getY() + dy, ts.getZ() + dz);
            return world3.getBlockState(toward).isAir();
        });
    }

    private static double ray(ServerWorld world3, Entity who, Vec3d offFrom, Vec3d whereTo, double far) {
        BlockHitResult hit = world3.raycast(new RaycastContext(offFrom, offFrom.add(whereTo.multiply(far)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, who));
        return hit.getType() == HitResult.Type.MISS ? far : hit.getPos().distanceTo(offFrom);
    }

    public static String whoseSpawner(World world3, BlockPos where) {
        BlockEntity blockEntity = world3.getBlockEntity(where);
        if (!(blockEntity instanceof MobSpawnerBlockEntity)) {
            return null;
        }
        MobSpawnerBlockEntity with = (MobSpawnerBlockEntity)blockEntity;
        return Buildings.whose(with);
    }

    static String whose(MobSpawnerBlockEntity with) {
        NbtCompound tr = with.getLogic().toTag(new NbtCompound());
        String id = tr.getCompound("SpawnData").getCompound("entity").getString("id");
        return id.isEmpty() ? null : id;
    }

    @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    @Override BlockPos adjacent(BlockPos pos, Direction dir, int dy) { return pos.offset(dir).up(dy); }
    @Override boolean rail(ServerWorld world, BlockPos pos) { return world.getBlockState(pos).isIn(BlockTags.RAILS); }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override boolean amethystUnder(BoryaEntity who) {
        return false;
    }
    @Override Boolean active(ServerWorld world, BlockPos pos, boolean isTrial) {
        return null;
    }
    @Override String positionText(BlockPos pos) { return net.donila.friend.platform.PositionText.format(pos); }

    static boolean inGeode(ServerWorld world, BoryaEntity who) {
        BlockPos feet = ErrandWorld.block(who);
        if (blockGeode(world.getBlockState(feet.down())) || blockGeode(world.getBlockState(feet))) return true;
        BlockPos head = feet.up();
        return LandmarkScan.geode(Direction.values(), (dir, distance) -> {
            BlockState s = world.getBlockState(head.offset(dir, distance));
            return s.isAir() ? null : blockGeode(s);
        });
    }

    static boolean blockGeode(BlockState s) {
        return s.isOf(Blocks.BASALT) || Buildings.crystal(s);
    }

    static final class Encounter {
        final MobEntity mob;
        final Identifier kind;
        Encounter(MobEntity mob) {
            this.mob = mob;
            kind = LandmarkScan.warning(mob instanceof SlimeEntity, mob instanceof MagmaCubeEntity,
                false, false,
                Lines.MINE_SLIME, Lines.MINE_BREEZE, Lines.MINE_WARDEN);
        }
    }

    public static boolean noticed(BoryaEntity who, MobEntity mob, Object source) {
        return LandmarkEvents.noticed(who, new Encounter(mob), source);
    }

    public static void underKey() { LandmarkEvents.register(); }
    static boolean client(World world) { return world.isClient; }
    static boolean server(World world) { return world instanceof ServerWorld; }
    static boolean cart(Entity entity) { return entity.getType() == EntityType.CHEST_MINECART; }
    static ActionResult pass() { return ActionResult.PASS; }
    static boolean isSpawner(BlockState state) { return state.isOf(Blocks.SPAWNER); }
    static String spawnerId(BlockEntity block) {
        return block instanceof MobSpawnerBlockEntity ? whose((MobSpawnerBlockEntity)block) : null;
    }
    static boolean infested(World world, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof InfestedBlock && building2((ServerWorld)world, pos, StructureFeature.STRONGHOLD) != null;
    }
    static Iterable<BoryaEntity> near(World world, BlockPos pos, double radius) {
        return world.getNonSpectatingEntities(BoryaEntity.class, new Box(pos).expand(radius));
    }
    static boolean eye(PlayerEntity player, net.minecraft.util.Hand hand) {
        return player.getStackInHand(hand).getItem() == Items.ENDER_EYE;
    }
    static boolean lighter(PlayerEntity player, net.minecraft.util.Hand hand) {
        ItemStack held = player.getStackInHand(hand);
        return held.getItem() == Items.FLINT_AND_STEEL || held.getItem() == Items.FIRE_CHARGE;
    }

    static final class Portal {
        final World world;
        final BlockHitResult hit;
        BlockPos pos, found;
        boolean edge;
        long expires;

        Portal(World world, BlockHitResult hit) {
            this.world = world;
            this.hit = hit;
            this.pos = hit.getBlockPos();
        }
        long now() { return world.getTime(); }
        void next() { pos = pos.offset(hit.getSide()); }
        boolean frame() {
            BlockState state = world.getBlockState(pos);
            return state.isOf(Blocks.END_PORTAL_FRAME) && !state.get(EndPortalFrameBlock.EYE);
        }
        boolean search(int radius) {
            found = LandmarkEvents.firstPortal(BlockPos.iterate(pos.add(-radius, -radius, -radius), pos.add(radius, radius, radius)),
                cell -> world.getBlockState(cell).isOf(edge ? Blocks.END_PORTAL : Blocks.NETHER_PORTAL), BlockPos::toImmutable);
            return found != null;
        }
    }

    public static boolean bySpawner(BoryaEntity who, BlockPos place) {
        return who.building22().byActiveSpawner(pos -> ErrandWorld.center(pos).distanceTo(ErrandWorld.bottom(place)),
            pos -> isSpawner(who.getEntityWorld().getBlockState(pos)));
    }

    public void save(NbtCompound tag) { saveLandmarks(new CompanionTag(tag)); }
    public void load(NbtCompound tag) { readLandmarks(new CompanionTag(tag)); }
}
