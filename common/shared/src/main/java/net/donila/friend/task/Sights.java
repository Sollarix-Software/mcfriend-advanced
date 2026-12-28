package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class Sights {
    static final double FLOOR = 60.0;

    private Sights() {
    }

    static boolean alive(Entity who2) {
        return who2.isAlive() && (who2 instanceof Animal || Lines.know(who2)) && !Threat.threat(who2) && !Lines.afraid(who2);
    }

    static boolean saw22(Entity who, Entity whomGen) {
        return saw22(who, who.getEyePosition(), whomGen);
    }

    public static boolean sawYouDat(Entity who, Entity you) {
        return saw22(who, you);
    }

    static BlockPos fromWhereSaw(BoryaEntity who, Entity you) {
        return Spots.near(
            who.level(), Spots.of(who.level()), you.blockPosition(), 2, 4, 4, 3, who.blockPosition(), who.getBbHeight(), place3 -> sawFromThere(who, place3, you)
        );
    }

    public static boolean beforeEye(Entity who, Vec3 point) {
        Vec3 to = point.subtract(who.getEyePosition());
        return SightSurvey.inCone(to.length(), who.getViewVector(1.0F).dot(to));
    }

    static boolean saw2(Entity who, Entity whomGen) {
        return beforeEye(who, whomGen.getBoundingBox().getCenter()) && saw22(who, whomGen);
    }

    static boolean sawParts(Entity who, Entity whomGen) {
        return visible(who, whomGen, SightSurvey.View.CONE);
    }

    static boolean sawParts2(Entity who, Entity whomGen) {
        return visible(who, whomGen, SightSurvey.View.ANY);
    }

    static boolean sawPartsAhead(Entity who, Entity whomGen) {
        return visible(who, whomGen, SightSurvey.View.AHEAD);
    }

    private static boolean visible(Entity who, Entity target, SightSurvey.View view) {
        if (target.level() != who.level()) return false;
        Vec3 eye = who.getEyePosition();
        return SightSurvey.visible(view, point2(target.getBoundingBox()), who.getYHeadRot(),
            point -> point.x - eye.x, point -> point.z - eye.z,
            point -> beforeEye(who, point), point -> sawPoint2(who, eye, point));
    }

    private static List<Vec3> point2(AABB box) {
        AABB inside = box.deflate(0.1);
        Vec3 middle = box.getCenter();
        return SightSurvey.samples(middle, middle.x, middle.z, inside.minX, inside.minY,
                inside.minZ, inside.maxX, inside.maxY, inside.maxZ, Vec3::new);
    }

    static boolean sawPoint(Entity who, Vec3 point) {
        return beforeEye(who, point) && sawCell(who, BlockPos.containing(point));
    }

    static boolean sawFromThere(Entity who, BlockPos stands2, Entity whomGen) {
        return saw22(who, new Vec3(stands2.getX() + 0.5, stands2.getY() + who.getEyeHeight(), stands2.getZ() + 0.5), whomGen);
    }

    private static boolean saw22(Entity who, Vec3 offFrom, Entity whomGen) {
        return whomGen.level() != who.level() ? false : sawPoint2(who, offFrom, whomGen.getEyePosition());
    }

    static boolean sawPoint2(Entity who, Vec3 offFrom, Vec3 to) {
        if (offFrom.distanceToSqr(to) > 16384.0) {
            return false;
        }

        Level world3 = who.level();
        Boolean blocked = (Boolean)BlockGetter.traverseBlocks(offFrom, to, CollisionContext.of(who), (body, cell) -> {
            BlockState block = world3.getBlockState(cell);
            if (through(block)) {
                return null;
            } else {
                return block.getVisualShape(world3, cell, body).clip(offFrom, to, cell) != null ? Boolean.TRUE : null;
            }
        }, body -> Boolean.FALSE);
        return !blocked;
    }

    static boolean skySaw(Entity who, Vec3 whereTo) {
        return opens(who, whereTo, 96.0);
    }

    static boolean opens(Entity who, Vec3 whereTo, double far) {
        Level world3 = who.level();
        Vec3 offFrom = who.getEyePosition();
        Vec3 to = offFrom.add(whereTo.normalize().scale(far));
        int top = world3.getMaxBuildHeight();
        Boolean blocked = (Boolean)BlockGetter.traverseBlocks(offFrom, to, CollisionContext.of(who), (body, cell) -> {
            if (cell.getY() < top && world3.isLoaded(cell)) {
                BlockState block = world3.getBlockState(cell);
                if (through(block)) {
                    return null;
                } else {
                    return block.getVisualShape(world3, cell, body).clip(offFrom, to, cell) != null ? Boolean.TRUE : null;
                }
            } else {
                return Boolean.FALSE;
            }
        }, body -> Boolean.FALSE);
        return !blocked;
    }

    static double opensOnPrep(Entity who, Vec3 whereTo, double far) {
        Level world3 = who.level();
        Vec3 offFrom = who.getEyePosition();
        Vec3 to = offFrom.add(whereTo.normalize().scale(far));
        int top = world3.getMaxBuildHeight();
        return (Double)BlockGetter.traverseBlocks(offFrom, to, CollisionContext.of(who), (body, cell) -> {
            if (cell.getY() < top && world3.isLoaded(cell)) {
                BlockState block = world3.getBlockState(cell);
                if (through(block)) {
                    return null;
                }

                BlockHitResult landed = block.getVisualShape(world3, cell, body).clip(offFrom, to, cell);
                return landed != null ? landed.getLocation().distanceTo(offFrom) : null;
            } else {
                return far;
            }
        }, body -> far);
    }

    static boolean sawCell(Entity who, BlockPos where) {
        return sawToCell(who, where, Vec3.atCenterOf(where));
    }

    public static boolean sawInCell(Entity who, BlockPos where) {
        Vec3 with = Vec3.atCenterOf(where);
        return SightSurvey.visibleCell(with, with::add, point -> sawToCell(who, where, point));
    }

    private static boolean sawToCell(Entity who, BlockPos where, Vec3 to) {
        Level world3 = who.level();
        Vec3 offFrom = who.getEyePosition();
        if (offFrom.distanceToSqr(to) > 2304.0) {
            return false;
        }

        Boolean blocked = (Boolean)BlockGetter.traverseBlocks(offFrom, to, CollisionContext.of(who), (body, cell) -> {
            if (cell.equals(where)) {
                return Boolean.FALSE;
            } else {
                BlockState block = world3.getBlockState(cell);
                if (through(block)) {
                    return null;
                } else {
                    return block.getVisualShape(world3, cell, body).clip(offFrom, to, cell) != null ? Boolean.TRUE : null;
                }
            }
        }, body -> Boolean.FALSE);
        return !blocked;
    }

    private static final SightSurvey<Level, LevelChunk, LevelChunkSection, BlockState> SURVEY = new SightSurvey<Level, LevelChunk, LevelChunkSection, BlockState>() {
        int minY(Level level) { return level.getMinBuildHeight(); }
        int maxY(Level level) { return level.getMaxBuildHeight() - 1; }
        LevelChunk loaded(Level level, int cx, int cz) { return level.getChunkSource().getChunkNow(cx, cz); }

        LevelChunkSection section(LevelChunk chunk, int sy) {
            int index = chunk.getSectionIndexFromSectionY(sy);
            return index >= 0 && index < chunk.getSections().length ? chunk.getSection(index) : null;
        }

        boolean mayContain(LevelChunkSection section, Predicate<BlockState> match) {
            return !section.hasOnlyAir() && section.maybeHas(match);
        }

        boolean leaves(BlockState state) { return state.is(BlockTags.LEAVES); }
        boolean water(BlockState state) { return state.is(Blocks.WATER); }
        int light(BlockState state) { return state.getLightEmission(); }
        boolean flower(BlockState state) {
            return state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.TALL_FLOWERS)
                || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.BROWN_MUSHROOM);
        }

        BlockState state(LevelChunkSection section, int x, int y, int z) {
            return section.getBlockState(x, y, z);
        }

        boolean ore(BlockState state) { return Sights.ore(state); }
        boolean curious(BlockState state) { return Sights.curious(state); }

        Notable notable(Landmark kind, int x, int y, int z) {
            return new Notable(kind, new BlockPos(x, y, z));
        }

        Thing thing(BlockState state, int x, int y, int z) {
            return new Thing(state.getBlock().getName().getString(), new BlockPos(x, y, z), null);
        }
    };

    static Landmark landmark(BlockState state) {
        return SURVEY.landmark(state);
    }

    private static boolean ore(BlockState state) {
        return state.is(BlockTags.COAL_ORES)
            || state.is(BlockTags.IRON_ORES)
            || state.is(BlockTags.COPPER_ORES)
            || state.is(BlockTags.GOLD_ORES)
            || state.is(BlockTags.REDSTONE_ORES)
            || state.is(BlockTags.LAPIS_ORES)
            || state.is(BlockTags.DIAMOND_ORES)
            || state.is(BlockTags.EMERALD_ORES)
            || state.is(Blocks.NETHER_QUARTZ_ORE)
            || state.is(Blocks.ANCIENT_DEBRIS);
    }

    static List<Sights.Notable> landmark2(Level level, Entity who, int radius, int height, RandomSource lot) {
        BlockPos centre = who.blockPosition();
        return SURVEY.landmarks(level, centre.getX(), centre.getY(), centre.getZ(), radius, height, lot::nextInt);
    }

    static boolean through(BlockState block) {
        Block b = block.getBlock();
        return GameCompat.transparent(b) || b instanceof IronBarsBlock || b instanceof FenceBlock || b instanceof FenceGateBlock || b instanceof WallBlock;
    }

    static List<Sights.Thing> around(Level level, Entity who, int radius, int height) {
        List<Sights.Thing> found = new ArrayList<>();
        BlockPos centre = who.blockPosition();
        AABB box = new AABB(centre).inflate(radius, height, radius);

        for (Mob alive : level.getEntitiesOfClass(Mob.class, box, who2 -> alive(who2) && !Lines.fromAfar(who2))) {
            found.add(new Sights.Thing(alive.getType().getDescription().getString(), null, alive));
        }

        SURVEY.collect(level, centre.getX(), centre.getY(), centre.getZ(), radius, height, found);
        return found;
    }

    static boolean curious(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof AbstractChestBlock
            || block instanceof AbstractFurnaceBlock
            || block instanceof CraftingTableBlock
            || GameCompat.torch(block)) {
            return true;
        } else if (block instanceof BedBlock) {
            return state.getValue(BedBlock.PART) == BedPart.HEAD;
        } else {
            return block instanceof DoorBlock ? state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER : false;
        }
    }

    record Thing(String what, BlockPos cell, Entity animal) {
        Vec3 point() {
            return this.animal != null ? this.animal.getEyePosition() : Vec3.atCenterOf(this.cell);
        }

        BlockPos where() {
            return this.animal != null ? this.animal.blockPosition() : this.cell;
        }

        Object key() {
            return this.animal != null ? this.animal.getUUID() : this.cell;
        }

        boolean still(Entity who, double reach) {
            return this.animal == null || this.animal.isAlive() && !this.animal.isRemoved() && this.animal.distanceTo(who) <= reach;
        }
    }

    enum Landmark {
        LIGHT_N("на свет"),
        FLOWER("на цветок"),
        ORE("на руду"),
        THING("на вещь"),
        LEAF("на листву"),
        WATER("на воду");

        final String word;

        Landmark(String word) {
            this.word = word;
        }
    }

    record Notable(Sights.Landmark kind, BlockPos where) {
    }
}
