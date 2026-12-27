package net.donila.friend.platform;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.feline.CatSoundVariants;
import net.minecraft.world.entity.player.Player;

public final class FabricPortPlayer {
    private FabricPortPlayer() {
    }

    public static SoundEvent catHurt() {
        return SoundEvents.CAT_SOUNDS.get(CatSoundVariants.SoundSet.CLASSIC)
            .adultSounds().hurtSound().map(Holder::value).orElse(null);
    }

    /** Skill notifications belong to the recipient, even when two companions overlap. */
    public static void notifySound(Player player, SoundEvent sound, SoundSource source, float volume, float pitch) {
        if (player instanceof ServerPlayer recipient) {
            recipient.connection.send(new ClientboundSoundPacket(Holder.direct(sound), source,
                player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
        } else if (player.level().isClientSide()) {
            player.playSound(sound, volume, pitch);
        }
    }

    public static void message(Player player, Component message, boolean overlay) {
        if (overlay) {
            player.sendOverlayMessage(message);
        } else {
            player.sendSystemMessage(message);
        }
    }
}
