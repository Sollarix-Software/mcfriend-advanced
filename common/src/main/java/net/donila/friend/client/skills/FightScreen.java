package net.donila.friend.client.skills;

import net.donila.friend.client.skills.SkillAnimation.Shard;
import net.donila.friend.client.skills.SkillReveal.Taking;
import net.donila.friend.client.skills.SkillReveal.Kind;
import net.donila.friend.client.skills.SkillReveal.Breaks;
import net.donila.friend.client.skills.SkillReveal.Unlock;
import net.donila.friend.client.skills.SkillTree.Node;

import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.skills.FightProgress;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiSpriteManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling.Stretch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@ClientOnly
public class FightScreen extends Screen {
    static final int OSH = 370;
    static final int SHEEP_PLURAL = 244;
    static final int F = 9;
    static final int SHP = 40;
    static final int STAKE = 70;
    static final int STEP2 = 46;
    static final int IW = 352;
    static final int IH = 226;
    static final int STOCK = 128;
    static final int TOP = 49;
    static final int DH = 10;
    static final int LOWER = 235;
    static final int TABLE_SH = 72;
    static final int TABLE_IN = 26;
    static final int CORNER2 = 26;
    static final int SQUEEZE = 14;
    static final int CHAIN_LIFTS = 16;
    static final float CX = 185.0F;
    static final float CY = 122.0F;
    private static final Map<String, ResourceLocation> PICTURE = new HashMap<>();
    static final ResourceLocation FRAME_BOX = tr("frame");
    static final ResourceLocation FRAME_BOX_WIDTH = tr("frame_wide");
    static final ResourceLocation TABLE = tr("plaque");
    static final ResourceLocation TABLE_LETTERS = tr("plaque_letters");
    static final ResourceLocation TABLE_SHADOW = tr("plaque_shadow");
    static final ResourceLocation HAT = tr("header");
    static final ResourceLocation STEP = tr("steps");
    static final ResourceLocation SHADOW_WINDOW = tr("window_shadow");
    static final ResourceLocation CHAIN = tr("chain");
    static final ResourceLocation TROLL = tr("troll");
    static final ResourceLocation DIMMING = tr("backdrop");
    static final ResourceLocation LOCK_ZERO = tr("lock_wall_0");
    private static final ResourceLocation[] CORNER = new ResourceLocation[]{tr("corner_tl"), tr("corner_tr"), tr("corner_bl"), tr("corner_br")};
    private static final ResourceLocation LOCK = ResourceLocation.withDefaultNamespace("container/cartography_table/locked");
    private static final ResourceLocation SHADOW_MUG = McFriend.id("skills/branch_shadow");
    private static final ResourceLocation EXPERIENCE_BACKGROUND = ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation EXPERIENCE = ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");
    private static final double BACKGROUND_MS = 300.0;
    private static final double CORNER_MS = 320.0;
    private static final double FLIGHT = 1.4;
    private static final double TABLE_WITH = 250.0;
    private static final double TABLE_MS = 420.0;
    private static final double STEP_WITH = 330.0;
    private static final double STEP_BETWEEN = 70.0;
    private static final double STEP_MS = 180.0;
    private static final double MUG_WITH = 420.0;
    private static final double MUG_BETWEEN = 80.0;
    private static final double ROW_BETWEEN = 30.0;
    private static final double MUG_MS = 600.0;
    private static final double SPRINGY = 1.25;
    private static final double PERIOD = 0.8;
    private static final double THUNDER_CORNER = 0.25;
    private static final double THUNDER_TABLE = 0.25;
    private static final double THUNDER_MUG = 0.1;
    private static final double THUNDER_LOCK = 0.25;
    private static final double SHAKE_MS = 450.0;
    private static final double SHAKE_STRENGTH = 1.5;
    private static final double BREAKS_MS = 900.0;
    private static final double LIFTS_MS = 900.0;
    private static final double CHAIN_ACCELERATION = 0.45;
    private static final double CHAIN_SPRINGY = 1.0;
    private static final double CHAIN_PERIOD = 0.45;
    private static final double LIGHT_N_MS = 400.0;
    private static final double LIFTS_WITH = 530.0;
    private static final double LIGHT_N_WITH = 750.0;
    private static final double NODE_WITH = 1150.0;
    private static final double SHAKE_NODE = 250.0;
    private static final double BETWEEN_LOCK = 300.0;
    private static final double BETWEEN_TAKE = 150.0;
    private static final double WEIGHT_N = 900.0;
    private static final double FLARED_MS = 760.0;
    private final SkillsScreen parent;
    private static final long BEGAN = Long.MIN_VALUE;
    private final Set<String> wasOpenShort = new HashSet<>();
    private boolean back;
    static final double SHARE_SH = 0.6;
    static final double SHARE_IN = 0.75;
    private float k = 1.0F;
    private float x0;
    private float y0;
    private double p = 1.0;
    private double mouseX = -1.0;
    private double mouseY = -1.0;
    private static final int DEPARTURE = 160;
    private static final int RETURN = 120;
    private static final int HINT_TEXT_MS = 160;
    private TextureTarget sharp;
    private static final double INSIDE = 0.015625;
    private final Deque<int[]> shears = new ArrayDeque<>();
    private static final double GROWTH_ICON = 0.12;
    static final String EASTER_EGG = "твое";
    static final String EASTER_EGG_2 = ". Нагибайся";
    static final double EASTER_EGG_WITH = 6000.0;
    static final double EASTER_EGG_WIDTH = 300.0;
    static final double EASTER_EGG_MS = 2500.0;
    static final double EASTER_EGG_2_WITH = 5000.0;
    static final double EASTER_EGG_START_2 = 7800.0;
    static final int PICTURE_IN = 12;
    static final int PICTURE_SH;
    private static final int TRANSFER = 190;

