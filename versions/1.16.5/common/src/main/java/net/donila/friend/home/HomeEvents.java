/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import net.donila.friend.shim.ServerValues;
import net.donila.friend.platform.CompanionTag;

import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.donila.friend.home.Zones;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.OtherWorld;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.registry.Registry;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class HomeEvents extends HomeHistory<ServerWorld, PlayerEntity, ServerPlayerEntity, BlockPos> {
    public void save(NbtCompound tag) { writeHistory(new CompanionTag(tag)); }
    public void load(NbtCompound tag, long now) { readHistory(new CompanionTag(tag), now); }
    static byte[] placed(NbtCompound tag) { return tag.getByteArray("положен"); }
    static long[] spoken(NbtCompound tag) { return tag.getLongArray("сказан"); }
    static long[] inspected(NbtCompound tag) { return tag.getLongArray("осмотрено"); }
    static int tierIndex(NbtCompound tag) { return tag.getByte("ступень"); }

    @Override long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    @Override List<Thing> inspect(BoryaEntity who, Awaits request) {
        return newThing(who.getEntityWorld(), request.zones(), request.place3(), new Vec3d(who.getX(), who.getEyeY(), who.getZ()));
    }
    @Override List<BlockPos> fresh(ServerWorld world, BoryaEntity who, int radius, long since) {
        return Placed.of(world).fresh(who.getBlockPos(), radius, since);
    }
    @Override String furnishing(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return thing2(state) ? ServerValues.blockName(state.getBlock()).getString() : null;
    }
    @Override Structures.Building building(ServerWorld world, BlockPos pos) { return Structures.which(world, pos); }
    @Override Structures.Building buildingAt(ServerWorld world, HomeGuess.Score score) {
        double[] center = middle(score);
        return Structures.which(world, new BlockPos(center[0], score.zones().lower(), center[1]));
    }

    @Override boolean by(Zones.Zone zone, PlayerEntity you) {
        return nearZone(zone, you.getX(), you.getY(), you.getZ());
    }

    public boolean youInHome(PlayerEntity you) {
        return you != null && withinHome(you.getX(), you.getY(), you.getZ());
    }

    public int newThing2(World level) {
        return this.wait2 == null ? -1 : HomeEvents.newThing(level, this.wait2.zones(), this.wait2.place3(), Vec3d.ZERO).size();
    }

    @Override Lines.Phrase choose(BoryaEntity who, Awaits emph, boolean village) {
        return village
            ? Lines.aboutIt(emph.entry().file, who, who.met(), who.getEntityWorld().random, emph.mark2(), java.util.Collections.singleton(OWN_IN_VILLAGE))
            : Lines.aboutIt(emph.entry().file, who, who.met(), who.getEntityWorld().random, emph.mark2());
    }

    public void check(BoryaEntity who, ServerPlayerEntity player, List<HomeGuess.Score> nearby) {
        if (who == null || player == null || nearby == null || who.diary() == null) {
            return;
        }
        ServerWorld world3 = player.getServerWorld();
        if (world3 == null || who.getEntityWorld() != world3 || !OtherWorld.top((World)world3)) {
            return;
        }
        checkHome(who, player, world3, nearby, time(who));
    }

    @Override Set<String> own(ServerWorld world3, HomeGuess.Score o) {
        double[] with = HomeEvents.middle(o);
        BlockPos where = new BlockPos((double)with[0], (double)o.zones().lower(), (double)with[1]);
        Structures.Building games = Structures.which(world3, where);
        return villageMarks(games, () -> world3.isNearOccupiedPointOfInterest(where) || Structures.byVillage(world3, where, 16));
    }

    private static List<Thing> newThing(World level, Zones.Zone z2, Place place3, Vec3d eye2) {
        if (!(level instanceof ServerWorld)) return java.util.Collections.emptyList();
        ServerWorld world3 = (ServerWorld)level;
        Placed mark = Placed.of(world3);
        return new FurnishingSurvey<Block>() {
            final BlockPos.Mutable cursor = new BlockPos.Mutable();
            Block at(int x, int y, int z) {
                cursor.set(x, y, z);
                if (!mark.exists(cursor)) return null;
                BlockState state = world3.getBlockState(cursor);
                return forInspects(state) ? state.getBlock() : null;
            }
            int signOf(Block block) { return sign(block); }
            Thing thing(double x, double y, double z, long[] positions, int sign) {
                return new Thing(new Vec3d(x, y, z), positions, sign);
            }
            double distance(Thing item) { return item.where().squaredDistanceTo(eye2); }
        }.scan(z2, place3);
    }

    private static boolean forInspects(BlockState s) {
        if (s.getBlock().isIn(BlockTags.CARPETS)) {
            return false;
        }
        return HomeGuess.furniture(s) || s.getBlock() instanceof DoorBlock || s.getLuminance() > 0;
    }

    private static int sign(Block block) {
        return Registry.BLOCK.getId(block).toString().hashCode();
    }

    private static boolean thing2(BlockState state) {
        return state.getBlock() instanceof BedBlock || state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock || state.getBlock() instanceof DoorBlock;
    }

    @Override boolean inside(HomeGuess.Score o, BlockPos p) {
        return p.getY() >= o.zones().lower() && p.getY() < o.zones().top() && HomeGuess.inside(o.zones(), (double)p.getX() + 0.5, (double)p.getZ() + 0.5);
    }

    public static enum Entry {
        BEGAN(Lines.HOME_BEGAN),
        ALMOST(Lines.HOME_ALMOST),
        HOME(Lines.HOME_BECAME);

        public final Identifier file;

        private Entry(Identifier file) {
            this.file = file;
        }
    }

    public record Thing(Vec3d where, long[] cell2, int sign) {
    }
}
