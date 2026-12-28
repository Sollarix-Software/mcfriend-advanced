package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.minecraft.text.LiteralText;
import java.util.List;
import net.donila.friend.client.mixin.GuiTexts;
import net.donila.friend.talk.CarrySpeech;
import net.donila.friend.talk.Sounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

@ClientOnly
public final class BubbleHud extends SpeechOverlay {
    public static void showCarrySpeech(CarrySpeech speech) {
        PlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) return;
        carry(player, player.age, speech);
        Sounds.meow(player, speech.mood());
    }

    public static void showChatReply(net.donila.friend.talk.ChatReply reply) {
        MinecraftClient game = MinecraftClient.getInstance();
        if (game.player != null && chat()) {
            game.inGameHud.getChatHud().addMessage(new LiteralText(reply.speaker() + ": " + reply.text()));
        }
    }

    static List<Text> captions(PlayerEntity player) {
        return select(player, player.age, false,
            () -> player.getEntityWorld().getOtherEntities(player, player.getBoundingBox().expand(FAR), e -> true),
            entity -> entity instanceof LivingEntity, player::squaredDistanceTo, cloud -> cloud.visibleTo(player),
            entity -> look3(player, entity), LiteralText::new,
            (entity, words) -> new LiteralText(entity.getName().getString() + ": " + words));
    }

    private BubbleHud() {
    }

    public static boolean aboveHead() {
        return head();
    }

    public static void draw(MatrixStack canvas) {
        MinecraftClient game = MinecraftClient.getInstance();
        if (game.player == null || game.world == null || game.options.hudHidden) {
            return;
        }
        TextRenderer font = game.textRenderer;
        GuiTexts gui = (GuiTexts)game.inGameHud;
        drawLines(captions(game.player), text -> font.wrapLines(text, WIDTH), font::getWidth,
            game.getWindow().getScaledWidth(), game.getWindow().getScaledHeight(), false,
            gui.mcfriendTimerName() > 0 && !gui.mcfriendObjectName().isEmpty(), gui.mcfriendTimerLines() > 0,
            game.interactionManager != null && !game.interactionManager.hasStatusBars(), Util.getMeasuringTimeMs(),
            (line, x, y, width) -> {
                DrawableHelper.fill(canvas, x - 3, y - 2, x + width + 3, y + 9, BACKGROUND);
                font.drawWithShadow(canvas, line, x, y, WHITE);
            });
    }

    private static boolean look3(PlayerEntity player, Entity who2) {
        Vec3d whereTo = player.getRotationVec(1.0f).normalize();
        Vec3d thereTo = who2.getCameraPosVec(1.0f).subtract(player.getCameraPosVec(1.0f));
        double length = thereTo.length();
        return visible(length, () -> whereTo.dotProduct(thereTo.multiply(1.0 / length)), () -> player.canSee(who2));
    }
}
