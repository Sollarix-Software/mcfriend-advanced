package net.donila.friend.skills;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Companions;
import net.donila.friend.platform.Platform;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class WorldSkills extends SkillState {
    private static final Factory<WorldSkills> FACTORY = new Factory<>(WorldSkills::newName, WorldSkills::load, null);
    private static final ThreadLocal<WorldSkills> UNSCOPED = ThreadLocal.withInitial(WorldSkills::new);
    private static volatile WorldSkills client = new WorldSkills();
    private static volatile MinecraftServer server;
    UUID presentationId = UUID.randomUUID();

    private WorldSkills() {
    }

    private static WorldSkills newName() {
        return SkillViews.fresh(new WorldSkills());
    }

    public static WorldSkills get() {
        return SkillViews.current(null, WorldSkills::fallback);
    }

    private static WorldSkills fallback() {
        MinecraftServer running = server;
        if (running == null || !running.isSameThread()) return client;
        return SkillViews.server(Companions.personal(running), () -> legacy(running), UNSCOPED);
    }

    private static WorldSkills legacy(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public static WorldSkills forOwner(MinecraftServer server, UUID owner) {
        // Keep the original NBT record as the migrated owner's record. The saved assignment is
        // the only migration operation, so a restart cannot repeat a copy or reset progress.
        if (SkillViews.useOriginal(owner, Companions.personal(server), () -> Companions.legacyOwner(server))) return legacy(server);
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME + "_" + owner);
    }

    static boolean clientView() {
        return ACTIVE.get() == null && (server == null || !server.isSameThread());
    }

    public static Scope activate(ServerPlayer player) {
        return new Scope(forOwner(player.serverLevel().getServer(), player.getUUID()));
    }

    public static Scope activate(BoryaEntity borya) {
        if (borya.level() instanceof ServerLevel level && borya.ownerId().isPresent()) {
            return new Scope(forOwner(level.getServer(), borya.ownerId().orElseThrow()));
        }
        return new Scope(get());
    }

    public static void register() {
        Platform.get().events().worldLoad((running, level) -> {
            if (level.dimension() == Level.OVERWORLD) server = running;
        });
        Platform.get().events().serverStopped(running -> {
            server = null;
            SkillViews.stop(UNSCOPED);
        });
        Platform.get().events().serverTickEnd(running -> {
            if (!Companions.personal(running)) SkillClock.tick(running.overworld());
        });
    }

    void changed() {
        setDirty();
    }

    static WorldSkills load(CompoundTag TAG, Provider registries) {
        WorldSkills p = new WorldSkills();
        if (TAG.hasUUID("PresentationId")) p.presentationId = TAG.getUUID("PresentationId");
        else p.setDirty();
        SkillCodec.read(p, new SkillNbt(TAG));
        return p;
    }

    public CompoundTag save(CompoundTag nbt, Provider registryLookup) {
        nbt.putUUID("PresentationId", presentationId);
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
