package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Ear bones inherit skin, dye, head transform, visibility and lighting from the main model. */
@ClientOnly
final class EarParts {
    private final EarMotion motion = new EarMotion();
    private final ModelPart[] pair = new ModelPart[EarMotion.PARTS];

    static void attach(PartDefinition head) {
        for (int i = 0; i < EarMotion.PARTS; ++i) {
            CubeListBuilder shape = CubeListBuilder.create();
            EarMotion.bake(i, (u, v, x, y, z, w, h, d, grow) ->
                shape.texOffs(u, v).addBox(x, y, z, w, h, d, grow == 0F ? CubeDeformation.NONE : new CubeDeformation(grow)));
            head.addOrReplaceChild(EarMotion.name(i), shape,
                PartPose.offset(EarMotion.side(i) * 2.32F, -7.94F, -1.75F));
        }
    }

    EarParts(ModelPart head) {
        for (int i = 0; i < pair.length; ++i) {
            String name = EarMotion.name(i);
            // A replacement head from EMF may omit optional bones.
            if (head.hasChild(name)) {
                pair[i] = head.getChild(name);
                pair[i].visible = false;
            }
        }
    }

    boolean apply(int style, int skin, int expression, float age) {
        int selected = EarMotion.selected(style, skin);
        boolean shown = false;
        for (int i = 0; i < pair.length; ++i) {
            ModelPart bone = pair[i];
            if (bone == null) continue;
            bone.visible = selected == EarMotion.shape(i) && pair[i ^ 1] != null;
            if (!bone.visible) continue;
            shown = true;
            motion.pose(i, style, expression, age);
            bone.xRot = motion.pitch;
            bone.yRot = motion.yaw;
            bone.zRot = motion.roll;
        }
        return shown;
    }
}
