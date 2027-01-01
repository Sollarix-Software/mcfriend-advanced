package net.donila.friend.forge.hub;

import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.donila.friend.client.SpeechDisplay;
import net.donila.friend.entity.Companions;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.PlayerRelations;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.mind.Settings;
import net.donila.friend.settings.HitReactions;
import net.donila.friend.settings.SettingsFile;
import net.minecraft.client.Minecraft;

final class CloudGameChecks {
    private enum Stage { LINK, CONSENT, MEETING, FEED, SEPARATE, RECEIPT }
    private static Stage stage = Stage.LINK;
    private static CompletableFuture<Void> task;
    private static long fed;

    private CloudGameChecks() {}

    /** Continue in the already running integrated world, with the fixture's seventh device link. */
    static boolean world(Minecraft game) {
        if (task != null) {
            if (!task.isDone()) return false;
            task.join();
            task = null;
        }
        var server = game.getSingleplayerServer();
        var session = HubLinkScreen.session();
        if (!session.paired()) {
            session.tick();
            return false;
        }
        var sync = HubCloud.memory();
        var bond = sync.relationship();
        if (!sync.allows("behavior") || bond == null || !sync.canRecord()) return false;
        require(bond.friendship() <= 1, "another player's gift was recorded");
        switch (stage) {
            case LINK -> {
                require(!HubCloud.consent(), "behavior enabled by default");
                task = CompletableFuture.runAsync(() -> {
                    require(Companions.personal(server), "expected personal world");
                    require(HubCloud.behavior() == null && HitReactions.enabled(), "before consent");
                    var owner = server.getPlayerList().getPlayers().get(0);
                    var who = Companions.ownedBy(owner);
                    if (who == null) {
                        who = ModEntities.BORYA.create(owner.serverLevel());
                        require(who != null, "failed to create companion");
                        who.setOwnerId(owner.getUUID());
                        who.moveTo(owner.getX() + 2, owner.getY(), owner.getZ(), 0, 0);
                        require(owner.serverLevel().addFreshEntity(who), "failed to add personal companion");
                    }
                    require(who == Companions.ownedBy(owner), "unregistered companion");
                    who.setNoAi(true);
                    who.setNoGravity(true);
                    who.moveTo(owner.getX() + 2, owner.getY(), owner.getZ(), 0, 0);
                }, server);
                stage = Stage.CONSENT;
            }
            case CONSENT -> {
                require(HubCloud.toggleBehavior(), "failed to enable behavior");
                stage = Stage.MEETING;
            }
            case MEETING -> {
                if (!bond.met()) return false;
                task = CompletableFuture.runAsync(() -> {
                    require(!HitReactions.enabled() && Settings.get().reactToHits, "missing behavior override");
                    var owner = server.getPlayerList().getPlayers().get(0);
                    var relations = Companions.ownedBy(owner).relations();
                    relations.gift(UUID.randomUUID(), false, owner.serverLevel().getGameTime());
                    relations.gift(owner.getUUID(), true, owner.serverLevel().getGameTime());
                }, server);
                fed = System.nanoTime();
                stage = Stage.FEED;
            }
            case FEED -> {
                if (bond.friendship() != 1 || System.nanoTime() - fed < 1_500_000_000L) return false;
                task = CompletableFuture.runAsync(() -> {
                    var owner = server.getPlayerList().getPlayers().get(0);
                    Companions.ownedBy(owner).moveTo(owner.getX() + 36, owner.getY(), owner.getZ(), 0, 0);
                }, server);
                stage = Stage.SEPARATE;
            }
            case SEPARATE -> {
                if (bond.togetherSeconds() == 0) return false;
                require(HubCloud.toggleBehavior(), "failed to disable behavior");
                task = CompletableFuture.runAsync(() ->
                        require(HitReactions.enabled() && HubCloud.behavior() == null, "behavior not restored"), server);
                stage = Stage.RECEIPT;
            }
            case RECEIPT -> {
                require(sync.pending() == 0 && sync.problem().isEmpty(), "unconfirmed cloud writes");
                session.forget();
                return true;
            }
        }
        return false;
    }

