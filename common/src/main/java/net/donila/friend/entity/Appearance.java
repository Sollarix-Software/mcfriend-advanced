package net.donila.friend.entity;

import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.item.FormerOwnerPickaxe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

public final class Appearance extends SavedData {
    private static final String NAME = "mcfriend_borya_appeared";
    private static final Factory<Appearance> FACTORY = new Factory<>(Appearance::new, Appearance::load, null);
    public static boolean firstBottomOnPrepWall;
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    boolean decision;

    public static boolean firstBottom(Level world3) {
        return FirstAppearance.firstDay(!WALL || firstBottomOnPrepWall, world3.getGameTime(), world3.getDayTime());
    }

    static boolean testWorld() {
        return WALL;
    }

    private Appearance() {
    }

    private static Appearance load(CompoundTag TAG, Provider registries) {
        Appearance memory = new Appearance();
        memory.decision = TAG.getBoolean("решено");
        return memory;
    }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
        nbt.putBoolean("решено", this.decision);
        return nbt;
    }

    public static void register() {
        Companions.register();
        Platform.get().events().serverStopped(server -> FirstAppearance.LOADED.clear());
        Platform.get().events().playerJoin((connection, server) -> entered(connection, server));
        Platform.get().events().playerDisconnect((connection, server) -> FirstAppearance.LOADED.remove(connection.getUUID()));
        Platform.get().network().c2s(WorldLoaded.TYPE, WorldLoaded.CODEC);
        Platform.get().network().onServer(WorldLoaded.TYPE, (sign, context) -> context.server().execute(() -> loaded2(context.player())));
    }

    public static void loaded2(ServerPlayer player) {
        if (player != null) {
            FirstAppearance.LOADED.add(player.getUUID());
        }
    }

    static boolean loaded(Player player) {
        return FirstAppearance.LOADED.contains(player.getUUID());
    }

    static boolean legacySave(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME).decision;
    }

    void changed() { setDirty(); }

    static java.util.List<? extends Player> viewers(BoryaEntity who) { return who.level().players(); }

    public static void greet(BoryaEntity borya) {
        FirstAppearance.greet(borya);
    }

    private static void entered(ServerPlayer player, MinecraftServer server) {
        FirstAppearance.entered(new Arrival(player, server));
    }

    public static BoryaEntity appeared(ServerPlayer player) {
        return FirstAppearance.spawn(new Arrival(player, player.serverLevel().getServer()));
    }

    static final class Arrival {
        final ServerPlayer player;
        final MinecraftServer server;
        final ServerLevel overworld;
        final ServerLevel world3;
        final BlockPos origin;
        BlockPos place;

        Arrival(ServerPlayer player, MinecraftServer server) {
            this.player = player;
            this.server = server;
            overworld = server.overworld();
            world3 = overworld;
            origin = player.level() == world3 ? player.blockPosition() : world3.getSharedSpawnPos();
        }

        ServerLevel worldOfPlayer() { return player.serverLevel(); }
        long time() { return overworld.getGameTime(); }
        Appearance memory() { return overworld.getDataStorage().computeIfAbsent(FACTORY, NAME); }
        BoryaEntity create() { return (BoryaEntity)ModEntities.BORYA.create(world3); }
        float height(BoryaEntity borya) { return borya.getBbHeight(); }
        void dirt(BoryaEntity borya, int slot, int count) { borya.bag().setItem(slot, new ItemStack(Items.DIRT, count)); }
        void pickaxe(BoryaEntity borya, int slot) { borya.bag().setItem(slot, FormerOwnerPickaxe.newName()); }

        boolean hasCompanion() {
            for (ServerLevel level : server.getAllLevels()) {
                if (OwnLoading.of(level).hasSavedCompanion()
                    || !level.getEntities(ModEntities.BORYA, borya -> borya.isAlive()).isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        BoryaEntity add(BoryaEntity borya) {
            Vec3 where = Vec3.atBottomCenterOf(place);
            float turns = FirstAppearance.yaw(player.getX() - where.x, player.getZ() - where.z);
            borya.moveTo(where.x, where.y, where.z, turns, 0.0F);
            borya.setYHeadRot(turns);
            borya.finalizeSpawn(world3, world3.getCurrentDifficultyAt(borya.blockPosition()), MobSpawnType.COMMAND, null);
            if (!world3.addFreshEntity(borya) || borya.isRemoved()) return null;
            McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", borya.blockPosition().toShortString());
            return borya;
        }
    }
}
