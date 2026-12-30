package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.mind.Settings;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;

/** All loaders use the same ownership transitions, including unloaded legacy companions. */
public final class Companions extends CompanionStorage {
    public static boolean personal(MinecraftServer server) { return of(server).registry.personal(); }

    public static UUID legacyOwner(MinecraftServer server) { return of(server).registry.legacyOwner(); }

    static Companions create(MinecraftServer server) {
        Companions data = new Companions();
        CompanionMode.Choice choice = CompanionWorld.choice(server);
        if (System.getProperty("fabric-api.gametest") == null && choice != null) {
            boolean dedicated = CompanionWorld.dedicated(server);
            data.registry.create(choice, dedicated, dedicated && choice != CompanionMode.Choice.EXISTING
                && Settings.get().personalCompanions);
            if (!dedicated) data.registry.story = CompanionWorld.story(server);
            data.changed();
        }
        return data;
    }

    public static void register() {
        Platform.get().events().worldLoad((server, level) -> {
            if (!CompanionWorld.overworld(level)) return;
            Companions data = Companions.of(level);
            if (!CompanionWorld.dedicated(server) && data.registry.story > 0) {
                net.donila.friend.module.impostor.ImpostorModule.open(server, data.registry.story,
                    CompanionWorld.story(server) > 0);
            }
        });
        Platform.get().events().entityLoad((entity, level) -> {
            if (entity instanceof BoryaEntity) onLoad(Companions.of(level.getServer()), (BoryaEntity)entity);
        });
        Platform.get().events().serverTickEnd(server -> {
            if (!CompanionWorld.oncePerSecond(server) || !Companions.personal(server)) return;
            CompanionWorld.players(server).forEach(player -> {
                if (player.isAlive() && !player.isSpectator()) {
                    BoryaEntity borya = Appearance.appeared(player);
                    if (borya != null) borya.greet(true);
                }
            });
        });
    }

    private static void onLoad(Companions data, BoryaEntity borya) {
        CompanionRegistry registry = data.registry;
        if (!registry.personal()) return;
        UUID owner = borya.ownerId().orElse(null);
        UUID id = CompanionWorld.id(borya);
        if (owner == null) {
            UUID known = registry.ownerOf(id);
            if (known != null) borya.setOwnerId(known);
            else if (registry.observeLegacy(id)) data.changed();
            return;
        }
        boolean first = registry.entity(owner) == null;
        if (!registry.register(owner, id)) CompanionWorld.discard(borya);
        else if (first) data.changed();
    }

    public static boolean assignLegacy(MinecraftServer server, UUID owner) {
        Companions data = Companions.of(server);
        if (!data.registry.assignLegacy(owner)) return false;
        BoryaEntity borya = CompanionWorld.loaded(server, data.registry.legacyEntity());
        if (borya != null) borya.setOwnerId(owner);
        data.changed();
        return true;
    }

    /** /time add advances lived time. Setting the clock bypasses this method. */
    public static void addLivedTime(MinecraftServer server, int time) {
        if (!personal(server)) {
            net.donila.friend.skills.BoryaProgress.timeAdded(time);
            return;
        }
        CompanionWorld.visit(server, who -> {
            if (!who.ownerId().isPresent()) return;
            try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(who)) {
                net.donila.friend.skills.BoryaProgress.timeAdded(time);
            }
        });
    }
}
