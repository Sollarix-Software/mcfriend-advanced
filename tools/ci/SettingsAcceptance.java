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
        require(defaults.enabled == !legacy, "chat defaults match the config format");
        String chatKey = legacy ? "chatEnabled" : "enabled";
        Files.writeString(file, "{\"" + chatKey + "\":" + legacy + "}");
        Settings explicit = reload();
        require(explicit.enabled == legacy, "explicit chat flag");
        explicit.save();
        require(reload().enabled == legacy, "explicit chat flag after save");
        if (legacy) legacySkills();
        String phase = System.getenv("MCFRIEND_SETTINGS_PHASE");
        if (phase != null) roundTrip(file, phase, legacy);
        String old = """
            {"hearingRange":24,"apiKey":"synthetic-fixture","provider":"openai","enabled":false,
             "providerKeys":{"openai":"other-fixture"},"future":{"enabled":true}}
            """;
        Files.writeString(file, old);
        Settings migrated = reload();
        require(migrated.hearingRange == 24 && migrated.reactToHits, "old values and missing defaults");
        require(Files.readString(file).equals(old), "old file left in place until save");
        migrated.reactToHits = false;
        migrated.save();
        checkSettings(file, legacy);
        reload().save();
        checkSettings(file, legacy);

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
        String account = "profile." + java.util.UUID.randomUUID() + ".";
        var profile = java.util.Map.of(account + "name", "Рыжик", account + "skin", "1", account + "scarf", "-1");
        require(settings.setAll(profile), "profile save failed");
        var restored = new net.donila.friend.settings.SettingsFile(props);
        profile.forEach((key, value) -> require(value.equals(restored.get(key, null)), "incomplete saved profile"));
        require("true".equals(restored.get("c", "")), "profile replaced unrelated settings");
        var invalid = new net.donila.friend.settings.SettingsFile(props.resolve("not-a-directory"));
        require(!invalid.setAll(profile), "reported success on an unwritable path");
        profile.keySet().forEach(key -> require(invalid.get(key, null) == null, "failed save activated profile"));
        System.out.println("CI_SETTINGS_MIGRATION_RECOVERY_OK");
    }

    private static void checkSettings(Path file, boolean legacy) throws Exception {
        var json = new com.google.gson.Gson().fromJson(Files.readString(file), com.google.gson.JsonObject.class);
        require("synthetic-fixture".equals(json.get("apiKey").getAsString()), "key survived migration");
        require("openai".equals(json.get("provider").getAsString()), "provider survived migration");
        require(!json.get("enabled").getAsBoolean(), "disabled setting survived migration");
        require("other-fixture".equals(json.getAsJsonObject("providerKeys").get("openai").getAsString()), "provider keys");
        if (legacy) require(json.getAsJsonObject("future").get("enabled").getAsBoolean(), "unknown nested setting");
        Settings restored = reload();
        require(restored.hearingRange == 24 && !restored.reactToHits, "shared fields");
    }

    private static void roundTrip(Path file, String phase, boolean legacy) throws Exception {
        Path fixture = Path.of(System.getenv("MCFRIEND_SETTINGS_FIXTURE"));
        if (phase.equals("write") && !legacy) {
            Files.writeString(file, """
                {"hearingRange":24,"apiKey":"synthetic-fixture","provider":"openai","enabled":false,
                 "providerKeys":{"openai":"other-fixture"}}
                """);
            reload().save();
            Files.copy(file, fixture);
        } else if (phase.equals("edit") && legacy) {
            Files.copy(fixture, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Settings settings = reload();
            require(settings.reactToHits, "pre-edit hit reactions");
            settings.reactToHits = false;
            settings.save();
            reload().save();
            Files.copy(file, fixture, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } else if (phase.equals("read") && !legacy) {
            Files.copy(fixture, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            checkSettings(file, false);
            reload().save();
            checkSettings(file, false);
            System.out.println("CI_SETTINGS_CROSS_VERSION_OK");
        } else throw new AssertionError("incorrect round trip phase");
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
        var points = skills.getSuperclass().getDeclaredField("pointsFear");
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
        var show = Class.forName("net.donila.friend.skills.SkillPurchases").getDeclaredMethod("showTree", String.class, java.util.List.class, java.util.List.class);
        show.setAccessible(true);
        var fight = Class.forName("net.donila.friend.skills.FightProgress");
        show.invoke(null, "fight", java.util.List.of(1, 4), java.util.List.of("м1", "м5", "unknown"));
        require(java.util.List.of(1).equals(fight.getMethod("showWall").invoke(null)), "unlocked walls only");
        require(java.util.List.of("м1").equals(fight.getMethod("showNode").invoke(null)), "visible nodes only");
        show.invoke(null, "fight", java.util.List.of(), java.util.List.of());
        require(java.util.List.of("м1").equals(fight.getMethod("showNode").invoke(null)), "stale view preserved");
        Class<?> friendship = Class.forName("net.donila.friend.skills.FriendshipProgress");
        var award = friendship.getDeclaredMethod("award", long.class, long.class, int.class, String.class, int.class);
        award.setAccessible(true);
        var earned = friendship.getMethod("earned");
        require((int) earned.invoke(null) == 0, "legacy world starts without friendship points");
        require(!(boolean) award.invoke(null, 0L, 10L, 60, "walk", 20), "locked friendship XP");
        opened.getMethod("opens2", String.class, String.class).invoke(null, "borya", "friendship_unlock");
        require((boolean) award.invoke(null, 0L, 10L, 60, "walk", 20), "friendship walk");
        require(!(boolean) award.invoke(null, 0L, 29L, 1, "walk", 20), "walk cooldown");
        require((boolean) award.invoke(null, 0L, 30L, 120, "walk", 20), "friendship cap");
        require(!(boolean) award.invoke(null, 0L, 50L, 1, "feed", 0), "120 XP per day");
        require((int) earned.invoke(null) == 1, "one friendship point");
        require(!(boolean) buy.invoke(null, "friendship", "walk_gifts"), "parents required");
        require((boolean) buy.invoke(null, "friendship", "share_supplies"), "first friendship purchase");
        require(!(boolean) buy.invoke(null, "friendship", "danger_sense"), "no unspent friendship points");
        Object snapshot = skills.getMethod("writeNbt", tag).invoke(state, tag.getConstructor().newInstance());
        receive.invoke(null, snapshot);
        Object mirror = skills.getMethod("get").invoke(null);
        require(mirror != state && points.getInt(mirror) == 0, "client balance");
        require((boolean) opened.getMethod("opens", String.class, String.class).invoke(null, "fight", "м2"),
            "client learned sword");
        require(!(boolean) award.invoke(null, 0L, 50L, 1, "feed", 0), "cap survives sync");
        require(!(boolean) award.invoke(null, 1L, 49L, 1, "walk", 0), "cooldown survives sync");
        require((boolean) award.invoke(null, 1L, 50L, 30, "walk", 0), "cooldown expires");
        require((int) earned.invoke(null) == 2, "XP remainder preserved");
        require(!(boolean) buy.invoke(null, "friendship", "share_supplies"), "duplicate friendship purchase");
        require((boolean) buy.invoke(null, "friendship", "danger_sense"), "next friendship purchase");
        for (long day = 2; day <= 15; day++) award.invoke(null, day, day * 24000L, 120, "walk", 0);
        require((int) earned.invoke(null) == 8, "1830 XP");
        award.invoke(null, 16L, 384000L, 30, "walk", 0);
        require((int) earned.invoke(null) == 9, "1860 XP");
        for (String id : java.util.List.of("dont_get_lost", "quick_reconcile", "camp_rest", "shoulder_to_shoulder",
                "household_help", "loot_guard", "walk_gifts")) {
            require((boolean) buy.invoke(null, "friendship", id), "purchase " + id);
        }
        require((int) friendship.getMethod("points").invoke(null) == 0, "all nine friendship points spent");
        System.out.println("CI_LEGACY_FRIENDSHIP_OK xp=1860 nodes=9 daily=120");
        receive.invoke(null, new Object[]{null});
        require(!(boolean) opened.getMethod("opens", String.class, String.class).invoke(null, "fight", "м2"),
            "disconnect clears skills");
        System.out.println("CI_LEGACY_SKILLS_OK");
    }

}
