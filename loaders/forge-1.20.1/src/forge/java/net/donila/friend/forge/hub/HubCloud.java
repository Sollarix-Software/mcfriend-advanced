package net.donila.friend.forge.hub;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.donila.friend.client.SpeechDisplay;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.mind.Settings;
import net.donila.friend.settings.SettingsFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraftforge.api.distmarker.Dist;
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
    private static HubMemory.Settings original;
    private static HubMemory.Settings applied;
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

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!HubBinding.ENABLED || event.phase != TickEvent.Phase.END) return;
        var session = HubLinkScreen.session();
        var access = session.access();
        if (access == null && memory == null) return;
        var sync = memory();
        if (!installation.equals(session.installationId())) {
            installation = session.installationId();
            HubBond.reset();
            overlay = null;
            applied = null;
            original = access == null ? null : local();
            consent = !installation.isEmpty() && Boolean.parseBoolean(
                    SettingsFile.client().get("hub.behavior." + installation, "false"));
        }
        sync.tick(access);
        if (access == null) return;
        var server = Minecraft.getInstance().getSingleplayerServer();
        var snapshot = sync.settings();
        boolean single = consent && sync.allows("behavior") && privateWorld(server);
        if (snapshot == null) {
            overlay = null;
            applied = null;
        } else if (snapshot != applied || single != (overlay != null)
                || (single && overlay.server() != server)) {
            boolean saved = apply(snapshot);
            overlay = single ? new Overlay(server, snapshot) : null;
            applied = snapshot;
            sync.applied(snapshot, saved, single);
        }
        HubBond.tick(sync);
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
        if (!SettingsFile.client().setAll(changes)) return false;
        if (changes.containsKey("speech.position")) SpeechDisplay.loadSettings();
        if (changes.containsKey("glow.colors")) GlowSettings.load();
        return true;
    }

    /** Read explicit choices before applying cloud values. Missing preferences are not defaults to upload. */
    static HubMemory.Settings local() {
        var file = SettingsFile.client();
        String selected = file.get("speech.position", "");
        String position = SPEECH.entrySet().stream().filter(entry -> entry.getValue().name().equals(selected))
                .map(Map.Entry::getKey).findFirst().orElse(null);
        String colors = file.get("glow.colors", "");
        boolean pair = colors.matches("[0-9a-fA-F]{6},[0-9a-fA-F]{6}");
        return new HubMemory.Settings(position, pair ? "#" + colors.substring(0, 6) : null,
                pair ? "#" + colors.substring(7) : null, null, null, null, null, null);
    }

    static HubMemory.Settings upload() {
        if (original == null || !memory().ready()) return null;
        var sync = memory();
        String position = sync.allows("speech") ? original.speech() : null;
        String glow = sync.allows("locator") ? original.glowColor() : null;
        String marker = sync.allows("locator") ? original.markerColor() : null;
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
