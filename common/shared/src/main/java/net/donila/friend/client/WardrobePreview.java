package net.donila.friend.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.donila.friend.McFriend;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Baked parts only. A title screen has no client level, entity dispatcher camera, or tracked entity. */
@ClientOnly
final class WardrobePreview {
    private static final int LIGHT = 0xF000F0;
    private final ModelPart root = BoryaModel.createBodyLayer().bakeRoot();
    private final BoryaModel model = new BoryaModel(root);
    private final ModelPart scarf = ScarfLayer.createScarf();

    void draw(GuiGraphics g, int x, int y, int w, int h, int skin, int color, float angle, int mx, int my,
              int ears, int expression, boolean zoom) {
        long time = Util.getMillis();
        int center = x + w / 2;
        float scale = zoom ? Math.min(w * 1.28F, (h - 28) * .86F)
            : Math.min(w * 0.68F, (h * 0.88F - 25) / 2.25F);
        float neck = zoom ? y + 22 + scale * .8F : y + h * 0.88F - scale * 1.5F;
        float lookX = (float)Math.tanh((mx - center) / 70F);
        float lookY = (float)Math.tanh((my - neck + scale / 4) / 70F);
        model.preview((time % 120000) / 50F, lookX * 0.28F, lookY * 0.13F, ears, skin, expression);
        PoseStack pose = g.pose();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        g.flush();
        Lighting.setupForEntityInInventory();
        g.enableScissor(x, y, x + w, y + h);
        pose.pushPose();
        try {
            pose.translate(center, neck, 100);
            pose.scale(scale, scale, scale);
            pose.mulPose(Axis.YP.rotationDegrees(180 + angle));
            var body = RenderType.entityCutoutNoCull(BoryaSkins.byId(skin).texture());
            root.render(pose, buffers.getBuffer(body), LIGHT, OverlayTexture.NO_OVERLAY);
            if (color >= 0) {
                var wool = ResourceIds.vanilla("textures/block/" + CompanionLooks.scarf(color) + "_wool.png");
                scarf.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(wool)), LIGHT, OverlayTexture.NO_OVERLAY);
            }
            model.head.translateAndRotate(pose);
            var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(McFriend.id("textures/entity/peeper_eyes.png")));
            var spot = pose.last();
            new EyeMesh((a, b, c, u, v, light, nx, ny, nz) ->
                SceneVertices.texture(vertices, spot, a, b, c, u, v, light, nx, ny, nz)).preview(lookX, lookY, time);
            buffers.endBatch();
        } finally {
            pose.popPose();
            g.disableScissor();
            Lighting.setupFor3DItems();
        }
    }
}
