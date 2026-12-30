package net.donila.friend.task;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.donila.friend.wheel.Wheel;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.minecraft.server.world.ServerWorld;

public final class LeadHomeAcceptance {
    public static void check(ServerWorld world) {
        var player = world.getPlayers().get(0);
        var who = ModEntities.BORYA.create(world);
        if (!net.donila.friend.entity.SharedAccess.claim(who, player.getUuid()))
            throw new IllegalStateException("escort fixture requires task access");
        var task = new LeadHome();
        double x = player.getX(), y = player.getY(), z = player.getZ();
        who.setPosition(x + 15, y, z);
        who.home().setDown2(new HomeMemory.Home(x + 30, z, (int)y, (int)y + 3,
                new float[0], new float[0], HomeGuess.Tier.HOME, 1, true, 0, player.getUuid()));
        who.leadHome(player);
        var guest = new ServerPlayerEntity(world.getServer(), world,
                new GameProfile(UUID.randomUUID(), "Guest"), new ServerPlayerInteractionManager(world));
        guest.setPosition(who.getX(), y, z);
        if (Wheel.answer(guest, who, null).stream().anyMatch(a -> Wheel.GO.equals(a.id())
                || Wheel.HOME2.equals(a.id()) || Wheel.NOT_MOVE.equals(a.id()) || "хватит_вести".equals(a.id())))
            throw new IllegalStateException("guest can interrupt escort");
        if (!task.claims(who)) throw new IllegalStateException("escort unavailable");
        task.tick(who);
        if (!who.guidingHome() || !task.doing().contains("ждёт")) throw new IllegalStateException("left player behind");
        who.setPosition(x + 50, y, z);
        for (int tick = 0; tick < 199; tick++) task.tick(who);
        if (task.done(who)) throw new IllegalStateException("stopped too early");
        task.tick(who);
        if (!task.done(who)) throw new IllegalStateException("lost player timeout");
        task.end(who);
        who.setPosition(x, y, z);
        who.leadHome(player);
        who.home().setDown2(new HomeMemory.Home(x, z, (int)y, (int)y + 3,
                new float[0], new float[0], HomeGuess.Tier.HOME, 1, true, 0, player.getUuid()));
        task.tick(who);
        if (!task.done(who)) throw new IllegalStateException("failed to arrive");
        who.leadHome(player);
        who.home().setDown2(new HomeMemory.Home(x + 30, z, (int)y, (int)y + 3,
                new float[0], new float[0], HomeGuess.Tier.HOME, 1, true, 0, UUID.randomUUID()));
        task.tick(who);
        if (!task.done(who)) throw new IllegalStateException("followed a changed owner");
        System.out.println("CI_LEGACY_ESCORT_OK wait=15 timeout=200 arrival=true owner=true");
    }
}
