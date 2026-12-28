/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import net.donila.friend.client.skills.SkillAnimation.Shard;
import net.donila.friend.client.skills.SkillReveal.Taking;
import net.donila.friend.client.skills.SkillReveal.Kind;
import net.donila.friend.client.skills.SkillReveal.Breaks;
import net.donila.friend.client.skills.SkillReveal.Unlock;
import net.donila.friend.client.skills.SkillTree.Node;

import net.donila.friend.skills.HomeSkillNetwork;
import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;

import net.minecraft.text.LiteralText;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.skills.FightProgress;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3f;
import net.minecraft.util.math.Matrix4f;

@ClientOnly
public class FightScreen
extends Screen {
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
    static final float CX = 185.0f;
    static final float CY = 122.0f;
    private static final Map<String, Identifier> PICTURE = new HashMap<String, Identifier>();
    static final Identifier FRAME_BOX = FightScreen.tr("frame");
    static final Identifier FRAME_BOX_WIDTH = FightScreen.tr("frame_wide");
    static final Identifier TABLE = FightScreen.tr("plaque");
    static final Identifier TABLE_LETTERS = FightScreen.tr("plaque_letters");
    static final Identifier TABLE_SHADOW = FightScreen.tr("plaque_shadow");
    static final Identifier HAT = FightScreen.tr("header");
    static final Identifier STEP = FightScreen.tr("steps");
    static final Identifier SHADOW_WINDOW = FightScreen.tr("window_shadow");
    static final Identifier CHAIN = FightScreen.tr("chain");
    static final Identifier TROLL = FightScreen.tr("troll");
    static final Identifier DIMMING = FightScreen.tr("backdrop");
    static final Identifier LOCK_ZERO = FightScreen.tr("lock_wall_0");
    private static final Identifier[] CORNER = new Identifier[]{FightScreen.tr("corner_tl"), FightScreen.tr("corner_tr"), FightScreen.tr("corner_bl"), FightScreen.tr("corner_br")};
    private static final Identifier LOCK = McFriend.id("container/cartography_table/locked");
    private static final Identifier SHADOW_MUG = McFriend.id("skills/branch_shadow");
    private static final Identifier EXPERIENCE_BACKGROUND = DrawableHelper.GUI_ICONS_TEXTURE;
    private static final Identifier EXPERIENCE = DrawableHelper.GUI_ICONS_TEXTURE;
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
    private final Set<String> wasOpenShort = new HashSet<String>();
    private boolean back;
    static final double SHARE_SH = 0.6;
    static final double SHARE_IN = 0.75;
    private float k = 1.0f;
    private float x0;
    private float y0;
    private double p = 1.0;
    private double mouseX = -1.0;
    private double mouseY = -1.0;
    private static final int DEPARTURE = 160;
    private static final int RETURN = 120;
    private static final int HINT_TEXT_MS = 160;
    private Framebuffer sharp;
    private static final double INSIDE = 0.015625;
    private final Deque<int[]> shears = new ArrayDeque<int[]>();
    // CPU clip rect (local coords) — GL scissor is unreliable in this 1.16.5/LWJGL setup, so
    // textures are clipped by clamping their quad + UV in кусок() instead.
    private static double[] CLIP;
    private static final Deque<double[]> CLIP_STACK = new ArrayDeque<double[]>();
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

    private static Identifier tr(String name) {
        return PICTURE.computeIfAbsent(name, i2 -> McFriend.id("textures/gui/skills/fight/" + i2 + ".png"));
    }

    static double heldDown(double x, double a, double b) { return SkillAnimation.heldDown(x, a, b); }
    static double swingIdle(double t, double a, double k, double w) { return SkillAnimation.swingIdle(t, a, k, w); }
    static int withAlpha(int argb, double a) { return SkillAnimation.withAlpha(argb, a); }

    private final SkillReveal reveal = new SkillReveal(false) {
        boolean request(String id) { return HomeSkillNetwork.buy("fight", id); }
        void syncTree() { HomeSkillNetwork.showTree("fight", FightProgress.showWall(), FightProgress.showNode()); }
        void reject() { FightScreen.z2((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS, 0.35, 0.7); }
        void soundCall() { FightScreen.this.soundCall(); }
        void soundOpens(double elapsed) { FightScreen.this.soundOpens(elapsed); }
        void soundTake(double elapsed) { FightScreen.this.soundTake(elapsed); }
        void soundUnlock(double elapsed) { FightScreen.this.soundUnlock(elapsed); }
        Node hovered() { return FightScreen.this.found(); }
    };

    public FightScreen(SkillsScreen parent) {
        super((Text)new LiteralText((String)Language.tr("Бой")));
        this.parent = parent;
        this.reveal.open();
    }

    public void resize(MinecraftClient client, int width, int height) {
        this.parent.resize(client, width, height);
        super.resize(client, width, height);
    }

    public void onClose() {
        this.back = true;
        this.client.openScreen((Screen)this.parent);
    }

    public void removed() {
        this.reveal.countedAll();
        if (this.sharp != null) {
            this.sharp.delete();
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
        return (int)Math.max(1.0, Math.floor(Math.min(0.6 * (double)window.getFramebufferWidth() / (double)sh, 0.75 * (double)window.getFramebufferHeight() / (double)in)));
    }

    private void arrangement() {
        Window window = this.client.getWindow();
        int p = FightScreen.pixelsOnPrepPoint(window, 370, 244);
        double gs = window.getScaleFactor();
        this.k = (float)((double)p / gs);
        this.x0 = (float)(Math.floor((double)(window.getFramebufferWidth() - 370 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((double)(window.getFramebufferHeight() - 244 * p) / 2.0 + (double)(3 * p)) / gs);
        this.p = p;
    }

    private double pks(double v) {
        return (double)Math.round(v * this.p) / this.p;
    }

    private Node found() {
        return this.reveal.found(this.mouseX, this.mouseY);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.arrangement();
            this.mouseX = Math.floor((mouseX - (double)this.x0) / (double)this.k);
            this.mouseY = Math.floor((mouseY - (double)this.y0) / (double)this.k);
            Node n = this.found();
            if (n != null) {
                this.reveal.take2(n, Util.getMeasuringTimeMs());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void z2(SoundEvent z2, double thunder, double height) {
        SkillSounds.sound(z2, thunder, height);
    }

    private void soundCall() {
        FightScreen.z2((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT, 0.15, 1.6 * SkillAnimation.scatter(0.05));
    }

    private void soundOpens(double t) {
        SkillAnimation.timeN(this.wasOpenShort, "уголки", 0.0, t, () -> FightScreen.z2(SoundEvents.BLOCK_CHEST_OPEN, 0.25, 1.0));
        SkillAnimation.timeN(this.wasOpenShort, "табличка", 250.0, t, () -> FightScreen.z2(SoundEvents.ENTITY_ITEM_PICKUP, 0.15, 0.8));
        for (int i = 0; i < 5; ++i) {
            int ii = i;
            SkillAnimation.timeN(this.wasOpenShort, "кружки" + i, 420.0 + (double)i * 80.0, t, () -> FightScreen.z2(SoundEvents.ENTITY_ITEM_PICKUP, 0.05, 1.0 + 0.1 * (double)ii));
        }
    }

    private void soundUnlock(double sight) {
        Unlock o = this.reveal.unlock;
        if (o.with > 0) {
            SkillAnimation.timeN(o.was, "тряска", 0.0, sight, () -> FightScreen.z2((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, 0.25, SkillAnimation.scatter(0.05)));
            SkillAnimation.timeN(o.was, "поломка", 450.0, sight, () -> FightScreen.z2(SoundEvents.ENTITY_ITEM_BREAK, 0.25, 0.9));
            SkillAnimation.timeN(o.was, "цепь", 530.0, sight, () -> FightScreen.z2(SoundEvents.BLOCK_CHEST_OPEN, 0.25, 1.0));
        }
        for (int j = 0; j < o.breaks.size(); ++j) {
            Breaks l = o.breaks.get(j);
            int jj = j;
            SkillAnimation.timeN(o.was, "узел-тряска" + j, l.t(), sight, () -> FightScreen.z2((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, 0.125, 1.25));
            SkillAnimation.timeN(o.was, "узел-ломка" + j, l.t() + 250.0, sight, () -> FightScreen.z2(SoundEvents.ENTITY_ITEM_BREAK, 0.15, 1.15 + 0.1 * (double)jj));
        }
    }

    private void soundTake(double tr) {
        Taking in = this.reveal.take;
        SkillAnimation.timeN(in.was, "взял", 0.0, tr, () -> FightScreen.z2(SoundEvents.BLOCK_SMITHING_TABLE_USE, 0.4, SkillAnimation.scatter(0.05)));
        SkillAnimation.timeN(in.was, "очко", 30.0, tr, () -> FightScreen.z2(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
    }

    public void render(MatrixStack context, int mouseX, int mouseY, float delta) {
        CLIP = null;
        CLIP_STACK.clear();
        RenderSystem.disableScissor();
        long now = Util.getMeasuringTimeMs();
        this.arrangement();
        this.mouseX = Math.floor(((float)mouseX - this.x0) / this.k);
        this.mouseY = Math.floor(((float)mouseY - this.y0) / this.k);
        this.reveal.clock(now);
        double t = this.reveal.openShort == -1L ? Double.POSITIVE_INFINITY : (double)(now - this.reveal.openShort);
        double sight = this.reveal.unlock != null && this.reveal.unlock.t0 >= 0L ? (double)(now - this.reveal.unlock.t0) : -1.0;
        double af = Double.isInfinite(t) ? 1.0 : SkillAnimation.smooth(FightScreen.heldDown(t / 300.0, 0.0, 1.0));
        this.background(context, delta, af);
        MatrixStack pose = context;
        pose.push();
        pose.translate(this.x0, this.y0, 0.0f);
        pose.scale(this.k, this.k, 1.0f);
        this.scene(context, t, sight, now);
        if (Double.isInfinite(t) && this.reveal.unlock == null && this.reveal.under != null) {
            this.hintText(context, this.reveal.under, now, ((float)this.width - this.x0) / this.k);
        }
        pose.pop();
        FightScreen.resetColor();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void background(MatrixStack g, float partialTick, double af) {
        // Same simple background as BranchScreen ("Боря"): vanilla dim, no parent
        // re-render, no blur ShaderEffect, no custom framebuffer. The post-process blur
        // left GL state (scissor) desynced and made the header banner bleed outside the
        // panel.
        this.renderBackground(g);
    }

    private static void mix() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    static void backgroundHintText(MatrixStack g, int x, int y, int w, int h) {
        Matrix4f m = g.peek().getModel();
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableTexture();
        b.begin(7, VertexFormats.POSITION_COLOR);
        int bg = -267386864;
        int light = 1347420415;
        int dark = 1344798847;
        fillGradient(m, b, x - 3, y - 4, x + w + 3, y - 3, 0, bg, bg);
        fillGradient(m, b, x - 3, y + h + 3, x + w + 3, y + h + 4, 0, bg, bg);
        fillGradient(m, b, x - 3, y - 3, x + w + 3, y + h + 3, 0, bg, bg);
        fillGradient(m, b, x - 4, y - 3, x - 3, y + h + 3, 0, bg, bg);
        fillGradient(m, b, x + w + 3, y - 3, x + w + 4, y + h + 3, 0, bg, bg);
        fillGradient(m, b, x - 3, y - 2, x - 2, y + h + 2, 0, light, dark);
        fillGradient(m, b, x + w + 2, y - 2, x + w + 3, y + h + 2, 0, light, dark);
        fillGradient(m, b, x - 3, y - 3, x + w + 3, y - 2, 0, light, light);
        fillGradient(m, b, x - 3, y + h + 2, x + w + 3, y + h + 3, 0, dark, dark);
        b.end();
        BufferRenderer.draw(b);
        RenderSystem.enableTexture();
        RenderSystem.disableBlend();
    }

    private static void piece3(MatrixStack g, Identifier tex, double x0, double y0, double x1, double y1, double u0, double v0, double u1, double v1, int tw, int th) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        if (CLIP != null) {
            double nx0 = Math.max(x0, CLIP[0]);
            double ny0 = Math.max(y0, CLIP[1]);
            double nx1 = Math.min(x1, CLIP[2]);
            double ny1 = Math.min(y1, CLIP[3]);
            if (nx1 <= nx0 || ny1 <= ny0) {
                return;
            }
            double fx0 = (nx0 - x0) / (x1 - x0);
            double fx1 = (nx1 - x0) / (x1 - x0);
            double fy0 = (ny0 - y0) / (y1 - y0);
            double fy1 = (ny1 - y0) / (y1 - y0);
            double nu0 = u0 + (u1 - u0) * fx0;
            double nu1 = u0 + (u1 - u0) * fx1;
            double nv0 = v0 + (v1 - v0) * fy0;
            double nv1 = v0 + (v1 - v0) * fy1;
            x0 = nx0; y0 = ny0; x1 = nx1; y1 = ny1;
            u0 = nu0; v0 = nv0; u1 = nu1; v1 = nv1;
        }
        FightScreen.mix();
        RenderSystem.enableTexture();
        MinecraftClient.getInstance().getTextureManager().bindTexture(tex);
        Matrix4f m = g.peek().getModel();
        float a0 = (float)(u0 / (double)tw);
        float a1 = (float)(u1 / (double)tw);
        float b0 = (float)(v0 / (double)th);
        float b1 = (float)(v1 / (double)th);
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(7, VertexFormats.POSITION_TEXTURE);
        bb.vertex(m, (float)x0, (float)y0, 0.0f).texture(a0, b0).next();
        bb.vertex(m, (float)x0, (float)y1, 0.0f).texture(a0, b1).next();
        bb.vertex(m, (float)x1, (float)y1, 0.0f).texture(a1, b1).next();
        bb.vertex(m, (float)x1, (float)y0, 0.0f).texture(a1, b0).next();
        bb.end();
        BufferRenderer.draw(bb);
    }

    static void picture2(MatrixStack g, Identifier tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
        FightScreen.piece3(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
    }

    private static void sprite(MatrixStack g, Identifier s, int x, int y, int w, int h) {
        SkillArt.sprite(g, s, x, y, w, h);
    }

    private static void flood(MatrixStack g, double x0, double y0, double x1, double y1, int argb) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        MatrixStack pose = g;
        pose.push();
        pose.translate(x0, y0, 0.0);
        pose.scale((float)(x1 - x0), (float)(y1 - y0), 1.0f);
        fill(g, 0, 0, 1, 1, argb);
        pose.pop();
    }

    private static void color2(double r, double gg, double b, double a) {
        RenderSystem.color4f((float)((float)r), (float)((float)gg), (float)((float)b), (float)((float)a));
    }

    private static void resetColor() {
        RenderSystem.color4f((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private void shears(MatrixStack g, double x0, double y0, double x1, double y1) {
        this.client.getBufferBuilders().getEntityVertexConsumers().draw();
        double lx0 = Math.min(x0, x1), ly0 = Math.min(y0, y1);
        double lx1 = Math.max(x0, x1), ly1 = Math.max(y0, y1);
        if (CLIP != null) {
            lx0 = Math.max(lx0, CLIP[0]);
            ly0 = Math.max(ly0, CLIP[1]);
            lx1 = Math.min(lx1, CLIP[2]);
            ly1 = Math.min(ly1, CLIP[3]);
        }
        CLIP_STACK.push(CLIP == null ? new double[0] : CLIP);
        CLIP = new double[]{lx0, ly0, lx1, ly1};
    }

    private void withoutShears(MatrixStack g) {
        this.client.getBufferBuilders().getEntityVertexConsumers().draw();
        if (CLIP_STACK.isEmpty()) {
            CLIP = null;
        } else {
            double[] p = CLIP_STACK.pop();
            CLIP = p.length == 0 ? null : p;
        }
    }

    private void shears(int[] r) {
        int H = this.client.getWindow().getFramebufferHeight();
        // Force a real GL scissor state change: post-processing (blur ShaderEffect) in
        // фон() can leave the scissor-test cache desynced, so enableScissor() would be a
        // no-op and elements (header banner) would bleed outside the panel.
        RenderSystem.disableScissor();
        RenderSystem.enableScissor((int)r[0], (int)(H - r[3]), (int)Math.max(0, r[2] - r[0]), (int)Math.max(0, r[3] - r[1]));
    }

    private void text(MatrixStack g, String s, double x, double y, int argb, boolean shadow) {
        if (argb >>> 24 < 4) {
            return;
        }
        MatrixStack pose = g;
        pose.push();
        pose.translate(x, y, 0.0);
        if (shadow) {
            drawStringWithShadow(g, this.textRenderer, s, 0, 0, argb);
        } else {
            this.textRenderer.draw(g, s, 0.0f, 0.0f, argb);
        }
        pose.pop();
    }

    private void traceAround(MatrixStack g, String s, double x, double y, int argb, double a) {
        int black = FightScreen.withAlpha(-16777216, a);
        this.text(g, s, x + 1.0, y, black, false);
        this.text(g, s, x - 1.0, y, black, false);
        this.text(g, s, x, y + 1.0, black, false);
        this.text(g, s, x, y - 1.0, black, false);
        this.text(g, s, x, y, FightScreen.withAlpha(argb, a), false);
    }

    /*
     * WARNING - void declaration
     */
    private void scene(MatrixStack g, double t, double sight, long now) {
        MatrixStack pose = g;
        new SkillScene<Identifier>(false, this.reveal, SHADOW_WINDOW, HAT, STEP, FRAME_BOX, CHAIN, LOCK, SHADOW_MUG) {
            void push() { pose.push(); }
            void pop() { pose.pop(); }
            void move(double x, double y, double z) { pose.translate(x, y, z); }
            void scale(float x, float y, float z) { pose.scale(x, y, z); }
            void tint(double r, double green, double b, double alpha) { color2(r, green, b, alpha); }
            void reset() { resetColor(); }
            double pixel(double value) { return pks(value); }
            void image(Identifier tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
                picture2(g, tex, x, y, w, h, u, v, uw, vh, tw, th);
            }
            void icon(Identifier tex, int x, int y, int w, int h) { sprite(g, tex, x, y, w, h); }
            void paint(double x, double y, double x1, double y1, int color) { flood(g, x, y, x1, y1, color); }
            void fillRect(int x, int y, int x1, int y1, int color) { fill(g, x, y, x1, y1, color); }
            void clip(double x, double y, double x1, double y1) { shears(g, x, y, x1, y1); }
            void unclip() { withoutShears(g); }
            void edge(double sx, double sy, double sw, double sh, double x, double y) { stripe(g, sx, sy, sw, sh, x, y); }
            void cap(int i, double x, double y) { corner(g, i, x, y); }
            void xp(double alpha) { experience(g, alpha); }
            void links(double elapsed) { linkN(g, elapsed, this); }
            Identifier ring(Node n, int growth, boolean white) { return ringShape2(n, growth, white); }
            void plaque(double x, double y) { table(g, x, y); }
            void item(String name, boolean volume, int floor, float handX, float handY, double x, double y,
                      double scale, double angle, boolean darker, double shadow, double alpha) {
                object(g, name, volume, floor, handX, handY, x, y, scale, angle, darker, shadow, alpha);
            }
            void shard(Shard o, double x, double y, boolean wall) {
                if (wall) {
                    FightScreen.picture2(g, LOCK_ZERO, x, y, 4.0, 4.0, o.u(), o.v(), 4, 4, 20, 28);
                } else {
                    push();
                    move(x, y, 0);
                    mix();
                    SkillArt.lock(g, LOCK, o.u(), o.v(), 0, 0);
                    pop();
                }
            }
            int measure(String text) { return textRenderer.getWidth(text); }
            void number(String text, double x, double y, int color, double alpha) { traceAround(g, text, x, y, color, alpha); }
        }.draw(t, sight, now);
    }

    private void stripe(MatrixStack g, double sx, double sy, double sw, double sh, double dx, double dy) {
        if (sw > 0.0 && sh > 0.0) {
            FightScreen.piece3(g, FRAME_BOX_WIDTH, this.pks(dx), this.pks(dy), this.pks(dx + sw), this.pks(dy + sh), sx, sy, sx + sw, sy + sh, 630, 504);
        }
    }

    private void corner(MatrixStack g, int i, double x, double y) {
        FightScreen.picture2(g, CORNER[i], this.pks(x), this.pks(y), 26.0, 26.0, 0, 0, 26, 26, 26, 26);
    }

    private void table(MatrixStack g, double x, double y) {
        FightScreen.picture2(g, TABLE, x, y, 72.0, 26.0, 0, 0, 72, 26, 72, 26);
        FightScreen.picture2(g, TABLE_SHADOW, x, y, 72.0, 26.0, 0, 0, 288, 104, 288, 104);
        FightScreen.picture2(g, TABLE_LETTERS, x, y, 72.0, 26.0, 0, 0, 72, 26, 72, 26);
    }

    private void experience(MatrixStack g, double a) {
        int ox = 185;
        int oy = 40;
        FightScreen.color2(1.0, 1.0, 1.0, a);
        RenderSystem.enableTexture();
        this.client.getTextureManager().bindTexture(EXPERIENCE_BACKGROUND);
        this.drawTexture(g, ox - 91, oy, 0, 64, 182, 5);
        int pW = (int)Math.floor(182.0f * FightProgress.share2());
        if (pW > 0) {
            DrawableHelper.drawTexture(g, ox - 91, oy, 0, 0.0f, 69.0f, pW, 5, 256, 256);
        }
        FightScreen.resetColor();
        String lvl = String.valueOf(FightProgress.levelN());
        this.traceAround(g, lvl, ox - this.textRenderer.getWidth(lvl) / 2 + 1, oy - 9, -8323296, a);
        int points = FightProgress.points();
        if (points > 0) {
            String so = Language.tr("Очки: ") + points;
            this.text(g, so, 353 - this.textRenderer.getWidth(so), oy - 2, FightScreen.withAlpha(-8323296, a), true);
        }
    }

    private void linkN(MatrixStack g, double t, SkillScene<?> scene) {
        this.client.getBufferBuilders().getEntityVertexConsumers().draw();
        scene.drawLinks(t);
    }

    private Identifier ringShape2(Node n, int growth, boolean white) {
        return McFriend.id("skills/fight/ring_" + n.st() + "_" + growth + (white ? "_white" : (this.reveal.kind(n) == Kind.EXISTS ? "" : "_dark")));
    }

    private void object(MatrixStack g, String name, boolean volume, int floor, float handX, float handY, double x, double y, double scale, double corner2, boolean darker, double shadow, double a) {
        Identifier tex;
        int sh;
        String dim;
        if (a <= 0.001) {
            return;
        }
        MatrixStack pose = g;
        pose.push();
        double px = (double)handX * scale;
        double py = (double)handY * scale;
        pose.translate(x + px, y + py, 0.0);
        if (corner2 != 0.0) {
            pose.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion((float)corner2));
        }
        pose.translate((double)(-floor) / 2.0 * scale - px, (double)(-floor) / 2.0 * scale - py, 0.0);
        String string = dim = darker && shadow <= 0.0 ? "_dark" : "";
        if (volume) {
            int N = (int)Math.max(1L, Math.min(8L, Math.round(this.p * scale)));
            sh = 32 * N;
            tex = FightScreen.tr("icon_" + name + "_" + N + dim);
        } else if (shadow > 0.0 && name.equals("sword_jump")) {
            sh = 192;
            tex = FightScreen.tr("icon_sword_jump_shadow");
        } else {
            sh = floor == 48 ? 192 : 128;
            tex = FightScreen.tr("icon_" + name + dim);
        }
        if (shadow > 0.0 && name.equals("sword_jump")) {
            FightScreen.color2(1.0, 1.0, 1.0, shadow / 0.6 * a);
        } else if (shadow > 0.0) {
            FightScreen.color2(0.0, 0.0, 0.0, shadow * a);
        } else {
            FightScreen.color2(1.0, 1.0, 1.0, a);
        }
        FightScreen.picture2(g, tex, 0.0, 0.0, (double)floor * scale, (double)floor * scale, 0, 0, sh, sh, sh, sh);
        FightScreen.resetColor();
        pose.pop();
    }

    private void hintText(MatrixStack g, Node n, long now, float right) {
        SkillTooltip tip = new SkillTooltip(this.reveal.rows(n, this.textRenderer::getWidth), this.textRenderer::getWidth,
            now, this.reveal.hintTextWith, (int)n.cx(), (int)n.cy(), right, Float.NEGATIVE_INFINITY);
        if (tip.scale <= 0.01F) return;
        int ox = tip.ox, ay = tip.ay, x = tip.x, y = tip.y, w = tip.w, h = tip.h;
        MatrixStack pose = g;
        pose.push();
        pose.translate((float)ox, (float)ay, 700.0f);
        pose.scale(tip.scale, tip.scale, 1.0f);
        pose.translate((float)(-ox), (float)(-ay), 0.0f);
        FightScreen.backgroundHintText(g, x, y, w, h);
        tip.draw((value, px, py, color) -> this.text(g, value, px, py, color, true), (s, px, py) -> {
            FightScreen.color2(1.0, 1.0, 1.0, s.tail2A);
            FightScreen.picture2(g, TROLL, px, py, PICTURE_SH, 12.0, 0, 0, 68, 64, 68, 64);
            FightScreen.resetColor();
        });
        pose.pop();
    }

    static {
        PICTURE_SH = Math.round(12.75f);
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

