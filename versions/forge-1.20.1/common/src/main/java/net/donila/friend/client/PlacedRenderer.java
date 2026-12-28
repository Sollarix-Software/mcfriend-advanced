package net.donila.friend.client;

import net.donila.friend.platform.Client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.donila.friend.home.HomeZones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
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
            client.player.displayClientMessage(Component.literal(text), true);
        }
    }

    public static void render(Client.WorldRender context) {
        if (mode2 != 0 && (mode2 == 1 ? rib.length != 0 : !zones2.isEmpty())) {
            PoseStack stack = context.matrixStack();
            Vec3 camera = context.camera().getPosition();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ZERO);
            RenderSystem.lineWidth(2.5F);
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
            RenderSystem.disableDepthTest();
            show2(stack, camera, 0.3F);
            RenderSystem.enableDepthTest();
            show2(stack, camera, 1.0F);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }

    private static void show2(PoseStack stack, Vec3 camera, float ALPHA) {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        Pose pose = stack.last();
        if (mode2 == 1) {
            for (int i = 0; i + 5 < rib.length; i += 6) {
                line(buffer, pose, camera, COLOR, ALPHA, rib[i], rib[i + 1], rib[i + 2], rib[i + 3], rib[i + 4], rib[i + 5]);
            }
        } else {
            for (HomeZones.Zone z2 : zones2) {
                float[] color2 = color2(z2);
                int n = z2.x().length;

                for (int i = 0; i < n; i++) {
                    int j = (i + 1) % n;
                    line(buffer, pose, camera, color2, ALPHA, z2.x()[i], z2.lower(), z2.z()[i], z2.x()[j], z2.lower(), z2.z()[j]);
                    line(buffer, pose, camera, color2, ALPHA, z2.x()[i], z2.top(), z2.z()[i], z2.x()[j], z2.top(), z2.z()[j]);
                    line(buffer, pose, camera, color2, ALPHA, z2.x()[i], z2.lower(), z2.z()[i], z2.x()[i], z2.top(), z2.z()[i]);
                }
            }
        }

        BufferUploader.drawWithShader(buffer.end());
    }

    private static void line(
        BufferBuilder buffer, Pose pose, Vec3 camera, float[] color2, float ALPHA, double x1, double y1, double z1, double x2, double y2, double z2
    ) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!(length < 1.0E-9)) {
            float nx = (float)(dx / length);
            float ny = (float)(dy / length);
            float nz = (float)(dz / length);
            buffer.vertex(pose.pose(), (float)(x1 - camera.x), (float)(y1 - camera.y), (float)(z1 - camera.z))
                .color(color2[0], color2[1], color2[2], ALPHA)
                .normal(nx, ny, nz).endVertex();
            buffer.vertex(pose.pose(), (float)(x2 - camera.x), (float)(y2 - camera.y), (float)(z2 - camera.z))
                .color(color2[0], color2[1], color2[2], ALPHA)
                .normal(nx, ny, nz).endVertex();
        }
    }
}
