package net.donila.friend.client;

import java.util.LinkedHashMap;
import java.util.Map;
import net.donila.friend.mind.Settings;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.AiChecks;
import net.donila.friend.settings.AiProvider;
import net.donila.friend.settings.AiSettings;

/** In-memory form. Switching providers must neither persist a draft nor copy a secret to another service. */
@ClientOnly
final class ProviderPanel {
    AiProvider provider = AiSettings.displayed();
    String model = AiSettings.model();
    String url = AiSettings.url();
    String temperature = AiSettings.temperatureText();
    String tokens = AiSettings.tokensText();
    String timeout = AiSettings.timeoutText();
    boolean enabled = AiSettings.enabled();
    boolean dirty;
    boolean legacyChanged;
    private final Map<String, String> keys = new LinkedHashMap<>();

    ProviderPanel() {
        Settings settings = Settings.get();
        if (settings.providerKeys != null) keys.putAll(settings.providerKeys);
        if (provider != null && provider.usesKey()) keys.put(provider.id(), settings.apiKey);
    }

    void cycle() {
        AiProvider[] providers = AiProvider.values();
        AiProvider next = providers[provider == null ? 0 : (provider.ordinal() + 1) % providers.length];
        url = next.selectedUrl(provider, url);
        provider = next;
        dirty = true;
    }

    String key() {
        if (provider == null || !provider.usesKey()) return "";
        String value = keys.get(provider.id());
        return value == null ? "" : value;
    }

    void key(String value) { keys.put(provider.id(), value); }

    String status() {
        return AiChecks.status(provider == null ? AiSettings.providerId() : provider.id(), true,
            url, model, key(), temperature, tokens, timeout);
    }

    void apply(Settings settings) {
        if (legacyChanged) settings.enabled = enabled;
        if (!dirty) return;
        settings.provider = provider.id();
        settings.model = model.trim();
        settings.url = url.trim();
        settings.apiKey = key();
        settings.providerKeys = new LinkedHashMap<>(keys);
        settings.temperature = AiChecks.parseDouble(temperature);
        settings.maxTokens = AiChecks.parseInt(tokens);
        settings.timeoutSeconds = AiChecks.parseInt(timeout);
    }
}
