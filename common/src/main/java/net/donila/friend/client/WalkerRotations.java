package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;

@ClientOnly
abstract class WalkerRotations extends HumanoidMobRenderer<WalkerEntity, PlayerModel<WalkerEntity>> {
    WalkerRotations(Context context, PlayerModel<WalkerEntity> model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    protected abstract void adjust(WalkerEntity walker, PoseStack stack, float partial);

    @Override
    protected void setupRotations(WalkerEntity walker, PoseStack stack, float bob, float bodyRot, float partial, float scale) {
        super.setupRotations(walker, stack, bob, bodyRot, partial, scale);
        adjust(walker, stack, partial);
    }
}
