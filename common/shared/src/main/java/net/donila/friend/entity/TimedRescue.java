package net.donila.friend.entity;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.module.recovery.RecoveryModule;
import net.donila.friend.talk.PlayerLanguage;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Timed rescue on versions with the recovery module. Legacy worlds use immediate recovery. */
final class TimedRescue {
    private static final int REVIVAL_TICKS = 30;
    private static final String[] REVIVAL_LINES = new String[]{
        "Ох… спасибо… я думал, всё… Есть хочется ужасно.",
        "Уф… живой… Спасибо, что поднял. Я еле стою.",
        "Голова кружится… Спасибо. Не найдётся чего-нибудь поесть?",
        "Ай… ну и досталось мне. Спасибо, друг."
    };

    private TimedRescue() {}

    static String unavailable(BoryaEntity who, Player player) {
        String blocked = RecoveryModule.revivalBlock(player);
        if (!blocked.isEmpty()) return blocked;
        if (player.distanceTo(who) > 4.5) return PlayerLanguage.tr(player, "Подойди ближе к Боре");
        if (!player.getAbilities().instabuild && player.getHealth() <= 2.0F) return PlayerLanguage.tr(player, "Слишком мало здоровья, чтобы поднять Борю");
        return "";
    }

    static boolean begin(BoryaEntity who, Player player, int tick) {
        if (!CompanionRecovery.beginTimed(who.allowsControl(player), who.perished(), tick)) return false;
        String reason = who.revivalUnavailable(player);
        if (!reason.isEmpty()) {
            player.displayClientMessage(Component.literal(reason), true);
            return false;
        }
        who.rescueProgress(player.getUUID(), 0);
        if (who.level() instanceof ServerLevel world) {
            world.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 0.7F);
        }
        return true;
    }

    static void tick(BoryaEntity who, UUID id, int tick) {
        if (tick < 0 || !who.perished() || !(who.level() instanceof ServerLevel world)) {
            who.rescueProgress(null, -1);
            return;
        }
        Player player = id == null ? null : world.getPlayerByUUID(id);
        if (player == null || !CompanionRecovery.continuing(player.isAlive(), player.distanceTo(who),
                () -> !RecoveryModule.revivalBlock(player).isEmpty())) {
            who.rescueProgress(null, -1);
            return;
        }
        Vec3 from = player.position().add(0.0, 1.1, 0.0);
        Vec3 to = who.position().add(0.0, 0.45, 0.0);
        DustParticleOptions red = who.rescueDust();
        double progress = (double)tick / REVIVAL_TICKS;
        for (int s = 0; s < 3; s++) {
            double t = Math.max(0.0, Math.min(1.0, progress - s * 0.08));
            double x = Mth.lerp(t, from.x, to.x) + (who.getRandom().nextDouble() - 0.5) * 0.18;
            double y = Mth.lerp(t, from.y, to.y) + Math.sin(t * Math.PI) * 0.55 + (who.getRandom().nextDouble() - 0.5) * 0.12;
            double z = Mth.lerp(t, from.z, to.z) + (who.getRandom().nextDouble() - 0.5) * 0.18;
            world.sendParticles(red, x, y, z, 2, 0.03, 0.03, 0.03, 0.0);
        }
        if (tick % 6 == 0) {
            double x = Mth.lerp(progress, from.x, to.x);
            double y = Mth.lerp(progress, from.y, to.y) + Math.sin(progress * Math.PI) * 0.55;
            double z = Mth.lerp(progress, from.z, to.z);
            world.sendParticles(ParticleTypes.HEART, x, y, z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        if (tick + 1 < REVIVAL_TICKS) {
            who.rescueProgress(id, tick + 1);
            return;
        }
        who.rescueProgress(null, -1);
        if (!player.getAbilities().instabuild && !player.isInvulnerable()) {
            float health = CompanionRecovery.rescueCost(player.getHealth());
            who.rescueDamage(world, player);
            player.setHealth(health);
        }
        CompanionRecovery.revive(who);
        who.relations().rescued(id);
        LivingSocial.record(who, id, "rescue", "");
        world.sendParticles(red, who.getX(), who.getY() + 0.8, who.getZ(), 28, 0.4, 0.5, 0.4, 0.02);
        world.sendParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.2, who.getZ(), 6, 0.35, 0.3, 0.35, 0.02);
        world.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        // Fallen.end only releases speech on the next tick.
        who.bubble().sleep(false);
        who.bubble().say2(REVIVAL_LINES[who.getRandom().nextInt(REVIVAL_LINES.length)]);
        McFriend.LOGGER.info("Боря: ожил от игрока {} (4 HP, сытость 2.0)", player.getName().getString());
    }
}
