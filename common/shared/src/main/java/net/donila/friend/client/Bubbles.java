package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.donila.friend.talk.Sounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

@ClientOnly
public final class Bubbles {
    private static final float HIGHER = 0.5F;
    private static final int WIDTH = 140;
    private static final int LINES = 3;
    private static final int BACKGROUND = Integer.MIN_VALUE;
    private static final int WHITE = -1;
    private static final int EMPTY = 0;
    private static final int BRIGHT = 15728880;

    private Bubbles() {
    }

    public static void draw(Entity who, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null) return;
        EntityRenderDispatcher draws = game.getEntityRenderDispatcher();
        String text = SpeechOverlay.overhead(who, who.isInvisible(), draws.distanceToSqr(who),
            bubble -> bubble.visibleTo(game.player), () -> who.getName().getString());
        if (text.isEmpty()) return;
        Font font = game.font;
        List<FormattedCharSequence> lines2 = font.split(Component.literal(text), WIDTH);
        if (!lines2.isEmpty()) {
            int all2 = Math.min(LINES, lines2.size());
            pose.pushPose();
            pose.translate(0.0F, who.getBbHeight() + 0.5F, 0.0F);
            pose.mulPose(draws.cameraOrientation());
            pose.scale(0.025F, -0.025F, 0.025F);
            int height = all2 * 9;

            for (int i = 0; i < all2; i++) {
                FormattedCharSequence lines = lines2.get(i);
                float left = -font.width(lines) / 2.0F;
                float withTop = i * 9 - height;
                font.drawInBatch(
                    lines, left, withTop, 0, false, pose.last().pose(), buffers, DisplayMode.NORMAL, Integer.MIN_VALUE, 15728880
                );
                font.drawInBatch(lines, left, withTop, -1, true, pose.last().pose(), buffers, DisplayMode.NORMAL, 0, 15728880);
            }

            pose.popPose();
        }
    }

    public static void listen(Minecraft game) {
        if (game.player == null || game.level == null) return;
        SpeechOverlay.listen(game.level.entitiesForRendering(), entity -> entity.distanceToSqr(game.player),
            bubble -> bubble.visibleTo(game.player), (entity, mood) -> Sounds.meow(entity, mood));
    }
}
