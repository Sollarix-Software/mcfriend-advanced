package net.donila.friend.skills;

import net.donila.friend.entity.BoryaEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class BranchEvents extends BranchReactions {
    private BranchEvents() {}

    static boolean server(BoryaEntity who) { return who.level() instanceof ServerLevel; }
    static long time(BoryaEntity who) { return who.level().getGameTime(); }
    static java.util.List<? extends Player> players(BoryaEntity who) { return ((ServerLevel)who.level()).players(); }
    static void particles(BoryaEntity who, int count, double side, double y, double speed) {
        ServerLevel world3 = (ServerLevel)who.level();
        world3.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), count, side, y, side, speed);
    }

    static void announce(Player player, String key, String keyChat) {
        player.displayClientMessage(Component.translatable(key), true);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(
            Component.translatable(keyChat, Component.keybind("key.mcfriend.skills")).withStyle(ChatFormatting.GREEN),
            false
        );
    }
}
