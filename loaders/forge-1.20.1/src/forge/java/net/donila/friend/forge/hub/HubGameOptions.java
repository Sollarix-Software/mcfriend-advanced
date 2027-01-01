package net.donila.friend.forge.hub;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeSet;
import net.donila.friend.settings.SettingsFile;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/** This device's display preferences. No tokens, player IDs or server addresses are persisted. */
final class HubGameOptions {
    private static boolean loaded;
    private static String lastAddress;
    private static String lastKey;

    static void load() {
        if (loaded) return;
        var file = SettingsFile.client();
        HubPresence.publish = Boolean.parseBoolean(file.get("hub.publish", "true"));
        HubPresence.watch = Boolean.parseBoolean(file.get("hub.watch", "true"));
        HubPresence.showName = Boolean.parseBoolean(file.get("hub.name", "true"));
        HubPresence.miniatures = Boolean.parseBoolean(file.get("hub.mini", "true"));
        HubPresence.icons = Boolean.parseBoolean(file.get("hub.tab", "true"));
        for (String id : file.get("hub.excluded", "").split(",")) {
            if (id.matches("[0-9a-f]{64}")) HubPresence.disabled.add(id);
        }
        loaded = true;
    }

    static boolean save() {
        return SettingsFile.client().setAll(Map.of(
                "hub.publish", Boolean.toString(HubPresence.publish),
                "hub.watch", Boolean.toString(HubPresence.watch),
                "hub.name", Boolean.toString(HubPresence.showName),
                "hub.mini", Boolean.toString(HubPresence.miniatures),
                "hub.tab", Boolean.toString(HubPresence.icons),
                "hub.excluded", String.join(",", new TreeSet<>(HubPresence.disabled))));
    }

    static String serverKey(String raw) {
        if (raw.equals(lastAddress)) return lastKey;
        if (!ServerAddress.isValidAddress(raw)) return null;
        try {
            var address = ServerAddress.parseString(raw);
            String endpoint = PresenceTags.endpoint(address.getHost(), address.getPort());
            byte[] fingerprint = MessageDigest.getInstance("SHA-256").digest(endpoint.getBytes(StandardCharsets.UTF_8));
            lastAddress = raw;
            lastKey = HexFormat.of().formatHex(fingerprint);
            return lastKey;
        } catch (IllegalArgumentException | NoSuchAlgorithmException unsupported) {
            return null;
        }
    }

    private HubGameOptions() {}
}
