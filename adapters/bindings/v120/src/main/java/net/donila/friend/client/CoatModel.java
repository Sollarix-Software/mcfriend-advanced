package net.donila.friend.client;

import net.donila.friend.entity.CompanionLooks;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

@ClientOnly
abstract class CoatModel extends PlayerModel<WalkerEntity> {
    CoatModel(ModelPart root) {
        super(root, true);
    }

    protected int coat = -1;

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vertices,
            int light, int overlay, float red, float green, float blue, float alpha) {
        if (CompanionLooks.coat(coat) >= 0) {
            float[] color = net.minecraft.world.item.DyeColor.byId(coat).getTextureDiffuseColors();
            red *= CompanionLooks.tint(color[0]);
            green *= CompanionLooks.tint(color[1]);
            blue *= CompanionLooks.tint(color[2]);
        }
        super.renderToBuffer(pose, vertices, light, overlay, red, green, blue, alpha);
    }
}
