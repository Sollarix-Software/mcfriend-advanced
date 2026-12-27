package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.donila.friend.face.Faced;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

@ClientOnly
public final class Heads {
    private Heads() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Vec3 where(Entity target, float partialTick) {
        if (!(target instanceof LivingEntity alive) || alive.isBaby()) return null;
        // Two companions may be looking at one another. Extracting the second face
        // would recursively evaluate the first companion's gaze.
        if (alive instanceof Faced) return alive.getEyePosition(partialTick);
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        if (!(dispatcher.getRenderer(target) instanceof LivingEntityRenderer renderer)) return null;
        return center(renderer, alive, partialTick);
    }

    private static <T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>>
    Vec3 center(LivingEntityRenderer<T, S, M> renderer, T alive, float partialTick) {
        S state = renderer.createRenderState(alive, partialTick);
        M model = renderer.getModel();
        model.setupAnim(state);
        PoseStack stack = new PoseStack();
        Vec3 origin = alive.getPosition(partialTick);
        stack.translate(origin.x, origin.y, origin.z);
        stack.rotate(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
        stack.scale(-state.scale, -state.scale, state.scale);
        stack.translate(0.0F, -1.501F, 0.0F);
        Best best = new Best();
        if (model instanceof HeadedModel headed) {
            goAround(headed.getHead(), stack, best, false);
        } else {
            goAround(model.root(), stack, best, true);
        }
        return best.volume < 0.0F ? null : new Vec3(best.middle.x(), best.middle.y(), best.middle.z());
    }

    private static void goAround(ModelPart detail, PoseStack stack, Heads.Best best2, boolean onlyHead) {
        detail.visit(stack, (pose, path, number, cube) -> {
            if (!onlyHead || path.contains("head")) {
                float volume = (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
                if (!(volume <= best2.volume)) {
                    best2.volume = volume;
                    best2.middle.set((cube.minX + cube.maxX) / 32.0F, (cube.minY + cube.maxY) / 32.0F, (cube.minZ + cube.maxZ) / 32.0F);
                    pose.pose().transformPosition(best2.middle);
                }
            }
        });
    }
    private static final class Best {
        float volume = -1.0F;
        final Vector3f middle = new Vector3f();
    }
}
