package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Companions;
import net.donila.friend.platform.Platform;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

public final class WorldSkills extends SkillState {
    private static final ThreadLocal<WorldSkills> UNSCOPED = ThreadLocal.withInitial(WorldSkills::new);
    private static volatile WorldSkills client = new WorldSkills();
    // Integrated shared worlds keep their original live record on both threads.
    private static volatile WorldSkills shared;
    private static volatile MinecraftServer server;

    private final String key;

    WorldSkills() { this(NAME); }

    private WorldSkills(String key) {
        this.key = key;
    }

    @Override public String getId() {
        return key;
    }

    private static WorldSkills newName() {
        return SkillViews.fresh(new WorldSkills());
    }

    public static WorldSkills get() {
        return SkillViews.current(shared, WorldSkills::fallback);
    }

    private static WorldSkills fallback() {
        MinecraftServer running = server;
        if (running == null || !running.isOnThread()) return client;
        return SkillViews.server(Companions.personal(running), () -> legacy(running), UNSCOPED);
    }

    private static WorldSkills legacy(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(WorldSkills::newName, NAME);
    }

    public static WorldSkills forOwner(MinecraftServer server, UUID owner) {
        if (SkillViews.useOriginal(owner, Companions.personal(server), () -> Companions.legacyOwner(server))) return legacy(server);
        String key = NAME + "_" + owner;
        return server.getOverworld().getPersistentStateManager().getOrCreate(() -> new WorldSkills(key), key);
    }

    public static Scope activate(ServerPlayerEntity player) {
        return new Scope(forOwner(player.getServerWorld().getServer(), player.getUuid()));
    }

    public static Scope activate(BoryaEntity borya) {
        if (borya.getEntityWorld() instanceof ServerWorld && borya.ownerId().isPresent()) {
            ServerWorld level = (ServerWorld)borya.getEntityWorld();
            return new Scope(forOwner(level.getServer(), borya.ownerId().get()));
        }
        return new Scope(get());
    }

    public static void register() {
        Platform.get().events().worldLoad((running, level) -> {
            if (level.getRegistryKey() == World.OVERWORLD) {
                server = running;
                if (!Companions.personal(level)) shared = level.getPersistentStateManager().getOrCreate(WorldSkills::newName, NAME);
            }
        });
        Platform.get().events().serverStopped(running -> {
            shared = null;
            server = null;
            client = new WorldSkills();
            SkillViews.stop(UNSCOPED);
        });
        Platform.get().events().serverTickEnd(running -> {
            if (!Companions.personal(running)) SkillClock.tick(running.getOverworld());
        });
    }

    void changed() {
        markDirty();
    }

    static void receive(NbtCompound data) {
        if (shared != null) return;
        WorldSkills next = new WorldSkills();
        if (data != null) {
            next.fromTag(data);
            next.windowMineOpensMs = client.windowMineOpensMs;
            next.returnWiggle = client.returnWiggle;
            next.firstDigWaitSms = client.firstDigWaitSms;
        }
        client = next;
    }

    public void fromTag(NbtCompound TAG) {
        SkillCodec.read(this, new SkillNbt(TAG));
    }

    public NbtCompound writeNbt(NbtCompound nbt) {
        SkillCodec.write(this, new SkillNbt(nbt));
        return nbt;
    }
}
