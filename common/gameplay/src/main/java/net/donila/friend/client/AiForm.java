package net.donila.friend.client;

import java.util.function.Consumer;
import net.donila.friend.settings.AiChecks;
import net.donila.friend.settings.AiProvider;
import net.donila.friend.settings.AiSettings;

/** Settings shown by the current provider. Never expose a stored key to an unknown provider. */
public final class AiForm {
    public final boolean urlEdit;
    public final boolean urlFixed;
    public final boolean key;
    private final Consumer<Boolean> change;
    private boolean enabled;

    public AiForm(AiProvider provider, boolean enabled, Consumer<Boolean> change) {
        this.change = change;
        urlEdit = provider != null && provider.editsUrl();
        urlFixed = provider != null && !urlEdit && provider.fixedUrl() != null;
        key = provider != null && provider.usesKey();
        this.enabled = enabled;
    }

    public int details() {
        return 1 + (urlEdit || urlFixed ? 1 : 0) + (key ? 1 : 0);
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean toggle() {
        boolean next = !enabled;
        change.accept(next);
        enabled = next;
        return enabled;
    }

    public String status(String url, String model, String apiKey, String temperature, String tokens, String timeout) {
        return AiChecks.status(AiSettings.providerId(), enabled,
            urlEdit && url != null ? url : AiSettings.url(),
            model != null ? model : AiSettings.model(), key && apiKey != null ? apiKey : "",
            temperature != null ? temperature : AiSettings.temperatureText(),
            tokens != null ? tokens : AiSettings.tokensText(), timeout != null ? timeout : AiSettings.timeoutText());
    }
}
