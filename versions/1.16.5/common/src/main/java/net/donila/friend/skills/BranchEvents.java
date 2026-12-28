package net.donila.friend.skills;

import net.donila.friend.entity.BoryaEntity;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;

public final class BranchEvents extends BranchReactions {
    private BranchEvents() {}

    static boolean server(BoryaEntity who) { return who.getEntityWorld() instanceof ServerWorld; }
    static long time(BoryaEntity who) { return who.getEntityWorld().getTime(); }
    static java.util.List<? extends PlayerEntity> players(BoryaEntity who) { return ((ServerWorld)who.getEntityWorld()).getPlayers(); }
    static void particles(BoryaEntity who, int count, double side, double y, double speed) {
        ServerWorld world3 = (ServerWorld)who.getEntityWorld();
        world3.spawnParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), count, side, y, side, speed);
    }

    static void announce(PlayerEntity player, String key, String keyChat) {
        player.sendMessage((Text)new TranslatableText(key), true);
        player.playSound(SoundEvents.BLOCK_GLASS_STEP, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 0.8f, 1.0f);
        player.sendMessage(
            (Text)new TranslatableText(keyChat, new Object[]{new TranslatableText("key.mcfriend.skills")}).formatted(Formatting.GREEN),
            false
        );
    }
}