    static void run() throws ReflectiveOperationException, IOException {
        var previous = SpeechDisplay.where();
        int glow = GlowSettings.glow();
        int marker = GlowSettings.marker();
        try {
            legacyColors();
            require(HubCloud.apply(new HubMemory.Settings("both", "#2468AC", "#F1AB23", 64, false,
                    false, true, false)), "settings not saved");
            require(SpeechDisplay.where() == SpeechDisplay.Where.AND_THERE_AND_THERE
                    && GlowSettings.glow() == 0x2468AC && GlowSettings.marker() == 0xF1AB23, "visual settings");
            require(HubCloud.behavior() == null && HitReactions.enabled() == Settings.get().reactToHits,
                    "behavior outside singleplayer");
            require(HubCloud.apply(new HubMemory.Settings(null, null, "#123456", null,
                    null, null, null, null)), "partial locator");
            require(HubCloud.apply(new HubMemory.Settings(null, null, null, null,
                    null, null, null, null)), "empty cloud");
            require(!HubCloud.apply(new HubMemory.Settings("head", "invalid", null, null,
                    null, null, null, null)), "malformed settings accepted");
            require(SpeechDisplay.where() == SpeechDisplay.Where.AND_THERE_AND_THERE
                    && GlowSettings.glow() == 0x2468AC && GlowSettings.marker() == 0x123456, "absent fields changed");
            var local = new HubLocalSettings(SettingsFile.client(), java.nio.file.Path.of("borya-glow.json"));
            var cloud = new HubMemory.Settings("both", "#2468AC", "#123456", null, null, null, null, null);
            require(!local.conflicts(cloud) && local.apply(cloud), "matching local choices");
            SpeechDisplay.where(SpeechDisplay.Where.CHAT);
            GlowSettings.set(0x2468AC, 0xFFFFFF);
            var edited = local.edits();
            require(local.conflicts(cloud) && "chat".equals(edited.speech()) && edited.glowColor() == null
                    && "#FFFFFF".equals(edited.markerColor()), "local edits after sync");
            require(HubLocalSettings.release(), "failed to release account settings");
            require(SpeechDisplay.where() == SpeechDisplay.Where.CHAT && GlowSettings.glow() == glow
                    && GlowSettings.marker() == 0xFFFFFF, "account colors leaked or local changes lost");
            require(HubCloud.apply(new HubMemory.Settings("both", "#A23C41", "#8421CD", null,
                    null, null, null, null)) && HubLocalSettings.release(), "second account release");
            require(SpeechDisplay.where() == SpeechDisplay.Where.CHAT && GlowSettings.glow() == glow
                    && GlowSettings.marker() == 0xFFFFFF, "second account settings leaked");
        } finally {
            HubLocalSettings.release();
            SpeechDisplay.where(previous);
            GlowSettings.set(glow, marker);
        }
        var relations = new PlayerRelations();
        var owner = UUID.randomUUID();
        var restore = PlayerRelations.class.getDeclaredMethod("restore", UUID.class, double.class,
                long.class, long.class, long.class);
        restore.setAccessible(true);
        restore.invoke(relations, owner, 6.5d, 0L, 0L, 1L);
        relations.gift(owner, true, 1201L);
        require(Double.valueOf(6.5).equals(HubBond.savedTrust(relations, owner))
                && HubBond.savedTrust(relations, UUID.randomUUID()) == null, "saved owner trust");
        restore.invoke(relations, owner, 7.5d, 0L, 0L, 2L);
        require(HubBond.savedTrust(relations, owner) == null, "ambiguous trust");
        require(HubBond.rounded(7.25) == 7.5, "rounding trust");
    }

    private static void legacyColors() throws IOException {
        var root = Files.createTempDirectory("hub-colors");
        var path = root.resolve("borya-glow.json");
        var preferences = root.resolve("client.properties");
        try {
            Files.writeString(path, "{\"glow\":\"#ABC123\",\"marker\":\"bad\"}");
            var file = new SettingsFile(preferences);
            var legacy = new HubLocalSettings(file, path).edits();
            require("#ABC123".equals(legacy.glowColor()) && legacy.markerColor() == null, "legacy color");
            file.set("glow.colors", "001122,00aaFF");
            var pair = new HubLocalSettings(file, path).edits();
            require("#001122".equals(pair.glowColor()) && "#00AAFF".equals(pair.markerColor()), "modern colors");
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(preferences);
            Files.deleteIfExists(root);
        }
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
