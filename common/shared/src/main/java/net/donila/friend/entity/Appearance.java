package net.donila.friend.entity;

import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.donila.friend.task.OtherWorld;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.donila.friend.platform.SavedRecord;
import net.minecraft.world.phys.Vec3;

public final class Appearance extends SavedRecord {
    private static final String NAME = "mcfriend_borya_appeared";
    public static boolean firstBottomOnPrepWall;
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    boolean decision;
    boolean retry;

    public static boolean firstBottom(Level world3) {
        return FirstAppearance.firstDay(!WALL || firstBottomOnPrepWall, world3.getGameTime(), world3.getDayTime());
    }

    private Appearance() {
    }

    private static Appearance load(CompoundTag TAG) {
        Appearance memory = new Appearance();
        memory.decision = TAG.getBoolean("решено");
        memory.retry = TAG.getBoolean("повторитьПоявление");
        return memory;
    }

    public CompoundTag save(CompoundTag nbt) {
        nbt.putBoolean("решено", this.decision);
        if (retry) nbt.putBoolean("повторитьПоявление", true);
        return nbt;
    }

    public static void register() {
        Companions.register();
        Platform.get().events().serverStopped(server -> FirstAppearance.LOADED.clear());
        Platform.get().events().playerJoin((connection, server) -> entered(connection, server));
        Platform.get().events().playerDisconnect((connection, server) -> FirstAppearance.LOADED.remove(connection.getUUID()));
        WorldLoaded.register();
    }

    public static void loaded2(ServerPlayer player) {
        if (player != null) {
            FirstAppearance.LOADED.add(player.getUUID());
        }
    }

    static boolean loaded(Player player) {
        return FirstAppearance.LOADED.contains(player.getUUID());
    }

    static boolean testWorld() { return WALL; }

    static boolean legacySave(MinecraftServer server) {
        return fetch(server.overworld(), NAME, Appearance::new, Appearance::load, false).decision;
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
            world3 = FirstAppearance.destination(player.serverLevel(), overworld,
                ArrivalHooks.POLICY.preferLocalSpawn, OtherWorld::top);
            origin = player.level() == world3 ? player.blockPosition() : world3.getSharedSpawnPos();
        }

        ServerLevel worldOfPlayer() { return player.serverLevel(); }
        long time() { return overworld.getGameTime(); }
        Appearance memory() { return fetch(overworld, NAME, Appearance::new, Appearance::load, false); }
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
            ArrivalHooks.spawn(world3, borya);
            if (!world3.addFreshEntity(borya) || borya.isRemoved()) return null;
            McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", borya.blockPosition().toShortString());
            return borya;
        }
    }
}
