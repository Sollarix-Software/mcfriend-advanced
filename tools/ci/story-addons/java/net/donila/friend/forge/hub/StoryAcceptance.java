package net.donila.friend.forge.hub;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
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
    private enum Stage { TITLE, MENU, STORIES, BACK, RETURNED, DONE }

    private static final String CASE = System.getenv("MCFRIEND_STORY_CASE");
    private static final boolean RUSSIAN = "devkit".equals(CASE);
    private static final String MY_BORYA = RUSSIAN ? "Мой Боря" : "My Borya";
    private static final String STORIES = RUSSIAN ? "Истории" : "Stories";
    private static final String TITLE = "mcfriend.hub.title";
    private static final String OPEN = "mcfriend.hub.stories";
    private static Stage stage = Stage.TITLE;
    private static long entered = System.nanoTime();
    private static long visible;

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
            case TITLE, RETURNED -> {
                require(screen instanceof TitleScreen, "Expected the Minecraft title screen");
                checkAddons();
                long count = screen.children().stream().filter(w -> w instanceof Button b
                        && MY_BORYA.equals(b.getMessage().getString())).count();
                require(count == 1, "Expected exactly one My Borya button");
                checkButton(screen, TITLE, true);
                checkButton(screen, OPEN, false);
                if (stage == Stage.RETURNED) {
                    stage = Stage.DONE;
                    System.out.println("CI_STORY_OK " + CASE);
                    game.stop();
                    return;
                }
                click(screen, TITLE);
                next(Stage.MENU);
            }
            case MENU -> {
                require(base ? screen instanceof HubLinkScreen : screen instanceof MyBoryaScreen,
                        "Wrong offline menu");
                checkButton(screen, OPEN, !base);
                capture(game, "menu");
                click(screen, base ? "gui.back" : OPEN);
                next(base ? Stage.RETURNED : Stage.STORIES);
            }
            case STORIES -> {
                require(screen instanceof StoriesScreen, "Stories did not open");
                String title = screen.getTitle().getString();
                require(title.contains(kitName(CASE)) && !(title.contains("UserKit") && title.contains("DevKit")),
                        "Wrong story kit in title: " + title);
                capture(game, "stories");
                click(screen, "gui.back");
                next(Stage.BACK);
            }
            case BACK -> {
                require(screen instanceof MyBoryaScreen, "Back did not restore My Borya");
                checkButton(screen, OPEN, true);
                click(screen, "gui.back");
                next(Stage.RETURNED);
            }
            default -> throw new IllegalStateException("Unexpected stage");
        }
    }

    private static String kitName(String kit) {
        return "userkit".equals(kit) ? "UserKit" : "DevKit";
    }

    private static void checkAddons() {
        require("base".equals(CASE) || "userkit".equals(CASE) || "devkit".equals(CASE),
                "Unknown MCFRIEND_STORY_CASE");
        for (String kit : new String[]{"userkit", "devkit"}) {
            String id = "mcfriend_" + kit;
            boolean expected = kit.equals(CASE);
            require(ModList.get().isLoaded(id) == expected, "Unexpected Forge mod set: " + id);
            String key = id + ".stories.description";
            String text = Component.translatable(key).getString();
            require(expected ? text.contains(kitName(kit)) && text.contains(RUSSIAN ? "подключён" : "connected") : key.equals(text),
                    "Unexpected story description resource: " + key);
        }
    }

    private static Button checkButton(Screen screen, String key, boolean expected) {
        Button found = null;
        for (var widget : screen.children()) {
            if (!(widget instanceof Button button)) continue;
            var label = button.getMessage();
            boolean matches = label.getContents() instanceof TranslatableContents text && key.equals(text.getKey());
            if (OPEN.equals(key) && STORIES.equals(label.getString())) {
                require(matches, "Stories must use its translation key");
            }
            if (!matches) continue;
            require(found == null, "Duplicate button: " + key);
            found = button;
            require(button.visible && button.active, "Hidden or disabled button: " + key);
            require(button.getX() >= 0 && button.getY() >= 0
                    && button.getX() + button.getWidth() <= screen.width
                    && button.getY() + button.getHeight() <= screen.height, "Offscreen button: " + key);
            if (OPEN.equals(key)) require(STORIES.equals(label.getString()), "Missing Stories translation");
            if (TITLE.equals(key)) require(MY_BORYA.equals(label.getString()), "Missing My Borya translation");
        }
        require((found != null) == expected, "Unexpected availability of " + key);
        return found;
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
        }
    }

    private static void next(Stage target) {
        stage = target;
        entered = System.nanoTime();
        visible = 0;
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }
}
