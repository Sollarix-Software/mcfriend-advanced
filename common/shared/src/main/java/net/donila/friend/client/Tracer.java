package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public final class Tracer extends MovementTrace {
    private Tracer() {}

    private static Point position(LocalPlayer player) {
        Vec3 pos = player.position();
        return new Point(pos.x, pos.y, pos.z);
    }

    public static void set(Minecraft client, boolean want) {
        if (want == isOn()) return;
        setTracing(want, client.player == null ? new Point(0, 0, 0) : position(client.player));
    }

    public static void tick(Minecraft client) {
        if (!isOn() || client.player == null) return;
        LocalPlayer player = client.player;
        sample(position(player), player.onGround(), player.isInWater(),
            player.isUnderWater(), player.isSwimming(), client.options.keyJump.isDown(),
            player.getFluidHeight(FluidTags.WATER), player.getAirSupply(), keys(client, player.isSprinting()));
    }

    private static String keys(Minecraft client, boolean sprint) {
        return (client.options.keyUp.isDown() ? "W" : "-")
            + (client.options.keyLeft.isDown() ? "A" : "-")
            + (client.options.keyDown.isDown() ? "S" : "-")
            + (client.options.keyRight.isDown() ? "D" : "-")
            + (client.options.keyJump.isDown() ? " ^" : "  ")
            + (client.options.keyShift.isDown() ? "v" : " ")
            + (sprint ? "»" : " ");
    }
}
