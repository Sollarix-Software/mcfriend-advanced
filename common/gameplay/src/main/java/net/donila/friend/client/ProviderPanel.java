package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.AiSettings;
import net.donila.friend.settings.AiProvider;
import net.minecraft.server.MinecraftServer;

/** Builds a fresh form on every provider change. The native screen only binds and paints widgets. */
@ClientOnly
final class ProviderPanel {
    static final String ENABLED = "mcfriend.settings.ai.enabled";

    enum Field {
        MODEL("model", 128, AiSettings::model, AiSettings::tryModel),
        URL("url", 512, AiSettings::url, AiSettings::tryUrl),
        KEY("key", 512, AiSettings::apiKey, AiSettings::setApiKey),
        TEMPERATURE("temperature", 12, AiSettings::temperatureText, AiSettings::tryTemperature),
        TOKENS("tokens", 6, AiSettings::tokensText, AiSettings::tryTokens),
        TIMEOUT("timeout", 4, AiSettings::timeoutText, AiSettings::tryTimeout);

        final String label;
        final int limit;
        final Supplier<String> read;
        final Consumer<String> write;

        Field(String id, int limit, Supplier<String> read, Consumer<String> write) {
            this.label = "mcfriend.settings.ai." + id;
            this.limit = limit;
            this.read = read;
            this.write = write;
        }
    }

    static final class Input {
        final Field field;
        final int x, y, width, labelX, labelY;
        final boolean editable;

        Input(Field field, int x, int y, int width, int labelX, int labelY, boolean editable) {
            this.field = field;
            this.x = x;
            this.y = y;
            this.width = width;
            this.labelX = labelX;
            this.labelY = labelY;
            this.editable = editable;
        }
    }

    final AiProvider provider = AiSettings.displayed();
    final List<Input> inputs = new ArrayList<>();
    final AiForm form;
    private final String[] values = new String[Field.values().length];
    private final SettingsPanel panel;
    private final boolean compact;
    private final int line;
    final int statusY;
    final int toggleX, toggleY, toggleWidth, providerWidth;

    ProviderPanel(SettingsPanel panel, MinecraftServer server, boolean compact, int row, int labelWidth) {
        this.panel = panel;
        this.compact = compact;
        this.line = compact ? row : 22;
        form = aiForm(provider, server);
        panel.place(compact ? (2 + form.details()) * row + 42 : panel.row * 2 + 22 * form.details() + 46, true);
        int x = panel.innerX(), w = panel.innerW(), y = panel.contentY;
        toggleWidth = compact ? Math.min(108, w / 3) : w;
        toggleX = x + w - toggleWidth;
        toggleY = y + (compact ? 0 : panel.row);
        providerWidth = compact ? w - toggleWidth - 4 : w;
        y += compact ? row : 2 * panel.row;
        int label = compact ? Math.min(72, w / 3) : labelWidth;
        y = detail(Field.MODEL, label, y, true);
        if (form.urlEdit || form.urlFixed) y = detail(Field.URL, label, y, form.urlEdit);
        if (form.key) y = detail(Field.KEY, label, y, true);

        y += compact ? 11 : 12;
        int column = (w - 12) / 3;
        int left = x;
        for (Field field : new Field[] {Field.TEMPERATURE, Field.TOKENS, Field.TIMEOUT}) {
            int width = field == Field.TIMEOUT ? x + w - left : column;
            add(new Input(field, left, y, width, left, y - 11, true));
            left += column + 6;
        }
        statusY = y + (compact ? row : 24);
    }

    private int detail(Field field, int label, int y, boolean editable) {
        int x = panel.innerX();
        add(new Input(field, x + label, y, Math.max(40, panel.innerW() - label), x, y + (compact ? 4 : 6), editable));
        return y + line;
    }

    private void add(Input input) {
        inputs.add(input);
        values[input.field.ordinal()] = input.field.read.get();
    }

    void cycle() {
        AiSettings.cycle();
        panel.open(SettingsFlow.View.AI);
    }

    String value(Field field) { return values[field.ordinal()]; }

    void edit(Input input, String text) {
        if (!input.editable) return;
        values[input.field.ordinal()] = text;
        input.field.write.accept(text);
    }

    String status() {
        return form.status(value(Field.URL), value(Field.MODEL), value(Field.KEY),
            value(Field.TEMPERATURE), value(Field.TOKENS), value(Field.TIMEOUT));
    }

    String providerName() {
        return "mcfriend.settings.ai.provider." + (provider == null ? "unknown" : provider.id());
    }

    private static AiForm aiForm(AiProvider provider, MinecraftServer server) {
        if (server == null) return new AiForm(provider, AiSettings.enabled(), enabled -> AiSettings.toggleEnabled());
        return new AiForm(provider, net.donila.friend.entity.CompanionAi.enabled(server), enabled ->
            server.execute(() -> net.donila.friend.entity.CompanionAi.setEnabled(server, enabled)));
    }
}
