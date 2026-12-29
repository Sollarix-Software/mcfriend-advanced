package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

@ClientOnly
public class WalkerRenderer extends WalkerRotations {
    private static final ResourceLocation TEXTURE = net.donila.friend.platform.ResourceIds.vanilla("textures/entity/player/slim/alex.png");
    private final ResourceLocation skin;

    public WalkerRenderer(Context context) {
        this(context, TEXTURE);
    }

    protected WalkerRenderer(Context context, ResourceLocation skin) {
        this(context, skin, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), WalkerAppearance.SLIM));
    }

    protected WalkerRenderer(Context context, ResourceLocation skin, PlayerModel<WalkerEntity> model) {
        super(context, model, WalkerAppearance.SHADOW_RADIUS);
        this.skin = skin;
    }

    public ResourceLocation getTextureLocation(WalkerEntity entity) {
        return this.skin;
    }

    @Override
    protected void adjust(WalkerEntity walker, PoseStack stack, float partial) {
        float swim = walker.getSwimAmount(partial);
        if (!(swim <= 0.0F)) {
            float lie = walker.isInWater() ? -90.0F - walker.getViewXRot(partial) : -90.0F;
            stack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(swim, 0.0F, lie)));
            if (walker.isVisuallySwimming()) {
                stack.translate(0.0F, -1.0F, 0.3F);
            }
        }
    }
}
