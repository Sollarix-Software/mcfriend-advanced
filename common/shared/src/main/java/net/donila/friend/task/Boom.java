package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.donila.friend.perception.Weather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Boom extends BlastResponse {
    public ResourceLocation kind() { return kind; }
}

abstract class BlastInputs {
    ResourceLocation kind, what;
    Vec3 where;
    BlockPos bed, sheltered2, placedTntBlock, target, cell;
    Entity tnt, candidate;
    MinecartTNT placedCart;
    Player setFire, viewer;

    static boolean explosion(Ears.Sound sound) { return sound.thisName(GameEvent.EXPLODE); }
    static boolean lightning(Ears.Sound sound) { return sound.thisName(GameEvent.LIGHTNING_STRIKE); }
    static boolean creeper(Entity who) { return who instanceof Creeper; }
    static boolean removed(Entity who) { return who.isRemoved(); }
    static boolean underRoof(BoryaEntity who) {
        return Where.underRoof((ServerLevel) ErrandWorld.level(who), ErrandWorld.block(who));
    }

    static boolean standing(BoryaEntity who) { return who.onGround(); }
    static Vec3 gaze(BoryaEntity who) { return who.getViewVector(1.0F); }
    static void jump(BoryaEntity who, double x, double y, double z) {
        who.setDeltaMovement(x, y, z);
        who.hasImpulse = true;
    }

    static final class River {
        final Level level;
        final MutableBlockPos pos = new MutableBlockPos();
        River(BoryaEntity who) { level = ErrandWorld.level(who); }

        boolean water(int x, int z) {
            if (!level.hasChunk(x >> 4, z >> 4)) return false;
            pos.set(x, level.getHeight(Types.WORLD_SURFACE, x, z) - 1, z);
            return level.getFluidState(pos).is(FluidTags.WATER) && level.getBiome(pos).is(BiomeTags.IS_RIVER);
        }
    }

    static final class Refuge {
        final Spots.Columns columns;
        final Player owner;
        BlockPos point;

        Refuge(BoryaEntity who) {
            columns = Spots.of(ErrandWorld.level(who));
            owner = player(who);
        }
    }

    static BlockPos ground(BoryaEntity who, int x, int z, int range) {
        return Spots.ground(ErrandWorld.level(who), x, z, ErrandWorld.block(who).getY(), range, range, who.getBbHeight());
    }

    static Iterable<BlockPos> around(BlockPos center, int radius, int height) {
        return BlockPos.betweenClosed(center.offset(-radius, -height, -radius), center.offset(radius, height, radius));
    }

    static boolean bedBlock(BoryaEntity who, BlockPos pos) {
        return ErrandWorld.level(who).getBlockState(pos).getBlock() instanceof BedBlock;
    }

    static BlockPos fixed(BlockPos pos) { return pos.immutable(); }

    static boolean underRain(BoryaEntity who, BlockPos cell) {
        Level world3 = who.level();
        return Weather.falls(world3, cell) == Precipitation.RAIN || Weather.falls(world3, cell.above()) == Precipitation.RAIN;
    }

    static Player player(BoryaEntity who) {
        return who.nearbyOwner(64.0);
    }

    static boolean burns(Entity who2) {
        return who2 instanceof PrimedTnt tnt && tnt.isAlive();
    }

    BlockPos bedTarget(BoryaEntity who) {
        return BlastResponse.besideBed(net.minecraft.core.Direction.Plane.HORIZONTAL, side -> Spots.ground(
            who.level(), bed.getX() + side.getStepX(), bed.getZ() + side.getStepZ(),
            bed.getY(), 2, 2, who.getBbHeight()));
    }

    static boolean active(Entity who2) {
        return who2.isAlive() && (who2 instanceof PrimedTnt || (who2 instanceof MinecartTNT minecart && minecart.isPrimed()));
    }

    static int fuseTicks(Entity who2) {
        if (who2 instanceof PrimedTnt tr) {
            return tr.getFuse();
        }
        return who2 instanceof MinecartTNT m ? m.getFuse() : 80;
    }

    static Player owner(Entity tnt, Entity fromEvent) {
        if (fromEvent instanceof Player player) {
            return player;
        }
        return tnt instanceof PrimedTnt tr && tr.getOwner() instanceof Player player ? player : null;
    }

    static Entity ourFuse(BoryaEntity who, Ears.Sound sound) {
        return sound.thisName(GameEvent.PRIME_FUSE)
            ? closest(who, new AABB(BlockPos.containing(sound.where())).inflate(2.0), sound.who2()) : null;
    }

    static Entity findFuse(BoryaEntity who) {
        return closest(who, who.getBoundingBox().inflate(BlastResponse.FUSE_FAR), null);
    }

    private static Entity closest(BoryaEntity who, AABB box, Entity source) {
        return BlastResponse.selectFuse(who.level().getEntities(who, box,
                entity -> active(entity) && entity.distanceTo(who) <= BlastResponse.FUSE_FAR),
            entity -> source instanceof Player && owner(entity, null) == source,
            entity -> entity.distanceToSqr(who));
    }

    private static boolean isTnt(BoryaEntity who, BlockPos where) {
        return where != null && who.level().getBlockState(where).is(Blocks.TNT);
    }

    static boolean isPlacedTnt(BoryaEntity who, Ears.Sound z2) {
        return BlastResponse.placement(z2.where().distanceTo(who.position()), z2.thisName(GameEvent.ENTITY_PLACE),
            () -> unlitCart(z2.placedCart()), z2.thisName(GameEvent.BLOCK_PLACE),
            () -> isTnt(who, BlockPos.containing(z2.where())));
    }

    private static boolean unlitCart(MinecartTNT cart) {
        return cart != null && cart.isAlive() && !cart.isPrimed();
    }

    boolean placedTntExists(BoryaEntity who) {
        return this.placedCart != null ? unlitCart(this.placedCart) : isTnt(who, this.placedTntBlock);
    }

    void recordPlacement(Ears.Sound sound) {
        this.placedCart = sound.placedCart();
        this.placedTntBlock = this.placedCart == null ? BlockPos.containing(sound.where()) : null;
        this.setFire = sound.who2() instanceof Player player ? player : null;
        this.where = placedCart != null ? placedCart.getBoundingBox().getCenter() : Vec3.atCenterOf(placedTntBlock);
    }
}
