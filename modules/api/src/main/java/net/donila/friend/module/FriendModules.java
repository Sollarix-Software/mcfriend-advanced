package net.donila.friend.module;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.function.Supplier;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.carryon.CarryOnModule;
import net.donila.friend.platform.Platform;

public final class FriendModules {
    private static final List<FriendModule> active = new ArrayList<>();
    private static final Properties settings = new Properties();

    private FriendModules() {}

    public static void init() {
        active.clear();
        settings.clear();
        Path file = Platform.get().configDir().resolve("mcfriend-modules.properties");
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                settings.load(reader);
            } catch (IOException e) {
                McFriend.LOGGER.warn("Could not read module configuration", e);
            }
        }
        register("carryon", "carryon", CarryOnModule::new);
        Platform.get().events().serverStarted(server -> {
            for (FriendModule module : active) module.serverStarted();
        });
    }

    public static void register(String id, String requiredMod, Supplier<FriendModule> create) {
        if (!option(id, true) || (requiredMod != null && !Platform.get().isModLoaded(requiredMod))) return;
        for (FriendModule existing : active) {
            if (existing.id().equals(id)) return;
        }
        FriendModule module = create.get();
        module.init();
        active.add(module);
    }

    public static boolean option(String key, boolean fallback) {
        return Boolean.parseBoolean(settings.getProperty(key, Boolean.toString(fallback)));
    }

    public static boolean enabled(String id) {
        for (FriendModule module : active) if (module.id().equals(id)) return true;
        return false;
    }

    public static void clientStarted() {
        for (FriendModule module : active) module.clientStarted();
    }

    public static void tick(BoryaEntity borya) {
        for (FriendModule module : active) module.tick(borya);
    }

    public static boolean canPickUp(BoryaEntity borya, UUID player) {
        for (FriendModule module : active) if (!module.canPickUp(borya, player)) return false;
        return true;
    }
}
