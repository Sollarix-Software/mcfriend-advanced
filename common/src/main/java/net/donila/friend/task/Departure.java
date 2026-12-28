package net.donila.friend.task;
import net.donila.friend.platform.NbtCompat;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.donila.friend.platform.Platform;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

public final class Departure extends SavedData {
    public static final boolean ON = true;
    static final int PARTICLE = DepartureRules.PARTICLES;
    private static final String NAME = DepartureRules.NAME;
    private static final Factory<Departure> FACTORY = new Factory<>(Departure::new, Departure::load, null);
    private final DepartureRules rules = new DepartureRules();
    private final Set<UUID> departed = rules.owners;

    private Departure() {
    }

    private static Departure load(CompoundTag TAG, Provider registries) {
        Departure by = new Departure();
        by.rules.shared = TAG.getBoolean("ушёл");
        for (var entry : NbtCompat.list(TAG, "Owners", 11)) by.departed.add(NbtUtils.loadUUID(entry));
        return by;
    }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
        nbt.putBoolean("ушёл", this.rules.shared);
        ListTag owners = new ListTag();
        departed.forEach(id -> owners.add(NbtUtils.createUUID(id)));
        nbt.put("Owners", owners);
        return nbt;
    }

    private static Departure of(MinecraftServer server) {
        return (Departure)server.overworld().getDataStorage().computeIfAbsent(FACTORY, "mcfriend_borya_left");
    }

    public static boolean leave2(Level world3) {
        return world3 instanceof ServerLevel with && of(with.getServer()).rules.shared;
    }

    public static boolean left(ServerPlayer player) {
        Departure data = of(player.serverLevel().getServer());
        return data.rules.left(player.getUUID(), () -> player.serverLevel().getServer().isSingleplayerOwner(player.getGameProfile()));
    }

    public static void forgetsForCheck(ServerLevel world3) {
        Departure by = of(world3.getServer());
        by.rules.shared = false;
        by.setDirty();
    }

    public static void register() {
        Platform.get().events().entityLoad((entity, world3) -> {
            if (entity instanceof BoryaEntity) {
                DepartureRules.loaded((BoryaEntity)entity, () -> leave2(world3), entity::discard);
            }
        });
    }

    static final class Listener {
        final Player player;
        Listener(Player player) { this.player = player; }
        void warn() {
            player.sendSystemMessage(Component.translatable("mcfriend.walled.warn").withStyle(ChatFormatting.RED));
        }
    }

    static void warned2(BoryaEntity who, Player you) {
        DepartureRules.speak(who, new Listener(you), true);
    }

    static void sayGoodbye(BoryaEntity who, Player you) {
        DepartureRules.speak(who, new Listener(you), false);
    }

    static void leave(BoryaEntity who, ServerLevel world3) {
        if (who.isRemoved()) return;
        Departure by = of(world3.getServer());
        by.rules.leave(who, by.new Effects(who, world3));
    }

    final class Effects {
        private final BoryaEntity who;
        private final ServerLevel world3;
        final Vec3 where;

        Effects(BoryaEntity who, ServerLevel world3) {
            this.who = who;
            this.world3 = world3;
            this.where = who.position();
        }

        void teleport() {
            world3.sendParticles(ParticleTypes.PORTAL, where.x, where.y + who.getBbHeight() * 0.5, where.z, PARTICLE, 0.6, who.getBbHeight() * 0.5, 0.6, 0.8);
            world3.playSound(null, where.x, where.y, where.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
            LightningBolt lightning = (LightningBolt)EntityType.LIGHTNING_BOLT.create(world3);
            if (lightning != null) {
                lightning.moveTo(where.x, where.y, where.z);
                world3.addFreshEntity(lightning);
            }
        }

        Iterable<ServerPlayer> online() { return world3.getServer().getPlayerList().getPlayers(); }
        ServerPlayer find(UUID owner) { return world3.getServer().getPlayerList().getPlayer(owner); }
        void send(ServerPlayer player) {
            player.sendSystemMessage(Component.translatable("mcfriend.walled.left").withStyle(ChatFormatting.RED));
        }

        void persist() { setDirty(); }
        void discard() { who.discard(); }
    }
}
