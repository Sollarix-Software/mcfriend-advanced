package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.text.LiteralText;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.home.HomeZones;
import net.donila.friend.platform.Client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

@ClientOnly
public final class PlacedRenderer extends PlacementOverlay {
    private PlacedRenderer() {}

    static long asLong(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    static int getX(long packed) { return BlockPos.unpackLongX(packed); }
    static int getY(long packed) { return BlockPos.unpackLongY(packed); }
    static int getZ(long packed) { return BlockPos.unpackLongZ(packed); }

    public static void tick(MinecraftClient client) {
        update(client.player != null && client.getNetworkHandler() != null);
    }

    public static void accept(HomeZones scores) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (zones(scores) && client.player != null) {
            String text = label(client.player.getX(), client.player.getZ());
            client.player.sendMessage(new LiteralText(text), true);
        }
    }

    public static void render(Client.WorldRender context) {
        if (mode2 == 0 || (mode2 == 1 ? rib.length == 0 : zones2.isEmpty())) {
            return;
        }
        MatrixStack stack = context.matrixStack();
        Vec3d camera = context.camera().getPos();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate((GlStateManager.SrcFactor)GlStateManager.SrcFactor.SRC_ALPHA, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SrcFactor)GlStateManager.SrcFactor.ONE, (GlStateManager.DstFactor)GlStateManager.DstFactor.ZERO);
        RenderSystem.lineWidth((float)2.5f);
        RenderSystem.depthMask((boolean)false);
        RenderSystem.disableCull();
        RenderSystem.disableTexture();
        RenderSystem.disableDepthTest();
        PlacedRenderer.show2(stack, camera, 0.3f);
        RenderSystem.enableDepthTest();
        PlacedRenderer.show2(stack, camera, 1.0f);
        RenderSystem.enableTexture();
        RenderSystem.enableCull();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.disableBlend();
    }

    private static void show2(MatrixStack stack, Vec3d camera, float ALPHA) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(1, VertexFormats.POSITION_COLOR);
        MatrixStack.Entry pose = stack.peek();
        if (mode2 == 1) {
            int i = 0;
            while (i + 5 < rib.length) {
                PlacedRenderer.line(buffer, pose, camera, COLOR, ALPHA, rib[i], rib[i + 1], rib[i + 2], rib[i + 3], rib[i + 4], rib[i + 5]);
                i += 6;
            }
        } else {
            for (HomeZones.Zone z2 : zones2) {
                float[] color2 = PlacedRenderer.color2(z2);
                int n = z2.x().length;
                for (int i = 0; i < n; ++i) {
                    int j = (i + 1) % n;
                    PlacedRenderer.line(buffer, pose, camera, color2, ALPHA, z2.x()[i], z2.lower(), z2.z()[i], z2.x()[j], z2.lower(), z2.z()[j]);
                    PlacedRenderer.line(buffer, pose, camera, color2, ALPHA, z2.x()[i], z2.top(), z2.z()[i], z2.x()[j], z2.top(), z2.z()[j]);
                    PlacedRenderer.line(buffer, pose, camera, color2, ALPHA, z2.x()[i], z2.lower(), z2.z()[i], z2.x()[i], z2.top(), z2.z()[i]);
                }
            }
        }
        Tessellator.getInstance().draw();
    }

    private static void line(BufferBuilder buffer, MatrixStack.Entry pose, Vec3d camera, float[] color2, float ALPHA, double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-9) {
            return;
        }
        buffer.vertex(pose.getModel(), (float)(x1 - camera.x), (float)(y1 - camera.y), (float)(z1 - camera.z)).color(color2[0], color2[1], color2[2], ALPHA);
        buffer.vertex(pose.getModel(), (float)(x2 - camera.x), (float)(y2 - camera.y), (float)(z2 - camera.z)).color(color2[0], color2[1], color2[2], ALPHA);
    }

}
