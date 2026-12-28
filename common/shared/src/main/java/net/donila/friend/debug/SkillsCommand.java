package net.donila.friend.debug;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.IntSupplier;
import net.donila.friend.entity.Companions;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.SkillSync;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class SkillsCommand extends SkillCommands<CommandSourceStack> {
    private SkillsCommand() {}

    public static void register() {
        Platform.get().events().registerCommands((dispatcher, registry, environment) ->
            dispatcher.register(new SkillsCommand().tree(Commands.literal("skills").requires(source -> source.hasPermission(2)))));
    }

    @Override ArgumentType<Integer> amountType(int min, int max) {
        return IntegerArgumentType.integer(min, max);
    }

    @Override int scoped(CommandSourceStack source, IntSupplier command) throws CommandSyntaxException {
        if (!Companions.personal(source.getServer())) return command.getAsInt();
        ServerPlayer player = source.getPlayerOrException();
        try (WorldSkills.Scope scope = WorldSkills.activate(player)) {
            int result = command.getAsInt();
            SkillSync.sendNow(player);
            return result;
        }
    }

    @Override String tr(CommandSourceStack source, String text) {
        return PlayerLanguage.tr(source.getPlayer(), text);
    }

    @Override void reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
