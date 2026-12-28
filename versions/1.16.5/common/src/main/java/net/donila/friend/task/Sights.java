/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.shim.ServerValues;
import net.minecraft.block.OreBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Threat;
import net.minecraft.block.AbstractChestBlock;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.TorchBlock;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.tag.BlockTags;
import net.minecraft.state.property.Property;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import java.util.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Sights {
    static final double FLOOR = 60.0;

    private Sights() {
    }

    static boolean alive(Entity who2) {
        return who2.isAlive() && (who2 instanceof AnimalEntity || Lines.know(who2)) && !Threat.threat(who2) && !Lines.afraid(who2);
    }

    static boolean saw22(Entity who, Entity whomGen) {
        return Sights.saw22(who, new Vec3d(who.getX(), who.getEyeY(), who.getZ()), whomGen);
    }

    public static boolean sawYouDat(Entity who, Entity you) {
        return Sights.saw22(who, you);
    }

    static BlockPos fromWhereSaw(BoryaEntity who, Entity you) {
        return Spots.near((BlockView)who.getEntityWorld(), Spots.of(who.getEntityWorld()), you.getBlockPos(), 2, 4, 4, 3, who.getBlockPos(), who.getHeight(), place3 -> Sights.sawFromThere((Entity)who, place3, you));
    }

    public static boolean beforeEye(Entity who, Vec3d point) {
        Vec3d to = point.subtract(new Vec3d(who.getX(), who.getEyeY(), who.getZ()));
        return SightSurvey.inCone(to.length(), who.getRotationVec(1.0F).dotProduct(to));
    }

    static boolean saw2(Entity who, Entity whomGen) {
        return Sights.beforeEye(who, whomGen.getBoundingBox().getCenter()) && Sights.saw22(who, whomGen);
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
        if (target.getEntityWorld() != who.getEntityWorld()) return false;
        Vec3d eye = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        return SightSurvey.visible(view, point2(target.getBoundingBox()), who.getHeadYaw(),
            point -> point.x - eye.x, point -> point.z - eye.z,
            point -> beforeEye(who, point), point -> sawPoint2(who, eye, point));
    }

    private static List<Vec3d> point2(Box box) {
        Box inside = box.contract(0.1);
        Vec3d middle = box.getCenter();
        return SightSurvey.samples(middle, middle.x, middle.z, inside.minX, inside.minY,
                inside.minZ, inside.maxX, inside.maxY, inside.maxZ, Vec3d::new);
    }

    static boolean sawPoint(Entity who, Vec3d point) {
        return Sights.beforeEye(who, point) && Sights.sawCell(who, new BlockPos(point));
    }

    static boolean sawFromThere(Entity who, BlockPos stands2, Entity whomGen) {
        return Sights.saw22(who, new Vec3d((double)stands2.getX() + 0.5, (double)((float)stands2.getY() + who.getStandingEyeHeight()), (double)stands2.getZ() + 0.5), whomGen);
    }

    private static boolean saw22(Entity who, Vec3d offFrom, Entity whomGen) {
        if (whomGen.getEntityWorld() != who.getEntityWorld()) {
            return false;
        }
        return Sights.sawPoint2(who, offFrom, new Vec3d(whomGen.getX(), whomGen.getEyeY(), whomGen.getZ()));
    }

    static boolean sawPoint2(Entity who, Vec3d offFrom, Vec3d to) {
        if (offFrom.squaredDistanceTo(to) > 16384.0) {
            return false;
        }
        World world3 = who.getEntityWorld();
        Boolean blocked = (Boolean)net.donila.friend.shim.Raycasts.traverse(world3, offFrom, to, who, (body, cell) -> {
            BlockState block = world3.getBlockState(cell);
            if (Sights.through(block)) {
                return null;
            }
            return block.getRaycastShape((BlockView)world3, cell).raycast(offFrom, to, cell) != null ? Boolean.TRUE : null;
        }, body -> Boolean.FALSE);
        return blocked == false;
    }

    static boolean skySaw(Entity who, Vec3d whereTo) {
        return Sights.opens(who, whereTo, 96.0);
    }

    static boolean opens(Entity who, Vec3d whereTo, double far) {
        World world3 = who.getEntityWorld();
        Vec3d offFrom = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        Vec3d to = offFrom.add(whereTo.normalize().multiply(far));
        int top = world3.getHeight();
        Boolean blocked = (Boolean)net.donila.friend.shim.Raycasts.traverse(world3, offFrom, to, who, (body, cell) -> {
            if (cell.getY() >= top || !world3.canSetBlock(cell)) {
                return Boolean.FALSE;
            }
            BlockState block = world3.getBlockState(cell);
            if (Sights.through(block)) {
                return null;
            }
            return block.getRaycastShape((BlockView)world3, cell).raycast(offFrom, to, cell) != null ? Boolean.TRUE : null;
        }, body -> Boolean.FALSE);
        return blocked == false;
    }

    static double opensOnPrep(Entity who, Vec3d whereTo, double far) {
        World world3 = who.getEntityWorld();
        Vec3d offFrom = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        Vec3d to = offFrom.add(whereTo.normalize().multiply(far));
        int top = world3.getHeight();
        return (Double)net.donila.friend.shim.Raycasts.traverse(world3, offFrom, to, who, (body, cell) -> {
            if (cell.getY() >= top || !world3.canSetBlock(cell)) {
                return far;
            }
            BlockState block = world3.getBlockState(cell);
            if (Sights.through(block)) {
                return null;
            }
            BlockHitResult landed = block.getRaycastShape((BlockView)world3, cell).raycast(offFrom, to, cell);
            return landed != null ? Double.valueOf(landed.getPos().distanceTo(offFrom)) : null;
        }, body -> far);
    }

    static boolean sawCell(Entity who, BlockPos where) {
        return Sights.sawToCell(who, where, Vec3d.ofCenter((Vec3i)where));
    }

    public static boolean sawInCell(Entity who, BlockPos where) {
        Vec3d with = Vec3d.ofCenter((Vec3i)where);
        return SightSurvey.visibleCell(with, with::add, point -> sawToCell(who, where, point));
    }

    private static boolean sawToCell(Entity who, BlockPos where, Vec3d to) {
        World world3 = who.getEntityWorld();
        Vec3d offFrom = new Vec3d(who.getX(), who.getEyeY(), who.getZ());
        if (offFrom.squaredDistanceTo(to) > 2304.0) {
            return false;
        }
        Boolean blocked = (Boolean)net.donila.friend.shim.Raycasts.traverse(world3, offFrom, to, who, (body, cell) -> {
            if (cell.equals(where)) {
                return Boolean.FALSE;
            }
            BlockState block = world3.getBlockState(cell);
            if (Sights.through(block)) {
                return null;
            }
            return block.getRaycastShape((BlockView)world3, cell).raycast(offFrom, to, cell) != null ? Boolean.TRUE : null;
        }, body -> Boolean.FALSE);
        return blocked == false;
    }

    private static final SightSurvey<World, WorldChunk, ChunkSection, BlockState> SURVEY = new SightSurvey<World, WorldChunk, ChunkSection, BlockState>() {
        int minY(World level) { return 0; }
        int maxY(World level) { return level.getHeight() - 1; }
        WorldChunk loaded(World level, int cx, int cz) { return level.getChunkManager().getWorldChunk(cx, cz); }

        ChunkSection section(WorldChunk chunk, int sy) {
            return sy >= 0 && sy < chunk.getSectionArray().length ? chunk.getSectionArray()[sy] : null;
        }

        boolean mayContain(ChunkSection section, Predicate<BlockState> match) {
            return !section.isEmpty() && section.hasAny(match);
        }

        boolean leaves(BlockState state) { return state.getBlock().isIn(BlockTags.LEAVES); }
        boolean water(BlockState state) { return state.isOf(Blocks.WATER); }
        int light(BlockState state) { return state.getLuminance(); }
        boolean flower(BlockState state) {
            return state.getBlock().isIn(BlockTags.SMALL_FLOWERS) || state.getBlock().isIn(BlockTags.TALL_FLOWERS)
                || state.isOf(Blocks.RED_MUSHROOM) || state.isOf(Blocks.BROWN_MUSHROOM);
        }

        BlockState state(ChunkSection section, int x, int y, int z) {
            return section.getBlockState(x, y, z);
        }

        boolean ore(BlockState state) { return Sights.ore(state); }
        boolean curious(BlockState state) { return Sights.curious(state); }

        Notable notable(Landmark kind, int x, int y, int z) {
            return new Notable(kind, new BlockPos(x, y, z));
        }

        Thing thing(BlockState state, int x, int y, int z) {
            return new Thing(ServerValues.blockName(state.getBlock()).getString(), new BlockPos(x, y, z), null);
        }
    };

    static Landmark landmark(BlockState state) {
        return SURVEY.landmark(state);
    }

    private static boolean ore(BlockState state) {
        return state.getBlock() instanceof OreBlock || state.isOf(Blocks.NETHER_QUARTZ_ORE) || state.isOf(Blocks.ANCIENT_DEBRIS);
    }

    static List<Notable> landmark2(World level, Entity who, int radius, int height, Random lot) {
        BlockPos centre = who.getBlockPos();
        return SURVEY.landmarks(level, centre.getX(), centre.getY(), centre.getZ(), radius, height, lot::nextInt);
    }

    static boolean through(BlockState block) {
        Block b = block.getBlock();
        return b instanceof TransparentBlock || b instanceof PaneBlock || b instanceof FenceBlock || b instanceof FenceGateBlock || b instanceof WallBlock;
    }

    static List<Thing> around(World level, Entity who, int radius, int height) {
        ArrayList<Thing> found = new ArrayList<Thing>();
        BlockPos centre = who.getBlockPos();
        Box box = new Box(centre).expand((double)radius, (double)height, (double)radius);
        for (MobEntity alive : level.getEntitiesByClass(MobEntity.class, box, who2 -> Sights.alive((Entity)who2) && !Lines.fromAfar((Entity)who2))) {
            found.add(new Thing(alive.getType().getName().getString(), null, (Entity)alive));
        }
        SURVEY.collect(level, centre.getX(), centre.getY(), centre.getZ(), radius, height, found);
        return found;
    }

    static boolean curious(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof AbstractChestBlock || block instanceof AbstractFurnaceBlock || block instanceof CraftingTableBlock || (block instanceof TorchBlock || block instanceof WallTorchBlock)) {
            return true;
        }
        if (block instanceof BedBlock) {
            return state.get((Property)BedBlock.PART) == BedPart.HEAD;
        }
        if (block instanceof DoorBlock) {
            return state.get((Property)DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        }
        return false;
    }

    static enum Landmark {
        LIGHT_N("на свет"),
        FLOWER("на цветок"),
        ORE("на руду"),
        THING("на вещь"),
        LEAF("на листву"),
        WATER("на воду");

        final String word;

        private Landmark(String word) {
            this.word = word;
        }
    }

    record Notable(Landmark kind, BlockPos where) {
    }

    record Thing(String what, BlockPos cell, Entity animal) {
        Vec3d point() {
            return this.animal != null ? new Vec3d(this.animal.getX(), this.animal.getEyeY(), this.animal.getZ()) : Vec3d.ofCenter((Vec3i)this.cell);
        }

        BlockPos where() {
            return this.animal != null ? this.animal.getBlockPos() : this.cell;
        }

        Object key() {
            return this.animal != null ? this.animal.getUuid() : this.cell;
        }

        boolean still(Entity who, double reach) {
            return this.animal == null || this.animal.isAlive() && !this.animal.removed && (double)this.animal.distanceTo(who) <= reach;
        }
    }
}

