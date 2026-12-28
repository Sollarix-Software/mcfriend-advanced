/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Underground;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.donila.friend.entity.BoryaSack;
import net.minecraft.world.Heightmap;

public final class OwnMine extends MineState<BlockPos> {
    public static final int BOTTOM = 11;
    static final int UPPER_BOUNDARY = 32;
    static final int MIDDLE_BOUNDARY = 16;
    public static final int KIND = Underground.Ore.values().length;
    public static final int[] FLOOR_N = new int[]{40, 24, BOTTOM};

    public enum Goal {
        ALL("ВСЁ", "За разной рудой"),
        TOP("ВЕРХ", "За углём и железом"),
        DIAMOND("АЛМАЗЫ", "За алмазами");

        final String key;
        public final String label;

        Goal(String key, String label) {
            this.key = key;
            this.label = label;
        }

        static Goal read(String key) {
            for (Goal goal : values()) if (goal.key.equals(key) || goal.name().equals(key)) return goal;
            return ALL;
        }

    }

    public static boolean hasDiamondMiningPick(BoryaEntity who) { return diamondPick(who); }
    public static boolean hasIronMiningPick(BoryaEntity who) {
        return Pickaxe.existsThan(who, net.minecraft.block.Blocks.IRON_ORE.getDefaultState());
    }

    static final TorchPayment<ItemStack> TORCH = new TorchPayment<ItemStack>() {
        boolean available(BoryaEntity who) { return who.bag() instanceof BoryaSack; }
        ItemStack stack(BoryaEntity who, int i) { return who.bag().getStack(i); }
        boolean torch(ItemStack stack) { return stack.getItem() == Items.TORCH; }
        ItemStack split(ItemStack stack) { return stack.split(1); }
        int count(ItemStack stack) { return stack.getCount(); }
        int limit(ItemStack stack) { return stack.getMaxCount(); }
        void increment(ItemStack stack) { stack.increment(1); }
        void refund(BoryaEntity who, ItemStack stack) {
            ItemStack left = ((BoryaSack)who.bag()).addStack(stack);
            if (!left.isEmpty()) net.donila.friend.drop.Toss.underFeet(who, left, who.getPos());
        }
        void dirty(BoryaEntity who) { who.bag().markDirty(); }
    };

    public static int torches(BoryaEntity who) {
        return TORCH.carried(who);
    }

    public static boolean diamondPick(BoryaEntity who) {
        return Pickaxe.existsThan(who, net.minecraft.block.Blocks.DIAMOND_ORE.getDefaultState());
    }

    @Override DroveOff encounter(BlockPos angry, List<BlockPos> wall, long when) {
        return new DroveOff(angry, wall, when);
    }

    @Override BlockPos position(BoryaEntity who) { return ErrandWorld.block(who); }
    @Override BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
    @Override long pack(BlockPos p) { return p.asLong(); }
    @Override BlockPos unpack(long key) { return BlockPos.fromLong(key); }
    @Override int height(BlockPos p) { return p.getY(); }
    @Override double feetDistance(BoryaEntity who, BlockPos p) {
        return who.squaredDistanceTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
    }
    @Override MineLevel<BlockPos> level(int index) { return floorN[index]; }
    @Override BlockPos end(WorkingFace face) { return face.toward(); }
    @Override String savedStep(Step step) { return step.name(); }
    @Override Step readStep(String key) { return Step.valueOf(key); }
    @Override String savedGoal(Goal goal) { return goal.key; }
    @Override Goal readGoal(String key) {
        try {
            return Goal.read(key);
        } catch (IllegalArgumentException unknown) {
            return Goal.ALL;
        }
    }
    @Override void finishTrip(BoryaEntity who, HimselfIntoMine current) {
        ExpeditionRun.finish(who, MinePort.server(who), this, trip, current);
    }

    public void fallsAsleepAndForget(ServerWorld world3) {
        backfill(new Terrain<BlockPos>() {
            public int ground(BlockPos tier) {
                world3.getChunk(tier.getX() >> 4, tier.getZ() >> 4);
                return world3.getChunkManager().getChunkGenerator().getHeight(tier.getX(), tier.getZ(), Heightmap.Type.OCEAN_FLOOR_WG);
            }
            public boolean empty(BlockPos p) {
                return world3.getBlockState(p).getCollisionShape(world3, p).isEmpty() && world3.getFluidState(p).isEmpty();
            }
            public void restore(BlockPos p, Fill material) {
                world3.setBlockState(p, (material == Fill.GRASS ? Blocks.GRASS_BLOCK : material == Fill.DIRT ? Blocks.DIRT
                    : Blocks.STONE).getDefaultState(), 3);
            }
        });
    }

    @Override BlockPos frozen(BlockPos pos) { return pos.toImmutable(); }
    @Override double distance(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }
    @Override double distance(BlockPos p, int x, int y, int z) {
        double dx = x - p.getX(), dy = y - p.getY(), dz = z - p.getZ();
        return dx * dx + dy * dy + dz * dz;
    }
    @Override boolean ownerPresent(BoryaEntity who) {
        PlayerEntity player = who.nearbyOwner(16.0);
        return player != null && player.isAlive() && !player.isSpectator();
    }
    @Override void setGoal(Expedition trip, Goal goal) { trip.goal = goal; }
    @Override boolean deepWorld() { return false; }

    public void requestTorches(BoryaEntity who, ServerPlayerEntity player, Goal goal) {
        requestFrom(who, player.getUuid(), goal);
    }

    public void answerTorchRequest(BoryaEntity who, ServerPlayerEntity player, boolean give) {
        MinePrep.answer(who, player.getUuid(), give);
    }

    public void finishTorchChest(BoryaEntity who, ServerWorld level) {
        finishChest(who, who.getEntityWorld() == level);
    }

    public void save(NbtCompound tag) { writeMine(new CompanionTag(tag)); }

    public void load(NbtCompound tag, long now2) { readMine(new CompanionTag(tag), now2); }

    public static final class Storey extends MineLevel<BlockPos> {
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        BlockPos freeze(BlockPos p) { return p.toImmutable(); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos unpack(long key) { return BlockPos.fromLong(key); }
        BlockPos offset(BlockPos p, int dx, int dy, int dz) { return p.add(dx, dy, dz); }
        WorkingFace face(BlockPos from, BlockPos to, int corridor, int branch) { return new WorkingFace(from, to, corridor, branch); }
        byte[] flags(CompanionTag data, String key) {
            NbtCompound tr = data.value();
            return tr.getByteArray(key);
        }
        void writeFlags(CompanionTag data, String key, byte[] flags) { data.value().putByteArray(key, flags); }
    }

    public record WorkingFace(BlockPos offFrom, BlockPos toward, int corridor, int branch) {
    }

    public record DroveOff(BlockPos angry, List<BlockPos> wall, long whenName) {
    }

    public static final class Expedition extends ExpeditionProgress {
        public Goal goal = Goal.ALL;

        @Override Goal goal() { return goal; }
    }

    public static enum Step {
        PLACE,
        DOWN,
        UP,
        FROM_GIVE,
        AT_MET;

    }
}
