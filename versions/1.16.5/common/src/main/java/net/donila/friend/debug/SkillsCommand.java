package net.donila.friend.debug;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.IntSupplier;
import net.donila.friend.entity.Companions;
import net.donila.friend.platform.Platform;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.HomeSkillNetwork;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.LiteralText;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SkillsCommand extends SkillCommands<ServerCommandSource> {
    private SkillsCommand() {}

    public static void register() {
        Platform.get().events().registerCommands((dispatcher, registry, environment) ->
            dispatcher.register(new SkillsCommand().tree(CommandManager.literal("skills").requires(source -> source.hasPermissionLevel(2)))));
    }

    @Override ArgumentType<Integer> amountType(int min, int max) {
        return IntegerArgumentType.integer(min, max);
    }

    @Override int scoped(ServerCommandSource source, IntSupplier command) throws CommandSyntaxException {
        if (!Companions.personal(source.getWorld().getServer())) return command.getAsInt();
        ServerPlayerEntity player = source.getPlayer();
        try (WorldSkills.Scope scope = WorldSkills.activate(player)) {
            int result = command.getAsInt();
            HomeSkillNetwork.sendNow(player);
            return result;
        }
    }

    @Override String tr(ServerCommandSource source, String text) {
        return PlayerLanguage.tr(source.getEntity() instanceof ServerPlayerEntity ? (ServerPlayerEntity)source.getEntity() : null, text);
    }

    @Override void reply(ServerCommandSource source, String text) {
        source.sendFeedback(new LiteralText(text), false);
    }
}
