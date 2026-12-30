/*
 * Decompiled with CFR 0.152.
 * Ported to 1.16.5 (yarn 1.16.5+build.10).
 */
package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

@ClientOnly
public class BoryaRenderer
extends WalkerRenderer {
    public BoryaRenderer(EntityRenderDispatcher dispatcher) {
        super(dispatcher, BoryaSkin.BLACK.texture(), new BoryaModel(0.0f));
        this.addFeature(new FaceLayer<>(this));
        this.addFeature(new ScarfLayer<>(this));
        this.addFeature(new ArmorFeatureRenderer<>(this, new BipedEntityModel<>(0.5f), new BipedEntityModel<>(1.0f)));
    }

    @Override
    public Identifier getTexture(WalkerEntity entity) {
        if (entity instanceof net.donila.friend.entity.ImpostorActor) {
            int skin = net.donila.friend.module.impostor.ImpostorModule.skin();
            if (skin >= 0) return BoryaSkin.values()[skin].texture();
        }
        if (entity instanceof net.donila.friend.entity.BoryaEntity) {
            int skin = ((net.donila.friend.entity.BoryaEntity)entity).baseSkin();
            if (skin >= 0 && skin < BoryaSkin.values().length) return BoryaSkin.values()[skin].texture();
        }
        return BoryaSkin.selected().texture();
    }

    @Override
    protected void setupTransforms(WalkerEntity who, MatrixStack stack, float bob, float bodyRot, float partial) {
        super.setupTransforms(who, stack, bob, bodyRot, partial);
        if (who instanceof net.donila.friend.entity.BoryaEntity) {
            float spin = ((net.donila.friend.entity.BoryaEntity)who).dyeSpin(partial);
            stack.multiply(net.minecraft.util.math.Vec3f.POSITIVE_Y.getDegreesQuaternion(spin));
        }
    }

    @Override
    public Vec3d getPositionOffset(WalkerEntity who, float share2Frame) {
        return who.isInSneakingPose() ? new Vec3d(0.0, -0.125, 0.0) : super.getPositionOffset(who, share2Frame);
    }

    @Override
    public void render(WalkerEntity who, float turns, float share2Frame, MatrixStack pose, VertexConsumerProvider buffers, int lightN) {
        ((PlayerEntityModel)this.getModel()).sneaking = who.isInSneakingPose();
        super.render(who, turns, share2Frame, pose, buffers, lightN);
        if (BubbleHud.aboveHead()) {
            Bubbles.draw((Entity)who, pose, buffers, lightN);
        }
    }
}