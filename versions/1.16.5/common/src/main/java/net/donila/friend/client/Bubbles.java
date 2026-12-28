package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.text.LiteralText;
import java.util.List;
import java.util.Objects;
import net.donila.friend.talk.Sounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;

@ClientOnly
public final class Bubbles {
    private static final float HIGHER = 0.5f;
    private static final int WIDTH = 140;
    private static final int LINES = 3;
    private static final int BACKGROUND = Integer.MIN_VALUE;
    private static final int WHITE = -1;
    private static final int EMPTY = 0;
    private static final int BRIGHT = 0xF000F0;

    private Bubbles() {
    }

    public static void draw(Entity who, MatrixStack pose, VertexConsumerProvider buffers, int light) {
        MinecraftClient game = MinecraftClient.getInstance();
        if (game.player == null) return;
        EntityRenderDispatcher draws = game.getEntityRenderDispatcher();
        String text = SpeechOverlay.overhead(who, who.isInvisible(), draws.getSquaredDistanceToCamera(who),
            bubble -> bubble.visibleTo(game.player), () -> who.getName().getString());
        if (text.isEmpty()) return;
        TextRenderer font = game.textRenderer;
        List lines2 = font.wrapLines((StringVisitable)new LiteralText((String)text), WIDTH);
        if (lines2.isEmpty()) {
            return;
        }
        int all2 = Math.min(LINES, lines2.size());
        pose.push();
        pose.translate(0.0f, who.getHeight() + 0.5f, 0.0f);
        pose.multiply(draws.getRotation());
        pose.scale(0.025f, -0.025f, 0.025f);
        Objects.requireNonNull(font);
        int height = all2 * 9;
        for (int i = 0; i < all2; ++i) {
            OrderedText lines = (OrderedText)lines2.get(i);
            float left = (float)(-font.getWidth(lines)) / 2.0f;
            Objects.requireNonNull(font);
            float withTop = i * 9 - height;
            font.draw(lines, left, withTop, 0, false, pose.peek().getModel(), buffers, false, Integer.MIN_VALUE, 0xF000F0);
            font.draw(lines, left, withTop, -1, true, pose.peek().getModel(), buffers, false, 0, 0xF000F0);
        }
        pose.pop();
    }

    public static void listen(MinecraftClient game) {
        if (game.player == null || game.world == null) return;
        SpeechOverlay.listen(game.world.getEntities(), entity -> entity.squaredDistanceTo(game.player),
            bubble -> bubble.visibleTo(game.player), (entity, mood) -> Sounds.meow(entity, mood));
    }
}

