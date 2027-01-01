package net.donila.friend.forge.hub;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** Included only in the three Forge 1.20.1 story menu acceptance runs. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class StoryAcceptance {
    private enum Stage {
        TITLE, WORLDS, HELP, INSTALLED, LOCAL_DETAIL, PLAY, INSTALLED_AGAIN, EMPTY,
        WORKSHOP, ONLINE_DETAIL, ONLINE_AGAIN, REFRESHED,
        SEARCH, MORE, CREATE, LINK, CONNECTED, LINKED_WORKSHOP, FORM, RENEW, SAVE, PROJECT,
        CREATED, PAIRED_WORLDS, PAIRED_LOCAL, PAIRED_DETAIL, PAIRED_PLAY, PAIRED_AGAIN,
        REOPEN, REVOKE, DENIED, WORKSHOP_AGAIN, FAILED, NO_RESULTS, WORLDS_AGAIN, DONE
    }

    private static final String CASE = System.getenv("MCFRIEND_STORY_CASE");
    private static final String HELP = "mcfriend.hub.story_help";
    private static final String KIT = "mcfriend_kit.";
    private static final String WORLD = "Ordinary Meadow";
    private static final String PROJECT = "Переправа у маяка";
    private static List<Path> existingProjects;
    private static Stage stage = Stage.TITLE;
    private static long entered = System.nanoTime();
    private static long visible;
    private static long ready;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage == Stage.DONE) return;
        Minecraft game = Minecraft.getInstance();
        try {
            long now = System.nanoTime();
            require(now - entered < 60_000_000_000L, "Timed out waiting for " + game.screen);
            if (game.getOverlay() != null || game.screen == null) {
                visible = 0;
                return;
            }
            if (stage == Stage.TITLE && !(game.screen instanceof TitleScreen)) return;
            if (visible == 0) visible = now;
            // Wait out the title fade and allow each screen to draw before capturing its framebuffer.
            if (now - visible < (stage == Stage.TITLE ? 2_500_000_000L : 450_000_000L)) return;
            advance(game, game.screen);
        } catch (Exception failure) {
            System.err.println("CI_STORY_FAILED " + CASE + " " + stage);
            failure.printStackTrace();
            stage = Stage.DONE;
            game.stop();
        }
    }

    private static void advance(Minecraft game, Screen screen) throws IOException {
        boolean base = "base".equals(CASE);
        switch (stage) {
            case TITLE -> {
                checkAddons();
                checkButton(screen, "mcfriend.hub.title", "1".equals(System.getenv("MCFRIEND_HUB_CI")));
                checkButton(screen, "mcfriend.hub.stories", false);
                saveWorld();
                click(screen, "menu.singleplayer");
                next(Stage.WORLDS);
            }
            case WORLDS, PAIRED_WORLDS, WORLDS_AGAIN -> {
                require(screen instanceof SelectWorldScreen, "World selection was replaced by " + screen);
                if (!settled(worldListed(screen))) return;
                checkMode(screen, base ? null : "worlds");
                checkButton(screen, HELP, base);
                if (stage == Stage.WORLDS_AGAIN) {
                    stage = Stage.DONE;
                    System.out.println("CI_STORY_WORLDS_OK " + CASE);
                    System.out.println("CI_STORY_OK " + CASE);
                    game.stop();
                    return;
                }
                if (stage == Stage.PAIRED_WORLDS) {
                    click(screen, KIT + "worlds");
                    next(Stage.PAIRED_LOCAL);
                    return;
                }
                capture(game, "worlds");
                click(screen, base ? HELP : KIT + "worlds");
                next(base ? Stage.HELP : Stage.INSTALLED);
            }
            case HELP -> {
                require(translated(screen.getTitle(), HELP), "Expected story map instructions");
                checkMode(screen, null);
                checkButton(screen, KIT + "create", false);
                capture(game, "help");
                click(screen, "gui.back");
                next(Stage.WORLDS_AGAIN);
            }
            case INSTALLED, INSTALLED_AGAIN, PAIRED_LOCAL, PAIRED_AGAIN -> {
                if (!card(screen, "Local Hall", "Incomplete Hall", "Broken Hall", "Workshop Island")) return;
                require(translated(screen.getTitle(), KIT + "installed"), "Expected installed stories");
                checkMode(screen, "installed");
                if (stage == Stage.INSTALLED || stage == Stage.PAIRED_LOCAL) {
                    if (stage == Stage.INSTALLED) capture(game, "installed");
                    firstDetails(screen);
                    next(stage == Stage.INSTALLED ? Stage.LOCAL_DETAIL : Stage.PAIRED_DETAIL);
                } else if (stage == Stage.INSTALLED_AGAIN) {
                    type(screen, "Lighthouse");
                    next(Stage.EMPTY);
                } else {
                    click(screen, KIT + "installed");
                    next(Stage.REOPEN);
                }
            }
            case LOCAL_DETAIL, PAIRED_DETAIL -> {
                require(screen.getTitle().getString().equals("Local Hall"), "Wrong installed story");
                if (stage == Stage.LOCAL_DETAIL) capture(game, "installed-details");
                click(screen, KIT + "play");
                next(stage == Stage.LOCAL_DETAIL ? Stage.PLAY : Stage.PAIRED_PLAY);
            }
            case PLAY -> {
                require(translated(screen.getTitle(), KIT + "account_required"), "Guest play must require an account");
                capture(game, "guest");
                click(screen, "gui.back");
                next(Stage.INSTALLED_AGAIN);
            }
            case EMPTY -> {
                if (!card(screen, Component.translatable(KIT + "empty_local").getString(), "Local Hall")) return;
                capture(game, "empty");
                click(screen, KIT + "installed");
                next(Stage.WORKSHOP);
            }
            case WORKSHOP -> {
                if (!card(screen, "Workshop Island", "Local Hall")) return;
                require(translated(screen.getTitle(), KIT + "workshop"), "Expected workshop");
                checkMode(screen, "workshop");
                capture(game, "workshop");
                firstDetails(screen);
                next(Stage.ONLINE_DETAIL);
            }
            case ONLINE_DETAIL -> {
                require(screen.getTitle().getString().equals("Workshop Island"), "Wrong online story");
                checkButton(screen, KIT + "play", false);
                capture(game, "workshop-details");
                click(screen, "gui.back");
                next(Stage.ONLINE_AGAIN);
            }
            case ONLINE_AGAIN -> {
                if (!card(screen, "Workshop Island", "Local Hall")) return;
                click(screen, KIT + "refresh");
                next(Stage.REFRESHED);
            }
            case REFRESHED -> {
                if (!card(screen, "Workshop Harbor", "Workshop Island")) return;
                type(screen, "Harbor");
                click(screen, KIT + "search");
                next(Stage.SEARCH);
            }
            case SEARCH -> {
                if (!card(screen, "Harbor Lights", "Workshop Harbor")) return;
                capture(game, "more");
                click(screen, KIT + "more");
                next(Stage.MORE);
            }
            case MORE -> {
                if (!card(screen, "Harbor Bridge", "Workshop Island")) return;
                require(screen.getNarrationMessage().getString().contains("Harbor Lights"), "Lost the first results page");
                Button create = checkButton(screen, KIT + "create", true);
                require(create.getX() >= screen.width / 2 && create.getY() <= 32, "Create must be at top right");
                capture(game, "search");
                click(screen, KIT + "create");
                next(Stage.CREATE);
            }
            case CREATE -> {
                if ("userkit".equals(CASE)) {
                    require(translated(screen.getTitle(), KIT + "need_devkit"), "Expected DevKit instructions");
                    checkButton(screen, KIT + "get_devkit", true);
                    checkButton(screen, KIT + "project.save", false);
                    capture(game, "create");
                    click(screen, "gui.back");
                    next(Stage.WORKSHOP_AGAIN);
                } else {
                    require(translated(screen.getTitle(), KIT + "account_required"), "Expected link instructions");
                    checkButton(screen, KIT + "project.save", false);
                    capture(game, "account");
                    click(screen, KIT + "link");
                    next(Stage.LINK);
                }
            }
            case LINK -> {
                require(screen instanceof HubLinkScreen && !HubLinkScreen.session().paired(), "Expected unpaired Hub");
                capture(game, "hub");
                HubLinkScreen.session().start();
                next(Stage.CONNECTED);
            }
            case CONNECTED -> {
                var session = HubLinkScreen.session();
                if (!settled(session.status() == HubSession.Status.CONNECTED)) return;
                require(session.device() != null && session.device().scopes().isEmpty(), "Expected basic installation");
                click(screen, "gui.back");
                next(Stage.LINKED_WORKSHOP);
            }
            case LINKED_WORKSHOP, REOPEN -> {
                if (!card(screen, stage == Stage.REOPEN ? "Workshop Harbor" : "Harbor Bridge", "Workshop Island")) return;
                click(screen, KIT + "create");
                next(stage == Stage.REOPEN ? Stage.REVOKE : Stage.FORM);
            }
            case FORM, REVOKE -> {
                if (!settled(translated(screen.getTitle(), KIT + "create")
                        && screen.children().stream().anyMatch(w -> w instanceof EditBox))) return;
                checkButton(screen, KIT + "project.language", true);
                if (stage == Stage.REVOKE) {
                    type(screen, "Revoked Draft");
                    Files.writeString(Path.of("ci-story", "revoke"), HubLinkScreen.session().installationId());
                    click(screen, KIT + "project.save");
                    next(Stage.DENIED);
                } else {
                    existingProjects = projects();
                    capture(game, "form");
                    type(screen, PROJECT);
                    HubLinkScreen.session().expireAccess();
                    next(Stage.RENEW);
                }
            }
            case RENEW -> {
                require(HubLinkScreen.session().renewing(), "Expected an in-progress renewal");
                require(screen.children().stream().anyMatch(w -> w instanceof EditBox e && PROJECT.equals(e.getValue())),
                        "Draft lost while refreshing");
                require(screen.children().stream().anyMatch(w -> w instanceof Button b
                        && translated(b.getMessage(), KIT + "project.save") && !b.active), "Can submit without access");
                capture(game, "renewal");
                Files.writeString(Path.of("ci-story", "renewal-visible"), "ok");
                next(Stage.SAVE);
            }
            case SAVE -> {
                if (!settled(HubAccount.current() != null)) return;
                require(screen.children().stream().anyMatch(w -> w instanceof EditBox e && PROJECT.equals(e.getValue())),
                        "Draft lost after refreshing");
                capture(game, "create");
                click(screen, KIT + "project.save");
                next(Stage.PROJECT);
            }
            case PROJECT -> {
                if (!settled(screen.children().stream().noneMatch(w -> w instanceof EditBox)
                        && screen.getNarrationMessage().getString().contains(PROJECT))) return;
                verifyProject(screen);
                capture(game, "project");
                click(screen, "gui.back");
                next(Stage.CREATED);
            }
            case CREATED -> {
                if (!card(screen, "Harbor Bridge", "Workshop Island")) return;
                click(screen, KIT + "workshop");
                next(Stage.PAIRED_WORLDS);
            }
            case PAIRED_PLAY -> {
                if (!settled(translated(screen.getTitle(), KIT + "play"))) return;
                capture(game, "play");
                click(screen, "gui.back");
                next(Stage.PAIRED_AGAIN);
            }
            case DENIED -> {
                String denied = Component.translatable(KIT + "account_required").getString();
                if (!settled(screen.children().stream().noneMatch(w -> w instanceof EditBox)
                        && screen.getNarrationMessage().getString().contains(denied))) return;
                checkButton(screen, KIT + "project.save", false);
                require(projects().size() == existingProjects.size() + 1, "Revoked client created a project");
                capture(game, "revoked");
                click(screen, "gui.back");
                next(Stage.WORKSHOP_AGAIN);
            }
            case WORKSHOP_AGAIN -> {
                if (!card(screen, "devkit".equals(CASE) ? "Workshop Harbor" : "Harbor Bridge", "Workshop Island")) return;
                checkMode(screen, "workshop");
                Files.writeString(Path.of("ci-story", "outage"), "once");
                click(screen, KIT + "refresh");
                next(Stage.FAILED);
            }
            case FAILED -> {
                if (!card(screen, Component.translatable(KIT + "failed").getString(), "Workshop Harbor", "Harbor Lights")) return;
                capture(game, "failed");
                screen.children().stream().filter(EditBox.class::isInstance)
                        .map(EditBox.class::cast).findFirst().orElseThrow().setValue("");
                type(screen, "Маяк");
                click(screen, KIT + "search");
                next(Stage.NO_RESULTS);
            }
            case NO_RESULTS -> {
                if (!card(screen, Component.translatable(KIT + "empty_online").getString(),
                        Component.translatable(KIT + "failed").getString(), "Harbor Lights")) return;
                capture(game, "no-results");
                click(screen, KIT + "workshop");
                next(Stage.WORLDS_AGAIN);
            }
            default -> throw new IllegalStateException("Unexpected stage");
        }
    }

    // A real Anvil level header keeps the vanilla singleplayer list from redirecting to world creation.
    // No chunks are needed because the probe only visits the picker and never joins the world.
    private static void saveWorld() throws IOException {
        Path directory = Files.createDirectories(Path.of("saves")).resolve("CI-Ordinary-Meadow");
        if (Files.exists(directory)) return;
        Files.createDirectory(directory);
        Path file = directory.resolve("level.dat");
        var current = SharedConstants.getCurrentVersion();
        int dataVersion = current.getDataVersion().getVersion();
        CompoundTag version = new CompoundTag();
        version.putString("Name", current.getName());
        version.putString("Series", current.getDataVersion().getSeries());
        version.putInt("Id", dataVersion);
        version.putBoolean("Snapshot", false);
        CompoundTag data = new CompoundTag();
        data.put("Version", version);
        data.putInt("DataVersion", dataVersion);
        data.putInt("version", 19133);
        data.putString("LevelName", WORLD);
        data.putInt("GameType", 0);
        data.putLong("LastPlayed", System.currentTimeMillis());
        CompoundTag root = new CompoundTag();
        root.put("Data", data);
        NbtIo.writeCompressed(root, file.toFile());
    }

    private static boolean worldListed(Screen screen) {
        for (var widget : screen.children()) {
            if (widget instanceof ObjectSelectionList<?> list) {
                for (var entry : list.children()) {
                    if (entry.getNarration().getString().contains(WORLD)) return true;
                }
            }
        }
        return false;
    }

    private static void checkMode(Screen screen, String current) {
        for (String mode : new String[]{"worlds", "installed", "workshop"}) {
            Button button = checkButton(screen, KIT + mode, mode.equals(current));
            if (button != null) {
                require(button.getX() <= 24 && button.getY() <= 32, "Mode switch must be at top left");
                require(!button.getMessage().getString().contains(KIT + mode), "Untranslated mode switch");
            }
        }
    }

    private static boolean card(Screen screen, String expected, String... absent) {
        String cards = screen.getNarrationMessage().getString();
        if (!settled(cards.contains(expected))) return false;
        for (String name : absent) require(!cards.contains(name), "Unexpected card: " + name);
        return true;
    }

    private static boolean settled(boolean loaded) {
        if (!loaded) ready = 0;
        else if (ready == 0) ready = System.nanoTime();
        return loaded && System.nanoTime() - ready >= 200_000_000L;
    }

    private static List<Path> projects() throws IOException {
        Path root = Path.of("boryasystem", "studio", "projects");
        if (!Files.isDirectory(root)) return List.of();
        try (var entries = Files.list(root)) {
            return entries.filter(path -> path.getFileName().toString().startsWith("project_")).toList();
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static void verifyProject(Screen screen) throws IOException {
        var created = projects().stream().filter(path -> !existingProjects.contains(path)).toList();
        require(created.size() == 1, "Expected exactly one new DevKit project");
        Path root = created.get(0);
        String id = root.getFileName().toString();
        require(screen.getNarrationMessage().getString().contains(id), "Missing project ID in editor");
        require(read(root.resolve("current.json")).get("revision").getAsInt() == 1, "Wrong current revision");
        Path revision = root.resolve("revisions/1");
        var project = read(revision.resolve("project.json"));
        require(project.get("kind").getAsString().equals("story-project")
                && project.get("projectId").getAsString().equals(id)
                && project.get("name").getAsString().equals(PROJECT)
                && project.get("revision").getAsInt() == 1
                && project.get("mode").getAsString().equals("build")
                && project.get("sourceLocale").getAsString().equals("ru"), "Unexpected DevKit project metadata");
        require(Files.size(revision.resolve("scripts/main.lua")) == 0, "New script must start empty");
    }

    private static void type(Screen screen, String value) {
        for (var widget : screen.children()) {
            if (widget instanceof EditBox input && input.visible && input.active) {
                int x = input.getX() + 5, y = input.getY() + input.getHeight() / 2;
                require(screen.mouseClicked(x, y, 0), "Could not focus input");
                screen.mouseReleased(x, y, 0);
                for (char c : value.toCharArray()) require(screen.charTyped(c, 0), "Input rejected a character");
                require(value.equals(input.getValue()), "Unexpected text in input");
                return;
            }
        }
        throw new IllegalStateException("Missing input");
    }

    private static boolean translated(Component component, String key) {
        return component.getContents() instanceof TranslatableContents text && key.equals(text.getKey());
    }

    private static void checkAddons() {
        require("base".equals(CASE) || "userkit".equals(CASE) || "devkit".equals(CASE),
                "Unknown MCFRIEND_STORY_CASE");
        for (String kit : new String[]{"userkit", "devkit"}) {
            String id = "mcfriend_" + kit;
            require(ModList.get().isLoaded(id) == kit.equals(CASE), "Unexpected Forge mod set: " + id);
        }
    }

    private static Button checkButton(Screen screen, String key, boolean expected) {
        Button found = null;
        for (var widget : screen.children()) {
            if (!(widget instanceof Button button)) continue;
            if (!translated(button.getMessage(), key)) continue;
            require(found == null, "Duplicate button: " + key);
            found = button;
            require(button.visible && button.active, "Hidden or disabled button: " + key);
            require(button.getX() >= 0 && button.getY() >= 0
                    && button.getX() + button.getWidth() <= screen.width
                    && button.getY() + button.getHeight() <= screen.height, "Offscreen button: " + key);
            require(!key.equals(button.getMessage().getString()), "Missing button translation: " + key);
        }
        require((found != null) == expected, "Unexpected availability of " + key);
        return found;
    }

    private static void firstDetails(Screen screen) {
        int x = screen.width / 2;
        require(screen.mouseClicked(x, 57, 0), "Could not select first story");
        screen.mouseReleased(x, 57, 0);
        click(screen, KIT + "details");
    }

    private static void click(Screen screen, String key) {
        Button button = checkButton(screen, key, true);
        int x = button.getX() + button.getWidth() / 2;
        int y = button.getY() + button.getHeight() / 2;
        require(screen.mouseClicked(x, y, 0), "Click missed " + key);
        screen.mouseReleased(x, y, 0);
    }

    private static void capture(Minecraft game, String name) throws IOException {
        Path directory = Files.createDirectories(Path.of("ci-story"));
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(directory.resolve(CASE + "-" + name + ".png"));
            if (name.equals("installed") || name.equals("workshop")) {
                // A widget can accept mouse events even if the list has painted over its frame.
                EditBox field = game.screen.children().stream().filter(EditBox.class::isInstance)
                        .map(EditBox.class::cast).findFirst().orElseThrow();
                int scale = image.getWidth() / game.screen.width;
                int x = (field.getX() - 1) * scale, y = (field.getY() + 10) * scale;
                require((image.getPixelRGBA(x, y) & 255) >= 150, "Search border obscured by list");
            }
        }
    }

    private static void next(Stage target) {
        stage = target;
        entered = System.nanoTime();
        visible = 0;
        ready = 0;
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }
}
