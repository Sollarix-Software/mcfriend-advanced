package net.donila.friend.home;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTypeTest;

public final class NightSkip extends BedSchedule {
    private NightSkip() {
    }

    public static boolean may(ServerLevel world3) {
        List<? extends BoryaEntity> BORYA = world3.getEntities(EntityTypeTest.forClass(BoryaEntity.class), LivingEntity::isAlive);
        return may(BORYA, world3.getGameTime(), key -> {
            Component text = Component.translatable(key);
            for (ServerPlayer player : world3.players()) {
                if (player.isSleeping()) player.displayClientMessage(text, true);
            }
        });
    }
}
