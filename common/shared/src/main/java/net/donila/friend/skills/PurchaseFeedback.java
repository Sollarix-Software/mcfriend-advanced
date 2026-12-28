package net.donila.friend.skills;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class PurchaseFeedback {
    private PurchaseFeedback() {}

    public static void rejected(ServerPlayer player, String branch, String id) {
        String reason = PurchaseDenial.reason(player.isAlive() && !player.isSpectator(), branch, id);
        player.sendSystemMessage(Component.translatable(reason));
    }
}
