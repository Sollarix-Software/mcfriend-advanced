package net.donila.friend.entity;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public final class RevivalAcceptance {
    public static void check(ServerWorld world) {
        var player = new ServerPlayerEntity(world.getServer(), world,
                new GameProfile(UUID.randomUUID(), "Rescuer"), new ServerPlayerInteractionManager(world));
        var other = new ServerPlayerEntity(world.getServer(), world,
                new GameProfile(UUID.randomUUID(), "SecondRescuer"), new ServerPlayerInteractionManager(world));
        other.setPosition(7.5, 180, 5.5);
        other.setHealth(10.0F);
        var spectator = new ServerPlayerEntity(world.getServer(), world,
                new GameProfile(UUID.randomUUID(), "Observer"), new ServerPlayerInteractionManager(world)) {
            @Override public boolean isSpectator() { return true; }
        };
        spectator.setPosition(7.5, 180, 5.5);
        spectator.setHealth(10.0F);
        var who = ModEntities.BORYA.create(world);
        player.setPosition(5.5, 180, 5.5);
        who.setPosition(6.5, 180, 5.5);
        if (!world.spawnEntity(who)) throw new IllegalStateException("revival fixture could not spawn");
        try {
            if (player.isCreative() || player.isSpectator() || Wheel.nearest2(player) != who) {
                throw new IllegalStateException("expected survival rescuer beside test companion");
            }
            var choice = new WheelPick("воскресить", Long.MIN_VALUE);
            for (boolean wheel : new boolean[]{false, true}) {
                who.onDeath(DamageSource.GENERIC);
                player.setHealth(8.0F);
                player.setPosition(16.5, 180, 5.5);
                if (use(player, who, choice, wheel) || !who.perished() || player.getHealth() != 8.0F) {
                    throw new IllegalStateException("revival from outside reach");
                }
                player.setPosition(5.5, 180, 5.5);
                if (use(spectator, who, choice, wheel) || !who.perished() || spectator.getHealth() != 10.0F) {
                    throw new IllegalStateException("spectator revival");
                }
                player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.STICK));
                if (use(player, who, choice, false) || !who.perished() || player.getHealth() != 8.0F) {
                    throw new IllegalStateException("revival with occupied hand");
                }
                player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                player.setHealth(2.0F);
                if (use(player, who, choice, wheel) || !who.perished() || player.getHealth() != 2.0F) {
                    throw new IllegalStateException("revival charged the last heart");
                }
                player.setHealth(8.0F);
                if (!use(player, who, choice, wheel) || who.perished() || who.getHealth() != 4.0F
                        || who.meters().value("сытость") != 2.0 || player.getHealth() != 6.0F) {
                    throw new IllegalStateException("wrong revival amount, wheel=" + wheel);
                }
                if (who.revive(player) || player.getHealth() != 6.0F || who.revive(other) || other.getHealth() != 10.0F) {
                    throw new IllegalStateException("duplicate revival payment");
                }
            }
            System.out.println("CI_LEGACY_REVIVAL_OK");
        } finally {
            who.remove();
        }
    }

    private static boolean use(ServerPlayerEntity player, BoryaEntity who, WheelPick choice, boolean wheel) {
        return wheel ? Wheel.choice(player, choice) : who.interactMob(player, Hand.MAIN_HAND) == ActionResult.SUCCESS;
    }
}
