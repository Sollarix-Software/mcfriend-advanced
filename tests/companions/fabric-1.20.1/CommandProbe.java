package net.donila.friend.skills;

import com.mojang.brigadier.CommandDispatcher;
import net.donila.friend.platform.Events;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.flag.FeatureFlags;

final class CommandProbe {
    static CommandDispatcher<CommandSourceStack> register(Events.CommandHandler handler) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        handler.register(dispatcher, CommandBuildContext.simple(registries, FeatureFlags.DEFAULT_FLAGS),
            Commands.CommandSelection.DEDICATED);
        return dispatcher;
    }
}
