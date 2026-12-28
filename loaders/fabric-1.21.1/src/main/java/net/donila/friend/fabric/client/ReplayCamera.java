package net.donila.friend.fabric.client;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Client;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public final class ReplayCamera extends net.donila.friend.client.ReplayView {
    private ReplayCamera() {
    }

    public static void init(Client client) {
        ClientCommandRegistrationCallback.EVENT.register(
                (ClientCommandRegistrationCallback)(commands, environment) -> commands.register(
                    (LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal("camera")
                            .executes(
                                with -> {
                                    ((FabricClientCommandSource)with.getSource()).sendFeedback(Component.literal(againKey()));
                                    return 1;
                                }
                            ))
                        .then(ClientCommandManager.argument("distance", DoubleArgumentType.doubleArg(2.0, 40.0)).executes(with -> {
                            String message = installFar(DoubleArgumentType.getDouble(with, "distance"));
                            ((FabricClientCommandSource)with.getSource()).sendFeedback(Component.literal(message));
                            return 1;
                        }))
                )
            );
        client.tickEnd(ReplayCamera::tick);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        Entity actor = actor(mc.level.entitiesForRendering(), e -> e.distanceToSqr(mc.player));
        if (actor == null) return;
        Vec3 look = mc.player.getLookAngle();
        mc.player.setPos(axis(actor.getX(), look.x), height(actor.getY(), actor.getBbHeight(), look.y, mc.player.getEyeHeight()),
            axis(actor.getZ(), look.z));
        mc.player.setDeltaMovement(Vec3.ZERO);
    }
}
