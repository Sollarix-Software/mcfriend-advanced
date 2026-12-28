package net.donila.friend.client.glow;

import java.util.function.IntConsumer;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;

@ClientOnly
public final class GlowPalette {
    public interface Save {
        void colors(int glow, int marker);
    }

    interface Sliders {
        void add(int x, int y, String label, int component, IntConsumer change);
    }

    private final Save save;
    private final int[] components = new int[6];

    public GlowPalette(int glow, int marker, Save save) {
        this.save = save;
        unpack(0, glow);
        unpack(3, marker);
    }

    static GlowPalette current() {
        return new GlowPalette(GlowSettings.glow(), GlowSettings.marker(), GlowSettings::set);
    }

    private void unpack(int index, int color) {
        components[index] = GlowSettings.red(color);
        components[index + 1] = GlowSettings.green(color);
        components[index + 2] = GlowSettings.blue(color);
    }

    private int color(int index) {
        return components[index] << 16 | components[index + 1] << 8 | components[index + 2];
    }

    public int glowColor() { return color(0); }
    public int markerColor() { return color(3); }

    void sliders(int x, Sliders sliders) {
        String[] names = {Language.tr("Красный"), Language.tr("Зелёный"), Language.tr("Синий")};
        for (int i = 0; i < components.length; i++) {
            final int channel = i;
            int y = 34 + (i / 3) * 82 + (i % 3) * 20;
            sliders.add(x, y, names[i % 3], components[i], value -> change(channel, value));
        }
    }

    public static int value(double fraction) {
        return (int)Math.round(Math.max(0.0, Math.min(1.0, fraction)) * 255.0);
    }

    public void change(int channel, int value) {
        components[channel] = Math.max(0, Math.min(255, value));
        persist();
    }

    void persist() {
        save.colors(glowColor(), markerColor());
    }

    public void reset() {
        unpack(0, GlowSettings.DEFAULT_GLOW);
        unpack(3, GlowSettings.DEFAULT_MARKER);
        persist();
    }
}
