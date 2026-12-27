package net.donila.friend.settings;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;

public final class SettingsFile {
    private static SettingsFile client;

    public static SettingsFile client() {
        if (client == null) {
            client = new SettingsFile(Platform.get().configDir().resolve("mcfriend-client.properties"));
        }
        return client;
    }

    private final Path path;
    private final Properties values;
    private boolean preserveOriginal;

    public SettingsFile(Path path) {
        this(path, new Properties());
    }

    public SettingsFile(Path path, Properties defaults) {
        this.path = path;
        Properties loaded = new Properties(defaults);
        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                loaded.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                McFriend.LOGGER.warn("Could not read settings from {}", path, e);
                loaded.clear();
                preserveOriginal = true;
            }
        }
        this.values = loaded;
    }

    public String get(String key, String fallback) {
        return values.getProperty(key, fallback);
    }

    public void createIfMissing(Map<String, String> defaults) {
        if (Files.exists(path)) return;
        defaults.forEach((key, fallback) -> values.setProperty(key, get(key, fallback)));
        save();
    }

    public void set(String key, String value) {
        values.setProperty(key, value);
        save();
    }

    private void save() {
        try {
            StringWriter writer = new StringWriter();
            values.store(writer, "McFriend");
            Path backup = MindConfigFile.replace(path, writer.toString(), preserveOriginal);
            preserveOriginal = false;
            if (backup != null) McFriend.LOGGER.warn("Original settings preserved at {}", backup);
        } catch (IOException e) {
            McFriend.LOGGER.warn("Could not save settings to {}", path, e);
        }
    }
}
