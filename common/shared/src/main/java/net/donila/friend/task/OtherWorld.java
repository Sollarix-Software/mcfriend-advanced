package net.donila.friend.task;

import net.donila.friend.platform.Platform;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeMemory;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;

public final class OtherWorld extends DimensionTravel {
    public BlockPos whereTo() {
        return destination.target;
    }

    public static boolean top(Level world3) {
        return OtherWorld.World.which2(world3) == OtherWorld.World.TOP;
    }

    public static void underKey() {
        Platform.get().events().playerChangedWorld((you, fromWhere, whereTo) -> {
            for (ServerLevel world3 : you.server.getAllLevels()) {
                if (top(world3)) {
                    for (BoryaEntity borya : world3.getEntities(ModEntities.BORYA, b -> b.isAlive() && ((BoryaEntity)b).allowsControl(you))) {
                        borya.otherWorld().youCrossed(borya, you.getUUID(), OtherWorld.World.which2(fromWhere), OtherWorld.World.which2(whereTo));
                    }
                }
            }
        });
        Platform.get().events().entityUnload(
                (who2, edge) -> {
                    if (who2 instanceof EnderDragon
                        && who2.getRemovalReason() == RemovalReason.KILLED
                        && OtherWorld.World.which2(edge) == OtherWorld.World.EDGE
                        && !edge.players().isEmpty()) {
                        for (ServerLevel world3 : edge.getServer().getAllLevels()) {
                            if (top(world3)) {
                                for (BoryaEntity borya : world3.getEntities(ModEntities.BORYA, b -> b.isAlive())) {
                                    rememberVictory(borya);
                                }
                            }
                        }
                    }
                }
            );
    }

    @Override
    void holdAtOnceNow(BoryaEntity who) {
        if (who.level() instanceof ServerLevel world3) {
            this.hold(world3, who);
        }
    }

    private BlockPos home2(BoryaEntity who) {
        HomeMemory.Home home = who.home().home();
        return home != null ? BlockPos.containing(home.x(), home.lower(), home.z()) : who.level().getSharedSpawnPos();
    }

    private void hold(ServerLevel world3, BoryaEntity who) {
        refreshChunks(who, world3.getServer().getPlayerList().getPlayers(),
            player -> !top(player.level()), player -> player.getUUID(), top(world3),
            (who.getBlockX() >> 4), (who.getBlockZ() >> 4), (x, z) -> ChunkPos.asLong(x, z), packed -> world3.getForcedChunks().contains(packed),
            (packed, active) -> world3.setChunkForced(ChunkPos.getX(packed), ChunkPos.getZ(packed), active));
    }

    public void release2(BoryaEntity who) {
        if (who.level() instanceof ServerLevel world3) {
            releaseChunks(packed -> world3.setChunkForced(ChunkPos.getX(packed), ChunkPos.getZ(packed), false));
        }
    }

    static BlockPos unpack(long pos) { return BlockPos.of(pos); }

    public void save(CompoundTag tag) { saveTravel(new CompanionTag(tag)); }
    public void load(CompoundTag tag) { loadTravel(new CompanionTag(tag)); }

    public enum World {
        TOP,
        HELL,
        EDGE;

        public static OtherWorld.World which2(Level world3) {
            return world3.dimensionTypeRegistration().is(BuiltinDimensionTypes.NETHER)
                ? HELL
                : (world3.dimensionTypeRegistration().is(BuiltinDimensionTypes.END) ? EDGE : TOP);
        }
    }

    @Override
    void selectHome(BoryaEntity who, ErrandWorld.Recipient target) {
        target.target = home2(who);
    }

    @Override
    void findTraveler(BoryaEntity who, ErrandWorld.Recipient target) {
        target.player = ((ServerLevel)who.level()).getPlayerByUUID(traveler);
    }
}
