package net.donila.friend.client;

import net.donila.friend.entity.CompanionLooks;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.model.geom.ModelPart;

@ClientOnly
abstract class CoatModel extends PlayerModel<WalkerEntity> {
    CoatModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    protected abstract DyeColor coatDye();

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vertices,
            int light, int overlay, int color) {
        DyeColor coat = coatDye();
        if (coat != null) {
            int dye = coat.getTextureDiffuseColor();
            color = CompanionLooks.tintArgb(color, dye);
        }
        super.renderToBuffer(pose, vertices, light, overlay, color);
    }
}
