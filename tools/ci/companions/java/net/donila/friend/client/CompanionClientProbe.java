package net.donila.friend.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import java.nio.file.Path;
import net.donila.friend.client.okno.BoryaWindowScreen;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.settings.SettingsFile;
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
    private static boolean prepared;
    private static int namingTicks;

    private CompanionClientProbe() {}

    public static void tick(Minecraft game) {
        if (MODE == null || stage == 10) return;
        try {
            require((System.nanoTime() - START) / 1_000_000_000L < 235,
                "timed out at stage " + stage + ", screen=" + game.screen + ", social=" + social + ", tab=" + tab);
            boolean shared = "shared-ui".equals(MODE);
            if (!prepared) {
                if ("host".equals(MODE) || shared || "wardrobe".equals(MODE)) {
                    if (game.getOverlay() == null) wardrobe(game);
                    return;
                }
                // Quick Play skips the title screen. Seed that account's saved profile before join.
                if (!"restart-client".equals(MODE)) {
                    boolean alpha = "Alpha".equals(game.getUser().getName());
                    SettingsFlow draft = CompanionProfile.draft();
                    draft.rename(alpha ? "Maple" : "Spruce");
                    draft.skin(alpha ? 1 : 2);
                    draft.scarf(alpha ? 8 : 3);
                    require(SettingsFile.client().setAll(draft.values()), "could not prepare saved profile");
                }
                prepared = true;
            }
            if ((shared || "host".equals(MODE)) && game.player == null) {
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
                    screenshot(game, "world-mode");
                    chosen = true;
                    require(click(screen, shared ? "mcfriend.world.shared" : "mcfriend.world.personal"), "missing mode button");
                }
                return;
            }
            if (game.player == null || game.level == null) return;
            if (shared) {
                require(chosen && returned, "world created without confirmation");
                var server = game.getSingleplayerServer();
                if (server == null || !CompanionProfile.available() || !"Maple".equals(CompanionProfile.name())) return;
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
            require(!(game.screen instanceof ModSettingsScreen), "title editor opened in a world");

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
                        require(name.equals(own.getName().getString()) && own.coat() == -1 && own.baseSkin() == (alpha ? 1 : 2),
                            "client appearance after restart differs");
                        stage = 5;
                    } else if (FightProgress.points() == 1 && game.screen == null) {
                        if (!name.equals(own.getName().getString())) return;
                        SkillSync.request("fight", node);
                        SkillSync.request("fight", node);
                        if (!alpha) game.getConnection().sendCommand("borya ai true");
                        stage++;
                    }
                }
                case 1 -> {
                    if (!FightProgress.take(node) || !name.equals(own.getName().getString()) || own.coat() != -1 || own.baseSkin() != (alpha ? 1 : 2)) return;
                    if (!(alpha ? "white" : "lime").equals(own.scarf())) return;
                    if (game.level.getEntitiesOfClass(BoryaEntity.class, game.player.getBoundingBox().inflate(40),
                            b -> !b.isOwnedBy(game.player) && (alpha ? "lime" : "white").equals(b.scarf())).isEmpty()) return;
                    System.out.println("CI_SCARF_OBSERVER_OK " + name);
                    require(!FightProgress.take(alpha ? "б1" : "м1") && FightProgress.points() == 0, "client shows foreign or unspent points");
                    FightProgress.lockBroke(alpha);
                    FightProgress.showTier(alpha ? 2 : 3);
                    SkillSync.savePresentation();
                    screenshot(game, "appearance");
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

    private static void wardrobe(Minecraft game) throws Exception {
        String chosenName = "wardrobe".equals(MODE) ? "Рыжик" : "Maple";
        if (game.screen instanceof TitleScreen title) {
            if (++namingTicks < 30) return;
            screenshot(game, "title");
            require(click(title, "\uE001"), "missing title button");
            require(game.screen instanceof ModSettingsScreen, "wrong screen");
            namingTicks = 0;
        } else if (game.screen instanceof ModSettingsScreen menu) {
            switch (++namingTicks) {
                case 2 -> {
                    require(click(menu, "mcfriend.menu.reset"), "reset missing");
                    require(click(menu, "color.minecraft.red"), "missing red scarf");
                }
                case 13 -> {
                    screenshot(game, "personalization");
                    for (var widget : menu.children()) if (widget instanceof EditBox name) {
                        name.setValue("Я".repeat(30));
                        require(name.getValue().length() == 24, "name limit");
                        name.setValue(chosenName);
                    }
                    require(click(menu, "mcfriend.skin.ginger") && click(menu, "color.minecraft.white"), "missing style controls");
                }
                case 23 -> {
                    screenshot(game, "naming");
                    require(click(menu, "mcfriend.menu.settings"), "settings tab");
                }
                case 33 -> {
                    screenshot(game, "settings");
                    require(click(menu, "mcfriend.menu.glow"), "glow page");
                }
                case 38 -> {
                    screenshot(game, "glow");
                    require(click(menu, "mcfriend.menu.behavior"), "behavior page");
                }
                case 49 -> {
                    screenshot(game, "behavior");
                    require(click(menu, "mcfriend.menu.ai"), "AI page");
                }
                case 55 -> {
                    // Avoid capturing user configuration or secrets from the AI form.
                    require(click(menu, "mcfriend.menu.integrations"), "integrations page");
                }
                case 61 -> {
                    require(click(menu, "mcfriend.menu.guide"), "guide page");
                }
                case 72 -> {
                    screenshot(game, "guide");
                    require(click(menu, "mcfriend.menu.title"), "appearance tab");
                    require(click(menu, "mcfriend.menu.save"), "cannot save from title");
                    SettingsFlow saved = CompanionProfile.draft();
                    require(saved.saved() && saved.skin == 1 && saved.scarf == 8 && chosenName.equals(saved.name), "draft lost");
                    if ("wardrobe".equals(MODE)) {
                        require(game.screen instanceof TitleScreen && click(game.screen, "\uE001"), "reopen title menu");
                        require(click(game.screen, "mcfriend.menu.reset"), "reset missing");
                        require(click(game.screen, "mcfriend.menu.settings"), "cannot edit speech");
                        SpeechDisplay.Where before = SpeechDisplay.where();
                        require(click(game.screen, before == SpeechDisplay.Where.CHAT ? "mcfriend.menu.head" : "mcfriend.menu.chat"),
                            "missing speech choice");
                        require(click(game.screen, "gui.cancel"), "cancel missing");
                        require(SpeechDisplay.where() == before, "cancel applied speech settings");
                        SettingsFlow afterCancel = CompanionProfile.draft();
                        require(afterCancel.scarf == 8 && afterCancel.skin == 1 && chosenName.equals(afterCancel.name), "cancel persisted reset");
                        System.out.println("CI_WARDROBE_OK");
                        stage = 10;
                        game.stop();
                    }
                    prepared = true;
                }
                default -> { }
            }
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
