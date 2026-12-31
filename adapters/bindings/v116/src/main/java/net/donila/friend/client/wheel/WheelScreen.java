package net.donila.friend.client.wheel;

import net.donila.friend.client.wheel.WheelLayout.Button;
import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;

import net.donila.friend.platform.Platform;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.okno.BoryaWindowOpen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.LiteralText;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Matrix4f;

@ClientOnly
public class WheelScreen extends Screen implements WheelSession.Controls {
    private static final Identifier WIDGETS = new Identifier((String)"textures/gui/widgets.png");
    private static final int BUTTON = 66;
    private static final int BUTTON_ABOVE = 86;
    private static final int BUTTON_CANNOT = 46;
    public static KeyBinding key;
    private BoryaEntity dollCenter;
    private final WheelSession session;
    private final WheelShow wheel;
    private final List<Button> button;

    public static boolean mayOpens(MinecraftClient game) {
        return WheelSession.mayOpen(() -> keyPressed(game));
    }

    private static boolean keyPressed(MinecraftClient game) {
        if (key == null) {
            return false;
        }
        InputUtil.Key toward = InputUtil.fromTranslationKey((String)key.getBoundKeyTranslationKey());
        return toward.getCategory() == InputUtil.Type.KEYSYM && toward.getCode() >= 0 && InputUtil.isKeyPressed((long)game.getWindow().getHandle(), (int)toward.getCode());
    }

    public WheelScreen(WheelShow wheel) {
        super((Text)new LiteralText((String)Language.tr(wheel.question())));
        this.wheel = wheel;
        this.session = new WheelSession(wheel, true, key != null && key.isPressed());
        this.button = session.button;
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected void init() {
        session.init(width, height, this.textRenderer::getWidth, Util.getMeasuringTimeMs());
    }

    public void renderBackground(MatrixStack context) {
        fill(context, 0, 0, this.width, this.height, 0x40000000);
    }

    public void render(MatrixStack context, int mouseX, int mouseY, float delta) {
        session.frame(Util.getMeasuringTimeMs(), mouseX, mouseY);
        this.renderBackground(context);
        this.drawPicLine(context);
        for (Button toward2 : session.outgoing) {
            this.drawPicButton(context, toward2);
        }
        for (Button toward2 : this.button) {
            this.drawPicButton(context, toward2);
        }
        this.drawPicQuestion(context, mouseX, mouseY);
        String reason = session.tooltip(mouseX, mouseY);
        if (reason != null) this.renderTooltip(context, new LiteralText(reason), mouseX, mouseY);
    }

    private void drawPicButton(MatrixStack g, Button toward) {
        float o = Math.max(0.0f, Math.min(1.0f, toward.body.o));
        if (o < 0.02f) {
            return;
        }
        float s = toward.growth() * session.scale;
        int w = toward.w;
        int h = 20;
        boolean may = toward.answer.may();
        boolean aimed = may && toward.n2 > 0.5f;
        g.push();
        g.translate(toward.body.x, toward.body.y, 0.0f);
        g.scale(s, s, 1.0f);
        int shift = aimed ? 3 : 2;
        fill(g, -w / 2 + shift, -h / 2 + shift, w - w / 2 + shift, h - h / 2 + shift, WheelLines.argb(0.55f * o, 0.0f, 0.0f, 0.0f));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, o);
        int v = !may ? BUTTON_CANNOT : (aimed ? BUTTON_ABOVE : BUTTON);
        RenderSystem.enableTexture();
        this.client.getTextureManager().bindTexture(WIDGETS);
        DrawableHelper.drawTexture(g, -w / 2, -h / 2, w, h, 0.0f, (float)v, 200, 20, 256, 256);
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        if (o > 0.1f) {
            String text = Language.tr(TrackingWheel.shownText(toward.answer));
            int color2 = may ? 0xFFFFFF : 0xA0A0A0;
            drawStringWithShadow(g, this.textRenderer,  text, -this.textRenderer.getWidth(text) / 2, -4, WheelLines.argbColor(o, color2));
        }
        g.pop();
    }

    private BoryaEntity centeredBorya() {
        if (client == null || client.world == null) return null;
        if (session.visitorTarget != null) {
            Object visitor = client.world.getEntityById(session.visitorTarget);
            return visitor instanceof BoryaEntity ? (BoryaEntity)visitor : null;
        }
        if (dollCenter == null || dollCenter.getEntityWorld() != client.world) {
            dollCenter = ModEntities.BORYA.create(client.world);
        }
        net.donila.friend.client.CompanionProfile.applyPreview(dollCenter);
        return dollCenter;
    }

    private void drawPicQuestion(MatrixStack g, int mouseX, int mouseY) {
        session.drawCenter(scale -> {
            BoryaEntity borya = centeredBorya();
            if (borya == null) return false;
            int cx = Math.round(session.cx);
            int feet = Math.round(session.cy + 0.85F * scale);
            InventoryScreen.drawEntity(cx, feet, scale, cx - mouseX, feet - mouseY, borya);
            drawCenteredText(g, textRenderer, title, cx, Math.round(session.cy + 28 * session.scale), -1);
            return true;
        }, (x, y, zoom, text, offset, color) -> {
            g.push();
            g.translate(x, y, 0.0F);
            g.scale(zoom, zoom, 1.0F);
            drawStringWithShadow(g, textRenderer, text, -textRenderer.getWidth(text) / 2, offset, color);
            g.pop();
        });
    }

    private void drawPicLine(MatrixStack g) {
        Matrix4f m = g.peek().getModel();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableTexture();
        BufferBuilder brush = Tessellator.getInstance().getBuffer();
        brush.begin(7, VertexFormats.POSITION_COLOR);
        WheelLines.draw(session, (x, y, color) -> brush.vertex(m, x, y, 0.0F)
            .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).next());
        Tessellator.getInstance().draw();
        RenderSystem.enableTexture();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        session.click(mouseX, mouseY, button == 0, button == 1, Util.getMeasuringTimeMs(), this);
        return true;
    }

    @Override public void playClick() {
        this.client.getSoundManager().play((SoundInstance)PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    @Override public void openSkills() {
        this.client.openScreen(new net.donila.friend.client.skills.SkillsScreen());
    }

    @Override public void openOrder() {
        this.client.openScreen(new CraftingOrderScreen());
    }

    @Override public void openPortrait() {
        this.client.openScreen(null);
        Platform.get().sendToServer(new BoryaWindowOpen());
    }

    @Override public void pick(WheelShow.Answer answer) {
        // A server lobby can arrive before the regular closing animation finishes.
        if (answer.id().startsWith("fun_new_") || "fun_refresh".equals(answer.id())) this.client.openScreen(null);
        Platform.get().sendToServer(new WheelPick(answer.id(), this.wheel.bed()));
        if (this.client.player != null) {
            this.client.player.sendMessage((Text)new LiteralText((String)(Language.tr("Выбрано: ") + Language.tr(TrackingWheel.shownText(answer)))), true);
        }
    }

    public void tick() {
        if (session.tick(Util.getMeasuringTimeMs())) this.client.openScreen(null);
    }

    public void onClose() {
        session.leave(Util.getMeasuringTimeMs());
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (key != null && key.matchesKey(keyCode, scanCode)) {
            session.pressKey(Util.getMeasuringTimeMs());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (key != null && key.matchesKey(keyCode, scanCode)) {
            session.releaseKey();
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }
}
