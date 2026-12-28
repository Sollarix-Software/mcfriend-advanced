package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;

public final class AsksHimself extends MineInvitation<Player> {
    @Override boolean serverPlayer(Player player) { return player instanceof ServerPlayer; }
    @Override int roll(BoryaEntity who) { return 1 + who.getRandom().nextInt(6); }
    @Override boolean coin(BoryaEntity who) { return who.getRandom().nextBoolean(); }
    @Override long timeOfDay(BoryaEntity who) {
        ServerLevel world3 = MinePort.server(who);
        return world3.getDayTime();
    }
    @Override void send(Player you, String key) {
        ServerPlayer player = (ServerPlayer)you;
        player.displayClientMessage(Component.translatable(key, new Object[]{Component.keybind("key.mcfriend.wheel")}).withStyle(ChatFormatting.GREEN), false);
    }
    @Override boolean companionNearby(BoryaEntity who) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 32.0,
            who2 -> EntitySelector.NO_SPECTATORS.test(who2) && who2.isAlive()) != null;
    }
    @Override boolean onSurface(BoryaEntity who) {
        Player you = youNearby(who);
        return you != null && !Where.underGround(MinePort.server(who), ErrandWorld.block(who))
            && !Where.underGround(MinePort.server(who), ErrandWorld.block(you));
    }

    static long day(ServerLevel world3) {
        return world3.getDayTime() / 24000L;
    }

    private static Player youNearby(BoryaEntity who) {
        Player you = who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, who2 -> EntitySelector.NO_SPECTATORS.test(who2) && who2.isAlive());
        return you != null && !you.isSleeping() ? you : null;
    }
}
