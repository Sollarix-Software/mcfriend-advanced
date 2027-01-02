package net.donila.friend.forge.hub;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.donila.friend.client.ModSettingsScreen;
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
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Included only in the three Forge 1.20.1 story acceptance runs. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class StoryAcceptance {
    private enum Stage {
        TITLE, PERSONALIZATION, SETTINGS, HUB_TAB, GAME, CLOUD, GAME_AGAIN, TITLE_AGAIN, NEXT_IMAGE,
        WORLDS, HELP, GUEST_LIBRARY, WORKSHOP, ONLINE_DETAIL, GUEST_ADD, ONLINE_AGAIN,
        REFRESHED, SEARCH, MORE, CREATE, LINK, CODE, CONNECTED, RIGHTS, LINKED_WORKSHOP, FORM, RENEW, SAVE, PROJECT,
        CREATED, ADD, ADDED, RETURN_TO_WORLDS,
        PAIRED_WORLDS, LIBRARY, NEXT_PAGE, PAIRED_DETAIL, DIRECT_PLAY, SELECTED, PAIRED_PLAY, FIND, FOUND, RESET_SEARCH,
        REMOVE_DETAIL, REMOVE, UNAVAILABLE, UNAVAILABLE_DETAIL, REMOVE_UNAVAILABLE, EMPTY,
        REOPEN, REVOKE, DENIED, WORKSHOP_AGAIN, FAILED, NO_RESULTS, REVOKED_WORLDS, SIGNED_OUT,
        WORLDS_AGAIN, LUA_WORLD, DONE
    }

    private static final String CASE = System.getenv("MCFRIEND_STORY_CASE");
    private static final String HELP = "mcfriend.hub.story_help";
    private static final String KIT = "mcfriend_kit.";
    private static final String SETTINGS_ICON = "\uE001";
    private static final String WORLD = "Ordinary Meadow";
    private static final String PROJECT = "Переправа у маяка";
    private static List<Path> existingProjects;
    private static Screen panel;
    private static java.util.concurrent.CompletableFuture<Void> probe;
    private static StoryAcceptanceWorld world;
    private static int responsiveTicks;
    private static Stage stage = Stage.TITLE;
    private static long entered = System.nanoTime();
    private static boolean resized;
    private static long visible;
    private static long ready;

    @SubscribeEvent
    public static void rendered(RenderGuiEvent.Post event) {
        if (stage == Stage.LUA_WORLD) world.rendered();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage == Stage.DONE) return;
        Minecraft game = Minecraft.getInstance();
        try {
            long now = System.nanoTime();
            if (stage == Stage.LUA_WORLD) {
                require(now - entered < 210_000_000_000L, "Timed out in " + world.stage() + " at " + game.screen);
                if (world.tick(game)) {
                    capture(game, "lua-world");
                    System.out.println("CI_LUA_WORLD_OK " + CASE);
                    finish(game);
                }
                return;
            }
            require(now - entered < 60_000_000_000L, "Timed out waiting for " + game.screen);
            if (game.getOverlay() != null || game.screen == null) {
                visible = 0;
                return;
            }
            if (stage == Stage.TITLE && !(game.screen instanceof TitleScreen)) return;
            if (!resized && (game.getWindow().getWidth() < 1280 || game.getWindow().getHeight() < 720)) {
                GLFW.glfwSetWindowSize(game.getWindow().getWindow(), 1280, 720);
                resized = true;
                return;
            }
            if (visible == 0) visible = now;
            // Wait out the title fade and allow each screen to draw before capturing its framebuffer.
            if (now - visible < (stage == Stage.TITLE ? 2_500_000_000L : 450_000_000L)) return;
            advance(game, game.screen);
        } catch (Exception failure) {
            if (stage == Stage.LUA_WORLD) game.options.keyUp.setDown(false);
            System.err.println("CI_STORY_FAILED " + CASE + " " + stage);
            failure.printStackTrace();
            stage = Stage.DONE;
            game.stop();
        }
    }

    private static void advance(Minecraft game, Screen screen) throws IOException {
        boolean base = "base".equals(CASE);
        switch (stage) {
            case TITLE, TITLE_AGAIN -> {
                require(screen instanceof TitleScreen, "Settings did not return to the title screen");
                checkAddons();
                checkButton(screen, "mcfriend.hub.title", false);
                checkButton(screen, "mcfriend.hub.stories", false);
                if (stage == Stage.TITLE) {
                    capture(game, "title");
                    if (base) {
                        click(screen, SETTINGS_ICON);
                        next(Stage.PERSONALIZATION);
                        return;
                    }
                }
                saveWorld();
                click(screen, "menu.singleplayer");
                next(Stage.WORLDS);
            }
            case PERSONALIZATION -> {
                require(screen instanceof ModSettingsScreen, "Expected native settings");
                panel = screen;
                checkButton(screen, "mcfriend.menu.title", true);
                checkButton(screen, "mcfriend.menu.reset", true);
                capture(game, "personalization");
                click(screen, "mcfriend.menu.settings");
                next(Stage.SETTINGS);
            }
            case SETTINGS -> {
                require(screen == panel, "Native settings screen was replaced");
                checkButton(screen, "mcfriend.menu.speech", true);
                capture(game, "native-settings");
                click(screen, "mcfriend.hub.title");
                next(Stage.HUB_TAB);
            }
            case HUB_TAB -> {
                require(screen == panel, "Hub opened outside native settings");
                checkButton(screen, "mcfriend.hub.connect", true);
                capture(game, "hub-tab");
                click(screen, "mcfriend.hub.game");
                next(Stage.GAME);
            }
            case GAME, GAME_AGAIN -> {
                require(screen == panel, "Game settings opened outside native settings");
                checkButton(screen, "mcfriend.hub.profile", true);
                if (stage == Stage.GAME) {
                    capture(game, "game-controls");
                    click(screen, "mcfriend.hub.cloud");
                    next(Stage.CLOUD);
                } else {
                    click(screen, "gui.back");
                    panel = null;
                    next(Stage.TITLE_AGAIN);
                }
            }
            case CLOUD -> {
                require(screen == panel, "Cloud controls opened outside native settings");
                checkButton(screen, "mcfriend.hub.profile", true);
                capture(game, "cloud");
                click(screen, "mcfriend.hub.game");
                next(Stage.GAME_AGAIN);
            }
            case WORLDS, PAIRED_WORLDS, REVOKED_WORLDS, WORLDS_AGAIN -> {
                require(screen instanceof SelectWorldScreen, "World selection was replaced by " + screen);
                if (!settled(worldListed(screen))) return;
                checkMode(screen, base ? null : "worlds");
                checkButton(screen, HELP, base);
                if (stage == Stage.WORLDS_AGAIN) {
                    System.out.println("CI_STORY_WORLDS_OK " + CASE);
                    if (base) finish(game);
                    else {
                        world = new StoryAcceptanceWorld(game, CASE);
                        next(Stage.LUA_WORLD);
                    }
                    return;
                }
                if (stage == Stage.PAIRED_WORLDS || stage == Stage.REVOKED_WORLDS) {
                    click(screen, KIT + "worlds");
                    next(stage == Stage.PAIRED_WORLDS ? Stage.LIBRARY : Stage.SIGNED_OUT);
                    return;
                }
                capture(game, "worlds");
                click(screen, base ? HELP : KIT + "worlds");
                next(base ? Stage.HELP : Stage.GUEST_LIBRARY);
            }
            case HELP -> {
                require(translated(screen.getTitle(), HELP), "Expected story map instructions");
                checkMode(screen, null);
                checkButton(screen, KIT + "create", false);
                capture(game, "help");
                click(screen, "gui.back");
                next(Stage.WORLDS_AGAIN);
            }
            case GUEST_LIBRARY, SIGNED_OUT -> {
                if (!card(screen, label("account_required"), "Local Hall", "Harbor Lights")) return;
                require(translated(screen.getTitle(), KIT + "installed"), "Expected the profile library");
                checkMode(screen, "installed");
                checkButton(screen, KIT + "link", "1".equals(System.getenv("MCFRIEND_HUB_CI")));
                if (stage == Stage.GUEST_LIBRARY) {
                    capture(game, "guest-library");
                    click(screen, KIT + "installed");
                    next(Stage.WORKSHOP);
                } else {
                    capture(game, "signed-out");
                    click(screen, "gui.back");
                    next(Stage.WORLDS_AGAIN);
                }
            }
            case WORKSHOP -> {
                if (!card(screen, "Workshop Island", "Local Hall")) return;
                if (!card(screen, label("avatar_ready"))) return;
                require(translated(screen.getTitle(), KIT + "workshop"), "Expected workshop");
                checkMode(screen, "workshop");
                if (probe == null) {
                    probe = StoryAcceptanceLua.start(CASE);
                    return;
                }
                // The client must continue ticking and respond to input after VM errors.
                ++responsiveTicks;
                if (!probe.isDone() || responsiveTicks < 2) return;
                probe.join();
                require(game.screen == screen, "Lost the workshop during the probe");
                System.out.println("CI_LUA_MENU_OK " + CASE + " ticks=" + responsiveTicks);
                capture(game, "workshop");
                firstDetails(screen);
                next(Stage.ONLINE_DETAIL);
            }
            case ONLINE_DETAIL -> {
                require(screen.getTitle().getString().equals("Workshop Island"), "Wrong online story");
                checkButton(screen, KIT + "play", false);
                if (!card(screen, Component.translatable(KIT + "media_ready", 1, 2).getString())) return;
                capture(game, "workshop-details");
                click(screen, KIT + "media_next");
                next(Stage.NEXT_IMAGE);
            }
            case NEXT_IMAGE -> {
                if (!card(screen, Component.translatable(KIT + "media_ready", 2, 2).getString())) return;
                checkButton(screen, KIT + "media_prev", true);
                capture(game, "workshop-gallery");
                click(screen, KIT + "add");
                next(Stage.GUEST_ADD);
            }
            case GUEST_ADD -> {
                require(translated(screen.getTitle(), KIT + "account_required"), "Guest added a map");
                capture(game, "guest");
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
                require(screen instanceof ModSettingsScreen && !HubPanel.session().paired(), "Expected unpaired Hub");
                capture(game, "hub");
                click(screen, "mcfriend.hub.connect");
                next(Stage.CODE);
            }
            case CODE -> {
                if (!settled(!HubPanel.session().code().isEmpty())) return;
                capture(game, "code");
                next(Stage.CONNECTED);
            }
            case CONNECTED -> {
                var session = HubPanel.session();
                if (!settled(session.status() == HubSession.Status.CONNECTED)) return;
                require(session.device() != null && session.device().scopes().containsAll(HubClient.SCOPES)
                        && session.device().revision() == 0 && !session.canExtend(), "Expected full initial access");
                require(screen instanceof ModSettingsScreen, "Left the settings panel before pairing");
                capture(game, "linked");
                click(screen, "mcfriend.hub.device");
                next(Stage.RIGHTS);
            }
            case RIGHTS -> {
                String narration = screen.getNarrationMessage().getString();
                require(narration.contains(Component.translatable("mcfriend.hub.fullAccess").getString())
                        && !narration.contains("library:"), "Expected a plain-language device summary");
                checkButton(screen, "mcfriend.hub.extend", false);
                capture(game, "rights");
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
                    Files.writeString(Path.of("ci-story", "revoke"), HubPanel.session().installationId());
                    click(screen, KIT + "project.save");
                    next(Stage.DENIED);
                } else {
                    existingProjects = projects();
                    capture(game, "form");
                    type(screen, PROJECT);
                    HubPanel.session().expireAccess();
                    next(Stage.RENEW);
                }
            }
            case RENEW -> {
                require(HubPanel.session().renewing(), "Expected an in-progress renewal");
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
                firstDetails(screen);
                next(Stage.ADD);
            }
            case ADD -> {
                require(screen.getTitle().getString().equals("Harbor Lights"), "Wrong workshop selection");
                click(screen, KIT + "add");
                next(Stage.ADDED);
            }
            case ADDED -> {
                if (!settled(translated(screen.getTitle(), KIT + "added"))) return;
                capture(game, "added");
                click(screen, "gui.back");
                next(Stage.RETURN_TO_WORLDS);
            }
            case RETURN_TO_WORLDS -> {
                if (!card(screen, "Harbor Bridge", "Workshop Island")) return;
                click(screen, KIT + "workshop");
                next(Stage.PAIRED_WORLDS);
            }
            case LIBRARY -> {
                if (!card(screen, "Harbor Lights", "Local Hall", "Harbor Bridge", label("unavailable"))) return;
                if (!card(screen, label("avatar_ready"))) return;
                checkMode(screen, "installed");
                capture(game, "library");
                click(screen, KIT + "more");
                next(Stage.NEXT_PAGE);
            }
            case NEXT_PAGE -> {
                if (!card(screen, label("unavailable"), "Local Hall")) return;
                require(screen.getNarrationMessage().getString().contains("Harbor Lights"), "Lost library first page");
                capture(game, "library-page");
                firstDetails(screen);
                next(Stage.PAIRED_DETAIL);
            }
            case PAIRED_DETAIL, REMOVE_DETAIL -> {
                require(screen.getTitle().getString().equals("Harbor Lights"), "Wrong library story");
                checkButton(screen, KIT + "remove", true);
                if (stage == Stage.PAIRED_DETAIL) {
                    checkButton(screen, KIT + "play", true);
                    if (!card(screen, Component.translatable(KIT + "media_ready", 1, 2).getString())) return;
                    capture(game, "library-details");
                    click(screen, "gui.back");
                    next(Stage.DIRECT_PLAY);
                } else {
                    click(screen, KIT + "remove");
                    next(Stage.REMOVE);
                }
            }
            case DIRECT_PLAY -> {
                if (!card(screen, "Harbor Lights", "Local Hall")) return;
                checkButton(screen, KIT + "search", false);
                firstRow(screen);
                next(Stage.SELECTED);
            }
            case SELECTED -> {
                require(checkButton(screen, KIT + "play", true).active, "Play disabled after selection");
                capture(game, "selected");
                click(screen, KIT + "play");
                next(Stage.PAIRED_PLAY);
            }
            case PAIRED_PLAY -> {
                if (!settled(translated(screen.getTitle(), KIT + "play"))) return;
                require(screen.getNarrationMessage().getString().contains(label("not_playable")), "Unexpected play state");
                capture(game, "play");
                click(screen, "gui.back");
                next(Stage.FIND);
            }
            case FIND -> {
                if (!card(screen, "Harbor Lights", "Local Hall")) return;
                type(screen, "Маяк");
                next(Stage.FOUND);
            }
            case FOUND -> {
                if (!card(screen, label("empty_library"), "Harbor Lights", "Local Hall", label("unavailable"))) return;
                capture(game, "library-search");
                clearSearch(screen);
                next(Stage.RESET_SEARCH);
            }
            case RESET_SEARCH -> {
                if (!card(screen, "Harbor Lights", "Local Hall")) return;
                firstDetails(screen);
                next(Stage.REMOVE_DETAIL);
            }
            case REMOVE, REMOVE_UNAVAILABLE -> {
                require(translated(screen.getTitle(), KIT + "remove"), "Expected removal confirmation");
                capture(game, stage == Stage.REMOVE ? "remove" : "remove-unavailable");
                click(screen, KIT + "confirm_remove");
                next(stage == Stage.REMOVE ? Stage.UNAVAILABLE : Stage.EMPTY);
            }
            case UNAVAILABLE -> {
                if (!card(screen, label("unavailable"), "Harbor Lights", "Local Hall")) return;
                capture(game, "unavailable");
                firstDetails(screen);
                next(Stage.UNAVAILABLE_DETAIL);
            }
            case UNAVAILABLE_DETAIL -> {
                require(translated(screen.getTitle(), KIT + "unavailable"), "Expected unavailable map");
                checkButton(screen, KIT + "play", false);
                capture(game, "unavailable-details");
                click(screen, KIT + "remove");
                next(Stage.REMOVE_UNAVAILABLE);
            }
            case EMPTY -> {
                if (!card(screen, label("empty_library"), "Harbor Lights", "Local Hall", label("unavailable"))) return;
                capture(game, "empty");
                click(screen, KIT + "installed");
                next(Stage.REOPEN);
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
                clearSearch(screen);
                type(screen, "Маяк");
                next(Stage.NO_RESULTS);
            }
            case NO_RESULTS -> {
                if (!card(screen, Component.translatable(KIT + "empty_online").getString(),
                        Component.translatable(KIT + "failed").getString(), "Harbor Lights")) return;
                capture(game, "no-results");
                click(screen, KIT + "workshop");
                next("devkit".equals(CASE) ? Stage.REVOKED_WORLDS : Stage.WORLDS_AGAIN);
            }
            default -> throw new IllegalStateException("Unexpected stage");
        }
    }

    // A real Anvil level header keeps the vanilla singleplayer list from redirecting to world creation.
    // This menu fixture is never joined. Each add-on creates its own playable Lua test world.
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

    private static String label(String key) {
        return Component.translatable(KIT + key).getString();
    }

    private static void clearSearch(Screen screen) {
        screen.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue("");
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
            // The native settings panel builds its widgets with already translated, literal labels.
            if (SETTINGS_ICON.equals(key)) {
                if (!SETTINGS_ICON.equals(button.getMessage().getString())) continue;
            } else if (screen instanceof ModSettingsScreen) {
                if (!button.getMessage().getString().equals(Component.translatable(key).getString())) continue;
            } else if (!translated(button.getMessage(), key)) continue;
            require(found == null, "Duplicate button: " + key);
            found = button;
            require(button.visible && button.active, "Hidden or disabled button: " + key);
            require(button.getX() >= 0 && button.getY() >= 0
                    && button.getX() + button.getWidth() <= screen.width
                    && button.getY() + button.getHeight() <= screen.height, "Offscreen button: " + key);
            require(SETTINGS_ICON.equals(key) || !key.equals(button.getMessage().getString()), "Missing button translation: " + key);
        }
        require((found != null) == expected, "Unexpected availability of " + key);
        return found;
    }

    private static void firstRow(Screen screen) {
        int x = screen.width / 2;
        require(screen.mouseClicked(x, 57, 0), "Could not select first story");
        screen.mouseReleased(x, 57, 0);
    }

    private static void firstDetails(Screen screen) {
        firstRow(screen);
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
            require(image.getWidth() >= 1280 && image.getHeight() >= 720, "Expected 1280x720 or larger");
            image.writeToFile(directory.resolve(CASE + "-" + name + ".png"));
            if (name.equals("library") || name.equals("workshop")) {
                // A widget can accept mouse events even if the list has painted over its frame.
                EditBox field = game.screen.children().stream().filter(EditBox.class::isInstance)
                        .map(EditBox.class::cast).findFirst().orElseThrow();
                int scale = image.getWidth() / game.screen.width;
                int x = (field.getX() - 1) * scale, y = (field.getY() + 10) * scale;
                require((image.getPixelRGBA(x, y) & 255) >= 150, "Search border obscured by list");
            }
        }
    }

    private static void finish(Minecraft game) {
        stage = Stage.DONE;
        System.out.println("CI_STORY_OK " + CASE);
        game.stop();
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
