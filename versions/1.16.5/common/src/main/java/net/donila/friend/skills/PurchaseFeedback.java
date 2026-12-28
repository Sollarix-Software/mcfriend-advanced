package net.donila.friend.skills;

import net.minecraft.text.TranslatableText;
import net.minecraft.server.network.ServerPlayerEntity;

public final class PurchaseFeedback {
    private PurchaseFeedback() {}

    public static void rejected(ServerPlayerEntity player, String branch, String id) {
        String reason = PurchaseDenial.reason(player.isAlive() && !player.isSpectator(), branch, id);
        player.sendMessage(new TranslatableText(reason), false);
    }
}
