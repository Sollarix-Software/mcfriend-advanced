package net.donila.friend.forge.hub;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.client.SpeechDisplay;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.mind.Settings;
import net.donila.friend.platform.Platform;
import net.donila.friend.settings.SettingsFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class HubCloud {
    private static final Map<String, SpeechDisplay.Where> SPEECH = Map.of(
            "head", SpeechDisplay.Where.ABOVE_HEAD, "inventory", SpeechDisplay.Where.ABOVE_INVENTORY,
            "both", SpeechDisplay.Where.AND_THERE_AND_THERE, "chat", SpeechDisplay.Where.CHAT);
    private static HubMemory memory;
    private static String installation = "";
    private static List<String> permissions = List.of();
    private static boolean restore = true;
    private static long restoreAt;
    private static HubLocalSettings local;
    private static boolean conflict;
    private static boolean saved;
    private static HubMemory.Settings applied;
    private static HubMemory.Settings retry;
    private static long retryAt;
    private static boolean consent;
    private static volatile Overlay overlay;
    private record Overlay(IntegratedServer server, HubMemory.Settings settings) {}

    private HubCloud() {}

    static HubMemory memory() {
        if (memory == null) {
            String version = ModList.get().getModContainerById("mcfriend").orElseThrow().getModInfo().getVersion().toString();
            memory = new HubMemory(FMLPaths.CONFIGDIR.get().resolve("mcfriend-hub"), version);
        }
        return memory;
    }

    static boolean consent() { return consent; }
    static boolean conflict() { return conflict; }

    static boolean keepCloud(HubMemory sync) {
        // The network worker publishes snapshots on this same monitor. Keep the decision,
        // local write and receipt tied to the exact snapshot the player was shown.
        synchronized (sync) {
            if (sync.problem().equals("conflict")) {
                sync.discardSettings();
                return true;
            }
            var snapshot = sync.settings();
            if (!conflict || snapshot == null || snapshot != applied || !local.apply(snapshot)) return false;
            conflict = false;
            retry = null;
            saved = true;
            sync.applied(snapshot, true, overlay != null);
            return true;
        }
    }

    static boolean canRecord() {
        var access = HubLinkScreen.session().access();
        return access != null && installation.equals(access.installationId())
                && access.scopes().contains("relationship:read") && access.scopes().contains("relationship:write")
                && memory != null && memory.canRecord() && memory.relationship() != null;
    }

    static boolean toggleBehavior() {
        consent = !consent;
        if (!consent) overlay = null;
        return installation.isEmpty() || SettingsFile.client().setAll(Map.of(
                "hub.behavior." + installation, Boolean.toString(consent)));
    }

    static boolean privateWorld(IntegratedServer server) {
        return server != null && !server.isPublished() && server.getPlayerCount() == 1;
    }

    /** Accessed by gameplay field reads only. Never change the shared AI configuration or a LAN game. */
    public static HubMemory.Settings behavior() {
        Overlay local = overlay;
        if (local == null || !local.server().isSameThread() || !privateWorld(local.server())
                || local.server() != Minecraft.getInstance().getSingleplayerServer()) return null;
        return local.settings();
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        if (!HubBinding.ENABLED) return;
        overlay = null;
        if (memory != null) memory.close();
        HubLocalSettings.release();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!HubBinding.ENABLED || event.phase != TickEvent.Phase.END) return;
        var session = HubLinkScreen.session();
        if (session.paired()) session.tick();
        var access = session.access();
        List<String> scopes = access == null ? List.of() : access.scopes();
        boolean changed = !installation.equals(session.installationId());
        if (changed || !permissions.equals(scopes)) {
            if (changed || permissions.contains("settings:read") && !scopes.contains("settings:read")) {
                restore = true;
                local = null;
            }
            installation = session.installationId();
            permissions = scopes;
            HubBond.reset();
            if (memory != null) memory.tick(null);
            overlay = null;
            applied = null;
            retry = null;
            conflict = false;
            consent = !installation.isEmpty() && Boolean.parseBoolean(
                    SettingsFile.client().get("hub.behavior." + installation, "false"));
        }
        // A crash can leave the last session's visual values on disk. Restore before import.
        if (restore) {
            if (restoreAt != 0 && System.nanoTime() - restoreAt < 0) return;
            if (!HubLocalSettings.release()) {
                restoreAt = System.nanoTime() + 5_000_000_000L;
                return;
            }
            restore = false;
        }
        if (access == null) return;
        if (local == null) local = new HubLocalSettings(SettingsFile.client(),
                Platform.get().configDir().resolve("borya-glow.json"));
        var sync = memory();
        sync.tick(access);
        var server = Minecraft.getInstance().getSingleplayerServer();
        synchronized (sync) {
            applyCurrent(sync, server);
        }
        HubBond.tick(sync);
    }

    private static void applyCurrent(HubMemory sync, IntegratedServer server) {
        var snapshot = sync.settings();
        boolean single = consent && sync.allows("behavior") && privateWorld(server);
        if (snapshot == null) {
            overlay = null;
            applied = null;
            retry = null;
            conflict = false;
        } else if ((snapshot != applied && (retry != snapshot || System.nanoTime() - retryAt >= 0))
                || single != (overlay != null)
                || (single && overlay.server() != server)) {
            if (snapshot != applied) {
                conflict = local.conflicts(snapshot);
                saved = !conflict && local.apply(snapshot);
                if (!saved && !conflict) {
                    // A rolled-back file write leaves the same cloud object on the next poll.
                    retry = snapshot;
                    retryAt = System.nanoTime() + 5_000_000_000L;
                } else {
                    retry = null;
                }
            }
            overlay = single ? new Overlay(server, snapshot) : null;
            applied = retry == null ? snapshot : null;
            if (!conflict) sync.applied(snapshot, saved, single);
        }
    }

    static boolean apply(HubMemory.Settings snapshot) {
        Map<String, String> changes = new LinkedHashMap<>();
        if (snapshot.speech() != null) {
            var choice = SPEECH.get(snapshot.speech());
            if (choice == null) return false;
            changes.put("speech.position", choice.name());
        }
        if (snapshot.glowColor() != null || snapshot.markerColor() != null) {
            String glow = snapshot.glowColor() == null ? "#" + GlowSettings.hex(GlowSettings.glow()) : snapshot.glowColor();
            String marker = snapshot.markerColor() == null ? "#" + GlowSettings.hex(GlowSettings.marker()) : snapshot.markerColor();
            if (!glow.matches("#[0-9A-Fa-f]{6}") || !marker.matches("#[0-9A-Fa-f]{6}")) return false;
            changes.put("glow.colors", glow.substring(1) + "," + marker.substring(1));
        }
        if (changes.isEmpty()) return true;
        HubLocalSettings.preserve(changes);
        if (!SettingsFile.client().setAll(changes)) return false;
        if (changes.containsKey("speech.position")) SpeechDisplay.loadSettings();
        if (changes.containsKey("glow.colors")) GlowSettings.load();
        return true;
    }

    static HubMemory.Settings upload() {
        if (local == null || !memory().ready()) return null;
        var sync = memory();
        var edited = local.edits();
        String position = sync.allows("speech") ? edited.speech() : null;
        String glow = sync.allows("locator") ? edited.glowColor() : null;
        String marker = sync.allows("locator") ? edited.markerColor() : null;
        if (consent && sync.allows("behavior") && privateWorld(Minecraft.getInstance().getSingleplayerServer())) {
            var local = Settings.get();
            int range = (int) local.hearingRange;
            Integer hearing = local.hearingRange == range && Set.of(4, 8, 16, 32, 64).contains(range) ? range : null;
            return new HubMemory.Settings(position, glow, marker, hearing, local.explain, local.showPaths,
                    local.lay, local.reactToHits);
        }
        if (position == null && glow == null && marker == null) return null;
        return new HubMemory.Settings(position, glow, marker, null, null, null, null, null);
    }
}
