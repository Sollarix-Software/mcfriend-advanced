package net.donila.friend.home;
import net.donila.friend.platform.CompanionTag;

import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.OtherWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class HomeEvents extends HomeHistory<ServerLevel, Player, ServerPlayer, BlockPos> {
    public void save(CompoundTag tag) { writeHistory(new CompanionTag(tag)); }
    public void load(CompoundTag tag, long now) { readHistory(new CompanionTag(tag), now); }
    static byte[] placed(CompoundTag tag) { return tag.getByteArray("положен"); }
    static long[] spoken(CompoundTag tag) { return tag.getLongArray("сказан"); }
    static long[] inspected(CompoundTag tag) { return tag.getLongArray("осмотрено"); }
    static int tierIndex(CompoundTag tag) { return tag.getByte("ступень"); }

    @Override long time(BoryaEntity who) { return who.level().getGameTime(); }
    @Override List<Thing> inspect(BoryaEntity who, Awaits request) {
        return newThing(who.level(), request.zones(), request.place3(), who.getEyePosition());
    }
    @Override List<BlockPos> fresh(ServerLevel world, BoryaEntity who, int radius, long since) {
        return Placed.of(world).fresh(who.blockPosition(), radius, since);
    }
    @Override String furnishing(ServerLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return thing2(state) ? state.getBlock().getName().getString() : null;
    }
    @Override Structures.Building building(ServerLevel world, BlockPos pos) { return Structures.which(world, pos); }
    @Override Structures.Building buildingAt(ServerLevel world, HomeGuess.Score score) {
        double[] center = middle(score);
        return Structures.which(world, BlockPos.containing(center[0], score.zones().lower(), center[1]));
    }

    @Override boolean by(Zones.Zone zone, Player you) {
        return nearZone(zone, you.getX(), you.getY(), you.getZ());
    }

    public boolean youInHome(Player you) {
        return you != null && withinHome(you.getX(), you.getY(), you.getZ());
    }

    public int newThing2(Level level) {
        return this.wait2 == null ? -1 : newThing(level, this.wait2.zones(), this.wait2.place3(), Vec3.ZERO).size();
    }

    @Override Lines.Phrase choose(BoryaEntity who, Awaits emph, boolean village) {
        return village
            ? Lines.aboutIt(emph.entry().file, who, who.met(), who.getRandom(), emph.mark2(), java.util.Collections.singleton(OWN_IN_VILLAGE))
            : Lines.aboutIt(emph.entry().file, who, who.met(), who.getRandom(), emph.mark2());
    }

    public void check(BoryaEntity who, ServerPlayer player, List<HomeGuess.Score> nearby) {
        if (who == null || player == null || nearby == null || who.diary() == null) {
            return;
        }

        ServerLevel world3 = player.serverLevel();
        if (world3 == null || who.level() != world3 || !OtherWorld.top(world3)) {
            return;
        }

        checkHome(who, player, world3, nearby, time(who));
    }

    @Override Set<String> own(ServerLevel world3, HomeGuess.Score o) {
        double[] with = middle(o);
        BlockPos where = BlockPos.containing(with[0], o.zones().lower(), with[1]);
        Structures.Building games = Structures.which(world3, where);
        return villageMarks(games, () -> world3.isVillage(where) || Structures.byVillage(world3, where, 16));
    }

    private static List<HomeEvents.Thing> newThing(Level level, Zones.Zone z2, HomeEvents.Place place3, Vec3 eye2) {
        if (!(level instanceof ServerLevel)) return java.util.Collections.emptyList();
        ServerLevel world3 = (ServerLevel)level;
        Placed mark = Placed.of(world3);
        return new FurnishingSurvey<Block>() {
            final MutableBlockPos cursor = new MutableBlockPos();
            Block at(int x, int y, int z) {
                cursor.set(x, y, z);
                if (!mark.exists(cursor)) return null;
                BlockState state = world3.getBlockState(cursor);
                return forInspects(state) ? state.getBlock() : null;
            }
            int signOf(Block block) { return sign(block); }
            Thing thing(double x, double y, double z, long[] positions, int sign) {
                return new Thing(new Vec3(x, y, z), positions, sign);
            }
            double distance(Thing item) { return item.where().distanceToSqr(eye2); }
        }.scan(z2, place3);
    }

    private static boolean forInspects(BlockState s) {
        return s.is(BlockTags.WOOL_CARPETS) ? false : HomeGuess.furniture(s) || s.getBlock() instanceof DoorBlock || s.getLightEmission() > 0;
    }

    private static int sign(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString().hashCode();
    }

    private static boolean thing2(BlockState state) {
        return state.getBlock() instanceof BedBlock
            || state.getBlock() instanceof ChestBlock
            || state.getBlock() instanceof BarrelBlock
            || state.getBlock() instanceof DoorBlock;
    }

    @Override boolean inside(HomeGuess.Score o, BlockPos p) {
        return p.getY() >= o.zones().lower() && p.getY() < o.zones().top() && HomeGuess.inside(o.zones(), p.getX() + 0.5, p.getZ() + 0.5);
    }

    public record Thing(Vec3 where, long[] cell2, int sign) {
    }

    public enum Entry {
        BEGAN(Lines.HOME_BEGAN),
        ALMOST(Lines.HOME_ALMOST),
        HOME(Lines.HOME_BECAME);

        public final ResourceLocation file;

        Entry(ResourceLocation file) {
            this.file = file;
        }
    }

}
