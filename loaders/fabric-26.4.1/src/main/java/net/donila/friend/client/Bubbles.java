package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.donila.friend.talk.Sounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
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

    static List<FormattedCharSequence> extract(Entity who, double distanceSquared) {
        Minecraft client = Minecraft.getInstance();
        if (!BubbleHud.aboveHead() || client.player == null) return List.of();
        String words = SpeechOverlay.overhead(who, who.isInvisible(), distanceSquared,
            bubble -> bubble.visibleTo(client.player), () -> who.getName().getString());
        if (words.isEmpty()) return List.of();
        var text = Component.literal(words);
        return client.font.split(text, WIDTH).stream().limit(LINES).toList();
    }

    static void submit(WalkerRenderState state, PoseStack pose, SubmitNodeCollector output, CameraRenderState camera) {
        if (state.speech.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.0F, state.boundingBoxHeight + HIGHER, 0.0F);
        pose.rotate(camera.orientation);
        pose.scale(0.025F, -0.025F, 0.025F);
        Font font = Minecraft.getInstance().font;
        int i = -state.speech.size();
        for (FormattedCharSequence line : state.speech) {
            output.submitText(pose, -font.width(line) / 2.0F, i++ * 9.0F, line, true, DisplayMode.NORMAL,
                    BRIGHT, WHITE, BACKGROUND, EMPTY);
        }
        pose.popPose();
    }

    public static void listen(Minecraft game) {
        if (game.player == null || game.level == null) return;
        SpeechOverlay.listen(game.level.entitiesForRendering(), entity -> entity.distanceToSqr(game.player),
            bubble -> bubble.visibleTo(game.player), (entity, mood) -> Sounds.meow(entity, mood));
    }
}
