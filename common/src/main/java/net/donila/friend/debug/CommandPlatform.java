package net.donila.friend.debug;

import static net.donila.friend.debug.CompanionCommands.FOR_KIDS;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Unbreakable;

final class CommandPlatform {
    private CommandPlatform() {}

    static LiteralArgumentBuilder<CommandSourceStack> root() {
        return Commands.literal("borya").requires(who2 -> FOR_KIDS || who2.hasPermission(2));
    }

    static float height(EntityType<?> type) { return type.getDimensions().height(); }

    static void prepareHelmet(ItemStack helmet) {
        helmet.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
    }
}
