package net.donila.friend.task;

import java.util.UUID;
import java.util.function.BiFunction;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModules;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class KitchenOrder implements WheelOrder {
    public interface Kitchen {
        BlockPos target();
        boolean valid(ServerPlayer player, BoryaEntity who);
        boolean step(ServerPlayer player, BoryaEntity who);
    }

    private static BiFunction<ServerPlayer, BoryaEntity, Kitchen> factory;
    private Kitchen kitchen;
    private UUID owner;
    private int deadline;
    private int trip = -1;

    public static void register(BiFunction<ServerPlayer, BoryaEntity, Kitchen> provider) {
        factory = provider;
    }

    static KitchenOrder create() {
        return factory == null ? null : new KitchenOrder();
    }

    private static boolean enabled() {
        return factory != null && FriendModules.enabled("farmersdelight")
            && FriendModules.option("farmersdelight", true);
    }

    @Override
    public WheelShow.Answer action(ServerPlayer player, BoryaEntity who) {
        if (player.isSpectator() || !player.isAlive()) return null;
        if (kitchen != null) return player.getUUID().equals(owner)
            ? new WheelShow.Answer("kitchen_stop", "Отменить готовку", true, "", "Поручения…") : null;
        var home = who.home().home();
        if (!enabled() || home == null || !player.getUUID().equals(home.whose()) || who.distanceToSqr(player) > 64) return null;
        return new WheelShow.Answer("kitchen_stew", "Приготовить рагу", true, "", "Поручения…");
    }

    @Override
    public boolean choose(ServerPlayer player, BoryaEntity who, String id) {
        var action = action(player, who);
        if (action == null || !action.id().equals(id)) return false;
        if (kitchen != null) {
            end(who);
            player.displayClientMessage(Component.translatable("mcfriend.kitchen.stop"), true);
            return true;
        }
        kitchen = factory.apply(player, who);
        if (kitchen == null) {
            player.sendSystemMessage(Component.translatable("mcfriend.kitchen.need"));
            return false;
        }
        owner = player.getUUID();
        deadline = who.tickCount + 1200;
        return true;
    }

    @Override public UUID requester() { return owner; }
    @Override public String name() { return "готовит рагу"; }
    @Override public int rank() { return 11; }
    @Override public boolean claims(BoryaEntity who) {
        if (kitchen != null && (who.tickCount > deadline || !enabled())) end(who);
        return kitchen != null && HouseholdChests.mayWork(who) && !who.enemy().alert();
    }
    @Override public void begin(BoryaEntity who) {}

    @Override public void tick(BoryaEntity who) {
        if (kitchen == null || !(who.level() instanceof ServerLevel level)) return;
        var player = level.getPlayerByUUID(owner);
        if (!(player instanceof ServerPlayer serverPlayer) || !claims(who) || !kitchen.valid(serverPlayer, who)) {
            if (player != null) player.displayClientMessage(Component.translatable("mcfriend.kitchen.stop"), true);
            end(who);
            return;
        }
        var target = kitchen.target();
        if (target.distToCenterSqr(who.position()) > 6.25) {
            if (who.tickCount % 20 == 0 && who.sendTo(target)) trip = who.trip();
            return;
        }
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
        Gaze.eye3(who, target.getCenter());
        if (kitchen.step(serverPlayer, who)) end(who);
    }

    @Override public boolean done(BoryaEntity who) { return kitchen == null; }
    @Override public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
        owner = null;
        kitchen = null;
    }
}
