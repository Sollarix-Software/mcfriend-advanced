package net.donila.friend.client;

import com.mojang.blaze3d.systems.RenderSystem;

import net.donila.friend.McFriend;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3f;

@ClientOnly
final class WardrobePreview {
    private static final int LIGHT = 0xF000F0;
    private final BoryaModel model = new BoryaModel(0);
    private final ModelPart scarf = ScarfLayer.createScarf(model);

    void draw(MatrixStack pose, int x, int y, int w, int h, int skin, int color, float angle, int mx, int my,
              int ears, int expression, boolean zoom) {
        long time = Util.getMeasuringTimeMs();
        int center = x + w / 2;
        float scale = zoom ? Math.min(w * 1.28F, (h - 28) * .86F)
            : Math.min(w * 0.68F, (h * 0.88F - 25) / 2.25F);
        float neck = zoom ? y + 22 + scale * .8F : y + h * 0.88F - scale * 1.5F;
        float lookX = (float)Math.tanh((mx - center) / 70F);
        float lookY = (float)Math.tanh((my - neck + scale / 4) / 70F);
        model.preview((time % 120000) / 50F, lookX * 0.28F, lookY * 0.13F, ears, skin, expression);
        VertexConsumerProvider.Immediate buffers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
        double pixels = MinecraftClient.getInstance().getWindow().getScaleFactor();
        int base = MinecraftClient.getInstance().getWindow().getFramebufferHeight();
        RenderSystem.enableScissor((int)(x * pixels), base - (int)((y + h) * pixels),
            (int)(w * pixels), (int)(h * pixels));
        pose.push();
        try {
            pose.translate(center, neck, 100);
            pose.scale(scale, scale, scale);
            pose.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(180 + angle));
            RenderLayer body = RenderLayer.getEntityCutoutNoCull(BoryaSkin.values()[skin].texture());
            model.render(pose, buffers.getBuffer(body), LIGHT, OverlayTexture.DEFAULT_UV, 1, 1, 1, 1);
            if (color >= 0) {
                Identifier wool = new Identifier("minecraft", "textures/block/" + CompanionLooks.scarf(color) + "_wool.png");
                scarf.render(pose, buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(wool)), LIGHT, OverlayTexture.DEFAULT_UV);
            }
            model.head.rotate(pose);
            VertexConsumer vertices = buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(McFriend.id("textures/entity/peeper_eyes.png")));
            MatrixStack.Entry spot = pose.peek();
            new EyeMesh((a, b, c, u, v, light, nx, ny, nz) ->
                vertices.vertex(spot.getModel(), a, b, c).color(255, 255, 255, 255).texture(u, v)
                    .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot.getNormal(), nx, ny, nz).next())
                .preview(lookX, lookY, time);
            buffers.draw();
        } finally {
            pose.pop();
            RenderSystem.disableScissor();
        }
    }
}
