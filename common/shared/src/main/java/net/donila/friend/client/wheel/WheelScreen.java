package net.donila.friend.client.wheel;

import net.donila.friend.client.PortraitFrame;
import net.donila.friend.client.wheel.WheelLayout.Button;
import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.okno.BoryaWindowOpen;
import net.donila.friend.platform.Platform;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;

@ClientOnly
public class WheelScreen extends Screen implements WheelSession.Controls {
    public static KeyMapping key;
    private final WheelSession session;
    private final WheelShow wheel;
    private final List<Button> button;
    private BoryaEntity dollCenter;

    public static boolean mayOpens(Minecraft game) {
        return WheelSession.mayOpen(() -> keyPressed(game));
    }

    private static boolean keyPressed(Minecraft game) {
        if (key == null) {
            return false;
        }

        Key toward = InputConstants.getKey(key.saveString());
        return toward.getType() == Type.KEYSYM && toward.getValue() >= 0 && InputConstants.isKeyDown(game.getWindow().getWindow(), toward.getValue());
    }

    public WheelScreen(WheelShow wheel) {
        super(Component.literal(Language.tr(wheel.question())));
        this.wheel = wheel;
        this.session = new WheelSession(wheel, true, key != null && key.isDown());
        this.button = session.button;
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected void init() {
        session.init(width, height, this.font::width, Util.getMillis());
    }

    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 1073741824);
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        session.frame(Util.getMillis(), mouseX, mouseY);
        this.renderBackground(context, mouseX, mouseY, delta);
        this.drawPicLine(context);

        for (Button toward : session.outgoing) {
            this.drawPicButton(context, toward);
        }

        for (Button toward : this.button) {
            this.drawPicButton(context, toward);
        }

        this.drawPicQuestion(context, mouseX, mouseY);
        String reason = session.tooltip(mouseX, mouseY);
        if (reason != null) context.renderTooltip(this.font, Component.literal(reason), mouseX, mouseY);
    }

    private void drawPicButton(GuiGraphics g, Button toward) {
        float o = Math.max(0.0F, Math.min(1.0F, toward.body.o));
        if (!(o < 0.02F)) {
            float s = toward.growth() * session.scale;
            int w = toward.w;
            int h = 20;
            boolean may = toward.answer.may();
            boolean aimed = may && toward.n2 > 0.5F;
            g.pose().pushPose();
            g.pose().translate(toward.body.x, toward.body.y, 0.0F);
            g.pose().scale(s, s, 1.0F);
            int shift = aimed ? 3 : 2;
            g.fill(-w / 2 + shift, -h / 2 + shift, w - w / 2 + shift, h - h / 2 + shift, WheelLines.argb(0.55F * o, 0.0F, 0.0F, 0.0F));
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.setColor(1.0F, 1.0F, 1.0F, o);
            WheelDrawing.button(g, WheelButtons.sprite(may, aimed), -w / 2, -h / 2, w, h, o);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (o > 0.1F) {
                String text = Language.tr(TrackingWheel.shownText(toward.answer));
                int color2 = may ? 16777215 : 10526880;
                g.drawString(this.font, text, -this.font.width(text) / 2, -4, WheelLines.argbColor(o, color2), true);
            }

            g.pose().popPose();
        }
    }

    private BoryaEntity centeredBorya() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        if (session.visitorTarget != null) {
            Object visitor = this.minecraft.level.getEntity(session.visitorTarget);
            return visitor instanceof BoryaEntity ? (BoryaEntity)visitor : null;
        }
        if (this.dollCenter == null || this.dollCenter.level() != this.minecraft.level) {
            this.dollCenter = new BoryaEntity(ModEntities.BORYA, this.minecraft.level);
        }
        net.donila.friend.client.CompanionProfile.applyPreview(this.dollCenter);
        return this.dollCenter;
    }

    private void drawPicQuestion(GuiGraphics g, int mouseX, int mouseY) {
        session.drawCenter(scale -> {
            BoryaEntity borya = centeredBorya();
            if (borya == null) return false;
            int cx = Math.round(session.cx), cy = Math.round(session.cy);
            int halfWidth = Math.round(44.0F * session.scale);
            int halfHeight = Math.round(48.0F * session.scale);
            if (halfWidth > 0 && halfHeight > 0) {
                new PortraitFrame(cx - halfWidth, cy - halfHeight, cx + halfWidth, cy + halfHeight)
                    .draw(g, borya, scale, mouseX, mouseY);
            }
            g.drawCenteredString(font, title, Math.round(session.cx), Math.round(session.cy + 28 * session.scale), -1);
            return true;
        }, (x, y, zoom, text, offset, color) -> {
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0F);
            g.pose().scale(zoom, zoom, 1.0F);
            g.drawString(this.font, text, -this.font.width(text) / 2, offset, color, true);
            g.pose().popPose();
        });
    }

    private void drawPicLine(GuiGraphics g) {
        Matrix4f m = g.pose().last().pose();
        VertexConsumer brush = g.bufferSource().getBuffer(RenderType.gui());
        WheelLines.draw(session, (x, y, color) -> WheelDrawing.vertex(brush, m, x, y, color));
        g.flush();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        session.click(mouseX, mouseY, button == 0, button == 1, Util.getMillis(), this);
        return true;
    }

    @Override public void playClick() {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override public void openSkills() {
        this.minecraft.setScreen(new net.donila.friend.client.skills.SkillsScreen());
    }

    @Override public void openOrder() {
        this.minecraft.setScreen(new CraftingOrderScreen());
    }

    @Override public void openPortrait() {
        this.minecraft.setScreen(null);
        Platform.get().sendToServer(new BoryaWindowOpen());
    }

    @Override public void pick(WheelShow.Answer answer) {
        // A server lobby can arrive before the regular closing animation finishes.
        if (answer.id().startsWith("fun_new_") || "fun_refresh".equals(answer.id())) this.minecraft.setScreen(null);
        Platform.get().sendToServer(new WheelPick(answer.id(), this.wheel.bed()));
        if (this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(Component.literal(Language.tr("Выбрано: ") + Language.tr(TrackingWheel.shownText(answer))), true);
        }
    }

    public void tick() {
        if (session.tick(Util.getMillis())) this.minecraft.setScreen(null);
    }

    public void onClose() {
        session.leave(Util.getMillis());
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (key != null && key.matches(keyCode, scanCode)) {
            session.pressKey(Util.getMillis());
            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (key != null && key.matches(keyCode, scanCode)) {
            session.releaseKey();
        }

        return super.keyReleased(keyCode, scanCode, modifiers);
    }
}
