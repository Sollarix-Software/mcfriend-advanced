package net.donila.friend.client;

import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Face;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@ClientOnly
final class WardrobePreview {
    void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, int skin, int color, float angle, int mx, int my,
              int ears, int expression, boolean zoom) {
        long time = Util.getMillis();
        int center = x + w / 2;
        float scale = zoom ? Math.min(w * 1.28F, (h - 28) * .86F)
            : Math.min(w * 0.68F, (h * 0.88F - 25) / 2.25F);
        float neck = zoom ? y + 22 + scale * .8F : y + h * 0.88F - scale * 1.5F;
        float lookX = (float)Math.tanh((mx - center) / 70F);
        float lookY = (float)Math.tanh((my - neck + scale / 4) / 70F);
        // The extracted GUI outlives this call. Submit a fresh snapshot with no world or entity.
        FaceLayer.State state = new FaceLayer.State();
        state.entityType = ModEntities.BORYA;
        state.lightCoords = 0xF000F0;
        state.baseSkin = skin;
        state.earStyle = ears;
        state.earExpression = expression;
        state.previewEars = true;
        state.scarf = CompanionLooks.scarf(color);
        state.ageInTicks = (time % 120000) / 50F;
        state.bodyRot = 180 - angle;
        state.yRot = -lookX * 16;
        state.xRot = lookY * 7;
        EyeMesh.Eye[] eyes = EyeMesh.previewEyes(lookX, lookY, time);
        state.face = new FaceLayer.Frame(Face.CALM, eyes[0], eyes[1], 0);
        g.nextStratum();
        g.entity(state, scale, new Vector3f(0, (neck - y - h * 0.5F) / scale + 1.5F, 0), new Quaternionf().rotateZ((float)Math.PI),
            new Quaternionf(), x, y, x + w, y + h);
    }
}
