/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

@ClientOnly
public final class ReplayCamera extends net.donila.friend.client.ReplayView {
    private ReplayCamera() {
    }

    public static void init() {
        // FABRIC-ONLY: регистрация клиентской команды /camera вынесена в fabric-обёртку
        // net.donila.friend.fabric.КамераПовтораFabric (SPI Client не имеет хука
        // клиентских команд). Обёртка обязана вызвать КамераПовтораFabric.init()
        // из клиентского entrypoint'а fabric-модуля.
        Platform.get().client().tickEnd(ReplayCamera::tick);
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        Entity actor = actor(mc.world.getEntities(), e -> e.squaredDistanceTo(mc.player));
        if (actor == null) return;
        Vec3d look = mc.player.getRotationVector();
        mc.player.setPosition(axis(actor.getX(), look.x), height(actor.getY(), actor.getHeight(), look.y, mc.player.getStandingEyeHeight()),
            axis(actor.getZ(), look.z));
        mc.player.setVelocity(Vec3d.ZERO);
    }
}
