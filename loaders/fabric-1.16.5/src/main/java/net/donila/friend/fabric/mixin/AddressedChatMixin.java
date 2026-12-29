package net.donila.friend.fabric.mixin;

import net.donila.friend.talk.BoryaChat;
import net.minecraft.network.packet.c2s.play.ChatMessageC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
abstract class AddressedChatMixin {
    @Shadow public ServerPlayerEntity player;

    @Inject(method = "onGameMessage", at = @At("TAIL"))
    private void mcfriend$addressedChat(ChatMessageC2SPacket packet, CallbackInfo info) {
        BoryaChat.onMessage(player, packet.getChatMessage());
    }
}
