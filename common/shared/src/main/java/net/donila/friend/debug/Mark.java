package net.donila.friend.debug;

import java.util.List;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.task.Threat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

public final class Mark extends FieldMark<ServerLevel, ServerPlayer, Mob> {
    private Mark() {}

    public static void snapshot(MinecraftServer server, int number) {
        new Mark().collect(server, number);
        WorldMark.saved(server, number);
    }

    Iterable<ServerPlayer> players(MinecraftServer server) { return server.getPlayerList().getPlayers(); }
    Iterable<ServerLevel> worlds(MinecraftServer server) { return server.getAllLevels(); }
    Iterable<?> companions(ServerLevel world) { return world.getEntities(ModEntities.BORYA, b -> true); }

    void player(int number, ServerPlayer player) {
        ServerLevel world3 = player.serverLevel();
        lines(number, String.format(Locale.ROOT, "ты: %s, %s, здоровье %.1f, режим %s; день %d, время %d, %s",
            place3(player), dimension(world3), player.getHealth(), player.gameMode.getGameModeForPlayer().getName(),
            world3.getDayTime() / 24000L, world3.getDayTime() % 24000L,
            world3.isThundering() ? "гроза" : world3.isRaining() ? "дождь" : "ясно"));
    }

    long tick(ServerLevel world) { return world.getGameTime(); }
    Object dimension(ServerLevel world) { return world.dimension().location(); }
    String attacker(BoryaEntity borya) { return name(borya.getLastHurtByMob()); }
    int slots(BoryaEntity borya) { return borya.bag().getContainerSize(); }

    String item(BoryaEntity borya, int index) {
        ItemStack stack = borya.bag().getItem(index);
        return stack.isEmpty() ? null : stack.getHoverName().getString() + " " + stack.getCount();
    }

    List<HomeGuess.Score> survey(ServerLevel world, BoryaEntity borya) {
        ServerPlayer you = world.getNearestPlayer(borya, 512.0) instanceof ServerPlayer player ? player : null;
        return HomeGuess.rate(world, you != null ? you.blockPosition() : borya.blockPosition(), 48, you);
    }

    void details(int number, ServerLevel world, BoryaEntity borya) {
        lines(number, "Боря: " + borya.grove().forMark(world, borya));
        lines(number, BetaLog.lines(world, borya));
    }

    List<Mob> enemies(ServerLevel world, BoryaEntity borya) {
        return world.getEntitiesOfClass(Mob.class, borya.getBoundingBox().inflate(AROUND),
            m -> m.isAlive() && m != borya && Threat.threat(m));
    }

    String enemy(Mob angry, BoryaEntity borya) {
        return String.format(Locale.ROOT, "злой: %s%s в %.1f бл от Бори, %s, идёт на: %s",
            name(angry), angry.isBaby() ? " (мелкий)" : "", angry.distanceTo(borya), place3(angry), name(Threat.onPrepWhomGen(angry)));
    }

    private static String place3(Entity e) { return place(e.getX(), e.getY(), e.getZ()); }

    private static String name(LivingEntity who2) {
        return who2 == null ? "никто" : who2.getName().getString();
    }
}
