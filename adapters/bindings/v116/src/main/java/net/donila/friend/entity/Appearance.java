package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;
import net.donila.friend.platform.Platform;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.WorldLoaded;
import net.donila.friend.item.FormerOwnerPickaxe;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.PersistentState;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

public final class Appearance
extends PersistentState {
    public Appearance() { super(NAME); }
    private static final String NAME = "mcfriend_borya_appeared";
    public static boolean firstBottomOnPrepWall;
    private static final boolean WALL = System.getProperty("fabric-api.gametest") != null;
    boolean decision;
    boolean retry;

    public static boolean firstBottom(World world3) {
        return FirstAppearance.firstDay(!WALL || firstBottomOnPrepWall, world3.getTime(), world3.getTimeOfDay());
    }

    public void fromTag(NbtCompound TAG) {
        this.decision = TAG.getBoolean("решено");
        this.retry = TAG.getBoolean("повторитьПоявление");
    }

    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putBoolean("решено", this.decision);
        if (retry) nbt.putBoolean("повторитьПоявление", true);
        return nbt;
    }

    public static void register() {
        Companions.register();
        Platform.get().events().serverStopped(server -> FirstAppearance.LOADED.clear());
        Platform.get().events().playerJoin((player, server) -> Appearance.entered(player, server));
        Platform.get().events().playerDisconnect((player, server) -> FirstAppearance.LOADED.remove(player.getUuid()));
        Platform.get().network().c2s(WorldLoaded.TYPE, WorldLoaded.CODEC);
        Platform.get().network().onServer(WorldLoaded.TYPE, (sign, context) -> context.server().execute(() -> Appearance.loaded2(context.player())));
    }

    public static void loaded2(ServerPlayerEntity player) {
        if (player != null) {
            FirstAppearance.LOADED.add(player.getUuid());
        }
    }

    static boolean loaded(PlayerEntity player) {
        return FirstAppearance.LOADED.contains(player.getUuid());
    }

    static boolean testWorld() { return WALL; }

    void changed() { markDirty(); }

    static java.util.List<? extends PlayerEntity> viewers(BoryaEntity who) { return who.getEntityWorld().getPlayers(); }

    public static void greet(BoryaEntity borya) {
        FirstAppearance.greet(borya);
    }

    private static void entered(ServerPlayerEntity player, MinecraftServer server) {
        FirstAppearance.entered(new Arrival(player, server));
    }

    public static BoryaEntity appeared(ServerPlayerEntity player) {
        return FirstAppearance.spawn(new Arrival(player, player.getServerWorld().getServer()));
    }

    static final class Arrival {
        final ServerPlayerEntity player;
        final MinecraftServer server;
        final ServerWorld overworld;
        final ServerWorld world3;
        final BlockPos origin;
        BlockPos place;

        Arrival(ServerPlayerEntity player, MinecraftServer server) {
            this.player = player;
            this.server = server;
            overworld = server.getOverworld();
            world3 = player.getServerWorld();
            origin = player.getBlockPos();
        }

        ServerWorld worldOfPlayer() { return player.getServerWorld(); }
        long time() { return overworld.getTime(); }
        Appearance memory() { return (Appearance)overworld.getPersistentStateManager().getOrCreate(Appearance::new, NAME); }
        BoryaEntity create() { return (BoryaEntity)ModEntities.BORYA.create((World)world3); }
        float height(BoryaEntity borya) { return borya.getHeight(); }
        void dirt(BoryaEntity borya, int slot, int count) { borya.bag().setStack(slot, new ItemStack((ItemConvertible)Items.DIRT, count)); }
        void pickaxe(BoryaEntity borya, int slot) { borya.bag().setStack(slot, FormerOwnerPickaxe.newName()); }

        boolean hasCompanion() {
            for (ServerWorld level : server.getWorlds()) {
                if (OwnLoading.of(level).hasSavedCompanion()
                    || !level.getEntitiesByType(ModEntities.BORYA, borya -> borya.isAlive()).isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        BoryaEntity add(BoryaEntity borya) {
            Vec3d where = Vec3d.ofBottomCenter((Vec3i)(place));
            float turns = FirstAppearance.yaw(player.getX() - where.x, player.getZ() - where.z);
            borya.refreshPositionAndAngles(where.x, where.y, where.z, turns, 0.0f);
            borya.setHeadYaw(turns);
            borya.initialize((ServerWorldAccess)world3, world3.getLocalDifficulty(borya.getBlockPos()), SpawnReason.COMMAND, null, null);
            if (!world3.spawnEntity((Entity)borya) || borya.removed) return null;
            McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", PositionText.format(borya.getBlockPos()));
            return borya;
        }
    }
}
