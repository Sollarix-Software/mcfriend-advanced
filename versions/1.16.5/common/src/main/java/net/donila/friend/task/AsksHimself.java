/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.minecraft.text.TranslatableText;

import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class AsksHimself extends MineInvitation<PlayerEntity> {
    @Override boolean serverPlayer(PlayerEntity player) { return player instanceof ServerPlayerEntity; }
    @Override int roll(BoryaEntity who) { return 1 + who.getEntityWorld().random.nextInt(6); }
    @Override boolean coin(BoryaEntity who) { return who.getEntityWorld().random.nextBoolean(); }
    @Override long timeOfDay(BoryaEntity who) {
        ServerWorld world3 = MinePort.server(who);
        return world3.getTimeOfDay();
    }
    @Override void send(PlayerEntity you, String key) {
        ServerPlayerEntity player = (ServerPlayerEntity)you;
        player.sendMessage((Text)new TranslatableText((String)key, (Object[])new Object[]{new TranslatableText((String)"key.mcfriend.wheel")}).formatted(Formatting.GREEN), false);
    }
    @Override boolean companionNearby(BoryaEntity who) {
        return who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 32.0,
            who2 -> EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive()) != null;
    }
    @Override boolean onSurface(BoryaEntity who) {
        PlayerEntity you = youNearby(who);
        return you != null && !Where.underGround(MinePort.server(who), ErrandWorld.block(who))
            && !Where.underGround(MinePort.server(who), ErrandWorld.block(you));
    }

    static long day(ServerWorld world3) {
        return world3.getTimeOfDay() / 24000L;
    }

    private static PlayerEntity youNearby(BoryaEntity who) {
        PlayerEntity you = who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, who2 -> EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive());
        return you != null && !you.isSleeping() ? you : null;
    }
}
