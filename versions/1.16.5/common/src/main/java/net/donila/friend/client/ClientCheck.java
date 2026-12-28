/*
 * Decompiled with CFR 0.152.
 * Порт 1.21.1 -> 1.16.5 (yarn): Fabric-ивенты заменены на SPI Platform.get().client();
 * создание мира: createIntegratedServerLoader/WorldPresets/DataConfiguration (1.21) ->
 * startIntegratedServer(String)/createWorld(String,LevelInfo,DynamicRegistryManager.Impl,GeneratorOptions)
 * + GeneratorOptions.getDefaultOptions(...).withHardcore(false, OptionalLong.of(ЗЕРНО)) (1.16.5).
 */
package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;

import java.util.OptionalLong;
import net.donila.friend.debug.Check;
import net.donila.friend.debug.DepartureWorld;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.resource.DataPackSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.registry.DynamicRegistryManager;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.world.level.storage.LevelStorage;

@ClientOnly
public final class ClientCheck {
    private static KeyBinding key;
    private static final ClientScenario scenario = new ClientScenario();

    private ClientCheck() {
    }

    public static void register() {
        if (!Platform.get().isDevelopment()) {
            return;
        }
        key = Platform.get().client().registerKeyBinding(new KeyBinding("key.mcfriend.check", InputUtil.Type.KEYSYM, 79, "category.mcfriend"));
        Platform.get().client().tickEnd(ClientCheck::tick);
        Platform.get().client().screenInit((game, SCREEN_N, width, height) -> {
            if (SCREEN_N instanceof TitleScreen) {
                Platform.get().client().screenKeyPress(SCREEN_N, (eh, code, scan, mods) -> {
                    if (key.matchesKey(code, scan) && game.currentScreen == eh) {
                        open(game, Screen.hasControlDown() && Screen.hasShiftDown());
                    }
                });
            }
        });
    }

    private static void tick(MinecraftClient game) {
        IntegratedServer go2 = game.getServer();
        scenario.tick(go2 != null && Check.trash(go2), go2 == null && game.currentScreen instanceof TitleScreen,
            () -> deleteWorldLeave(game), key::wasPressed, game.player != null && game.currentScreen == null,
            Screen.hasShiftDown(), far -> setDown2(game, far));
    }

    private static void setDown2(MinecraftClient game, boolean far2) {
        IntegratedServer server = game.getServer();
        if (server != null) {
            server.execute(() -> Check.key((MinecraftServer)server, far2));
        }
    }

    private static void opensDeparture(MinecraftClient game, String name) {
        LevelInfo settings = new LevelInfo(ClientScenario.DEPARTURE, GameMode.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), DataPackSettings.SAFE_MODE);
        ClientCheck.createWorld(game, name, settings);
    }

    private static boolean deleteWorldLeave(MinecraftClient game) {
        return scenario.delete(game.getLevelStorage().getSavesDirectory(), (name, target) -> {
            try (LevelStorage.Session access = game.getLevelStorage().createSession(name)) {
                return DepartureWorld.deleteIfOwned(Platform.get().isDevelopment(), target, access::deleteSessionLock);
            }
        });
    }

    private static void open(MinecraftClient game, boolean departure) {
        scenario.open(departure, game.getLevelStorage().getSavesDirectory(), name -> opensDeparture(game, name),
            () -> game.getLevelStorage().levelExists(ClientScenario.WORLD),
            () -> game.startIntegratedServer(ClientScenario.WORLD), () -> createCheckWorld(game));
    }

    private static void createCheckWorld(MinecraftClient game) {
        LevelInfo settings = new LevelInfo(ClientScenario.WORLD, GameMode.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), DataPackSettings.SAFE_MODE);
        ClientCheck.createWorld(game, ClientScenario.WORLD, settings);
    }

    /*
     * 1.16.5: демо-пресета WorldPresets.createDemoOptions нет; ближайший эквивалент —
     * дефолтные измерения с фиксированным зерном (structures=true, bonusChest=false, как в 1.21-вызове).
     * createWorld сам открывает TitleScreen при неудаче (колбэк 1.21 не нужен).
     */
    private static void createWorld(MinecraftClient game, String name, LevelInfo settings) {
        DynamicRegistryManager.Impl registries = new DynamicRegistryManager.Impl();
        GeneratorOptions dimensions = GeneratorOptions.getDefaultOptions(
                registries.get(Registry.DIMENSION_TYPE_KEY),
                registries.get(Registry.BIOME_KEY),
                registries.get(Registry.NOISE_SETTINGS_WORLDGEN))
            .withHardcore(false, OptionalLong.of(ClientScenario.SEED));
        game.createWorld(name, settings, registries, dimensions);
    }

}