    private static ResourceLocation tr(String name) {
        return PICTURE.computeIfAbsent(name, i2 -> McFriend.id("textures/gui/skills/fight/" + i2 + ".png"));
    }

    static double heldDown(double x, double a, double b) { return SkillAnimation.heldDown(x, a, b); }
    static double swingIdle(double t, double a, double k, double w) { return SkillAnimation.swingIdle(t, a, k, w); }
    static int withAlpha(int argb, double a) { return SkillAnimation.withAlpha(argb, a); }

    private final SkillReveal reveal = new SkillReveal(false) {
        boolean request(String id) { return net.donila.friend.skills.SkillSync.request("fight", id); }
        void syncTree() {  }
        void reject() { z2((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.35, 0.7); }
        void soundCall() { FightScreen.this.soundCall(); }
        void soundOpens(double elapsed) { FightScreen.this.soundOpens(elapsed); }
        void soundTake(double elapsed) { FightScreen.this.soundTake(elapsed); }
        void soundUnlock(double elapsed) { FightScreen.this.soundUnlock(elapsed); }
        Node hovered() { return FightScreen.this.found(); }
    };

    public FightScreen(SkillsScreen parent) {
        super(Component.literal(Language.tr("Бой")));
        this.parent = parent;
        this.reveal.open();
    }

    public void resize(Minecraft client, int width, int height) {
        this.parent.resize(client, width, height);
        super.resize(client, width, height);
    }

    public void onClose() {
        this.back = true;
        this.minecraft.setScreen(this.parent);
    }

    public void removed() {
        this.reveal.countedAll();
        if (this.sharp != null) {
            this.sharp.destroyBuffers();
            this.sharp = null;
        }

        if (!this.back) {
            this.parent.release2();
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    static int pixelsOnPrepPoint(Window window, int sh, int in) {
        return (int)Math.max(1.0, Math.floor(Math.min(0.6 * window.getWidth() / sh, 0.75 * window.getHeight() / in)));
    }

    private void arrangement() {
        Window window = this.minecraft.getWindow();
        int p = pixelsOnPrepPoint(window, 370, 244);
        double gs = window.getGuiScale();
        this.k = (float)(p / gs);
        this.x0 = (float)(Math.floor((window.getWidth() - 370 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((window.getHeight() - 244 * p) / 2.0 + 3 * p) / gs);
        this.p = p;
    }

    private double pks(double v) {
        return Math.round(v * this.p) / this.p;
    }

    private Node found() {
        return this.reveal.found(this.mouseX, this.mouseY);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.arrangement();
            this.mouseX = Math.floor((mouseX - this.x0) / this.k);
            this.mouseY = Math.floor((mouseY - this.y0) / this.k);
            Node n = this.found();
            if (n != null) {
                this.reveal.take2(n, Util.getMillis());
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void z2(SoundEvent z2, double thunder, double height) {
        SkillSounds.sound(z2, thunder, height);
    }

    private void soundCall() {
        z2((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 0.15, 1.6 * SkillAnimation.scatter(0.05));
    }

    private void soundOpens(double t) {
        SkillAnimation.timeN(this.wasOpenShort, "уголки", 0.0, t, () -> z2(SoundEvents.VAULT_OPEN_SHUTTER, 0.25, 1.0));
        SkillAnimation.timeN(this.wasOpenShort, "табличка", 250.0, t, () -> z2(SoundEvents.ITEM_PICKUP, 0.15, 0.8));

        for (int i = 0; i < 5; i++) {
            int ii = i;
            SkillAnimation.timeN(this.wasOpenShort, "кружки" + i, 420.0 + i * 80.0, t, () -> z2(SoundEvents.ITEM_PICKUP, 0.05, 1.0 + 0.1 * ii));
        }
    }

    private void soundUnlock(double sight) {
        Unlock o = this.reveal.unlock;
        if (o.with > 0) {
            SkillAnimation.timeN(o.was, "тряска", 0.0, sight, () -> z2((SoundEvent)SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.25, SkillAnimation.scatter(0.05)));
            SkillAnimation.timeN(o.was, "поломка", 450.0, sight, () -> z2(SoundEvents.ITEM_BREAK, 0.25, 0.9));
            SkillAnimation.timeN(o.was, "цепь", 530.0, sight, () -> z2(SoundEvents.VAULT_OPEN_SHUTTER, 0.25, 1.0));
        }

        for (int j = 0; j < o.breaks.size(); j++) {
            Breaks l = o.breaks.get(j);
            int jj = j;
            SkillAnimation.timeN(o.was, "узел-тряска" + j, l.t(), sight, () -> z2((SoundEvent)SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.125, 1.25));
            SkillAnimation.timeN(o.was, "узел-ломка" + j, l.t() + 250.0, sight, () -> z2(SoundEvents.ITEM_BREAK, 0.15, 1.15 + 0.1 * jj));
        }
    }

    private void soundTake(double tr) {
        Taking in = this.reveal.take;
        SkillAnimation.timeN(in.was, "взял", 0.0, tr, () -> z2(SoundEvents.SMITHING_TABLE_USE, 0.4, SkillAnimation.scatter(0.05)));
        SkillAnimation.timeN(in.was, "очко", 30.0, tr, () -> z2(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        this.arrangement();
        this.mouseX = Math.floor((mouseX - this.x0) / this.k);
        this.mouseY = Math.floor((mouseY - this.y0) / this.k);
        this.reveal.clock(now);
        double t = this.reveal.openShort == -1L ? Double.POSITIVE_INFINITY : now - this.reveal.openShort;
        double sight = this.reveal.unlock != null && this.reveal.unlock.t0 >= 0L ? now - this.reveal.unlock.t0 : -1.0;
        double af = Double.isInfinite(t) ? 1.0 : SkillAnimation.smooth(heldDown(t / 300.0, 0.0, 1.0));
        this.background(context, delta, af);
        PoseStack pose = context.pose();
        pose.pushPose();
        pose.translate(this.x0, this.y0, 0.0F);
        pose.scale(this.k, this.k, 1.0F);
        this.scene(context, t, sight, now);
        if (Double.isInfinite(t) && this.reveal.unlock == null && this.reveal.under != null) {
            this.hintText(context, this.reveal.under, now, (this.width - this.x0) / this.k);
        }

        pose.popPose();
        resetColor();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void background(GuiGraphics g, float partialTick, double af) {
        this.parent.render(g, -10000, -10000, partialTick);
        g.flush();
        // Keep the parent as a backdrop, including its model, but discard its depth.
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderTarget world3 = this.minecraft.getMainRenderTarget();
        boolean melt = af < 1.0;
        if (melt) {
            if (this.sharp == null || this.sharp.width != world3.width || this.sharp.height != world3.height) {
                if (this.sharp != null) {
                    this.sharp.destroyBuffers();
                }

                this.sharp = new TextureTarget(world3.width, world3.height, false, Minecraft.ON_OSX);
            }

            GlStateManager._glBindFramebuffer(36008, world3.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, this.sharp.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, world3.width, world3.height, 0, 0, world3.width, world3.height, 16384, 9728);
            this.sharp.bindWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(16384, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);
        } else if (this.sharp != null) {
            this.sharp.destroyBuffers();
            this.sharp = null;
        }

        this.minecraft.gameRenderer.processBlurEffect(partialTick);
        world3.bindWrite(false);
        picture2(g, DIMMING, 0.0, 0.0, this.width, this.height, 0, 0, 512, 288, 512, 288);
        if (melt) {
            mix();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, this.sharp.getColorTextureId());
            Matrix4f m = g.pose().last().pose();
            float a = (float)(1.0 - af);
            BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bb.addVertex(m, 0.0F, 0.0F, 0.0F).setUv(0.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(m, 0.0F, this.height, 0.0F).setUv(0.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(m, this.width, this.height, 0.0F).setUv(1.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(m, this.width, 0.0F, 0.0F).setUv(1.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, a);
            BufferUploader.drawWithShader(bb.buildOrThrow());
        }
    }

    private static void mix() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void piece3(
        GuiGraphics g, ResourceLocation tex, double x0, double y0, double x1, double y1, double u0, double v0, double u1, double v1, int tw, int th
    ) {
        if (!(x1 <= x0) && !(y1 <= y0)) {
            mix();
            RenderSystem.setShaderTexture(0, tex);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            Matrix4f m = g.pose().last().pose();
            float a0 = (float)(u0 / tw);
            float a1 = (float)(u1 / tw);
            float b0 = (float)(v0 / th);
            float b1 = (float)(v1 / th);
            BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            bb.addVertex(m, (float)x0, (float)y0, 0.0F).setUv(a0, b0);
            bb.addVertex(m, (float)x0, (float)y1, 0.0F).setUv(a0, b1);
            bb.addVertex(m, (float)x1, (float)y1, 0.0F).setUv(a1, b1);
            bb.addVertex(m, (float)x1, (float)y0, 0.0F).setUv(a1, b0);
            BufferUploader.drawWithShader(bb.buildOrThrow());
        }
    }

    static void picture2(GuiGraphics g, ResourceLocation tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
        piece3(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
    }

    private static void sprite(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h) {
        GuiSpriteManager atlas = Minecraft.getInstance().getGuiSprites();
        TextureAtlasSprite sp = atlas.getSprite(s);
        if (!(atlas.getSpriteScaling(sp) instanceof Stretch)) {
            mix();
            g.blitSprite(s, x, y, w, h);
        } else {
            double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
            double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
            piece3(g, sp.atlasLocation(), x, y, x + w, y + h, sp.getU0() + du, sp.getV0() + dv, sp.getU1() - du, sp.getV1() - dv, 1, 1);
        }
    }

    private static void spriteFromTheLeft(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h, int parts2) {
        TextureAtlasSprite sp = Minecraft.getInstance().getGuiSprites().getSprite(s);
        double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
        double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
        double u1 = parts2 >= w ? sp.getU1() - du : sp.getU0() + (sp.getU1() - sp.getU0()) * parts2 / w;
        piece3(g, sp.atlasLocation(), x, y, x + Math.min(parts2, w), y + h, sp.getU0() + du, sp.getV0() + dv, u1, sp.getV1() - dv, 1, 1);
    }

    private static void flood(GuiGraphics g, double x0, double y0, double x1, double y1, int argb) {
        if (!(x1 <= x0) && !(y1 <= y0)) {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x0, y0, 0.0);
            pose.scale((float)(x1 - x0), (float)(y1 - y0), 1.0F);
            g.fill(0, 0, 1, 1, argb);
            pose.popPose();
        }
    }

    private static void color2(double r, double gg, double b, double a) {
        RenderSystem.setShaderColor((float)r, (float)gg, (float)b, (float)a);
    }

    private static void resetColor() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void shears(GuiGraphics g, double x0, double y0, double x1, double y1) {
        g.flush();
        Matrix4f m = g.pose().last().pose();
        Vector3f a = m.transformPosition((float)x0, (float)y0, 0.0F, new Vector3f());
        Vector3f b = m.transformPosition((float)x1, (float)y1, 0.0F, new Vector3f());
        double s = this.minecraft.getWindow().getGuiScale();
        int[] r = new int[]{
            (int)Math.round(Math.min(a.x, b.x) * s),
            (int)Math.round(Math.min(a.y, b.y) * s),
            (int)Math.round(Math.max(a.x, b.x) * s),
            (int)Math.round(Math.max(a.y, b.y) * s)
        };
        int[] above = this.shears.peek();
        if (above != null) {
            r = new int[]{Math.max(r[0], above[0]), Math.max(r[1], above[1]), Math.min(r[2], above[2]), Math.min(r[3], above[3])};
        }

        this.shears.push(r);
        this.shears(r);
    }

    private void withoutShears(GuiGraphics g) {
        g.flush();
        this.shears.pop();
        int[] above = this.shears.peek();
        if (above == null) {
            RenderSystem.disableScissor();
        } else {
            this.shears(above);
        }
    }

    private void shears(int[] r) {
        int H = this.minecraft.getWindow().getHeight();
        RenderSystem.enableScissor(r[0], H - r[3], Math.max(0, r[2] - r[0]), Math.max(0, r[3] - r[1]));
    }

    private void text(GuiGraphics g, String s, double x, double y, int argb, boolean shadow) {
        if (argb >>> 24 >= 4) {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x, y, 0.0);
            g.drawString(this.font, s, 0, 0, argb, shadow);
            pose.popPose();
        }
    }

    private void traceAround(GuiGraphics g, String s, double x, double y, int argb, double a) {
        int black = withAlpha(-16777216, a);
        this.text(g, s, x + 1.0, y, black, false);
        this.text(g, s, x - 1.0, y, black, false);
        this.text(g, s, x, y + 1.0, black, false);
        this.text(g, s, x, y - 1.0, black, false);
        this.text(g, s, x, y, withAlpha(argb, a), false);
    }

    private void scene(GuiGraphics g, double t, double sight, long now) {
        PoseStack pose = g.pose();
        new SkillScene<ResourceLocation>(false, this.reveal, SHADOW_WINDOW, HAT, STEP, FRAME_BOX, CHAIN, LOCK, SHADOW_MUG) {
            void push() { pose.pushPose(); }
            void pop() { pose.popPose(); }
            void move(double x, double y, double z) { pose.translate(x, y, z); }
            void scale(float x, float y, float z) { pose.scale(x, y, z); }
            void tint(double r, double green, double b, double alpha) { color2(r, green, b, alpha); }
            void reset() { resetColor(); }
            double pixel(double value) { return pks(value); }
            void image(ResourceLocation tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
                picture2(g, tex, x, y, w, h, u, v, uw, vh, tw, th);
            }
            void icon(ResourceLocation tex, int x, int y, int w, int h) { sprite(g, tex, x, y, w, h); }
            void paint(double x, double y, double x1, double y1, int color) { flood(g, x, y, x1, y1, color); }
            void fillRect(int x, int y, int x1, int y1, int color) { g.fill(x, y, x1, y1, color); }
            void clip(double x, double y, double x1, double y1) { shears(g, x, y, x1, y1); }
            void unclip() { withoutShears(g); }
            void edge(double sx, double sy, double sw, double sh, double x, double y) { stripe(g, sx, sy, sw, sh, x, y); }
            void cap(int i, double x, double y) { corner(g, i, x, y); }
            void xp(double alpha) { experience(g, alpha); }
            void links(double elapsed) { linkN(g, elapsed, this); }
            ResourceLocation ring(Node n, int growth, boolean white) { return ringShape2(n, growth, white); }
            void plaque(double x, double y) { table(g, x, y); }
            void item(String name, boolean volume, int floor, float handX, float handY, double x, double y,
                      double scale, double angle, boolean darker, double shadow, double alpha) {
                object(g, name, volume, floor, handX, handY, x, y, scale, angle, darker, shadow, alpha);
            }
            void shard(Shard o, double x, double y, boolean wall) {
                if (wall) {
                    picture2(g, LOCK_ZERO, x, y, 4.0, 4.0, o.u(), o.v(), 4, 4, 20, 28);
                } else {
                    push();
                    move(x, y, 0);
                    mix();
                    g.blitSprite(LOCK, 10, 14, o.u(), o.v(), 0, 0, 2, 2);
                    pop();
                }
            }
            int measure(String text) { return font.width(text); }
            void number(String text, double x, double y, int color, double alpha) { traceAround(g, text, x, y, color, alpha); }
        }.draw(t, sight, now);
    }

    private void stripe(GuiGraphics g, double sx, double sy, double sw, double sh, double dx, double dy) {
        if (sw > 0.0 && sh > 0.0) {
            piece3(g, FRAME_BOX_WIDTH, this.pks(dx), this.pks(dy), this.pks(dx + sw), this.pks(dy + sh), sx, sy, sx + sw, sy + sh, 630, 504);
        }
    }

    private void corner(GuiGraphics g, int i, double x, double y) {
        picture2(g, CORNER[i], this.pks(x), this.pks(y), 26.0, 26.0, 0, 0, 26, 26, 26, 26);
    }

    private void table(GuiGraphics g, double x, double y) {
        picture2(g, TABLE, x, y, 72.0, 26.0, 0, 0, 72, 26, 72, 26);
        if (Language.isRussian()) {
            // The shadow picture is only the shadow of the letters "Бой".
            picture2(g, TABLE_SHADOW, x, y, 72.0, 26.0, 0, 0, 288, 104, 288, 104);
            picture2(g, TABLE_LETTERS, x, y, 72.0, 26.0, 0, 0, 72, 26, 72, 26);
        } else {
            g.drawCenteredString(this.font, this.title, (int)Math.round(x + 36), (int)Math.round(y + 9), 0xFFFFFFFF);
            g.flush();
        }
    }

    private void experience(GuiGraphics g, double a) {
        int ox = 185;
        int oy = 40;
        color2(1.0, 1.0, 1.0, a);
        sprite(g, EXPERIENCE_BACKGROUND, ox - 91, oy, 182, 5);
        int pW = (int)Math.floor(182.0F * FightProgress.share2());
        if (pW > 0) {
            spriteFromTheLeft(g, EXPERIENCE, ox - 91, oy, 182, 5, pW);
        }

        resetColor();
        String lvl = String.valueOf(FightProgress.levelN());
        this.traceAround(g, lvl, ox - this.font.width(lvl) / 2 + 1, oy - 9, -8323296, a);
        int points = FightProgress.points();
        if (points > 0) {
            String so = Language.tr("Очки: ") + points;
            this.text(g, so, 353 - this.font.width(so), oy - 2, withAlpha(-8323296, a), true);
        }
    }

    private void linkN(GuiGraphics g, double t, SkillScene<?> scene) {
        g.drawManaged(() -> {
            scene.drawLinks(t);
        });
    }

    private ResourceLocation ringShape2(Node n, int growth, boolean white) {
        return McFriend.id("skills/fight/ring_" + n.st() + "_" + growth + (white ? "_white" : (this.reveal.kind(n) == Kind.EXISTS ? "" : "_dark")));
    }

    private void object(
        GuiGraphics g,
        String name,
        boolean volume,
        int floor,
        float handX,
        float handY,
        double x,
        double y,
        double scale,
        double corner2,
        boolean darker,
        double shadow,
        double a
    ) {
        if (!(a <= 0.001)) {
            PoseStack pose = g.pose();
            pose.pushPose();
            double px = handX * scale;
            double py = handY * scale;
            pose.translate(x + px, y + py, 0.0);
            if (corner2 != 0.0) {
                pose.mulPose(Axis.ZP.rotationDegrees((float)corner2));
            }

            pose.translate(-floor / 2.0 * scale - px, -floor / 2.0 * scale - py, 0.0);
            String dim = darker && shadow <= 0.0 ? "_dark" : "";
            ResourceLocation tex;
            int sh;
            if (volume) {
                int N = (int)Math.max(1L, Math.min(8L, Math.round(this.p * scale)));
                sh = 32 * N;
                tex = tr("icon_" + name + "_" + N + dim);
            } else if (shadow > 0.0 && name.equals("sword_jump")) {
                sh = 192;
                tex = tr("icon_sword_jump_shadow");
            } else {
                sh = floor == 48 ? 192 : 128;
                tex = tr("icon_" + name + dim);
            }

            if (shadow > 0.0 && name.equals("sword_jump")) {
                color2(1.0, 1.0, 1.0, shadow / 0.6 * a);
            } else if (shadow > 0.0) {
                color2(0.0, 0.0, 0.0, shadow * a);
            } else {
                color2(1.0, 1.0, 1.0, a);
            }

            picture2(g, tex, 0.0, 0.0, floor * scale, floor * scale, 0, 0, sh, sh, sh, sh);
            resetColor();
            pose.popPose();
        }
    }

    private void hintText(GuiGraphics g, Node n, long now, float right) {
        SkillTooltip tip = new SkillTooltip(this.reveal.rows(n, this.font::width), this.font::width,
            now, this.reveal.hintTextWith, (int)n.cx(), (int)n.cy(), right, Float.NEGATIVE_INFINITY);
        if (tip.scale <= 0.01F) return;
        int ox = tip.ox, ay = tip.ay, x = tip.x, y = tip.y, w = tip.w, h = tip.h;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(ox, ay, 700.0F);
        pose.scale(tip.scale, tip.scale, 1.0F);
        pose.translate(-ox, -ay, 0.0F);
        TooltipRenderUtil.renderTooltipBackground(g, x, y, w, h, 0);
        tip.draw((value, px, py, color) -> this.text(g, value, px, py, color, true), (s, px, py) -> {
            color2(1.0, 1.0, 1.0, s.tail2A);
            picture2(g, TROLL, px, py, PICTURE_SH, 12.0, 0, 0, 68, 64, 68, 64);
            resetColor();
        });
        pose.popPose();
    }

    static {

        PICTURE_SH = Math.round(12.75F);
    }

    @ClientOnly
    static final class TextRow {
        final String t;
        final int c;
        String tail;
        String tail2;
        double width;
        double tailA;
        double wider2;
        double tail2A;

        TextRow(String t, int c) {
            this.t = Language.tr(t);
            this.c = c;
        }
    }

}
