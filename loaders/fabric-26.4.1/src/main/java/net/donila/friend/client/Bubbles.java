package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Sounds;
import net.donila.friend.talk.Speaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

@ClientOnly
public final class Bubbles {
    private static final float HIGHER = 0.5F;
    private static final double FAR = 24.0;
    private static final double LISTEN2 = 32.0;
    private static final int WIDTH = 140;
    private static final int LINES = 3;
    private static final int BACKGROUND = Integer.MIN_VALUE;
    private static final int WHITE = -1;
    private static final int EMPTY = 0;
    private static final int BRIGHT = 15728880;
    private static final Map<Integer, Integer> WILL_SAY = new HashMap<>();

    private Bubbles() {
    }

    static List<FormattedCharSequence> extract(Entity who, double distanceSquared) {
        Minecraft client = Minecraft.getInstance();
        if (!BubbleHud.aboveHead() || !(who instanceof Speaks speaker) || who.isInvisible()
                || distanceSquared > FAR * FAR || client.player == null) return List.of();
        Bubble bubble = speaker.bubble();
        if (!bubble.visibleTo(client.player)) return List.of();
        String words = bubble.textForClient();
        if (words.isEmpty()) return List.of();
        var text = Component.literal(who.getName().getString() + ": " + words);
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
        if (game.player != null && game.level != null) {
            for (Entity nearby : game.level.entitiesForRendering()) {
                if (nearby instanceof Speaks say && !(nearby.distanceToSqr(game.player) > 1024.0)) {
                    Bubble cloud = say.bubble();
                    int number = cloud.number();
                    Integer was = WILL_SAY.put(nearby.getId(), number);
                    if (was != null && was != number && cloud.visibleTo(game.player) && (!cloud.textForClient().isEmpty() || "мурчит".equals(cloud.mood()))) {
                        Sounds.meow(nearby, cloud.mood());
                    }
                }
            }
        }
    }
}
