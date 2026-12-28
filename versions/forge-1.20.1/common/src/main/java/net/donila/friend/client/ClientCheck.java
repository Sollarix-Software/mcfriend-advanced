package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.function.Function;
import net.donila.friend.platform.Platform;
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
    private static final ClientScenario scenario = new ClientScenario();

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
                            open(game, Screen.hasControlDown() && Screen.hasShiftDown());
                        }
                    });
                }
            });
        }
    }

    private static void tick(Minecraft game) {
        IntegratedServer go2 = game.getSingleplayerServer();
        scenario.tick(go2 != null && Check.trash(go2), go2 == null && game.screen instanceof TitleScreen,
            () -> deleteWorldLeave(game), key::consumeClick, game.player != null && game.screen == null,
            Screen.hasShiftDown(), far -> setDown2(game, far));
    }

    private static void setDown2(Minecraft game, boolean far2) {
        IntegratedServer server = game.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> Check.key(server, far2));
        }
    }

    private static void opensDeparture(Minecraft game, String name) {
        LevelSettings settings = new LevelSettings(
            ClientScenario.DEPARTURE, GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT
        );
        Function<RegistryAccess, WorldDimensions> dimensions = WorldPresets::createNormalWorldDimensions;
        // В 1.20.1 у createFreshLevel четыре аргумента: экрана возврата в сигнатуре нет,
        // мир создаётся и сразу грузится по переданным настройкам.
        game.createWorldOpenFlows()
            .createFreshLevel(name, settings, new WorldOptions(ClientScenario.SEED, true, false), dimensions);
    }

    private static boolean deleteWorldLeave(Minecraft game) {
        return scenario.delete(game.getLevelSource().getBaseDir(), (name, target) -> {
            try (LevelStorageAccess access = game.getLevelSource().createAccess(name)) {
                return DepartureWorld.deleteIfOwned(Platform.get().isDevelopment(), target, access::deleteLevel);
            }
        });
    }

    private static void open(Minecraft game, boolean departure) {
        scenario.open(departure, game.getLevelSource().getBaseDir(), name -> opensDeparture(game, name),
            () -> game.getLevelSource().levelExists(ClientScenario.WORLD),
            () -> game.createWorldOpenFlows().loadLevel(new TitleScreen(), ClientScenario.WORLD), () -> createCheckWorld(game));
    }

    private static void createCheckWorld(Minecraft game) {
        LevelSettings settings = new LevelSettings(ClientScenario.WORLD, GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        Function<RegistryAccess, WorldDimensions> dimensions = WorldPresets::createNormalWorldDimensions;
        game.createWorldOpenFlows().createFreshLevel(ClientScenario.WORLD, settings, new WorldOptions(ClientScenario.SEED, true, false), dimensions);
    }
}
