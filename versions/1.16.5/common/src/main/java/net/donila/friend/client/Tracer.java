package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.Vec3d;

@ClientOnly
public final class Tracer extends MovementTrace {
    private Tracer() {}

    private static Point position(ClientPlayerEntity player) {
        Vec3d pos = player.getPos();
        return new Point(pos.x, pos.y, pos.z);
    }

    public static void set(MinecraftClient client, boolean want) {
        if (want == isOn()) return;
        setTracing(want, client.player == null ? new Point(0, 0, 0) : position(client.player));
    }

    public static void tick(MinecraftClient client) {
        if (!isOn() || client.player == null) return;
        ClientPlayerEntity player = client.player;
        sample(position(player), player.isOnGround(), player.isTouchingWater(),
            player.isSubmergedInWater(), player.isSwimming(), client.options.keyJump.isPressed(),
            player.getFluidHeight(FluidTags.WATER), player.getAir(), keys(client, player.isSprinting()));
    }

    private static String keys(MinecraftClient client, boolean sprint) {
        return (client.options.keyForward.isPressed() ? "W" : "-") + (client.options.keyLeft.isPressed() ? "A" : "-") + (client.options.keyBack.isPressed() ? "S" : "-") + (client.options.keyRight.isPressed() ? "D" : "-") + (client.options.keyJump.isPressed() ? " ^" : "  ") + (client.options.keySneak.isPressed() ? "v" : " ") + (sprint ? "»" : " ");
    }
}
