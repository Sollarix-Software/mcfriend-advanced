package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import java.util.function.Function;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;

@ClientOnly
final class CheckWorldFlow {
    private CheckWorldFlow() {}

    static void create(Minecraft game, String name, LevelSettings settings, WorldOptions options, Function<RegistryAccess, WorldDimensions> dimensions) {
        game.createWorldOpenFlows().createFreshLevel(name, settings, options, dimensions, new TitleScreen());
    }

    static void open(Minecraft game, String name) {
        game.createWorldOpenFlows().openWorld(name, () -> game.setScreen(new TitleScreen()));
    }
}
