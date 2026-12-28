package net.donila.friend.client;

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
            int light, int overlay, int color) {
        if (this.coat >= 0 && this.coat < 16) {
            int dye = net.minecraft.world.item.DyeColor.byId(this.coat).getTextureDiffuseColor();
            int red = ((dye >> 16 & 255) * 3 + 255) / 4;
            int green = ((dye >> 8 & 255) * 3 + 255) / 4;
            int blue = ((dye & 255) * 3 + 255) / 4;
            color = color & 0xff000000
                | ((color >> 16 & 255) * red / 255) << 16
                | ((color >> 8 & 255) * green / 255) << 8
                | (color & 255) * blue / 255;
        }
        super.renderToBuffer(pose, vertices, light, overlay, color);
    }
}
