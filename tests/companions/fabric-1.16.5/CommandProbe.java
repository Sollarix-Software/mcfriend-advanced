package net.donila.friend.skills;

import com.mojang.brigadier.CommandDispatcher;
import net.donila.friend.platform.Events;
import net.minecraft.Bootstrap;
import net.minecraft.server.command.ServerCommandSource;

final class CommandProbe {
    static CommandDispatcher<ServerCommandSource> register(Events.CommandHandler handler) {
        Bootstrap.initialize();
        CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
        handler.register(dispatcher, true, true);
        return dispatcher;
    }
}
