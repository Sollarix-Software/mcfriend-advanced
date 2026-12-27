import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.donila.friend.mind.Settings;
import net.donila.friend.platform.Platform;

class SettingsAcceptance {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory(Path.of(args[0]), "settings-");
        Platform.install((Platform) Proxy.newProxyInstance(Platform.class.getClassLoader(),
            new Class<?>[]{Platform.class}, (proxy, method, parameters) -> switch (method.getName()) {
                case "configDir" -> directory;
                default -> throw new UnsupportedOperationException(method.getName());
            }));
        Path file = directory.resolve("mcfriend.json");
        Settings defaults = Settings.get();
        require(Files.isRegularFile(file), "first run created defaults");
        require(reload().hearingRange == defaults.hearingRange, "defaults round trip");

        boolean legacy = args[1].equals("fabric-1.16.5");
        if (legacy) legacySkills();
        String old = legacy ? "{\"hearingRange\":24,\"apiKey\":\"synthetic-fixture\",\"future\":{\"enabled\":true}}" : "{\"hearingRange\":24,\"apiKey\":\"synthetic-fixture\"}";
        Files.writeString(file, old);
        Settings migrated = reload();
        require(migrated.hearingRange == 24 && migrated.reactToHits, "old values and missing defaults");
        require(Files.readString(file).equals(old), "old file left in place until save");
        migrated.save();
        require(Files.readString(file).contains("synthetic-fixture"), "synthetic key survived migration");
        if (legacy) {
            require(Files.readString(file).contains("enabled"), "nested unknown settings survived");

        }
        require(reload().hearingRange == 24, "old value survived save");

        byte[] damaged = {'{', '"', 'x', '"', ':', (byte) 0xC3};
        Files.write(file, damaged);
        Settings recovered = reload();
        require(recovered.hearingRange == defaults.hearingRange, "damaged file gives in-memory defaults");
        require(Arrays.equals(Files.readAllBytes(file), damaged), "read failure preserved exact bytes");
        recovered.hearingRange = 31;
        recovered.save();
        try (var files = Files.list(directory)) {
            var backups = files.filter(path -> path.getFileName().toString().endsWith(".bak")).toList();
            require(backups.size() == 1, "one recovery copy created");
            require(Arrays.equals(Files.readAllBytes(backups.get(0)), damaged), "recovery copy has exact bytes");
        }
        require(reload().hearingRange == 31, "explicit save writes valid settings");

        Files.delete(file);
        Files.createDirectory(file);
        Path marker = Files.writeString(file.resolve("keep"), "existing data");
        recovered.save();
        require(Files.readString(marker).equals("existing data"), "failed replacement left destination intact");
        try (var files = Files.list(directory)) {
            require(files.noneMatch(path -> path.getFileName().toString().endsWith(".tmp")), "temporary file cleaned after write failure");
        }
        Path props = directory.resolve("broken.properties");
        String raw = "a=false\nbad=\\uXXXX\nb=false\n";
        Files.writeString(props, raw);
        var settings = new net.donila.friend.settings.SettingsFile(props);
        settings.set("c", "true");
        settings.set("d", "true");
        try (var files = Files.list(directory)) {
            var backups = files.filter(path -> path.getFileName().toString().startsWith("broken.properties-corrupt-")).toList();
            require(backups.size() == 1 && Files.readString(backups.get(0)).equals(raw), "properties preserved");
        }
        require(new net.donila.friend.settings.SettingsFile(props).get("c", "").equals("true"), "properties saved");
        System.out.println("CI_SETTINGS_MIGRATION_RECOVERY_OK");
    }

    private static Settings reload() throws ReflectiveOperationException {
        Field current = Settings.class.getDeclaredField("current");
        current.setAccessible(true);
        current.set(null, null);
        return Settings.get();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
    private static void legacySkills() throws Exception {
        Class<?> skills = Class.forName("net.donila.friend.skills.WorldSkills");
        Class<?> rules = Class.forName("net.donila.friend.skills.SkillRules");
        Class<?> opened = Class.forName("net.donila.friend.skills.OpenSkills");
        Class<?> tag = Class.forName("net.minecraft.nbt.NbtCompound");
        var buy = rules.getDeclaredMethod("buy", String.class, String.class);
        buy.setAccessible(true);
        var receive = skills.getDeclaredMethod("receive", tag);
        receive.setAccessible(true);
        var points = skills.getDeclaredField("pointsFear");
        points.setAccessible(true);
        Object state = skills.getMethod("get").invoke(null);
        points.setInt(state, 3);
        require(!(boolean) buy.invoke(null, "fight", "м1"), "locked branch");
        opened.getMethod("opens2", String.class, String.class).invoke(null, "borya", "бой");
        require(!(boolean) buy.invoke(null, "fight", "м2"), "blocked by predecessor");
        require(!(boolean) buy.invoke(null, "fight", "unknown"), "invalid node");
        require((boolean) buy.invoke(null, "fight", "м1"), "first sword");
        require(!(boolean) buy.invoke(null, "fight", "м1"), "duplicate sword");
        require(!(boolean) buy.invoke(null, "fight", "м2"), "second tier still locked");
        require((boolean) buy.invoke(null, "fight", "б1"), "first armor");
        require((boolean) buy.invoke(null, "fight", "м2"), "second tier unlocked");
        require(!(boolean) buy.invoke(null, "fight", "б2"), "no points remaining");
        var show = rules.getDeclaredMethod("showTree", String.class, java.util.List.class, java.util.List.class);
        show.setAccessible(true);
        var fight = Class.forName("net.donila.friend.skills.FightProgress");
        show.invoke(null, "fight", java.util.List.of(1, 4), java.util.List.of("м1", "м5", "unknown"));
        require(java.util.List.of(1).equals(fight.getMethod("showWall").invoke(null)), "unlocked walls only");
        require(java.util.List.of("м1").equals(fight.getMethod("showNode").invoke(null)), "visible nodes only");
        show.invoke(null, "fight", java.util.List.of(), java.util.List.of());
        require(java.util.List.of("м1").equals(fight.getMethod("showNode").invoke(null)), "stale view preserved");
        Object snapshot = skills.getMethod("writeNbt", tag).invoke(state, tag.getConstructor().newInstance());
        receive.invoke(null, snapshot);
        Object mirror = skills.getMethod("get").invoke(null);
        require(mirror != state && points.getInt(mirror) == 0, "client balance");
        require((boolean) opened.getMethod("opens", String.class, String.class).invoke(null, "fight", "м2"),
            "client learned sword");
        receive.invoke(null, new Object[]{null});
        require(!(boolean) opened.getMethod("opens", String.class, String.class).invoke(null, "fight", "м2"),
            "disconnect clears skills");
        System.out.println("CI_LEGACY_SKILLS_OK");
    }

}
