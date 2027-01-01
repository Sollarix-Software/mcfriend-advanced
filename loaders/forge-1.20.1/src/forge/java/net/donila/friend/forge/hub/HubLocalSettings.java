package net.donila.friend.forge.hub;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.donila.friend.client.SpeechDisplay;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.settings.SettingsFile;

/** Track local edits independently of the values last applied from this account. */
final class HubLocalSettings {
    private static final Map<String, String> POSITIONS = Map.of("ABOVE_HEAD", "head", "ABOVE_INVENTORY",
            "inventory", "AND_THERE_AND_THERE", "both", "CHAT", "chat");

    private final SettingsFile file;
    private String oldGlow, oldMarker;
    private String baseSpeech, baseGlow, baseMarker;

    HubLocalSettings(SettingsFile file, Path legacy) {
        this.file = file;
        if (pair() != null) return;
        try {
            if (!Files.isRegularFile(legacy, LinkOption.NOFOLLOW_LINKS) || Files.size(legacy) > 16384) return;
            var data = JsonParser.parseString(Files.readString(legacy)).getAsJsonObject();
            oldGlow = color(data, "glow");
            oldMarker = color(data, "marker");
        } catch (IOException | RuntimeException ignored) {
            // Missing or malformed data is not a request to upload default colors.
        }
    }

    private static String color(JsonObject data, String key) {
        var item = data.get(key);
        if (item == null || !item.isJsonPrimitive() || !item.getAsJsonPrimitive().isString()) return null;
        String raw = item.getAsString().trim();
        if (!raw.matches("#?[0-9A-Fa-f]{6}")) return null;
        return "#" + raw.substring(raw.length() - 6).toUpperCase(Locale.ROOT);
    }

    private String pair() {
        String colors = file.get("glow.colors", "");
        if (file.get("hub.active.glow.colors", "").isEmpty()
                && colors.equals(file.get("hub.implicit.colors", ""))) return null;
        return colors.matches("[0-9A-Fa-f]{6},[0-9A-Fa-f]{6}") ? colors.toUpperCase(Locale.ROOT) : null;
    }

    private static final List<String> VISUAL = List.of("speech.position", "glow.colors");

    /** Save pre-link values in the same atomic write as the cloud update. */
    static void preserve(Map<String, String> changes) {
        var file = SettingsFile.client();
        for (String key : VISUAL) {
            if (!changes.containsKey(key)) continue;
            if (file.get("hub.active." + key, "").isEmpty()) {
                String original = file.get(key, "");
                if (key.equals("glow.colors") && !original.matches("[0-9A-Fa-f]{6},[0-9A-Fa-f]{6}")) {
                    original = GlowSettings.hex(GlowSettings.glow()) + "," + GlowSettings.hex(GlowSettings.marker());
                    changes.put("hub.implicit.colors", original);
                }
                changes.put("hub.previous." + key, original);
            }
            changes.put("hub.active." + key, changes.get(key));
        }
    }

    /** Remove account values on unlink or loss of settings access. Preserve later local edits. */
    static boolean release() {
        var file = SettingsFile.client();
        Map<String, String> changes = new LinkedHashMap<>();
        for (String key : VISUAL) {
            String active = file.get("hub.active." + key, "");
            if (active.isEmpty()) continue;
            String current = file.get(key, "");
            String previous = file.get("hub.previous." + key, "");
            if (active.equalsIgnoreCase(current)) changes.put(key, previous);
            else if (key.equals("glow.colors") && current.length() == 13 && previous.length() == 13 && active.length() == 13) {
                String glow = current.regionMatches(true, 0, active, 0, 6) ? previous : current;
                String marker = current.regionMatches(true, 7, active, 7, 6) ? previous : current;
                changes.put(key, glow.substring(0, 6) + "," + marker.substring(7));
            }
            changes.put("hub.active." + key, "");
            changes.put("hub.previous." + key, "");
        }
        if (changes.isEmpty()) return true;
        if (!file.setAll(changes)) return false;
        if (changes.containsKey("speech.position")) SpeechDisplay.loadSettings();
        if (changes.containsKey("glow.colors")) GlowSettings.load();
        return true;
    }

    HubMemory.Settings edits() {
        String position = POSITIONS.get(file.get("speech.position", ""));
        String colors = pair();
        String glow = colors == null ? oldGlow : "#" + colors.substring(0, 6);
        String marker = colors == null ? oldMarker : "#" + colors.substring(7);
        return new HubMemory.Settings(Objects.equals(position, baseSpeech) ? null : position,
                Objects.equals(glow, baseGlow) ? null : glow, Objects.equals(marker, baseMarker) ? null : marker,
                null, null, null, null, null);
    }

    boolean conflicts(HubMemory.Settings cloud) {
        var edits = edits();
        return different(edits.speech(), cloud.speech()) || different(edits.glowColor(), cloud.glowColor())
                || different(edits.markerColor(), cloud.markerColor());
    }

    private static boolean different(String local, String cloud) {
        return local != null && cloud != null && !local.equalsIgnoreCase(cloud);
    }

    boolean apply(HubMemory.Settings cloud) {
        var before = edits();
        if (!HubCloud.apply(cloud)) return false;
        if (cloud.speech() != null) baseSpeech = cloud.speech();
        String colors = pair();
        if (colors != null && (cloud.glowColor() != null || cloud.markerColor() != null)) {
            if (cloud.glowColor() != null || before.glowColor() == null) baseGlow = "#" + colors.substring(0, 6);
            if (cloud.markerColor() != null || before.markerColor() == null) baseMarker = "#" + colors.substring(7);
        }
        return true;
    }
}
