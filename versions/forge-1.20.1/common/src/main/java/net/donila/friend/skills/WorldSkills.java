package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Companions;
import net.donila.friend.platform.Platform;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class WorldSkills extends SkillState {
    private static final ThreadLocal<WorldSkills> UNSCOPED = ThreadLocal.withInitial(WorldSkills::new);
    private static volatile WorldSkills client = new WorldSkills();
    // Integrated shared worlds keep their original live record on both threads.
    private static volatile WorldSkills shared;
    private static volatile MinecraftServer server;

    WorldSkills() {
    }

    private static WorldSkills newName() {
        return SkillViews.fresh(new WorldSkills());
    }

    public static WorldSkills get() {
        return SkillViews.current(shared, WorldSkills::fallback);
    }

    private static WorldSkills fallback() {
        MinecraftServer running = server;
        if (running == null || !running.isSameThread()) return client;
        return SkillViews.server(Companions.personal(running), () -> legacy(running), UNSCOPED);
    }

    private static WorldSkills legacy(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(WorldSkills::load, WorldSkills::newName, NAME);
    }

    public static WorldSkills forOwner(MinecraftServer server, UUID owner) {
        if (SkillViews.useOriginal(owner, Companions.personal(server), () -> Companions.legacyOwner(server))) return legacy(server);
        String key = NAME + "_" + owner;
        return server.overworld().getDataStorage().computeIfAbsent(WorldSkills::load, WorldSkills::newName, key);
    }

    static boolean remoteClient() {
        return shared == null && ACTIVE.get() == null && (server == null || !server.isSameThread());
    }

    public static Scope activate(ServerPlayer player) {
        return new Scope(forOwner(player.serverLevel().getServer(), player.getUUID()));
    }

    public static Scope activate(BoryaEntity borya) {
        if (borya.level() instanceof ServerLevel level && borya.ownerId().isPresent()) {
            return new Scope(forOwner(level.getServer(), borya.ownerId().get()));
        }
        return new Scope(get());
    }

    public static void register() {
        Platform.get().events().worldLoad((running, level) -> {
            if (level.dimension() == Level.OVERWORLD) {
                server = running;
                if (!Companions.personal(level)) shared = level.getDataStorage().computeIfAbsent(WorldSkills::load, WorldSkills::newName, NAME);
            }
        });
        Platform.get().events().serverStopped(running -> {
            shared = null;
            server = null;
            client = new WorldSkills();
            SkillViews.stop(UNSCOPED);
        });
        Platform.get().events().serverTickEnd(running -> {
            if (!Companions.personal(running)) SkillClock.tick(running.overworld());
        });
    }

    void changed() {
        setDirty();
    }

    static WorldSkills load(CompoundTag TAG) {
        WorldSkills p = new WorldSkills();
        SkillCodec.read(p, new SkillNbt(TAG));
        return p;
    }

    public CompoundTag save(CompoundTag nbt) {
        SkillCodec.write(this, new SkillNbt(nbt));
        return nbt;
    }

    static void substitute(WorldSkills snapshot) {
        client = snapshot;
    }

    static void resetClient() {
        client = new WorldSkills();
    }
}
