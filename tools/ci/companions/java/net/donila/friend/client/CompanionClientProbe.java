package net.donila.friend.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import java.nio.file.Path;
import net.donila.friend.client.okno.BoryaWindowScreen;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.settings.Onboarding;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.SkillSync;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;

public final class CompanionClientProbe {
    private static final String MODE = System.getenv("MCFRIEND_COMPANION_TEST");
    private static final String PORT = System.getenv("MCFRIEND_COMPANION_PORT");
    private static final long START = System.nanoTime();
    private static int stage;
    private static int wait;
    private static boolean creating;
    private static String storySave;
    private static java.util.UUID secondId;
    private static String initialName;
    private static boolean returned;
    private static boolean chosen;
    private static int choiceTicks;
    private static boolean joined;
    private static boolean published;
    private static boolean social;
    private static boolean tab;
    private static boolean reopened;
    private static int tabTicks;
    private static boolean privateSeen;
    private static boolean namedThroughOnboarding;
    private static int namingTicks;

    private CompanionClientProbe() {}

    public static void tick(Minecraft game) {
        if (MODE == null || stage == 10) return;
        try {
            require((System.nanoTime() - START) / 1_000_000_000L < ("impostor".equals(MODE) ? 360 : 235),
                "timed out at stage " + stage + ", screen=" + game.screen + ", social=" + social + ", tab=" + tab);
            boolean shared = "shared-ui".equals(MODE);
            boolean story = "impostor".equals(MODE);
            if ((shared || story || "host".equals(MODE)) && game.player == null) {
                if (story && stage == 5 && game.screen instanceof TitleScreen && game.getOverlay() == null) {
                    require(!ImpostorScreen.offer(), "global toggle changed on exit");
                    require(net.donila.friend.module.impostor.ImpostorModule.view() == null, "stale session");
                    stage = 6;
                    game.createWorldOpenFlows().openWorld(storySave, () -> game.setScreen(new TitleScreen()));
                    return;
                }
                if (game.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen confirm
                        && creating && game.getOverlay() == null) {
                    String title = confirm.getTitle().getString();
                    require(title.equals(I18n.get("selectWorld.warning.experimental.title"))
                            || title.equals(I18n.get("selectWorld.experimental.title")),
                        "unexpected world creation confirmation: " + title);
                    require(click(confirm, "gui.proceed") || click(confirm, "gui.yes"),
                        "missing confirmation button: " + title);
                    return;
                }
                if (game.screen instanceof TitleScreen && game.getOverlay() == null && !creating) {
                    if (story || "host".equals(MODE)) {
                        net.donila.friend.settings.SettingsFile.client().set("impostor.enabled", "true");
                    }
                    if (story) {
                        System.setProperty("mcfriend.impostor.phase", "CHOOSE");
                        Onboarding.markDone();
                    }
                    creating = true;
                    CreateWorldScreen.openFresh(game, game.screen);
                } else if (game.screen instanceof CreateWorldScreen screen && !chosen && game.getOverlay() == null) {
                    screen.getUiState().setSeed("20261031");
                    screen.getUiState().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);
                    click(screen, "selectWorld.create");
                } else if (game.screen instanceof CompanionModeScreen screen && !chosen && ++choiceTicks >= 4) {
                    if (shared && !returned) {
                        returned = true;
                        choiceTicks = 0;
                        screen.onClose();
                        require(game.screen instanceof CreateWorldScreen, "back did not restore creation screen");
                        return;
                    }
                    choiceTicks = 0;
                    screenshot(game, "world-mode");
                    chosen = true;
                    require(click(screen, shared ? "mcfriend.world.shared" : "mcfriend.world.personal"), "missing mode button");
                } else if ((story || "host".equals(MODE)) && game.screen instanceof ImpostorScreen screen && ++choiceTicks >= 5) {
                    screenshot(game, "story-warning");
                    require(click(screen, story ? "mcfriend.impostor.yes" : "mcfriend.impostor.no"), "missing confirmation");
                    net.donila.friend.settings.SettingsFile.client().set("impostor.enabled", "false");
                }
                return;
            }
            if (game.player == null || game.level == null) return;
            if (story) {
                var server = game.getSingleplayerServer();
                if (server == null || game.getOverlay() != null) return;
                require(net.donila.friend.module.impostor.ImpostorModule.locked(server), "world lock missing");
                if (game.screen instanceof ModSettingsScreen) { game.setScreen(null); return; }
                if (stage == 0 && game.screen == null) {
                    require(!server.publishServer(GameType.SURVIVAL, false, 0), "LAN publication not blocked");
                    game.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
                    stage++;
                } else if (stage == 1 && game.screen instanceof net.minecraft.client.gui.screens.PauseScreen pause && ++wait >= 12) {
                    require(pause.children().stream().anyMatch(w -> w instanceof AbstractButton button &&
                        button.getMessage().getString().equals(I18n.get("menu.shareToLan")) && !button.active), "LAN button");
                    screenshot(game, "story-pause");
                    game.setScreen(null);
                    stage++;
                } else if (stage == 2 && game.screen == null) {
                    var v = net.donila.friend.module.impostor.ImpostorModule.view();
                    if (v == null || v.left.equals("…") || v.right.equals("…")) return;
                    ImpostorScreen.journal();
                    stage++;
                } else if (stage == 3 && game.screen instanceof ImpostorScreen menu) {
                    require(click(menu, "mcfriend.impostor.choose"), "choice branch");
                    require(click(menu, "mcfriend.impostor.final.both"), "second chance");
                    require(click(menu, "mcfriend.impostor.commit"), "final confirmation");
                    stage++;
                } else if ((stage == 4 || stage == 6) && game.screen == null) {
                    var v = net.donila.friend.module.impostor.ImpostorModule.view();
                    if (v == null || !v.companion) return;
                    if (game.level.getEntitiesOfClass(net.donila.friend.entity.ImpostorActor.class,
                        game.player.getBoundingBox().inflate(32)).size() != 1) return;
                    require(game.level.getEntitiesOfClass(BoryaEntity.class,
                        game.player.getBoundingBox().inflate(40)).size() == 1, "original missing");
                    var second = game.level.getEntitiesOfClass(net.donila.friend.entity.ImpostorActor.class,
                        game.player.getBoundingBox().inflate(32)).get(0);
                    require(!server.publishServer(GameType.SURVIVAL, false, 0), "LAN unlocked after ending");
                    if (stage == 4 && secondId == null) {
                        secondId = second.getUUID();
                        initialName = v.name;
                        net.donila.friend.module.impostor.ImpostorModule.submit(v, "name");
                        net.donila.friend.module.impostor.ImpostorModule.submit(v, "STAY");
                        return;
                    }
                    if (stage == 4) {
                        if (initialName.equals(v.name) || !v.order.name().equals("STAY")) return;
                        storySave = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                                .normalize().getFileName().toString();
                        System.clearProperty("mcfriend.impostor.phase");
                        stage = 5;
                        game.level.disconnect();
                        game.disconnect();
                        game.setScreen(new TitleScreen());
                        return;
                    }
                    require(secondId.equals(second.getUUID()), "companion replaced after reload");
                    require(!initialName.equals(v.name) && v.order.name().equals("STAY"), "lost name or order");
                    stage = 10;
                    System.out.println("CI_IMPOSTOR_OK");
                    if (System.getenv("MCFRIEND_IMPOSTOR_EXIT") != null) game.stop();
                }
                return;
            }
            if (shared) {
                require(chosen && returned, "world created without confirmation");
                var server = game.getSingleplayerServer();
                if (server == null) return;
                require(!net.donila.friend.module.impostor.ImpostorModule.locked(server), "default world locked");
                stage = 10;
                server.execute(() -> {
                    if (net.donila.friend.entity.Companions.personal(server)) {
                        System.err.println("CI_COMPANIONS_CLIENT_FAILED shared mode ignored");
                    } else {
                        System.out.println("CI_COMPANIONS_SHARED_UI_OK");
                    }
                });
                return;
            }
            if ("host".equals(MODE) && !published) {
                var server = game.getSingleplayerServer();
                require(server != null, "LAN server missing");
                require(!net.donila.friend.module.impostor.ImpostorModule.locked(server), "declined world locked");
                server.setUsesAuthentication(false);
                require(server.publishServer(GameType.SURVIVAL, false, Integer.parseInt(PORT)), "could not publish LAN");
                published = true;
                System.out.println("CI_COMPANIONS_LAN_READY");
            }
            if (!joined) {
                System.out.println("CI_COMPANIONS_CLIENT_JOINED " + game.player.getGameProfile().getName());
                joined = true;
            }
            boolean alpha = game.player.getGameProfile().getName().equals("Alpha");
            String name = alpha ? "Maple" : "Spruce";
            if (game.screen instanceof ModSettingsScreen settings) {
                for (var widget : settings.children()) {
                    if (widget instanceof EditBox nameField) {
                        if (++namingTicks < 3) return;
                        nameField.setValue(name);
                        screenshot(game, "naming");
                        require(click(settings, "mcfriend.companion.save"), "cannot save name from onboarding");
                        namedThroughOnboarding = true;
                        Onboarding.markDone();
                        game.setScreen(null);
                        return;
                    }
                }
                click(settings, "mcfriend.settings.next");
                return;
            }

            BoryaEntity own = game.level.getEntitiesOfClass(BoryaEntity.class, game.player.getBoundingBox().inflate(40),
                entity -> entity.isOwnedBy(game.player)).stream().findFirst().orElse(null);
            if (own == null || !CompanionProfile.available()) return;
            if (game.getConnection().getOnlinePlayers().stream().filter(entry -> entry.getTabListDisplayName() != null
                    && entry.getTabListDisplayName().getString().equals(name + " · " + (alpha ? "Alpha" : "Beta"))).count() == 1) {
                if (!tab && game.screen == null) {
                    game.options.keyPlayerList.setDown(true);
                    if (++tabTicks >= 3) {
                        screenshot(game, "tab");
                        game.options.keyPlayerList.setDown(false);
                        tab = true;
                    }
                }
            }

            var captions = BubbleHud.captions(game.player, false);
            if (!social && captions.size() == 2 && captions.stream().anyMatch(text -> text.getString().startsWith("Maple:"))
                    && captions.stream().anyMatch(text -> text.getString().startsWith("Spruce:"))) {
                String spoken = captions.toString();
                if (spoken.contains(alpha ? "want to play?" : "Привет, поиграем?")) {
                    if (game.screen == null) {
                        screenshot(game, "subtitles");
                        social = true;
                    }
                }
            }
            String node = alpha ? "м1" : "б1";
            switch (stage) {
                case 0 -> {
                    BubbleHud.where(BubbleHud.Where.ABOVE_INVENTORY);
                    if ("restart-client".equals(MODE)) {
                        require(FightProgress.lockBroke() == alpha && FightProgress.shownTier() == (alpha ? 2 : 3),
                            "skill presentation was lost on reconnect");
                        System.out.println("CI_COMPANIONS_PRESENTATION_OK " + name);
                        require(name.equals(own.getName().getString()) && own.coat() == (alpha ? 14 : 11),
                            "client appearance after restart differs");
                        stage = 5;
                    } else if (FightProgress.points() == 1 && game.screen == null) {
                        // The mixin can run before the platform opens the pending prompt at tick end.
                        if (!namedThroughOnboarding && ++wait < 100) return;
                        require(namedThroughOnboarding, "the owner did not get first-join naming");
                        CompanionProfile.update(name, alpha ? 1 : 2);
                        SkillSync.request("fight", node);
                        SkillSync.request("fight", node);
                        if (!alpha) game.getConnection().sendCommand("borya ai true");
                        stage++;
                    }
                }
                case 1 -> {
                    if (!FightProgress.take(node) || !name.equals(own.getName().getString()) || own.coat() != (alpha ? 14 : 11)) return;
                    if (!(alpha ? "white" : "lime").equals(own.scarf())) return;
                    if (game.level.getEntitiesOfClass(BoryaEntity.class, game.player.getBoundingBox().inflate(40),
                            b -> !b.isOwnedBy(game.player) && (alpha ? "lime" : "white").equals(b.scarf())).isEmpty()) return;
                    System.out.println("CI_SCARF_OBSERVER_OK " + name);
                    require(!FightProgress.take(alpha ? "б1" : "м1") && FightProgress.points() == 0, "client shows foreign or unspent points");
                    FightProgress.lockBroke(alpha);
                    FightProgress.showTier(alpha ? 2 : 3);
                    SkillSync.savePresentation();
                    screenshot(game, "dye");
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_H));
                    stage++;
                    wait = 0;
                }
                case 2 -> {
                    if (!(game.screen instanceof BoryaWindowScreen screen) || !screen.fullyRendered() || ++wait < 2) return;
                    require(name.equals(screen.getTitle().getString()), "H shows wrong title");
                    var arrows = screen.getMenu().getSlot(6).getItem();
                    require(arrows.is(net.minecraft.world.item.Items.ARROW) && arrows.getCount() == (alpha ? 7 : 13),
                        "H shows stale or foreign arrows");
                    if (!reopened) {
                        reopened = true;
                        game.player.closeContainer();
                        wait = 0;
                        stage = 6;
                        return;
                    }
                    screenshot(game, "h-window");
                    game.player.closeContainer();
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R));
                    stage++;
                    wait = 0;
                }
                case 6 -> {
                    if (game.screen != null || ++wait < 5) return;
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_H));
                    wait = 0;
                    stage = 2;
                }
                case 3 -> {
                    if (!(game.screen instanceof WheelScreen screen) || ++wait < 3) return;
                    require(name.equals(screen.getTitle().getString()), "R shows wrong title");
                    screenshot(game, "r-wheel");
                    Files.createFile(Path.of(System.getenv("MCFRIEND_COMPANION_OUTPUT")).resolve("ui-ready"));
                    game.setScreen(null);
                    stage++;
                    wait = 0;
                }
                case 4 -> {
                    String phrase = "Персональная проверка Альфы";
                    boolean privateCaption = captions.stream().anyMatch(text -> text.getString().contains(phrase));
                    require(alpha || !privateCaption, "a guest sees owner's private line");
                    if (!alpha) {
                        for (BoryaEntity foreign : game.level.getEntitiesOfClass(BoryaEntity.class,
                                game.player.getBoundingBox().inflate(40), entity -> !entity.isOwnedBy(game.player))) {
                            require(!foreign.bubble().textForClient().contains(phrase), "private line was synced to the guest");
                        }
                    }
                    if (alpha && privateCaption && !privateSeen) {
                        privateSeen = true;
                        Files.createFile(Path.of(System.getenv("MCFRIEND_COMPANION_OUTPUT")).resolve("private-seen"));
                    }
                    if (tab && social && Files.exists(Path.of(System.getenv("MCFRIEND_COMPANION_OUTPUT"))
                            .getParent().resolve("alpha/private-seen"))) stage++;
                }
                case 5 -> {
                    if (!tab) return;
                    stage = 10;
                    System.out.println("CI_COMPANIONS_CLIENT_OK " + name);
                }
                default -> { }
            }
        } catch (Exception failure) {
            failure.printStackTrace();
            System.err.println("CI_COMPANIONS_CLIENT_FAILED");
            stage = 10;
            game.stop();
        }
    }

    private static boolean click(Screen screen, String key) {
        for (var widget : screen.children()) {
            if (widget instanceof AbstractButton button && button.active && button.getMessage().getString().equals(I18n.get(key))) {
                return screen.mouseClicked(button.getX() + button.getWidth() / 2.0, button.getY() + button.getHeight() / 2.0, 0);
            }
        }
        return false;
    }

    private static void screenshot(Minecraft game, String name) throws Exception {
        Path output = Path.of(System.getenv("MCFRIEND_COMPANION_OUTPUT"));
        Files.createDirectories(output);
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(output.resolve(name + ".png"));
        }
    }

    private static void require(boolean passed, String reason) {
        if (!passed) throw new IllegalStateException(reason);
    }
}
