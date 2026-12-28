package net.donila.friend.task;
import net.donila.friend.shim.ServerValues;
import net.minecraft.world.event.GameEvent;

import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.perception.Weather;
import net.donila.friend.task.Spots;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.block.Blocks;

public final class Boom extends BlastResponse {
    public Identifier kind() { return kind; }
}

abstract class BlastInputs {
    Identifier kind, what;
    Vec3d where;
    BlockPos bed, sheltered2, placedTntBlock, target, cell;
    Entity tnt, candidate;
    TntMinecartEntity placedCart;
    PlayerEntity setFire, viewer;

    static boolean explosion(Ears.Sound sound) { return sound.thisName(GameEvent.EXPLODE); }
    static boolean lightning(Ears.Sound sound) { return sound.thisName(GameEvent.LIGHTNING_STRIKE); }
    static boolean creeper(Entity who) { return who instanceof CreeperEntity; }
    static boolean removed(Entity who) { return who.removed; }
    static boolean underRoof(BoryaEntity who) {
        return Where.underRoof((ServerWorld) ErrandWorld.level(who), ErrandWorld.block(who));
    }

    static boolean standing(BoryaEntity who) { return who.isOnGround(); }
    static Vec3d gaze(BoryaEntity who) { return who.getRotationVec(1.0F); }
    static void jump(BoryaEntity who, double x, double y, double z) {
        who.setVelocity(x, y, z);
        who.velocityDirty = true;
    }

    static final class River {
        final World level;
        final BlockPos.Mutable pos = new BlockPos.Mutable();
        River(BoryaEntity who) { level = ErrandWorld.level(who); }

        boolean water(int x, int z) {
            if (!level.isChunkLoaded(x >> 4, z >> 4)) return false;
            pos.set(x, level.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, z);
            return level.getFluidState(pos).isIn(FluidTags.WATER) && level.getBiome(pos).getCategory() == Biome.Category.RIVER;
        }
    }

    static final class Refuge {
        final Spots.Columns columns;
        final PlayerEntity owner;
        BlockPos point;

        Refuge(BoryaEntity who) {
            columns = Spots.of(ErrandWorld.level(who));
            owner = player(who);
        }
    }

    static BlockPos ground(BoryaEntity who, int x, int z, int range) {
        return Spots.ground(ErrandWorld.level(who), x, z, ErrandWorld.block(who).getY(), range, range, who.getHeight());
    }

    static Iterable<BlockPos> around(BlockPos center, int radius, int height) {
        return BlockPos.iterate(center.add(-radius, -height, -radius), center.add(radius, height, radius));
    }

    static boolean bedBlock(BoryaEntity who, BlockPos pos) {
        return ErrandWorld.level(who).getBlockState(pos).getBlock() instanceof BedBlock;
    }

    static BlockPos fixed(BlockPos pos) { return pos.toImmutable(); }

    static boolean underRain(BoryaEntity who, BlockPos cell) {
        World world3 = who.getEntityWorld();
        return Weather.falls(world3, cell) == Biome.Precipitation.RAIN || Weather.falls(world3, cell.up()) == Biome.Precipitation.RAIN;
    }

    static PlayerEntity player(BoryaEntity who) {
        return who.nearbyOwner(64.0);
    }

    static boolean burns(Entity who2) {
        TntEntity tnt;
        return who2 instanceof TntEntity && (tnt = (TntEntity)who2).isAlive();
    }

    BlockPos bedTarget(BoryaEntity who) {
        return BlastResponse.besideBed(Direction.Type.HORIZONTAL, side -> Spots.ground(
            who.getEntityWorld(), bed.getX() + side.getOffsetX(), bed.getZ() + side.getOffsetZ(),
            bed.getY(), 2, 2, who.getHeight()));
    }

    static boolean active(Entity entity) {
        return entity.isAlive() && (entity instanceof TntEntity
            || entity instanceof TntMinecartEntity && ((TntMinecartEntity)entity).isPrimed());
    }

    static int fuseTicks(Entity entity) {
        if (entity instanceof TntEntity) return ((TntEntity)entity).getFuse();
        return entity instanceof TntMinecartEntity ? ServerValues.fuse((TntMinecartEntity)entity) : 80;
    }

    static PlayerEntity owner(Entity tnt, Entity event) {
        if (event instanceof PlayerEntity) return (PlayerEntity)event;
        Entity source = tnt instanceof TntEntity ? ((TntEntity)tnt).getCausingEntity() : null;
        return source instanceof PlayerEntity ? (PlayerEntity)source : null;
    }

    static Entity ourFuse(BoryaEntity who, Ears.Sound sound) {
        return sound.thisName(GameEvent.PRIME_FUSE)
            ? closest(who, new Box(new BlockPos(sound.where())).expand(2.0), sound.who2()) : null;
    }

    static Entity findFuse(BoryaEntity who) {
        return closest(who, who.getBoundingBox().expand(BlastResponse.FUSE_FAR), null);
    }

    private static Entity closest(BoryaEntity who, Box box, Entity source) {
        return BlastResponse.selectFuse(who.getEntityWorld().getOtherEntities(who, box,
                entity -> active(entity) && entity.distanceTo(who) <= BlastResponse.FUSE_FAR),
            entity -> source instanceof PlayerEntity && owner(entity, null) == source,
            entity -> entity.squaredDistanceTo(who));
    }

    static boolean isPlacedTnt(BoryaEntity who, Ears.Sound sound) {
        return BlastResponse.placement(sound.where().distanceTo(who.getPos()), false, () -> false,
            sound.thisName(GameEvent.BLOCK_PLACE),
            () -> who.getEntityWorld().getBlockState(new BlockPos(sound.where())).isOf(Blocks.TNT));
    }

    boolean placedTntExists(BoryaEntity who) {
        return placedTntBlock != null && who.getEntityWorld().getBlockState(placedTntBlock).isOf(Blocks.TNT);
    }

    void recordPlacement(Ears.Sound sound) {
        placedTntBlock = new BlockPos(sound.where());
        setFire = sound.who2() instanceof PlayerEntity ? (PlayerEntity)sound.who2() : null;
        where = ErrandWorld.center(placedTntBlock);
    }
}
