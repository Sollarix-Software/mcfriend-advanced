package net.donila.friend.client.skills;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.donila.friend.glow.TrackPayload;
import java.util.UUID;
import net.donila.friend.client.glow.PointerHud;
import net.donila.friend.client.okno.BoryaWindowScreen;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.okno.BoryaWindowOpen;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BuildingProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.HomeSkillNetwork;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.talk.Language;
import net.donila.friend.task.OwnMine;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Runs only in the Forge 1.20.1 client launched by the acceptance job. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class ForgeClientAcceptance {
    private static final Path OUTPUT = Path.of("ci-screenshots");
    private static Stage stage = Stage.TITLE;
    private static long enteredAt = System.nanoTime();
    private static volatile BoryaEntity fixture;
    private static volatile RuntimeException fixtureFailure;
    private static SkillsScreen skills;
    private static int window;
    private static int boryaPointsAfterUnlock;

    private enum Stage {
        TITLE, SELECT_WORLD, CREATE_WORLD, COMPANION_MODE, LOAD_WORLD, OPEN_SKILL, CHECK_SKILL,
        OPEN_BUILDING, AWARD_BUILDING_POINTS, BUY_BUILDING_I, BUY_BUILDING_II, CLOSE_BUILDING,
        AIM, RIGHT_CLICK, SECOND_FALL, OPEN_WHEEL, CHOOSE_REVIVE, WHEEL_REVIVAL,
        OPEN_WINDOW, WINDOW, TREE, BRANCH, DONE
    }

    private ForgeClientAcceptance() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage == Stage.DONE) return;
        Minecraft game = Minecraft.getInstance();
        try {
            long elapsed = (System.nanoTime() - enteredAt) / 1_000_000;
            long deadline = stage == Stage.LOAD_WORLD ? 180_000 : 25_000;
            require(elapsed < deadline, "timed out in " + stage + ", screen=" + game.screen
                + ", building points=" + HomeSkillNetwork.buildingPoints());
            advance(game, elapsed);
        } catch (Exception failure) {
            System.err.println("CI_FORGE_CLIENT_FAILED " + stage);
            failure.printStackTrace();
            try {
                if (game.level != null) {
                    Files.createDirectories(OUTPUT);
                    try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
                        image.writeToFile(OUTPUT.resolve("failure.png"));
                    }
                }
            } catch (Exception screenshotFailure) {
                failure.addSuppressed(screenshotFailure);
            }
            next(Stage.DONE);
            game.stop();
        }
    }

    private static void advance(Minecraft game, long elapsed) throws Exception {
        switch (stage) {
            case TITLE -> {
                if (game.screen instanceof TitleScreen) {
                    game.setScreen(new SelectWorldScreen(game.screen));
                    next(Stage.SELECT_WORLD);
                }
            }
            case SELECT_WORLD -> {
                if (game.screen instanceof CreateWorldScreen) {
                    next(Stage.CREATE_WORLD);
                } else if (game.screen instanceof SelectWorldScreen) {
                    press(game.screen, "selectWorld.create");
                }
            }
            case CREATE_WORLD -> {
                if (press(game.screen, "selectWorld.create")) next(Stage.COMPANION_MODE);
            }
            case COMPANION_MODE -> {
                if (game.screen instanceof net.donila.friend.client.CompanionModeScreen
                        && press(game.screen, "mcfriend.world.shared")) next(Stage.LOAD_WORLD);
            }
            case LOAD_WORLD -> {
                if (game.player != null && game.getSingleplayerServer() != null && game.screen == null) {
                    prepareWorld(game);
                    next(Stage.OPEN_SKILL);
                }
            }
            case OPEN_SKILL -> {
                if (fixtureFailure != null) throw fixtureFailure;
                if (clientBorya(game) != null && FightProgress.share2() >= 0.4F && MineProgress.share2() >= 0.4F) {
                    if (skills == null) {
                        skills = new SkillsScreen();
                        game.setScreen(skills);
                        return;
                    }
                    if (elapsed < 1500) return;
                    field(skills, "behindUs").setBoolean(skills, true);
                    Screen screen = switch (window) {
                        case 0 -> new FightScreen(skills);
                        case 1 -> new MineScreen(skills);
                        default -> new BranchScreen(skills, Branches.BORYA);
                    };
                    game.setScreen(screen);
                    next(Stage.CHECK_SKILL);
                }
            }
            case CHECK_SKILL -> {
                if (elapsed < 1900) return;
                checkSkillScreenshot(game);
                if (++window < 3) {
                    game.setScreen(skills);
                    next(Stage.OPEN_SKILL);
                } else {
                    require(Branches.BORYA.node().stream().anyMatch(node -> node.id().equals(BoryaSkills.BUILD_UNLOCK)),
                        "missing building unlock in Borya's skill branch");
                    game.screen.onClose();
                    next(Stage.OPEN_BUILDING);
                }
            }
            case OPEN_BUILDING -> {
                if (!HomeSkillNetwork.learned(BoryaSkills.BUILD_UNLOCK)) {
                    if (elapsed < 500 || HomeSkillNetwork.points(BoryaProgress.points()) == 0) return;
                    require(SkillOverview.locked(BuildingProgress.BRANCH), "Building opens before the unlock");
                    require(!HomeSkillNetwork.buy(BoryaSkills.BUILD_I), "Building I is available while locked");
                    boryaPointsAfterUnlock = HomeSkillNetwork.points(BoryaProgress.points()) - 1;
                    require(HomeSkillNetwork.buy(BoryaSkills.BUILD_UNLOCK), "could not buy the building unlock");
                    next(Stage.AWARD_BUILDING_POINTS);
                }
            }
            case AWARD_BUILDING_POINTS -> {
                if (SkillOverview.locked(BuildingProgress.BRANCH)) return;
                require(!HomeSkillNetwork.buy(BoryaSkills.BUILD_I), "Building I accepts Borya points");
                game.getSingleplayerServer().execute(() -> {
                    require(BuildingProgress.completedProject(), "first project gave no building point");
                    require(BuildingProgress.completedProject(), "second project gave no building point");
                    require(!BuildingProgress.completedProject(), "building points exceed the upgrade count");
                });
                next(Stage.BUY_BUILDING_I);
            }
            case BUY_BUILDING_I -> {
                if (HomeSkillNetwork.buildingPoints() != 2 || !hoverBuilding(game)) return;
                require(!HomeSkillNetwork.buy(BoryaSkills.BUILD_II), "Building II bypasses Building I");
                require(!skills.mouseClicked(0, 0, 0) && game.screen == skills, "empty click used the previous Building hover");
                var display = game.getWindow();
                double x = game.mouseHandler.xpos() * display.getGuiScaledWidth() / display.getScreenWidth();
                double y = game.mouseHandler.ypos() * display.getGuiScaledHeight() / display.getScreenHeight();
                require(skills.mouseClicked(x, y, 0), "Building click ignored");
                require(game.screen instanceof BranchScreen && field(game.screen, "branch").get(game.screen) == Branches.BUILDING,
                    "the Building icon did not open its skill branch");
                require(HomeSkillNetwork.buy(BoryaSkills.BUILD_I), "could not buy Building I");
                next(Stage.BUY_BUILDING_II);
            }
            case BUY_BUILDING_II -> {
                if (!HomeSkillNetwork.learned(BoryaSkills.BUILD_I)) return;
                require(HomeSkillNetwork.buildingPoints() == 1, "Building I did not spend one building point");
                require(HomeSkillNetwork.buy(BoryaSkills.BUILD_II), "could not buy Building II");
                next(Stage.CLOSE_BUILDING);
            }
            case CLOSE_BUILDING -> {
                if (elapsed < 1900 || !HomeSkillNetwork.learned(BoryaSkills.BUILD_II)) return;
                require(HomeSkillNetwork.buildingPoints() == 0, "Building II did not spend one building point");
                require(HomeSkillNetwork.points(BoryaProgress.points()) == boryaPointsAfterUnlock,
                    "a building upgrade spent Borya points");
                checkSkillScreenshot(game);
                game.screen.onClose();
                require(game.screen == skills, "Building should return to the main skills screen");
                System.out.println("CI_FORGE_BUILDING_BRANCH_OK");
                game.setScreen(null);
                downBorya(game);
                next(Stage.AIM);
            }
            case AIM -> {
                BoryaEntity borya = clientBorya(game);
                if (borya == null || !borya.perished()) return;
                Vec3 toward = borya.getBoundingBox().getCenter().subtract(game.player.getEyePosition());
                game.player.setXRot((float) -Math.toDegrees(Math.atan2(toward.y, toward.horizontalDistance())));
                game.player.setYRot((float) Math.toDegrees(Math.atan2(toward.z, toward.x)) - 90);
                if (game.hitResult instanceof EntityHitResult hit && hit.getEntity() == borya) {
                    KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
                    next(Stage.RIGHT_CLICK);
                }
            }
            case RIGHT_CLICK -> {
                if (!revived(game, 18.0F)) return;
                System.out.println("CI_FORGE_REVIVE_RIGHT_CLICK_OK");
                downBorya(game);
                next(Stage.SECOND_FALL);
            }
            case SECOND_FALL -> {
                BoryaEntity borya = clientBorya(game);
                if (borya != null && borya.perished()) {
                    KeyMapping.click(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R));
                    next(Stage.OPEN_WHEEL);
                }
            }
            case OPEN_WHEEL -> {
                if (game.screen instanceof WheelScreen) next(Stage.CHOOSE_REVIVE);
            }
            case CHOOSE_REVIVE -> {
                if (elapsed < 700) return;
                require(game.screen instanceof WheelScreen, "R menu closed before selecting Revive");
                WheelScreen wheel = (WheelScreen) game.screen;
                List<?> buttons = (List<?>) field(wheel, "button").get(wheel);
                for (Object button : buttons) {
                    WheelShow.Answer answer = (WheelShow.Answer) field(button, "answer").get(button);
                    if (!answer.id().equals("оживить")) continue;
                    require(answer.may(), "Revive action is disabled: " + answer);
                    wheel.mouseClicked(field(button, "placeX").getFloat(button), field(button, "placeY").getFloat(button), 0);
                    next(Stage.WHEEL_REVIVAL);
                    return;
                }
                throw new IllegalStateException("Revive action is missing from the wheel");
            }
            case WHEEL_REVIVAL -> {
                if (!revived(game, 16.0F)) return;
                System.out.println("CI_FORGE_REVIVE_R_WHEEL_OK");
                game.setScreen(null);
                next(Stage.OPEN_WINDOW);
            }
            case OPEN_WINDOW -> {
                if (game.getOverlay() != null || elapsed < 1000 || !Language.code().equals(game.options.languageCode)) return;
                Platform.get().sendToServer(new BoryaWindowOpen());
                next(Stage.WINDOW);
            }
            case WINDOW -> {
                if (!(game.screen instanceof BoryaWindowScreen screen) || !screen.fullyRendered()) return;
                capture(game, "window");
                game.player.closeContainer();
                skills = new SkillsScreen();
                game.setScreen(skills);
                next(Stage.TREE);
            }
            case TREE -> {
                require(game.screen == skills, "skill tree closed");
                SkillHub hub = (SkillHub) field(skills, "hub").get(skills);
                if (!hub.appeared.gettingUp(net.minecraft.Util.getMillis())) return;
                capture(game, "tree");
                skills.openBranch(Branches.BORYA);
                next(Stage.BRANCH);
            }
            case BRANCH -> {
                if (elapsed < 1900) return;
                require(game.screen instanceof BranchScreen, "missing Borya branch");
                capture(game, "branch");
                game.setScreen(null);
                if ("en_us".equals(Language.code())) {
                    game.options.languageCode = "ru_ru";
                    game.getLanguageManager().setSelected("ru_ru");
                    game.reloadResourcePacks();
                    next(Stage.OPEN_WINDOW);
                    return;
                }
                require("ru_ru".equals(Language.code()), "missing Russian screenshots");
                next(Stage.DONE);
                game.stop();
            }
            case DONE -> {}
        }
    }

    private static boolean press(Screen screen, String translation) {
        for (var widget : screen.children()) {
            if (widget instanceof AbstractButton button && button.active && button.getMessage().getString().equals(I18n.get(translation))) {
                button.onPress();
                return true;
            }
        }
        return false;
    }

    private static void prepareWorld(Minecraft game) {
        checkTrackingReset();
        UUID playerId = game.player.getUUID();
        var server = game.getSingleplayerServer();
        server.execute(() -> {
            try {
                ServerPlayer player = server.getPlayerList().getPlayer(playerId);
                ServerLevel level = player.serverLevel();
                require(net.donila.friend.entity.SharedAccess.setManager(server, playerId)
                    || net.donila.friend.entity.SharedAccess.skills(server, playerId), "shared fixture requires a manager");
                checkTorchTransfer(player, level);
                checkRainGoal(player);
                BlockPos origin = player.blockPosition().atY(Math.min(player.blockPosition().getY() + 16, level.getMaxBuildHeight() - 6));
                for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-4, 0, -4), origin.offset(4, 0, 4))) {
                    level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                }
                player.connection.teleport(origin.getX() + 0.5D, origin.getY() + 1, origin.getZ() + 0.5D, 0, 30);
                player.getFoodData().setFoodLevel(6);
                player.setHealth(20.0F);
                FightProgress.addExperience(FightProgress.needExperience() / 2);
                MineProgress.addExperience(MineProgress.needExperience() / 2);
                BoryaEntity borya = ModEntities.BORYA.create(level);
                borya.setNoAi(true);
                borya.moveTo(origin.getX() + 0.5D, origin.getY() + 1, origin.getZ() + 2.5D, 180, 0);
                require(level.addFreshEntity(borya), "could not spawn Borya");
                WorldSkills progression = WorldSkills.get();
                field(progression, "livedThrough").setLong(progression, 18000L);
                field(progression, "clockWas").setLong(progression, level.getDayTime());
                fixture = borya;
            } catch (Exception failure) {
                fixtureFailure = new IllegalStateException("could not prepare the client acceptance world", failure);
            }
        });
    }

    private static void checkTrackingReset() {
        PointerHud.reset();
        PointerHud.accept(new TrackPayload(TrackPayload.SEARCH_ON), Minecraft.getInstance().level);
        require(PointerHud.searching() && !PointerHud.passiveOn(), "active search must not enable the passive subscription");
        PointerHud.accept(new TrackPayload(TrackPayload.PASSIVE), Minecraft.getInstance().level);
        PointerHud.accept(new TrackPayload(TrackPayload.SEARCH_OFF), Minecraft.getInstance().level);
        require(PointerHud.passiveOn(), "ending active search must keep a separately enabled passive subscription");
        PointerHud.reset();
        require(!PointerHud.passiveOn() && !PointerHud.searching(), "tracking state survives logout");
        System.out.println("CI_FORGE_TRACKING_RESET_OK");
    }

    private static void checkTorchTransfer(ServerPlayer player, ServerLevel level) {
        BoryaEntity miner = ModEntities.BORYA.create(level);
        require(miner != null, "could not create the torch transfer fixture");
        miner.moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
        for (int slot = 0; slot < BoryaSkills.bagSlots(); slot++) {
            miner.bag().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        require(!miner.hasBagOverflow(), "fixture must only fill unlocked bag slots");
        var inventory = player.getInventory();
        ItemStack original = inventory.getItem(0);
        try {
            inventory.setItem(0, new ItemStack(Items.TORCH, 16));
            miner.ownMine().requestTorches(miner, player, OwnMine.Goal.ALL);
            miner.ownMine().answerTorchRequest(miner, player, true);
            require(inventory.getItem(0).getCount() == 16 && OwnMine.carriedTorchCount(miner) == 0,
                "a full bag must leave all torches with the player");

            // Donations top up to 16. Test the request and the physical slot limit separately.
            miner.bag().setItem(0, new ItemStack(Items.TORCH, 12));
            miner.ownMine().requestTorches(miner, player, OwnMine.Goal.ALL);
            miner.ownMine().answerTorchRequest(miner, player, true);
            require(inventory.getItem(0).getCount() == 12 && OwnMine.carriedTorchCount(miner) == 16,
                "a request must only take the four missing torches");

            inventory.setItem(0, new ItemStack(Items.TORCH, 16));
            miner.bag().setItem(0, new ItemStack(Items.TORCH, 60));
            miner.ownMine().requestTorches(miner, player, OwnMine.Goal.ALL);
            miner.ownMine().answerTorchRequest(miner, player, true);
            require(inventory.getItem(0).getCount() == 16 && OwnMine.carriedTorchCount(miner) == 60,
                "a stocked miner must leave donations alone");
            net.donila.friend.task.TorchTransferAcceptance.offerStack(miner, player);
            require(inventory.getItem(0).getCount() == 12 && OwnMine.carriedTorchCount(miner) == 64,
                "a nearly full bag must transfer only the four torches that fit");
        } finally {
            inventory.setItem(0, original);
        }
        System.out.println("CI_FORGE_TORCH_TRANSFER_OK");
    }

    private static void checkRainGoal(ServerPlayer player) {
        OwnMine original = new OwnMine();
        long now = player.serverLevel().getGameTime();
        original.afterRain(player.getUUID(), now, OwnMine.Goal.DIAMOND);
        CompoundTag stored = new CompoundTag();
        original.save(stored);

        OwnMine restored = new OwnMine();
        restored.load(stored, now);
        CompoundTag resaved = new CompoundTag();
        restored.save(resaved);
        require(restored.waitRain() && resaved.getCompound("СвояШахта").getString("rainGoal").equals(OwnMine.Goal.DIAMOND.savedName),
            "diamond expedition must keep its goal after reloading the rain wait");

        stored.getCompound("СвояШахта").remove("rainGoal");
        restored.load(stored, now);
        resaved = new CompoundTag();
        restored.save(resaved);
        require(restored.waitRain() && resaved.getCompound("СвояШахта").getString("rainGoal").equals(OwnMine.Goal.ALL.savedName),
            "legacy rain waits must keep the original mixed-ore default");
        BoryaEntity miner = ModEntities.BORYA.create(player.serverLevel());
        var trip = miner.ownMine().began2(java.util.UUID.randomUUID(), now, 8, false);
        var answers = net.donila.friend.wheel.Wheel.answer(player, miner, null);
        require(answers.stream().anyMatch(a -> "mine_status".equals(a.id()) && !a.may()),
            "guest should see expedition status");
        require(answers.stream().noneMatch(a -> "иди".equals(a.id()) || "шахта_хватит".equals(a.id())),
            "guest could interrupt another player's trip");
        require(!trip.behindMe && trip.throwName.isEmpty(), "guest changed the trip");
        System.out.println("CI_FORGE_RAIN_GOAL_OK");
    }

    private static void downBorya(Minecraft game) {
        game.getSingleplayerServer().execute(() -> fixture.die(fixture.damageSources().generic()));
    }

    private static BoryaEntity clientBorya(Minecraft game) {
        if (fixture == null || game.level == null) return null;
        return game.level.getEntity(fixture.getId()) instanceof BoryaEntity borya ? borya : null;
    }

    private static boolean revived(Minecraft game, float playerHealth) {
        BoryaEntity borya = clientBorya(game);
        return borya != null && !borya.perished() && borya.getHealth() == 4.0F && game.player.getHealth() == playerHealth;
    }

    private static boolean hoverBuilding(Minecraft game) throws Exception {
        SkillHub hub = (SkillHub) field(skills, "hub").get(skills);
        if (Boolean.TRUE.equals(hub.above.get(BuildingProgress.BRANCH))) return true;
        var layout = SkillHub.arrangement(field(skills, "W").getInt(skills), field(skills, "H").getInt(skills));
        for (var place : layout.place2()) {
            if (!BuildingProgress.BRANCH.equals(place.branch().id())) continue;
            var display = game.getWindow();
            int scale = field(skills, "s").getInt(skills);
            double x = place.x() * scale * display.getScreenWidth() / (double) display.getWidth();
            double y = place.y() * scale * display.getScreenHeight() / (double) display.getHeight();
            // Xvfb does not always focus the window. Set the coordinates that the screen reads.
            field(game.mouseHandler, "xpos").setDouble(game.mouseHandler, x);
            field(game.mouseHandler, "ypos").setDouble(game.mouseHandler, y);
            return false;
        }
        throw new IllegalStateException("Building is missing from the main skills screen");
    }

    private static void capture(Minecraft game, String name) throws Exception {
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(OUTPUT.resolve(Language.code() + "-" + name + ".png"));
            System.out.println("CI_FORGE_UI " + Language.code() + " " + name + " " + image.getWidth() + "x" + image.getHeight());
        }
    }

    private static void checkSkillScreenshot(Minecraft game) throws Exception {
        String name = window == 3 ? "BuildingScreen" : game.screen.getClass().getSimpleName();
        Files.createDirectories(OUTPUT);
        try (NativeImage image = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            image.writeToFile(OUTPUT.resolve(name + ".png"));
            int matching;
            if (game.screen instanceof BranchScreen) {
                matching = countFrameRed(image);
            } else {
                float k = field(game.screen, "k").getFloat(game.screen);
                float x = field(game.screen, "x0").getFloat(game.screen);
                float y = field(game.screen, "y0").getFloat(game.screen);
                double scale = game.getWindow().getGuiScale();
                int barX = window == 0 ? 94 : 97;
                int barY = window == 0 ? 40 : 43;
                matching = countPixels(image, (int) ((x + (barX + 4) * k) * scale),
                        (int) ((y + barY * k) * scale), (int) ((x + (barX + 60) * k) * scale),
                        (int) ((y + (barY + 5) * k) * scale), false);
            }
            require(matching > 30, name + " foreground pixels were missing, count=" + matching);
            System.out.println("CI_FORGE_SKILL_VISIBLE " + name + " pixels=" + matching);
        }
    }

    private static int countFrameRed(NativeImage image) {
        int matches = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getPixelRGBA(x, y);
                int red = pixel & 255;
                int green = (pixel >>> 8) & 255;
                int blue = (pixel >>> 16) & 255;
                if (red > 150 && green < 100 && blue < 100 && red > green + 70 && red > blue + 70) {
                    matches++;
                }
            }
        }
        return matches;
    }

    private static int countPixels(NativeImage image, int x0, int y0, int x1, int y1, boolean gold) {
        int matches = 0;
        for (int y = Math.max(0, y0); y < Math.min(y1, image.getHeight()); y++) {
            for (int x = Math.max(0, x0); x < Math.min(x1, image.getWidth()); x++) {
                int pixel = image.getPixelRGBA(x, y);
                int red = pixel & 255;
                int green = (pixel >>> 8) & 255;
                int blue = (pixel >>> 16) & 255;
                if (gold ? red == 201 && green == 162 && blue == 74 : green > 125 && green > red + 45 && green > blue + 45) {
                    matches++;
                }
            }
        }
        return matches;
    }

    private static Field field(Object target, String name) throws ReflectiveOperationException {
        Class<?> type = target instanceof WorldSkills ? WorldSkills.class.getSuperclass() : target.getClass();
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void next(Stage next) {
        stage = next;
        enteredAt = System.nanoTime();
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalStateException(message);
    }
}
