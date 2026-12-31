package net.donila.friend.client.skills;

import com.mojang.blaze3d.platform.NativeImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.donila.friend.client.wheel.WheelGameAcceptance;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.SharedAccess;
import net.donila.friend.settings.Onboarding;
import net.donila.friend.task.Enemies;
import net.donila.friend.skills.SkillClock;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillSync;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

public final class FabricSkillScreenAcceptance implements ClientModInitializer {
    private static final Path OUTPUT = Path.of("ci-screenshots");
    private Stage stage = Stage.TITLE;
    private long started = System.nanoTime();
    private SkillsScreen tree;
    private BranchScreen branch;

    private enum Stage { TITLE, SELECT_WORLD, CREATE_WORLD, COMPANION_MODE, LOAD_WORLD, STORAGE, SKILL_POINT, TREE, BRANCH, PURCHASE, BUILDING, FIGHT, MINE,
        MENU, GAMES, HIDE, PLAYING, EXIT_MENU, LEAVE, STOPPED, DONE }

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft game) {
        if (this.stage == Stage.DONE) return;
        try {
            long elapsed = (System.nanoTime() - this.started) / 1_000_000;
            require(elapsed < (this.stage == Stage.LOAD_WORLD || this.stage == Stage.TITLE ? 180_000 : 25_000),
                "timed out in " + this.stage + ", screen=" + game.screen);
            switch (this.stage) {
                case TITLE -> {
                    if (game.screen instanceof TitleScreen) {
                        Onboarding.markDone();
                        game.setScreen(new SelectWorldScreen(game.screen));
                        next(Stage.SELECT_WORLD);
                    }
                }
                case SELECT_WORLD -> {
                    if (game.screen instanceof CreateWorldScreen) {
                        next(Stage.CREATE_WORLD);
                    } else if (game.screen instanceof SelectWorldScreen) {
                        click(game.screen, button(game.screen, "selectWorld.create"));
                    }
                }
                case CREATE_WORLD -> {
                    if (click(game.screen, button(game.screen, "selectWorld.create"))) next(Stage.COMPANION_MODE);
                }
                case COMPANION_MODE -> {
                    if (game.screen instanceof net.donila.friend.client.CompanionModeScreen
                            && click(game.screen, button(game.screen, "mcfriend.world.shared"))) next(Stage.LOAD_WORLD);
                }
                case LOAD_WORLD -> {
                    if (game.player != null && game.getSingleplayerServer() != null && game.screen == null) {
                        var server = game.getSingleplayerServer();
                        var playerId = game.player.getUUID();
                        server.submit(() -> verifyMobTargeting(server.getPlayerList().getPlayer(playerId))).join();
                        next(Stage.STORAGE);
                    }
                }
                case STORAGE -> {
                    if (elapsed < 450 || !showsStorageMark(game)) return;
                    screenshot(game, "storage-owner");
                    System.out.println("CI_STORAGE_OWNER_OVERLAY_OK");
                    // Both owner feedback and the first skill point use the action bar.
                    // Give the point only after capturing the real storage notification.
                    var server = game.getSingleplayerServer();
                    var playerId = game.player.getUUID();
                    server.submit(() -> prepareSkillPoint(server.getPlayerList().getPlayer(playerId))).join();
                    next(Stage.SKILL_POINT);
                }
                case SKILL_POINT -> {
                    if (BoryaProgress.points() != 1) return;
                    require(game.options.menuBackgroundBlurriness().get() > 0, "vanilla menu blur is enabled");
                    this.tree = new SkillsScreen();
                    game.setScreen(this.tree);
                    next(Stage.TREE);
                }
                case TREE -> {
                    require(game.screen == this.tree, "skill tree stayed open");
                    Field field = SkillsScreen.class.getDeclaredField("hub");
                    field.setAccessible(true);
                    SkillHub hub = (SkillHub) field.get(this.tree);
                    if (!hub.appeared.gettingUp(Util.getMillis())) return;
                    screenshot(game, "tree");
                    var window = game.getWindow();
                    int scale = SkillHub.scale(window.getWidth(), window.getHeight());
                    var layout = SkillHub.arrangement(window.getWidth() / scale, window.getHeight() / scale);
                    var borya = layout.place2().stream().filter(p -> OpenSkills.BORYA.equals(p.branch().id())).findFirst().orElseThrow();
                    double x = borya.x() * scale * (double)window.getGuiScaledWidth() / window.getWidth();
                    double y = borya.y() * scale * (double)window.getGuiScaledHeight() / window.getHeight();
                    require(this.tree.mouseClicked(x, y, 0) && game.screen instanceof BranchScreen
                        && game.screen.getTitle().getString().equals(Branches.BORYA.name()), "Borya click relied on previous hover");
                    this.branch = (BranchScreen)game.screen;
                    next(Stage.BRANCH);
                }
                case BRANCH -> {
                    if (elapsed < 1000) return;
                    require(game.screen == this.branch, "Borya branch stayed open");
                    require(button(this.branch, "mcfriend.build.branch") == null,
                        "Building button is absent from Borya's branch header");
                    screenshot(game, "borya-branch");
                    verifyClick(this.branch);
                    next(Stage.PURCHASE);
                }
                case PURCHASE -> {
                    if (!OpenSkills.fight()) return;
                    require(!OpenSkills.mine() && BoryaProgress.points() == 0, "wrong skill or balance on client");
                    require(game.getSingleplayerServer().submit(() -> OpenSkills.fight() && !OpenSkills.mine()
                        && BoryaProgress.points() == 0).join(), "purchase not committed by server");
                    screenshot(game, "fight-unlocked");
                    System.out.println("CI_CLICK_PURCHASE_OK");
                    Field back = BranchScreen.class.getDeclaredField("back");
                    back.setAccessible(true);
                    back.setBoolean(this.branch, true);
                    game.setScreen(new BranchScreen(this.tree, Branches.BUILDING));
                    next(Stage.BUILDING);
                }
                case BUILDING -> {
                    if (elapsed < 800) return;
                    require(game.screen instanceof BranchScreen screen && screen != this.branch
                        && screen.getTitle().getString().equals(Branches.BUILDING.name()), "Building branch opened");
                    screenshot(game, "building");
                    game.screen.onClose();
                    this.tree.openFight();
                    next(Stage.FIGHT);
                }
                case FIGHT -> {
                    if (elapsed < 1900) return;
                    require(game.screen instanceof FightScreen, "combat tree stayed open");
                    checkFrame(game, "fight", 0xB13B36);
                    game.screen.onClose();
                    this.tree.openMine();
                    next(Stage.MINE);
                }
                case MINE -> {
                    if (elapsed < 1900) return;
                    require(game.screen instanceof MineScreen, "mining tree stayed open");
                    checkFrame(game, "mine", 0x3F311D);
                    game.screen.onClose();
                    require(game.screen == this.tree, "return to skill tree");
                    game.setScreen(null);
                    WheelGameAcceptance.prepare(game);
                    next(Stage.MENU);
                }
                case MENU, EXIT_MENU -> {
                    if (elapsed < 1200 || game.screen == null) return;
                    WheelGameAcceptance.click(game, "папка:Развлечения");
                    next(this.stage == Stage.MENU ? Stage.GAMES : Stage.LEAVE);
                }
                case GAMES -> {
                    if (elapsed < 1000) return;
                    screenshot(game, "games");
                    WheelGameAcceptance.click(game, "папка:Развлечения/Прятки");
                    next(Stage.HIDE);
                }
                case HIDE -> {
                    if (elapsed < 800) return;
                    screenshot(game, "hide-and-seek");
                    WheelGameAcceptance.click(game, "fun_new_seek");
                    next(Stage.PLAYING);
                }
                case PLAYING -> {
                    if (elapsed < 3000) return;
                    require(game.screen == null && WheelGameAcceptance.playing(game),
                        "solo hide-and-seek did not start or ended during the first AI ticks");
                    WheelGameAcceptance.open();
                    next(Stage.EXIT_MENU);
                }
                case LEAVE -> {
                    if (elapsed < 800) return;
                    WheelGameAcceptance.click(game, "fun_leave");
                    next(Stage.STOPPED);
                }
                case STOPPED -> {
                    if (game.screen != null || elapsed < 600) return;
                    require(!WheelGameAcceptance.playing(game), "hide-and-seek did not stop");
                    System.out.println("CI_FABRIC_SOLO_GAME_OK");
                    System.out.println("CI_FABRIC_SKILL_PANEL_OK");
                    next(Stage.DONE);
                    game.stop();
                }
                default -> { }
            }
        } catch (Exception failure) {
            System.err.println("CI_FABRIC_SKILL_PANEL_FAILED " + this.stage);
            failure.printStackTrace();
            next(Stage.DONE);
            game.stop();
        }
    }

    private void next(Stage stage) {
        this.stage = stage;
        this.started = System.nanoTime();
    }

    private static float frame(BranchScreen screen, String name) throws ReflectiveOperationException {
        Field field = BranchScreen.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getFloat(screen);
    }

    private static void verifyClick(BranchScreen screen) throws ReflectiveOperationException {
        var nodes = Branches.BORYA.node();
        var ids = nodes.stream().map(Branches.Node::id).toList();
        require(ids.contains(BoryaSkills.FIRST_AID) && ids.contains(BoryaSkills.RETURN_ITEMS), "missing recovery skills");
        require(ids.stream().distinct().count() == nodes.size(), "duplicate skill in Borya branch");
        var bag = nodes.stream().filter(n -> BoryaSkills.BAG_III.equals(n.id())).findFirst().orElseThrow();
        var required = nodes.stream().filter(n -> BoryaSkills.BAG_II.equals(n.id())).findFirst().orElseThrow();
        Field hints = BranchScreen.class.getDeclaredField("hints");
        hints.setAccessible(true);
        var previous = BranchHints.class.getDeclaredMethod("previous", Branches.Node.class);
        previous.setAccessible(true);
        require(required.name().equalsIgnoreCase((String) previous.invoke(hints.get(screen), bag)), "wrong bag prerequisite");
        var mine = nodes.stream().filter(n -> "шахта".equals(n.id())).findFirst().orElseThrow();
        var fight = nodes.stream().filter(n -> "бой".equals(n.id())).findFirst().orElseThrow();
        Field motionField = BranchScreen.class.getDeclaredField("motion");
        motionField.setAccessible(true);
        BranchMotion motion = (BranchMotion) motionField.get(screen);
        motion.under = mine;
        require(!screen.mouseClicked(0, 0, 0) && motion.under == null, "empty click used old hover");
        motion.under = mine;
        float scale = frame(screen, "frameScale");
        require(screen.mouseClicked(frame(screen, "frameX") + (70 * fight.st() - 25) * scale,
            frame(screen, "frameY") + (72 + 46 * fight.row()) * scale, 0), "fight click ignored");
        require(motion.under == fight, "click used stale hover");
    }

    private static void verifyMobTargeting(ServerPlayer player) {
        require(player != null, "player joined the integrated server");
        var level = player.serverLevel();
        var zombie = EntityType.ZOMBIE.create(level);
        var borya = (BoryaEntity) ModEntities.BORYA.create(level);
        require(zombie != null && borya != null, "created targeting test entities");
        zombie.setPos(player.getX(), player.getY() + 6, player.getZ());
        borya.setPos(zombie.getX(), zombie.getY(), zombie.getZ() + 2);
        require(level.addFreshEntity(borya), "added Borya to the server level");
        try {
            var area = zombie.getBoundingBox().inflate(4);
            var normal = TargetingConditions.forNonCombat().ignoreLineOfSight();
            var playerOnly = normal.copy().selector(candidate -> !((Player) candidate).isSpectator());
            double x = zombie.getX();
            double y = zombie.getEyeY();
            double z = zombie.getZ();
            require(Enemies.nearestBorya(zombie, normal, area, x, y, z) == borya, "normal goal can target Borya");
            require(Enemies.nearestBorya(zombie, playerOnly, area, x, y, z) == null, "player-only selector skips Borya");
            require(!Enemies.nearestOther(zombie, player, playerOnly), "player-only goal keeps its player target");
            System.out.println("CI_PLAYER_ONLY_TARGET_SELECTOR_OK");
            var unrelated = new ClassCastException("unrelated selector error");
            try {
                Enemies.nearestBorya(zombie, normal.copy().selector(candidate -> { throw unrelated; }), area, x, y, z);
                throw new IllegalStateException("unrelated selector failure was swallowed");
            } catch (ClassCastException expected) {
                require(expected == unrelated, "unexpected targeting failure");
            }
            sendStorageMark(player);
        } finally {
            borya.discard();
        }
    }

    private static void prepareSkillPoint(ServerPlayer player) {
        require(player != null, "player still connected for skill purchase");
        var level = player.serverLevel();
        var server = level.getServer();
        var actor = player.getUUID();
        // The temporary HomeMemory used for the storage overlay never claims the shared companion.
        require(!SharedAccess.skills(server, actor), "shared skills unlocked before the home was claimed");
        require(SharedAccess.setManager(server, actor) && SharedAccess.skills(server, actor),
            "shared fixture requires a home owner before spending points");
        SkillClock.boryaExists(level);
        BoryaProgress.timeAdded(6000);
        level.setDayTime(level.getDayTime() + 6000);
        SkillClock.tick(level);
        require(BoryaProgress.points() == 1, "skill click fixture needs one point");
        SkillSync.afterPurchase(player);
    }

    private static void sendStorageMark(ServerPlayer player) {
        var level = player.serverLevel();
        var pos = player.blockPosition().above(3);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        var home = new net.donila.friend.home.HomeMemory.Home(x, z, y-2, y+2,
            new float[]{x-2, x+3, x+3, x-2}, new float[]{z-2, z-2, z+3, z+3},
            net.donila.friend.home.HomeGuess.Tier.HOME, 1, true, 1, player.getUUID());
        level.setBlockAndUpdate(pos.below(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState());
        require(net.donila.friend.box.HomeStorage.choose(player, home, pos, "storage_deny"), "owner changes access");
    }

    private static boolean showsStorageMark(Minecraft game) throws IllegalAccessException {
        String expected = I18n.get("mcfriend.storage.denied");
        for (Field field : net.minecraft.client.gui.Gui.class.getDeclaredFields()) {
            if (field.getType() != net.minecraft.network.chat.Component.class
                    || java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            if (field.get(game.gui) instanceof net.minecraft.network.chat.Component text && expected.equals(text.getString())) return true;
        }
        return false;
    }

    private static AbstractButton button(Screen screen, String key) {
        if (screen == null) return null;
        for (var widget : screen.children()) {
            if (widget instanceof AbstractButton button && button.active && button.getMessage().getString().equals(I18n.get(key))) {
                return button;
            }
        }
        return null;
    }

    private static boolean click(Screen screen, AbstractButton button) {
        return button != null && screen.mouseClicked(button.getX() + button.getWidth() / 2.0,
            button.getY() + button.getHeight() / 2.0, 0);
    }

    // The thin red and brown frame strips in skills/{fight,mine}/frame.png
    // must keep their original pixels even at maximum vanilla menu blur.
    private static void checkFrame(Minecraft game, String name, int rgb) throws Exception {
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(OUTPUT.resolve(name + ".png"));
            int matches = 0;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int pixel = image.getPixelRGBA(x, y);
                    if ((Integer.reverseBytes(pixel) >>> 8) == rgb) matches++;
                }
            }
            require(matches > 100, name + " frame missing or blurred, pixels=" + matches);
        }
    }

    private static void screenshot(Minecraft game, String name) throws Exception {
        Files.createDirectories(OUTPUT);
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(OUTPUT.resolve(name + ".png"));
        }
    }

    private static void require(boolean passed, String detail) {
        if (!passed) throw new IllegalStateException(detail);
    }
}
