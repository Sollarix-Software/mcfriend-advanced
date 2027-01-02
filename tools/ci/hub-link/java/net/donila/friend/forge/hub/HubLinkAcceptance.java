package net.donila.friend.forge.hub;

import com.mojang.blaze3d.platform.NativeImage;
import net.donila.friend.client.ModSettingsScreen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Compiled only by the dedicated Forge client job. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class HubLinkAcceptance {
    private enum Stage {
        TITLE, READY, DENIED, EXPIRED, CODE, SLOW, READ_LIMIT, CONNECTED,
        REFRESH_LIMIT, REVOKED, AGAIN, REVIEW, EXT_CODE, EXT_DENIED, EXPANDED, REDUCED, EMPTY, CONFLICT,
        FORGOTTEN, DEFAULT, SUMMER, WINTER,
        OFFLINE, RECOVERED, NO_ACCESS, LOST, INVALID_CODE, CLOUD, GAME, DONE
    }
    private static Stage stage = Stage.TITLE;
    private static long entered = System.nanoTime();
    private static long visible;
    private static int[] summer;
    private static String previousDevice;
    private static Screen editor;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage == Stage.DONE) return;
        Minecraft game = Minecraft.getInstance();
        try {
            if (System.nanoTime() - entered > 60_000_000_000L) throw new IllegalStateException("Timeout");
            if (game.getOverlay() != null) return;
            Screen screen = game.screen;
            if (stage == Stage.TITLE) {
                if (!(screen instanceof TitleScreen)) return;
                if (visible == 0) visible = System.nanoTime();
                if (System.nanoTime() - visible > 2_500_000_000L) {
                    if (screen.children().stream().anyMatch(w -> w instanceof Button b &&
                            b.getMessage().getString().matches("My Borya|Borya Hub"))) {
                        throw new IllegalStateException("Duplicate editor entry");
                    }
                    click(screen, "\uE001");
                    editor = game.screen;
                    if (!(editor instanceof ModSettingsScreen)) throw new IllegalStateException("Expected native editor");
                    field().setValue("Fern");
                    click(editor, "Borya Hub");
                    click(editor, Component.translatable("mcfriend.menu.title").getString());
                    if (!field().getValue().equals("Fern")) throw new IllegalStateException("Lost editor draft");
                    click(editor, "Borya Hub");
                    next(Stage.READY);
                }
                return;
            }
            if (screen != editor) throw new IllegalStateException("Hub replaced the original editor");
            if (stage == Stage.CLOUD) {
                if (visible == 0) visible = System.nanoTime();
                if (System.nanoTime() - visible < 400_000_000L) return;
                capture(game, "cloud");
                click(screen, "Behavior · Off");
                click(screen, "Behavior · On");
                click(game.screen, "In game");
                next(Stage.GAME);
                return;
            }
            if (stage == Stage.GAME) {
                if (visible == 0) visible = System.nanoTime();
                if (System.nanoTime() - visible < 400_000_000L) return;
                capture(game, "settings");
                click(screen, "Show my Borya to others · On");
                click(screen, "Show my Borya to others · Off");
                next(Stage.DONE);
                PresenceChecks.run();
                CloudGameChecks.run();
                System.out.println("CI_HUB_CLOUD_GAME_OK");
                PresenceRendering.start(game);
                return;
            }
            String narration = screen.getNarrationMessage().getString();
            String expected = switch (stage) {
                case READY -> "Profile not linked";
                case DENIED -> "Link declined";
                case EXPIRED -> "Code expired";
                case CODE -> "DEMO-LINK";
                case SLOW -> "Checking less often";
                case READ_LIMIT, REFRESH_LIMIT -> "Rate limit. Retrying in";
                case CONNECTED, SUMMER -> "Sunset";
                case AGAIN, NO_ACCESS -> "No wardrobe access";
                case REVIEW -> "Limited access";
                case EXT_CODE -> "PLUS-CODE";
                case EXT_DENIED -> "Link declined";
                case EXPANDED -> "Limited access";
                case REDUCED, EMPTY -> "No wardrobe access";
                case CONFLICT -> "Access changed";
                case REVOKED, LOST -> "Access ended";
                case FORGOTTEN -> "Forgotten locally";
                case DEFAULT -> "Default look";
                case WINTER, RECOVERED -> "Snow";
                case OFFLINE -> "Hub offline";
                case INVALID_CODE -> "Hub unavailable";
                default -> throw new IllegalStateException();
            };
            if (!narration.contains(expected)) return;
            var session = HubPanel.session();
            if (stage == Stage.CONFLICT && (session.device() == null || session.device().revision() != 4)) return;
            if (stage == Stage.EXPANDED && (HubCloud.memory().relationship() == null
                    || session.status() != HubSession.Status.CONNECTED)) return;
            if (stage == Stage.REDUCED && HubCloud.memory().relationship() == null) return;
            if (visible == 0) visible = System.nanoTime();
            if (System.nanoTime() - visible < 300_000_000L) return;
            if (stage == Stage.REVOKED || stage == Stage.AGAIN || stage == Stage.OFFLINE
                    || stage == Stage.NO_ACCESS || stage == Stage.LOST) {
                if (narration.contains("Mica") || narration.contains("Luna") || narration.contains("Default look")) {
                    throw new IllegalStateException("Stale wardrobe");
                }
            }
            switch (stage) {
                case READY, DENIED, EXPIRED, REVOKED, FORGOTTEN, LOST -> {
                    if (stage == Stage.DENIED) capture(game, "denied");
                    if (stage == Stage.EXPIRED) capture(game, "expired");
                    if (stage == Stage.REVOKED) capture(game, "revoked");
                    click(screen, "Link profile");
                }
                case CODE -> {
                    if (!narration.contains("Check devices in Hub")) throw new IllegalStateException("Missing warning");
                    button(screen, "Open Hub in browser");
                    capture(game, "code");
                }
                case READ_LIMIT, CONNECTED, REFRESH_LIMIT -> {
                    if (!narration.contains("ID f629a466-ab0e-404d-8807-261c4bf43575")) {
                        throw new IllegalStateException("Installation identity missing");
                    }
                    button(screen, "Forget on this computer");
                    if (stage == Stage.CONNECTED) capture(game, "connected");
                }
                case AGAIN -> {
                    capture(game, "no-access");
                    previousDevice = session.installationId();
                    click(screen, "Device details");
                }
                case REVIEW -> {
                    labels(narration, "MCFriend Advanced", "Limited access");
                    if (narration.contains("appearance:") || screen.children().stream().anyMatch(w ->
                            w instanceof Button b && b.getMessage().getString().equals("Extend access"))) {
                        throw new IllegalStateException("Unexpected technical permissions UI");
                    }
                    // Exercise compatibility with earlier services without exposing a grant picker.
                    capture(game, "access-review");
                    session.extend();
                }
                case EXT_CODE -> {
                    button(screen, "Open Hub in browser");
                }
                case EXT_DENIED -> {
                    labels(narration, previousDevice, "Limited access");
                    if (!session.access().scopes().equals(java.util.List.of("appearance:write"))) {
                        throw new IllegalStateException("Denial changed previous access");
                    }
                    session.extend();
                }
                case EXPANDED -> {
                    labels(narration, previousDevice, "Limited access");
                    if (session.device().revision() != 1 || session.access().scopes().size() != 3 || session.appearance() == null
                            || HubCloud.memory().relationship().friendship() != 13) {
                        throw new IllegalStateException("Partial extension failed");
                    }
                    click(screen, "Wardrobe");
                    click(screen, "Refresh");
                }
                case REDUCED -> {
                    if (session.access().scopes().contains("appearance:read") || session.appearance() != null
                            || HubCloud.memory().relationship().friendship() != 13) {
                        throw new IllegalStateException("Partial removal affected unrelated access");
                    }
                    click(screen, "Refresh");
                }
                case EMPTY -> {
                    if (!session.access().scopes().isEmpty() || session.appearance() != null
                            || HubCloud.memory().relationship() != null) {
                        throw new IllegalStateException("Removed permissions retained data");
                    }
                    click(screen, "Device details");
                    if (session.device().revision() != 3) throw new IllegalStateException("Wrong revision");
                    session.extend();
                }
                case CONFLICT -> {
                    labels(narration, "Access changed", previousDevice);
                    if (!session.access().scopes().isEmpty()) throw new IllegalStateException("Stale grant");
                    click(screen, "Wardrobe");
                    click(screen, "Forget on this computer");
                }
                case DEFAULT -> {
                    if (previousDevice.equals(session.installationId()) || HubCloud.memory().relationship() != null) {
                        throw new IllegalStateException("Previous account reused");
                    }
                    System.out.println("CI_HUB_ACCESS_OK");
                    labels(narration, "Mica", "Black", "Orange", "Match coat", "Ear motion on");
                    capture(game, "default");
                    click(screen, "Refresh");
                }
                case SUMMER -> {
                    labels(narration, "Mica", "Ginger tabby", "Red", "Tufted", "Ear motion on");
                    summer = portrait(game, "summer");
                    click(screen, "Refresh");
                }
                case WINTER -> {
                    labels(narration, "Luna", "Silver tabby", "Blue", "Folded", "Ear motion off");
                    var personal = HubPresence.personal(HubPanel.session());
                    if (personal == null || !"right".equals(personal.shoulder()) || !"blue".equals(personal.scarf())) {
                        throw new IllegalStateException("Private appearance lost preset fields");
                    }
                    int[] winter = portrait(game, "winter");
                    int changed = 0;
                    for (int i = 0; i < summer.length; i++) {
                        if (Math.abs((summer[i] & 255) - (winter[i] & 255)) > 30
                                || Math.abs((summer[i] >> 16 & 255) - (winter[i] >> 16 & 255)) > 30) changed++;
                    }
                    if (changed < winter.length / 20) throw new IllegalStateException("Preview did not change");
                    click(screen, "Refresh");
                }
                case OFFLINE -> capture(game, "offline");
                case RECOVERED, NO_ACCESS -> click(screen, "Refresh");
                case INVALID_CODE -> {
                    button(screen, "Link profile");
                    System.out.println("CI_HUB_LINK_OK");
                    click(screen, "Cloud");
                }
            }
            next(Stage.values()[stage.ordinal() + 1]);
        } catch (Exception failure) {
            System.err.println("CI_HUB_LINK_FAILED " + stage + " " + failure.getClass().getSimpleName());
            next(Stage.DONE);
            game.stop();
        }
    }

    private static void next(Stage target) {
        stage = target;
        entered = System.nanoTime();
        visible = 0;
        System.out.println("CI_HUB_STAGE " + stage);
    }

    private static EditBox field() {
        return editor.children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow();
    }

    private static Button button(Screen screen, String label) {
        for (var widget : screen.children()) {
            if (widget instanceof Button b && b.visible && b.active && b.getMessage().getString().equals(label)) {
                return b;
            }
        }
        throw new IllegalStateException("Missing action " + label);
    }

    private static void click(Screen screen, String label) {
        Button b = button(screen, label);
        if (!screen.mouseClicked(b.getX() + 3, b.getY() + 3, 0)) throw new IllegalStateException("Missed action");
        screen.mouseReleased(b.getX() + 3, b.getY() + 3, 0);
    }

    private static void labels(String text, String... values) {
        for (String value : values) {
            if (!text.contains(value)) throw new IllegalStateException("Wrong appearance");
        }
    }

    // Sample only the model pane, excluding all labels, buttons and the animated menu background.
    private static int[] portrait(Minecraft game, String name) throws Exception {
        double scale = game.getWindow().getGuiScale();
        int left = (int) ((game.screen.width / 2 - 160) * scale);
        int top = (int) ((game.screen.height / 2 - 50) * scale);
        int width = (int) (56 * scale);
        int height = (int) (102 * scale);
        int[] pixels = new int[width * height];
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(Path.of("ci-hub", name + ".png"));
            int painted = 0;
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = image.getPixelRGBA(left + i % width, top + i / width);
                if (pixels[i] != pixels[0]) painted++;
            }
            if (painted < pixels.length / 10) throw new IllegalStateException("Missing model");
        }
        return pixels;
    }

    private static void capture(Minecraft game, String name) throws Exception {
        Path directory = Files.createDirectories(Path.of("ci-hub"));
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(directory.resolve(name + ".png"));
        }
    }
}
