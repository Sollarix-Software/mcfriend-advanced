package net.donila.friend.forge.hub;

import com.mojang.blaze3d.platform.NativeImage;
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
        REFRESH_LIMIT, REVOKED, AGAIN, FORGOTTEN, INVALID_CODE, DONE
    }
    private static Stage stage = Stage.TITLE;
    private static long entered = System.nanoTime();
    private static long visible;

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
                    click(screen, "My Borya");
                    next(Stage.READY);
                }
                return;
            }
            if (!(screen instanceof HubLinkScreen)) return;
            String narration = screen.getNarrationMessage().getString();
            String expected = switch (stage) {
                case READY -> "Profile not linked";
                case DENIED -> "Link declined";
                case EXPIRED -> "Code expired";
                case CODE -> "DEMO-LINK";
                case SLOW -> "Checking less often";
                case READ_LIMIT, REFRESH_LIMIT -> "Rate limit. Retrying in";
                case CONNECTED, AGAIN -> "Profile linked";
                case REVOKED -> "Access ended";
                case FORGOTTEN -> "Forgotten locally";
                case INVALID_CODE -> "Hub unavailable";
                default -> throw new IllegalStateException();
            };
            if (!narration.contains(expected)) return;
            if (visible == 0) visible = System.nanoTime();
            if (System.nanoTime() - visible < 300_000_000L) return;
            switch (stage) {
                case READY, DENIED, EXPIRED, REVOKED, FORGOTTEN -> click(screen, "Link profile");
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
                case AGAIN -> click(screen, "Forget on this computer");
                case INVALID_CODE -> {
                    button(screen, "Link profile");
                    System.out.println("CI_HUB_LINK_OK");
                    game.stop();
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

    private static Button button(Screen screen, String label) {
        for (var widget : screen.children()) {
            if (widget instanceof Button b && b.visible && b.active && b.getMessage().getString().equals(label)) {
                return b;
            }
        }
        throw new IllegalStateException("Missing action");
    }

    private static void click(Screen screen, String label) {
        Button b = button(screen, label);
        if (!screen.mouseClicked(b.getX() + 3, b.getY() + 3, 0)) throw new IllegalStateException("Missed action");
        screen.mouseReleased(b.getX() + 3, b.getY() + 3, 0);
    }

    private static void capture(Minecraft game, String name) throws Exception {
        Path directory = Files.createDirectories(Path.of("ci-hub"));
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(directory.resolve(name + ".png"));
        }
    }
}
