package net.donila.friend.task;
import net.donila.friend.platform.Platform;

import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

public final class OtherWorld extends DimensionTravel {
    public BlockPos whereTo() {
        return destination.target;
    }

    public static boolean top(net.minecraft.world.World world3) {
        return World.which2(world3) == World.TOP;
    }

    public static void underKey() {
        Platform.get().events().playerChangedWorld((you, fromWhere, whereTo) -> {
            for (ServerWorld world3 : you.server.getWorlds()) {
                if (!OtherWorld.top((net.minecraft.world.World)world3)) continue;
                for (net.minecraft.entity.Entity boryaE : world3.getEntitiesByType(ModEntities.BORYA, b -> b.isAlive() && ((BoryaEntity)b).allowsControl(you))) {
                    BoryaEntity borya = (BoryaEntity) boryaE;
                    borya.otherWorld().youCrossed(borya, you.getUuid(), World.which2((net.minecraft.world.World)fromWhere), World.which2((net.minecraft.world.World)whereTo));
                }
            }
        });
        Platform.get().events().entityUnload((who2, edge) -> {
            if (!(who2 instanceof EnderDragonEntity) || who2.isAlive() || World.which2((net.minecraft.world.World)edge) != World.EDGE || edge.getPlayers().isEmpty()) {
                return;
            }
            for (ServerWorld world3 : edge.getServer().getWorlds()) {
                if (!OtherWorld.top((net.minecraft.world.World)world3)) continue;
                for (net.minecraft.entity.Entity boryaE : world3.getEntitiesByType(ModEntities.BORYA, b -> b.isAlive())) {
                    BoryaEntity borya = (BoryaEntity) boryaE;
                    rememberVictory(borya);
                }
            }
        });
    }

    @Override
    void holdAtOnceNow(BoryaEntity who) {
        net.minecraft.world.World world = who.getEntityWorld();
        if (world instanceof ServerWorld) {
            ServerWorld world3 = (ServerWorld)world;
            this.hold(world3, who);
        }
    }

    private BlockPos home2(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        if (home != null) {
            return new BlockPos((double)home.x(), (double)home.lower(), (double)home.z());
        }
        return ((net.minecraft.server.world.ServerWorld)who.getEntityWorld()).getSpawnPos();
    }

    private void hold(ServerWorld world3, BoryaEntity who) {
        ChunkPos center = new ChunkPos(who.getBlockPos());
        refreshChunks(who, world3.getServer().getPlayerManager().getPlayerList(),
            player -> !top(player.getEntityWorld()), player -> player.getUuid(), top(world3),
            center.x, center.z, ChunkPos::toLong, packed -> world3.getForcedChunks().contains(packed),
            (packed, active) -> world3.setChunkForced(ChunkPos.getPackedX(packed), ChunkPos.getPackedZ(packed), active));
    }

    public void release2(BoryaEntity who) {
        if (!(who.getEntityWorld() instanceof ServerWorld)) return;
        ServerWorld world3 = (ServerWorld)who.getEntityWorld();
        releaseChunks(packed -> world3.setChunkForced(ChunkPos.getPackedX(packed), ChunkPos.getPackedZ(packed), false));
    }

    static BlockPos unpack(long pos) { return BlockPos.fromLong(pos); }

    public void save(NbtCompound tag) { saveTravel(new CompanionTag(tag)); }
    public void load(NbtCompound tag) { loadTravel(new CompanionTag(tag)); }

    public static enum World {
        TOP,
        HELL,
        EDGE;

        public static World which2(net.minecraft.world.World world3) {
            return world3.getRegistryKey() == net.minecraft.world.World.NETHER ? HELL : (world3.getRegistryKey() == net.minecraft.world.World.END ? EDGE : TOP);
        }
    }

    @Override
    void selectHome(BoryaEntity who, ErrandWorld.Recipient target) {
        target.target = home2(who);
    }

    @Override
    void findTraveler(BoryaEntity who, ErrandWorld.Recipient target) {
        target.player = ((ServerWorld)who.getEntityWorld()).getPlayerByUuid(traveler);
    }
}
