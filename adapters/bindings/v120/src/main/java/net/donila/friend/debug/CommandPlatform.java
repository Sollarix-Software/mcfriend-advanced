package net.donila.friend.debug;

import static net.donila.friend.debug.CompanionCommands.FOR_KIDS;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

final class CommandPlatform {
    private CommandPlatform() {}

    static LiteralArgumentBuilder<CommandSourceStack> root() {
        return Commands.literal("borya").requires(source -> FOR_KIDS || source.hasPermission(2) || BoryaCommand.canManageAi(source));
    }

    static float height(EntityType<?> type) { return type.getDimensions().height; }

    static void prepareHelmet(ItemStack helmet) {
        helmet.getOrCreateTag().putBoolean("Unbreakable", false);
    }
}
