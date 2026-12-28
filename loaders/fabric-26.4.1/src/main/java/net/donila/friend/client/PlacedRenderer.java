package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.FabricPortPlayer;
import net.donila.friend.home.HomeZones;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public final class PlacedRenderer extends PlacementOverlay {
    private PlacedRenderer() {}

    static long asLong(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    static int getX(long packed) { return BlockPos.getX(packed); }
    static int getY(long packed) { return BlockPos.getY(packed); }
    static int getZ(long packed) { return BlockPos.getZ(packed); }

    public static void tick(Minecraft client) {
        update(client.player != null && client.getConnection() != null);
    }

    public static void accept(HomeZones scores) {
        Minecraft client = Minecraft.getInstance();
        if (zones(scores) && client.player != null) {
            String text = label(client.player.getX(), client.player.getZ());
            FabricPortPlayer.message(client.player, Component.literal(text), true);
        }
    }

    public static void render(net.minecraft.world.phys.Vec3 camera) {
        if (mode2 != 0 && (mode2 == 1 ? rib.length != 0 : !zones2.isEmpty())) {
            show2(0.3F);
            show2(1.0F);
        }
    }

    private static void show2(float ALPHA) {
        if (mode2 == 1) {
            for (int i = 0; i + 5 < rib.length; i += 6) {
                line(COLOR, ALPHA, rib[i], rib[i + 1], rib[i + 2], rib[i + 3], rib[i + 4], rib[i + 5]);
            }
        } else {
            for (HomeZones.Zone z2 : zones2) {
                float[] color2 = color2(z2);
                int n = z2.x().length;

                for (int i = 0; i < n; i++) {
                    int j = (i + 1) % n;
                    line(color2, ALPHA, z2.x()[i], z2.lower(), z2.z()[i], z2.x()[j], z2.lower(), z2.z()[j]);
                    line(color2, ALPHA, z2.x()[i], z2.top(), z2.z()[i], z2.x()[j], z2.top(), z2.z()[j]);
                    line(color2, ALPHA, z2.x()[i], z2.lower(), z2.z()[i], z2.x()[i], z2.top(), z2.z()[i]);
                }
            }
        }

    }

    private static void line(float[] rgb, float alpha, double x1, double y1, double z1, double x2, double y2, double z2) {
        if (x1 == x2 && y1 == y2 && z1 == z2) return;
        var line = net.minecraft.gizmos.Gizmos.line(new Vec3(x1, y1, z1), new Vec3(x2, y2, z2),
            WorldMarks.color(rgb[0], rgb[1], rgb[2], alpha), 2.5F);
        if (alpha < 1) line.setAlwaysOnTop();
    }
}
