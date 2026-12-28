/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;
import net.minecraft.text.TranslatableText;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;

public final class NightSkip extends BedSchedule {
    private NightSkip() {
    }

    public static boolean may(ServerWorld world3) {
        List<net.minecraft.entity.Entity> BORYA = world3.getEntitiesByType(net.donila.friend.entity.ModEntities.BORYA, net.minecraft.entity.Entity::isAlive);
        return may(BORYA.stream().map(BoryaEntity.class::cast).collect(java.util.stream.Collectors.toList()), world3.getTime(), key -> {
            MutableText text = new TranslatableText(key);
            for (ServerPlayerEntity player : world3.getPlayers()) {
                if (player.isSleeping()) player.sendMessage(text, true);
            }
        });
    }
}
