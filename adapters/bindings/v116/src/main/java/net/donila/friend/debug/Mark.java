package net.donila.friend.debug;

import java.util.List;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.task.Threat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
public final class Mark extends FieldMark<ServerWorld, ServerPlayerEntity, MobEntity> {
    private Mark() {}

    public static void snapshot(MinecraftServer server, int number) {
        new Mark().collect(server, number);
    }

    Iterable<ServerPlayerEntity> players(MinecraftServer server) { return server.getPlayerManager().getPlayerList(); }
    Iterable<ServerWorld> worlds(MinecraftServer server) { return server.getWorlds(); }
    Iterable<?> companions(ServerWorld world) { return world.getEntitiesByType(ModEntities.BORYA, b -> true); }

    void player(int number, ServerPlayerEntity player) {
        ServerWorld world3 = player.getServerWorld();
        lines(number, String.format(Locale.ROOT, "ты: %s, %s, здоровье %.1f, режим %s; день %d, время %d, %s",
            place3(player), dimension(world3), player.getHealth(), player.interactionManager.getGameMode().getName(),
            world3.getTimeOfDay() / 24000L, world3.getTimeOfDay() % 24000L,
            world3.isThundering() ? "гроза" : world3.isRaining() ? "дождь" : "ясно"));
    }

    long tick(ServerWorld world) { return world.getTime(); }
    Object dimension(ServerWorld world) { return world.getRegistryKey().getValue(); }
    String attacker(BoryaEntity borya) { return name(borya.getAttacker()); }
    int slots(BoryaEntity borya) { return borya.bag().size(); }

    String item(BoryaEntity borya, int index) {
        ItemStack stack = borya.bag().getStack(index);
        return stack.isEmpty() ? null : stack.getName().getString() + " " + stack.getCount();
    }

    List<HomeGuess.Score> survey(ServerWorld world, BoryaEntity borya) {
        net.minecraft.entity.player.PlayerEntity nearest = world.getClosestPlayer(borya, 512.0);
        ServerPlayerEntity you = nearest instanceof ServerPlayerEntity ? (ServerPlayerEntity)nearest : null;
        return HomeGuess.rate(world, you != null ? you.getBlockPos() : borya.getBlockPos(), 48, you);
    }

    void details(int number, ServerWorld world, BoryaEntity borya) {
        lines(number, "Боря: " + borya.grove().forMark(world, borya));
    }

    List<MobEntity> enemies(ServerWorld world, BoryaEntity borya) {
        return world.getEntitiesByClass(MobEntity.class, borya.getBoundingBox().expand(AROUND),
            m -> m.isAlive() && m != borya && Threat.threat(m));
    }

    String enemy(MobEntity angry, BoryaEntity borya) {
        return String.format(Locale.ROOT, "злой: %s%s в %.1f бл от Бори, %s, идёт на: %s",
            name(angry), angry.isBaby() ? " (мелкий)" : "", angry.distanceTo(borya), place3(angry), name(Threat.onPrepWhomGen(angry)));
    }

    private static String place3(Entity e) { return place(e.getX(), e.getY(), e.getZ()); }

    private static String name(LivingEntity who2) {
        return who2 == null ? "никто" : who2.getName().getString();
    }
}
