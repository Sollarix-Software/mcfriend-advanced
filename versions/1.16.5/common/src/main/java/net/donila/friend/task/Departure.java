package net.donila.friend.task;
import net.donila.friend.platform.Platform;
import net.minecraft.text.TranslatableText;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

public final class Departure extends PersistentState {
    public Departure() { super(NAME); }
    public static final boolean ON = true;
    static final int PARTICLE = DepartureRules.PARTICLES;
    private static final String NAME = DepartureRules.NAME;
    private final DepartureRules rules = new DepartureRules();
    private final Set<UUID> departed = rules.owners;

    public void fromTag(NbtCompound TAG) {
        this.rules.shared = TAG.getBoolean("ушёл");
        NbtCompound owners = TAG.getCompound("Owners");
        for (String key : owners.getKeys()) departed.add(UUID.fromString(key));
    }

    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putBoolean("ушёл", this.rules.shared);
        NbtCompound owners = new NbtCompound();
        departed.forEach(id -> owners.putBoolean(id.toString(), true));
        nbt.put("Owners", owners);
        return nbt;
    }

    private static Departure of(MinecraftServer server) {
        return (Departure)server.getOverworld().getPersistentStateManager().getOrCreate(Departure::new, NAME);
    }

    public static boolean leave2(World world3) {
        return world3 instanceof ServerWorld && of(((ServerWorld)world3).getServer()).rules.shared;
    }

    public static void forgetsForCheck(ServerWorld world3) {
        Departure by = Departure.of(world3.getServer());
        by.rules.shared = false;
        by.markDirty();
    }

    public static boolean left(ServerPlayerEntity player) {
        return of(player.getServerWorld().getServer()).rules.left(player.getUuid(), () -> false);
    }

    public static void register() {
        Platform.get().events().entityLoad((entity, world3) -> {
            if (entity instanceof BoryaEntity) {
                DepartureRules.loaded((BoryaEntity)entity, () -> leave2(world3), entity::remove);
            }
        });
    }

    static final class Listener {
        final PlayerEntity player;
        Listener(PlayerEntity player) { this.player = player; }
        void warn() {
            player.sendMessage((Text)new TranslatableText((String)"mcfriend.walled.warn").formatted(Formatting.RED), false);
        }
    }

    static void warned2(BoryaEntity who, PlayerEntity you) {
        DepartureRules.speak(who, new Listener(you), true);
    }

    static void sayGoodbye(BoryaEntity who, PlayerEntity you) {
        DepartureRules.speak(who, new Listener(you), false);
    }

    static void leave(BoryaEntity who, ServerWorld world3) {
        if (who.removed) return;
        Departure by = of(world3.getServer());
        by.rules.leave(who, by.new Effects(who, world3));
    }

    final class Effects {
        private final BoryaEntity who;
        private final ServerWorld world3;
        final Vec3d where;

        Effects(BoryaEntity who, ServerWorld world3) {
            this.who = who;
            this.world3 = world3;
            this.where = who.getPos();
        }

        void teleport() {
            world3.spawnParticles((ParticleEffect)ParticleTypes.PORTAL, where.x, where.y + (double)who.getHeight() * 0.5, where.z, PARTICLE, 0.6, (double)who.getHeight() * 0.5, 0.6, 0.8);
            world3.playSound(null, where.x, where.y, where.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.NEUTRAL, 1.0f, 1.0f);
            LightningEntity lightning = (LightningEntity)EntityType.LIGHTNING_BOLT.create((World)world3);
            if (lightning != null) {
                lightning.refreshPositionAfterTeleport(where.x, where.y, where.z);
                world3.spawnEntity((Entity)lightning);
            }
        }

        Iterable<ServerPlayerEntity> online() { return world3.getServer().getPlayerManager().getPlayerList(); }
        ServerPlayerEntity find(UUID owner) { return world3.getServer().getPlayerManager().getPlayer(owner); }
        void send(ServerPlayerEntity player) {
            player.sendMessage((Text)new TranslatableText((String)"mcfriend.walled.left").formatted(Formatting.RED), false);
        }

        void persist() { markDirty(); }
        void discard() { who.remove(); }
    }
}
