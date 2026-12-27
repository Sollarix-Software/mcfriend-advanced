package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.io.IOException;
import java.util.function.Function;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Check;
import net.donila.friend.debug.DepartureWorld;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

@ClientOnly
public final class ClientCheck {
    private static KeyMapping key;
    private static int enteredTick = -1;
    private static final int GIVE_LOAD_THROUGH = 40;
    private static boolean deleteDeparture;
    private static int deleteAcrossPrep;

    private ClientCheck() {
    }

    public static void register() {
        if (Platform.get().isDevelopment()) {
            key = Platform.get().client().registerKeyBinding(new KeyMapping("key.mcfriend.check", Type.KEYSYM, 79, "category.mcfriend"));
            Platform.get().client().tickEnd(ClientCheck::tick);
            Platform.get().client().screenInit((game, SCREEN_N, width, height) -> {
                if (SCREEN_N instanceof TitleScreen) {
                    Platform.get().client().screenKeyPress(SCREEN_N, (eh, code, scan, mods) -> {
                        if (key.matches(code, scan) && game.screen == eh) {
                            if (Screen.hasControlDown() && Screen.hasShiftDown()) {
                                opensDeparture(game);
                            } else {
                                opens2(game);
                            }
                        }
                    });
                }
            });
        }
    }

    private static void tick(Minecraft game) {
        IntegratedServer go2 = game.getSingleplayerServer();
        if (go2 != null && Check.trash(go2)) {
            deleteDeparture = true;
        }

        if (deleteDeparture && go2 == null && game.screen instanceof TitleScreen && --deleteAcrossPrep <= 0) {
            deleteAcrossPrep = 20;
            deleteDeparture = !deleteWorldLeave(game);
        }

        while (key.consumeClick()) {
            if (game.screen == null && game.player != null) {
                setDown2(game, Screen.hasShiftDown());
            }
        }

        if (enteredTick >= 0 && game.player != null && game.screen == null && ++enteredTick >= 40) {
            enteredTick = -1;
            setDown2(game, false);
        }
    }

    private static void setDown2(Minecraft game, boolean far2) {
        IntegratedServer server = game.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> Check.key(server, far2));
        }
    }

    private static void opensDeparture(Minecraft game) {
        try {
            String name = DepartureWorld.create(game.getLevelSource().getBaseDir()).getFileName().toString();
            enteredTick = 0;
            LevelSettings settings = new LevelSettings(
                "Боря: проверка ухода", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT
            );
            Function<RegistryAccess, WorldDimensions> dimensions = WorldPresets::createNormalWorldDimensions;
            // В 1.20.1 у createFreshLevel четыре аргумента: экрана возврата в сигнатуре нет,
            // мир создаётся и сразу грузится по переданным настройкам.
            game.createWorldOpenFlows()
                .createFreshLevel(name, settings, new WorldOptions(20261031L, true, false), dimensions);
        } catch (IOException e) {
            McFriend.LOGGER.warn("Не удалось создать временный мир", e);
        }
    }

    private static boolean deleteWorldLeave(Minecraft game) {
        java.nio.file.Path folder = DepartureWorld.current();
        if (folder == null) return true;
        String name = folder.getFileName().toString();
        java.nio.file.Path target = game.getLevelSource().getBaseDir().resolve(name);
        if (!Platform.get().isDevelopment() || !DepartureWorld.owns(target)) {
            DepartureWorld.forget();
            return true;
        }
        try (LevelStorageAccess access = game.getLevelSource().createAccess(name)) {
            if (!DepartureWorld.deleteIfOwned(Platform.get().isDevelopment(), target, access::deleteLevel)) {
                DepartureWorld.forget();
            }
            return true;
        } catch (IOException | RuntimeException trouble) {
            McFriend.LOGGER.warn("Не удалось удалить временный мир {}", name, trouble);
            return false;
        }
    }

    private static void opens2(Minecraft game) {
        enteredTick = 0;
        if (game.getLevelSource().levelExists("Проверка")) {
            // В 1.20.1 нет openWorld(String, Runnable); существующий мир открывает loadLevel(Screen, String),
            // а первым аргументом идёт экран, на который вернёмся при сбое загрузки датапаков.
            game.createWorldOpenFlows().loadLevel(new TitleScreen(), "Проверка");
        } else {
            LevelSettings settings = new LevelSettings("Проверка", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            Function<RegistryAccess, WorldDimensions> dimensions = WorldPresets::createNormalWorldDimensions;
            game.createWorldOpenFlows().createFreshLevel("Проверка", settings, new WorldOptions(20261031L, true, false), dimensions);
        }
    }
}
