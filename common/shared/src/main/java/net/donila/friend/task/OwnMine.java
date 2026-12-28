package net.donila.friend.task;

import java.util.List;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class OwnMine extends MineState<BlockPos> {
    public static final int BOTTOM = -58;
    static final int UPPER_BOUNDARY = 0;
    static final int MIDDLE_BOUNDARY = -32;
    public static final int KIND = Underground.Ore.values().length;
    public static final int[] FLOOR_N = new int[]{16, -16, -58};

    @Override DroveOff encounter(BlockPos angry, List<BlockPos> wall, long when) {
        return new DroveOff(angry, wall, when);
    }

    public static boolean hasIronMiningPick(BoryaEntity who) {
        return Pickaxe.existsThan(who, Blocks.IRON_ORE.defaultBlockState());
    }

    @Override BlockPos position(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
    @Override long pack(BlockPos p) { return p.asLong(); }
    @Override BlockPos unpack(long key) { return BlockPos.of(key); }
    @Override int height(BlockPos p) { return p.getY(); }
    @Override double feetDistance(BoryaEntity who, BlockPos p) {
        return who.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }
    @Override MineLevel<BlockPos> level(int index) { return floorN[index]; }
    @Override BlockPos end(WorkingFace face) { return face.toward(); }
    @Override String savedStep(Step step) { return step.savedName; }
    @Override Step readStep(String key) { return Step.fromSavedName(key); }
    @Override String savedGoal(Goal goal) { return goal.savedName; }
    @Override Goal readGoal(String key) {
        try {
            return Goal.fromSavedName(key);
        } catch (IllegalArgumentException unknown) {
            return Goal.ALL;
        }
    }
    @Override void finishTrip(BoryaEntity who, HimselfIntoMine current) {
        ExpeditionRun.finish(who, MinePort.server(who), this, trip, current);
    }

    public void fallsAsleepAndForget(ServerLevel world3) {
        backfill(new Terrain<BlockPos>() {
            public int ground(BlockPos tier) {
                world3.getChunk(tier.getX() >> 4, tier.getZ() >> 4);
                return world3.getChunkSource().getGenerator()
                    .getBaseHeight(tier.getX(), tier.getZ(), Types.OCEAN_FLOOR_WG, world3, world3.getChunkSource().randomState());
            }
            public boolean empty(BlockPos p) {
                return world3.getBlockState(p).getCollisionShape(world3, p).isEmpty() && world3.getFluidState(p).isEmpty();
            }
            public void restore(BlockPos p, Fill material) {
                world3.setBlock(p, (material == Fill.GRASS ? Blocks.GRASS_BLOCK : material == Fill.DIRT ? Blocks.DIRT
                    : material == Fill.DEEP ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState(), 3);
            }
        });
    }

    @Override BlockPos frozen(BlockPos pos) { return pos.immutable(); }
    @Override double distance(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
    @Override double distance(BlockPos p, int x, int y, int z) {
        double dx = x - p.getX(), dy = y - p.getY(), dz = z - p.getZ();
        return dx * dx + dy * dy + dz * dz;
    }
    @Override boolean ownerPresent(BoryaEntity who) {
        Player player = who.nearbyOwner(16.0);
        return player != null && player.isAlive() && !player.isSpectator();
    }
    @Override void setGoal(Expedition trip, Goal goal) { trip.goals2 = goal; }
    @Override boolean deepWorld() { return true; }

    public static boolean hasDiamondMiningPick(BoryaEntity who) {
        return Pickaxe.existsThan(who, Blocks.DIAMOND_ORE.defaultBlockState());
    }

    static final TorchPayment<ItemStack> TORCH = new TorchPayment<ItemStack>() {
        boolean available(BoryaEntity who) { return who.bag() instanceof BoryaSack; }
        ItemStack stack(BoryaEntity who, int i) { return who.bag().getItem(i); }
        boolean torch(ItemStack stack) { return stack.is(Items.TORCH); }
        ItemStack split(ItemStack stack) { return stack.split(1); }
        int count(ItemStack stack) { return stack.getCount(); }
        int limit(ItemStack stack) { return stack.getMaxStackSize(); }
        void increment(ItemStack stack) { stack.grow(1); }
        void refund(BoryaEntity who, ItemStack stack) {
            ItemStack left = ((BoryaSack)who.bag()).addItem(stack);
            if (!left.isEmpty()) net.donila.friend.drop.Toss.underFeet(who, left, who.position());
        }
        void dirty(BoryaEntity who) { who.bag().setChanged(); }
    };

    public void requestTorches(BoryaEntity who, ServerPlayer player, Goal goal) {
        requestFrom(who, player.getUUID(), goal);
    }

    public void answerTorchRequest(BoryaEntity who, ServerPlayer player, boolean give) {
        MinePrep.answer(who, player.getUUID(), give);
    }

    public void finishTorchChest(BoryaEntity who, ServerLevel level) {
        finishChest(who, who.level() == level);
    }

    public void save(CompoundTag tag) { writeMine(new CompanionTag(tag)); }

    public void load(CompoundTag tag, long now2) { readMine(new CompanionTag(tag), now2); }

    public record WorkingFace(BlockPos offFrom, BlockPos toward, int corridor, int branch) {
    }

    public enum Goal {
        ALL("ВСЁ"),
        TOP("ВЕРХ"),
        DIAMOND("АЛМАЗЫ");

        public final String savedName;

        Goal(String savedName) {
            this.savedName = savedName;
        }

        public String label() { return goalLabel(this); }

        public static Goal fromSavedName(String name) {
            for (Goal value : values()) {
                if (value.savedName.equals(name)) {
                    return value;
                }
            }
            return valueOf(name);
        }
    }

    public static final class Expedition extends ExpeditionProgress {
        public Goal goals2 = Goal.ALL;

        @Override Goal goal() { return goals2; }
    }

    public record DroveOff(BlockPos angry, List<BlockPos> wall, long whenName) {
    }

    public enum Step {
        PLACE("МЕСТО"),
        DOWN("ВНИЗ"),
        UP("НАВЕРХ"),
        FROM_GIVE("ОТДАТЬ"),
        AT_MET("ПРИ_ВСТРЕЧЕ");

        public final String savedName;

        Step(String savedName) {
            this.savedName = savedName;
        }

        public static Step fromSavedName(String name) {
            for (Step value : values()) {
                if (value.savedName.equals(name)) {
                    return value;
                }
            }
            return valueOf(name);
        }
    }

    public static final class Storey extends MineLevel<BlockPos> {
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        BlockPos freeze(BlockPos p) { return p.immutable(); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos unpack(long key) { return BlockPos.of(key); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.offset(dx, dy, dz); }
        WorkingFace face(BlockPos from, BlockPos to, int corridor, int branch) { return new WorkingFace(from, to, corridor, branch); }
        byte[] flags(CompanionTag data, String key) {
            CompoundTag tr = data.value();
            return "closed".equals(key) ? tr.getByteArray("closed") : tr.getByteArray("branchClosed");
        }
        void writeFlags(CompanionTag data, String key, byte[] flags) { data.value().putByteArray(key, flags); }
    }
}
