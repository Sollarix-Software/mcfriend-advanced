package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import java.util.List;
import net.donila.friend.client.mixin.GuiTexts;
import net.donila.friend.module.exposure.ExposurePose;
import net.donila.friend.talk.CarrySpeech;
import net.donila.friend.talk.ChatReply;
import net.donila.friend.talk.Sounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public final class BubbleHud extends SpeechOverlay {
    public static void showCarrySpeech(CarrySpeech speech) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        carry(player, player.tickCount, speech);
        Sounds.meow(player, speech.mood());
    }

    public static void showChatReply(ChatReply reply) {
        Minecraft game = Minecraft.getInstance();
        if (game.player != null && chat()) {
            game.gui.getChat().addMessage(Component.literal(reply.speaker() + ": " + reply.text()));
        }
    }

    static List<Component> captions(Player player, boolean inViewfinder) {
        return select(player, player.tickCount, inViewfinder,
            () -> player.level().getEntities(player, player.getBoundingBox().inflate(FAR)),
            entity -> entity instanceof LivingEntity, player::distanceToSqr, cloud -> cloud.visibleTo(player),
            entity -> look3(player, entity), Component::literal,
            (entity, words) -> entity.getName().copy().append(": ").append(words));
    }

    private BubbleHud() {
    }

    public static boolean aboveHead() {
        return head()
                && (Minecraft.getInstance().options.hideGui || !ExposurePose.isLookingThrough());
    }

    public static void draw(GuiGraphics canvas) {
        if (!ExposurePose.isLookingThrough()) draw(canvas, false);
    }

    public static void drawInViewfinder(GuiGraphics canvas) {
        if (ExposurePose.isLookingThrough()) draw(canvas, true);
    }

    private static void draw(GuiGraphics canvas, boolean inViewfinder) {
        Minecraft game = Minecraft.getInstance();
        if (game.player != null && game.level != null && !game.options.hideGui) {
            Font font = game.font;
            GuiTexts gui = (GuiTexts)game.gui;
            drawLines(captions(game.player, inViewfinder), text -> font.split(text, WIDTH), font::width,
                canvas.guiWidth(), canvas.guiHeight(), inViewfinder,
                gui.mcfriend$timerName() > 0 && !gui.mcfriend$objectName().isEmpty(), gui.mcfriend$timerLines() > 0,
                game.gameMode != null && !game.gameMode.canHurtPlayer(), Util.getMillis(),
                (line, x, y, width) -> {
                    canvas.fill(x - 3, y - 2, x + width + 3, y + 9, BACKGROUND);
                    canvas.drawString(font, line, x, y, WHITE, true);
                });
        }
    }

    private static boolean look3(Player player, Entity who2) {
        Vec3 whereTo = player.getViewVector(1.0F).normalize();
        Vec3 thereTo = who2.getEyePosition().subtract(player.getEyePosition());
        double length = thereTo.length();
        return visible(length, () -> whereTo.dot(thereTo.scale(1.0 / length)), () -> player.hasLineOfSight(who2));
    }
}
