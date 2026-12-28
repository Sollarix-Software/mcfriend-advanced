package net.donila.friend.settings;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import net.donila.friend.mind.Settings;

/**
 * Fills only keys that were absent from an older mcfriend.json.
 * Values already stored for url, model, temperature and the rest stay as read.
 */
public final class MindFiles {
    private MindFiles() {
    }

    public static void afterLoad(Settings settings, JsonObject json) {
        afterLoad(settings, json, true);
    }

    public static void afterLoad(Settings settings, JsonObject json, boolean modern) {
        if (settings.provider == null) settings.provider = "";
        if (settings.apiKey == null) settings.apiKey = "";
        if (settings.providerKeys == null) settings.providerKeys = new LinkedHashMap<String, String>();
        if (!present(json, "url") || settings.url == null) {
            AiProvider selected = AiProvider.fromId(settings.provider);
            settings.url = (selected == null ? AiProvider.OLLAMA : selected).suggestedUrl();
        }
        if (!present(json, "model") || settings.model == null) settings.model = "friend";
        if (!present(json, "temperature")) settings.temperature = 0.7;
        if (!present(json, "maxTokens")) settings.maxTokens = 120;
        if (!present(json, "timeoutSeconds")) settings.timeoutSeconds = 60;
        settings.timeoutSeconds = Math.max(1, Math.min(120, settings.timeoutSeconds));
        if (!present(json, modern ? "enabled" : "chatEnabled")) settings.enabled = modern;
        if (!present(json, "reactToHits")) settings.reactToHits = true;
    }

    private static boolean present(JsonObject json, String key) {
        return json != null && json.has(key) && !json.get(key).isJsonNull();
    }
}
