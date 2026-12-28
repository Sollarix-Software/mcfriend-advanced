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
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.client.skills.FightScreen;
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.skills.MineProgress;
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
public class MineScreen
extends Screen {
    static final int OSH = 376;
    static final int SHEEP_PLURAL = 250;
    static final int F = 12;
    static final int SHP = 40;
    static final int STAKE = 70;
    static final int STEP2 = 46;
    static final int IW = 352;
    static final int IH = 226;
    static final int STOCK = 128;
    static final int TOP = 52;
    static final int DH = 13;
    static final int LOWER = 238;
    static final int TABLE_SH = 144;
    static final int TABLE_IN = 26;
    static final int CORNER2 = 30;
    static final int SQUEEZE = 14;
    static final int CHAIN_LIFTS = 16;
    static final int BRACKET = 7;
    static final int LEDGE_TOP = 6;
    static final int SHELF = 25;
    static final int RAILS_WITH_TOP = 4;
    static final int RAILS_FLOOR = 4;
    static final int RAILS_OFF_FROM_EDGE = 74;
    static final double RAILS_SHADOW_DH = 1.0;
    static final float CX = 188.0f;
    static final float CY = 125.0f;
    private static final Map<String, Identifier> PICTURE = new HashMap<String, Identifier>();
    static final Identifier FRAME_BOX = MineScreen.tr("frame");
    static final Identifier FRAME_BOX_WIDTH = MineScreen.tr("frame_wide");
    static final Identifier TABLE = MineScreen.tr("plaque");
    static final Identifier TABLE_LETTERS = MineScreen.tr("plaque_letters");
    static final Identifier TABLE_SHADOW = MineScreen.tr("plaque_shadow");
    static final Identifier HAT = MineScreen.tr("header");
    static final Identifier STEP = MineScreen.tr("steps");
    static final Identifier SHADOW_WINDOW = MineScreen.tr("window_shadow");
    static final Identifier BRACKET_RACK = MineScreen.tr("bracket_post");
    static final Identifier BRACKET_BEAM = MineScreen.tr("bracket_beam");
    static final Identifier RAILS_L = MineScreen.tr("rails_left");
    static final Identifier RAILS_P = MineScreen.tr("rails_right");
    static final Identifier SHADOW_RAILS_L = MineScreen.tr("rails_shadow_left");
    static final Identifier SHADOW_RAILS_P = MineScreen.tr("rails_shadow_right");
    static final Identifier LEDGE_LOWER = MineScreen.tr("ledge_low");
    static final Identifier LEDGE_PLANK = MineScreen.tr("ledge_top");
    static final Identifier LANTERN = MineScreen.tr("lantern");
    static final Identifier LIGHT_N = MineScreen.tr("lantern_light");
    static final Identifier CORE = MineScreen.tr("lantern_core");
    static final Identifier CHAIN = MineScreen.fight("chain");
    static final Identifier TROLL = MineScreen.fight("troll");
    static final Identifier DIMMING = MineScreen.fight("backdrop");
    static final Identifier LOCK_ZERO = MineScreen.fight("lock_wall_0");
    private static final Identifier[] CORNER = new Identifier[]{MineScreen.tr("corner_tl"), MineScreen.tr("corner_tr"), MineScreen.tr("corner_bl"), MineScreen.tr("corner_br")};
    private static final Identifier LOCK = McFriend.id("container/cartography_table/locked");
    private static final Identifier SHADOW_MUG = McFriend.id("skills/branch_shadow");
    private static final Identifier EXPERIENCE_BACKGROUND = DrawableHelper.GUI_ICONS_TEXTURE;
    private static final Identifier EXPERIENCE = DrawableHelper.GUI_ICONS_TEXTURE;
    private static final int SHADOW_SH = 832;
    private static final int SHADOW_IN = 580;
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
    // CPU clip rect (local coords) — GL scissor is unreliable in this 1.16.5/LWJGL setup.
    private static double[] CLIP;
    private static final Deque<double[]> CLIP_STACK = new ArrayDeque<double[]>();
    private static final double GROWTH_ICON = 0.12;
    private final LanternMotion lamps = new LanternMotion();
    private static final int TRANSFER = 190;

    private static Identifier tr(String name) {
        return PICTURE.computeIfAbsent(name, i2 -> McFriend.id("textures/gui/skills/mine/" + i2 + ".png"));
    }

    private static Identifier fight(String name) {
        return McFriend.id("textures/gui/skills/fight/" + name + ".png");
    }

    private final SkillReveal reveal = new SkillReveal(true) {
        boolean request(String id) { return HomeSkillNetwork.buy("mine", id); }
        void syncTree() { HomeSkillNetwork.showTree("mine", MineProgress.showWall(), MineProgress.showNode()); }
        void reject() { MineScreen.z2((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS, 0.35, 0.7); }
        void soundCall() { MineScreen.this.soundCall(); }
        void soundOpens(double elapsed) { MineScreen.this.soundOpens(elapsed); }
        void soundTake(double elapsed) { MineScreen.this.soundTake(elapsed); }
        void soundUnlock(double elapsed) { MineScreen.this.soundUnlock(elapsed); }
        Node hovered() { return MineScreen.this.found(); }
        void showPickaxe() {
            MineProgress.showPickaxe();
            HomeSkillNetwork.notice(HomeSkillNetwork.Notice.PICKAXE);
        }
    };

    public MineScreen(SkillsScreen parent) {
        super((Text)new LiteralText((String)Language.tr("Шахта")));
        this.parent = parent;
        this.reveal.open();
        MineProgress.windowMineOpens();
        HomeSkillNetwork.notice(HomeSkillNetwork.Notice.WINDOW);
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

    private void arrangement() {
        Window window = this.client.getWindow();
        int p = FightScreen.pixelsOnPrepPoint(window, 376, 250);
        double gs = window.getScaleFactor();
        this.k = (float)((double)p / gs);
        this.x0 = (float)(Math.floor((double)(window.getFramebufferWidth() - 376 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((double)(window.getFramebufferHeight() - 250 * p) / 2.0 + (double)(3 * p)) / gs);
        this.p = p;
    }

    private double pks(double v) {
        return (double)Math.round(v * this.p) / this.p;
    }

    private Node found() {
        return this.lamps.grip < 0 ? this.reveal.found(this.mouseX, this.mouseY) : null;
    }

    private void mouse(double mouseX, double mouseY) {
        this.arrangement();
        this.mouseX = Math.floor((mouseX - (double)this.x0) / (double)this.k);
        this.mouseY = Math.floor((mouseY - (double)this.y0) / (double)this.k);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int i;
            this.mouse(mouseX, mouseY);
            if ((i = this.lamps.hit(this.reveal.openShort, this.reveal.unlock != null, this.mouseX, this.mouseY)) >= 0) {
                this.lamps.grip = i;
                this.reveal.under = null;
                this.reveal.pointAt(null, Util.getMeasuringTimeMs());
                return true;
            }
            Node n = this.found();
            if (n != null) {
                this.reveal.take2(n, Util.getMeasuringTimeMs());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.lamps.grip >= 0) {
            this.mouse(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.lamps.grip >= 0) {
            this.lamps.grip = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private static void z2(SoundEvent z2, double thunder, double height) {
        SkillSounds.sound(z2, thunder, height);
    }

    private void soundCall() {
        MineScreen.z2((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT, 0.15, 1.6 * SkillAnimation.scatter(0.05));
    }

    private void soundOpens(double t) {
        SkillAnimation.timeN(this.wasOpenShort, "уголки", 0.0, t, () -> MineScreen.z2(SoundEvents.BLOCK_CHEST_OPEN, 0.25, 1.0));
        SkillAnimation.timeN(this.wasOpenShort, "табличка", 250.0, t, () -> MineScreen.z2(SoundEvents.ENTITY_ITEM_PICKUP, 0.15, 0.8));
        for (int i = 0; i < 5; ++i) {
            int ii = i;
            SkillAnimation.timeN(this.wasOpenShort, "кружки" + i, 420.0 + (double)i * 80.0, t, () -> MineScreen.z2(SoundEvents.ENTITY_ITEM_PICKUP, 0.05, 1.0 + 0.1 * (double)ii));
        }
    }

    private void soundUnlock(double sight) {
        Unlock o = this.reveal.unlock;
        if (o.with > 0) {
            SkillAnimation.timeN(o.was, "тряска", 0.0, sight, () -> MineScreen.z2((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, 0.25, SkillAnimation.scatter(0.05)));
            SkillAnimation.timeN(o.was, "поломка", 450.0, sight, () -> MineScreen.z2(SoundEvents.ENTITY_ITEM_BREAK, 0.25, 0.9));
            SkillAnimation.timeN(o.was, "цепь", 530.0, sight, () -> MineScreen.z2(SoundEvents.BLOCK_CHEST_OPEN, 0.25, 1.0));
        }
        for (int j = 0; j < o.breaks.size(); ++j) {
            Breaks l = o.breaks.get(j);
            int jj = j;
            SkillAnimation.timeN(o.was, "узел-тряска" + j, l.t(), sight, () -> MineScreen.z2((SoundEvent)SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, 0.125, 1.25));
            SkillAnimation.timeN(o.was, "узел-ломка" + j, l.t() + 250.0, sight, () -> MineScreen.z2(SoundEvents.ENTITY_ITEM_BREAK, 0.15, 1.15 + 0.1 * (double)jj));
        }
    }

    private void soundTake(double tr) {
        Taking in = this.reveal.take;
        SkillAnimation.timeN(in.was, "взял", 0.0, tr, () -> MineScreen.z2(SoundEvents.BLOCK_SMITHING_TABLE_USE, 0.4, SkillAnimation.scatter(0.05)));
        SkillAnimation.timeN(in.was, "очко", 30.0, tr, () -> MineScreen.z2(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
    }

    public void render(MatrixStack context, int mouseX, int mouseY, float delta) {
        CLIP = null;
        CLIP_STACK.clear();
        RenderSystem.disableScissor();
        long now = Util.getMeasuringTimeMs();
        this.arrangement();
        if (this.lamps.grip < 0) {
            this.mouseX = Math.floor(((float)mouseX - this.x0) / this.k);
            this.mouseY = Math.floor(((float)mouseY - this.y0) / this.k);
        }
        this.reveal.clock(now);
        this.lamps.step(now, this.reveal.openShort, this.mouseX, this.mouseY);
        double t = this.reveal.openShort == -1L ? Double.POSITIVE_INFINITY : (double)(now - this.reveal.openShort);
        double sight = this.reveal.unlock != null && this.reveal.unlock.t0 >= 0L ? (double)(now - this.reveal.unlock.t0) : -1.0;
        double af = Double.isInfinite(t) ? 1.0 : SkillAnimation.smooth(SkillAnimation.heldDown(t / 300.0, 0.0, 1.0));
        this.background(context, delta, af);
        MatrixStack pose = context;
        pose.push();
        pose.translate(this.x0, this.y0, 0.0f);
        pose.scale(this.k, this.k, 1.0f);
        this.scene(context, t, sight, now);
        if (Double.isInfinite(t) && this.reveal.unlock == null && this.reveal.under != null) {
            this.hintText(context, this.reveal.under, now, ((float)this.width - this.x0) / this.k, -this.y0 / this.k);
        }
        pose.pop();
        MineScreen.resetColor();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void background(MatrixStack g, float partialTick, double af) {
        // Same simple background as BranchScreen/FightScreen: vanilla dim, no parent
        // re-render, no blur ShaderEffect, no custom framebuffer.
        this.renderBackground(g);
    }

    private static void mix() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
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
        MineScreen.mix();
        RenderSystem.enableTexture();
        MinecraftClient.getInstance().getTextureManager().bindTexture(tex);
        MineScreen.quad(g, x0, y0, x1, y1, (float)(u0 / (double)tw), (float)(v0 / (double)th), (float)(u1 / (double)tw), (float)(v1 / (double)th));
    }

    private static void quad(MatrixStack g, double x0, double y0, double x1, double y1, float a0, float b0, float a1, float b1) {
        Matrix4f m = g.peek().getModel();
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(7, VertexFormats.POSITION_TEXTURE);
        bb.vertex(m, (float)x0, (float)y0, 0.0f).texture(a0, b0).next();
        bb.vertex(m, (float)x0, (float)y1, 0.0f).texture(a0, b1).next();
        bb.vertex(m, (float)x1, (float)y1, 0.0f).texture(a1, b1).next();
        bb.vertex(m, (float)x1, (float)y0, 0.0f).texture(a1, b0).next();
        bb.end();
        BufferRenderer.draw(bb);
    }

    private static void picture2(MatrixStack g, Identifier tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
        MineScreen.piece3(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
    }

    private static void goals(MatrixStack g, Identifier tex, double x, double y, int w, int h) {
        MineScreen.picture2(g, tex, x, y, w, h, 0, 0, w, h, w, h);
    }

    private static void lightN(MatrixStack g, Identifier tex, double x0, double y0, double x1, double y1) {
        RenderSystem.enableBlend();
        RenderSystem.enableTexture();
        MinecraftClient.getInstance().getTextureManager().bindTexture(tex);
        RenderSystem.blendFuncSeparate((GlStateManager.SrcFactor)GlStateManager.SrcFactor.ONE, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR, (GlStateManager.SrcFactor)GlStateManager.SrcFactor.ZERO, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE);
        MineScreen.quad(g, x0, y0, x1, y1, 0.0f, 0.0f, 1.0f, 1.0f);
        RenderSystem.defaultBlendFunc();
    }

    private static void sprite(MatrixStack g, Identifier s, int x, int y, int w, int h) {
        SkillArt.sprite(g, s, x, y, w, h);
    }

    private static void spriteFromTheLeft(MatrixStack g, Identifier s, int x, int y, int w, int h, int parts2) {
        SkillArt.sprite(g, s, x, y, Math.min(parts2, w), h);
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
        int black = SkillAnimation.withAlpha(-16777216, a);
        this.text(g, s, x + 1.0, y, black, false);
        this.text(g, s, x - 1.0, y, black, false);
        this.text(g, s, x, y + 1.0, black, false);
        this.text(g, s, x, y - 1.0, black, false);
        this.text(g, s, x, y, SkillAnimation.withAlpha(argb, a), false);
    }

    /*
     * WARNING - void declaration
     */
    private void scene(MatrixStack g, double t, double sight, long now) {
        MatrixStack pose = g;
        new SkillScene<Identifier>(true, this.reveal, SHADOW_WINDOW, HAT, STEP, FRAME_BOX, CHAIN, LOCK, SHADOW_MUG) {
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
                object(g, name, handX, handY, x, y, scale, angle, darker, shadow, alpha);
            }
            void shard(Shard o, double x, double y, boolean wall) {
                if (wall) {
                    MineScreen.picture2(g, LOCK_ZERO, x, y, 4.0, 4.0, o.u(), o.v(), 4, 4, 20, 28);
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
            void rails(double x, double w, double ix, double iy, double iw, double ih) {
                railsInHat(g, x, w, ix, iy, iw, ih);
                ledgeHat(g, iy);
            }
            void brackets(double x, double y, double w, double h) { bracket(g, x, y, w, h); }
            void lantern(double x, double y, double w, double h) {
                drawPicLantern(g, x, y, w, h);
            }
        }.draw(t, sight, now);
    }

    private void stripe(MatrixStack g, double sx, double sy, double sw, double sh, double dx, double dy) {
        if (sw > 0.0 && sh > 0.0) {
            MineScreen.piece3(g, FRAME_BOX_WIDTH, this.pks(dx), this.pks(dy), this.pks(dx + sw), this.pks(dy + sh), sx, sy, sx + sw, sy + sh, 636, 510);
        }
    }

    private void corner(MatrixStack g, int i, double x, double y) {
        MineScreen.picture2(g, CORNER[i], this.pks(x), this.pks(y), 30.0, 30.0, 0, 0, 30, 30, 30, 30);
    }

    private void bracket(MatrixStack g, double X, double Y, double w, double h) {
        int floor2 = 3;
        for (double sy : new double[]{Y + 12.0 + 40.0 - (double)floor2, Y + 12.0 + 40.0 + Math.floor((h - 24.0 - 40.0) / 2.0) - (double)floor2}) {
            if (!(sy > Y + 30.0) || !(sy + 7.0 < Y + h - 30.0)) continue;
            MineScreen.goals(g, BRACKET_RACK, this.pks(X - 2.0), this.pks(sy - 1.0), 16, 9);
            MineScreen.goals(g, BRACKET_RACK, this.pks(X + w - 12.0 - 2.0), this.pks(sy - 1.0), 16, 9);
        }
        for (double sx : new double[]{X + Math.floor(w / 4.0) - (double)floor2, X + Math.floor(3.0 * w / 4.0) - (double)floor2}) {
            if (!(sx > X + 30.0) || !(sx + 7.0 < X + w - 30.0)) continue;
            MineScreen.goals(g, BRACKET_BEAM, this.pks(sx - 1.0), this.pks(Y - 2.0), 9, 16);
            MineScreen.goals(g, BRACKET_BEAM, this.pks(sx - 1.0), this.pks(Y + h - 12.0 - 2.0), 9, 16);
        }
    }

    private void railsInHat(MatrixStack g, double X, double w, double inX, double inY, double inW, double shH) {
        if (shH <= 0.0) {
            return;
        }
        this.shears(g, inX, inY, inX + inW, inY + shH);
        double trW = 64.0;
        double trH = 34.0;
        double y = inY + 4.0;
        for (int sides = 0; sides < 2; ++sides) {
            double cx = sides == 0 ? X + 74.0 : X + w - 74.0;
            double x = Math.round(cx - 28.0);
            double trX = sides == 0 ? x - 4.0 : x - 4.0 + 2.0;
            MineScreen.picture2(g, sides == 0 ? SHADOW_RAILS_L : SHADOW_RAILS_P, trX, y - 4.0, trW, trH, 0, 0, 256, 136, 256, 136);
            MineScreen.goals(g, sides == 0 ? RAILS_L : RAILS_P, this.pks(x), this.pks(y), 56, 26);
        }
        this.withoutShears(g);
    }

    private void ledgeHat(MatrixStack g, double inY) {
        MineScreen.picture2(g, LEDGE_LOWER, -116.0, this.pks(inY + 25.0), 608.0, 13.0, 0, 0, 608, 13, 608, 13);
        MineScreen.picture2(g, LEDGE_PLANK, -116.0, this.pks(inY), 608.0, 9.0, 0, 0, 608, 9, 608, 9);
    }

    private void table(MatrixStack g, double x, double y) {
        MineScreen.picture2(g, TABLE, x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
        MineScreen.picture2(g, TABLE_SHADOW, x, y, 144.0, 26.0, 0, 0, 576, 104, 576, 104);
        MineScreen.picture2(g, TABLE_LETTERS, x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
    }

    private void experience(MatrixStack g, double a) {
        int ox = 188;
        int oy = 43;
        MineScreen.color2(1.0, 1.0, 1.0, a);
        RenderSystem.enableTexture();
        this.client.getTextureManager().bindTexture(EXPERIENCE_BACKGROUND);
        this.drawTexture(g, ox - 91, oy, 0, 64, 182, 5);
        int pW = (int)Math.floor(182.0f * MineProgress.share2());
        if (pW > 0) {
            DrawableHelper.drawTexture(g, ox - 91, oy, 0, 0.0f, 69.0f, pW, 5, 256, 256);
        }
        MineScreen.resetColor();
        String lvl = String.valueOf(MineProgress.levelN());
        this.traceAround(g, lvl, ox - this.textRenderer.getWidth(lvl) / 2 + 1, oy - 9, -8323296, a);
        int points = MineProgress.points();
        if (points > 0) {
            String so = Language.tr("Очки: ") + points;
            this.text(g, so, 356 - this.textRenderer.getWidth(so), oy - 2, SkillAnimation.withAlpha(-8323296, a), true);
        }
    }

    private void linkN(MatrixStack g, double t, SkillScene<?> scene) {
        this.client.getBufferBuilders().getEntityVertexConsumers().draw();
        scene.drawLinks(t);
    }

    private Identifier ringShape2(Node n, int growth, boolean white) {
        return McFriend.id("skills/fight/ring_" + n.st() + "_" + growth + (white ? "_white" : (this.reveal.kind(n) == Kind.EXISTS ? "" : "_dark")));
    }

    private void object(MatrixStack g, String name, float handX, float handY, double x, double y, double scale, double corner2, boolean darker, double shadow, double a) {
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
        pose.translate(-16.0 * scale - px, -16.0 * scale - py, 0.0);
        Identifier tex = MineScreen.tr("icon_" + name + (darker && shadow <= 0.0 ? "_dark" : ""));
        if (shadow > 0.0) {
            MineScreen.color2(0.0, 0.0, 0.0, shadow * a);
        } else {
            MineScreen.color2(1.0, 1.0, 1.0, a);
        }
        MineScreen.picture2(g, tex, 0.0, 0.0, 32.0 * scale, 32.0 * scale, 0, 0, 128, 128, 128, 128);
        MineScreen.resetColor();
        pose.pop();
    }

    private void drawPicLantern(MatrixStack g, double X, double Y, double w, double h) {
        LanternMotion.Place[] place2 = LanternMotion.placeLantern(X, Y, w, h);
        for (int i = 0; i < 4; ++i) {
            LanternMotion.Place m = place2[i];
            if (m == null) continue;
            double[] with = LanternMotion.glassLantern(m, this.lamps.lantern[i]);
            MineScreen.lightN(g, LIGHT_N, with[0] - 26.0, with[1] - 26.0, with[0] + 26.0, with[1] + 26.0);
            MineScreen.lightN(g, CORE, with[0] - 9.0, with[1] - 9.0, with[0] + 9.0, with[1] + 9.0);
        }
        MatrixStack pose = g;
        for (int i = 0; i < 4; ++i) {
            LanternMotion.Place m = place2[i];
            if (m == null) continue;
            LanternMotion.Lantern f = this.lamps.lantern[i];
            if (m.hook() != null) {
                MineScreen.goals(g, tr(m.hook()), this.pks(m.kx()), this.pks(m.ky()), 11, 8);
            }
            if (f.x == null || f.calm || f.x.length != m.link().length) {
                if (m.chain() > 0) {
                    MineScreen.goals(g, CHAIN, this.pks(m.px() - 3.0), this.pks(m.py()), 6, 12);
                }
                MineScreen.goals(g, LANTERN, this.pks(m.px() - 16.0), this.pks(m.py() + (double)m.chain() - 2.0), 32, 32);
                continue;
            }
            double[] corner = LanternMotion.cornerLantern(m, f);
            double x = m.px();
            double y = m.py();
            for (int k = 0; k < m.link().length; ++k) {
                LanternMotion.ChainLink z2 = m.link()[k];
                pose.push();
                pose.translate(x, y, 0.0);
                pose.multiply(Vec3f.POSITIVE_Z.getRadialQuaternion((float)(-corner[k])));
                MineScreen.picture2(g, tr(z2.tex()), z2.ox(), z2.oy(), z2.w(), z2.h(), 0, 0, z2.w(), z2.h(), z2.w(), z2.h());
                pose.pop();
                x += z2.L() * Math.sin(corner[k]);
                y += z2.L() * Math.cos(corner[k]);
            }
        }
    }

    private void hintText(MatrixStack g, Node n, long now, float right, float withTop) {
        SkillTooltip tip = new SkillTooltip(this.reveal.rows(n, this.textRenderer::getWidth), this.textRenderer::getWidth,
            now, this.reveal.hintTextWith, (int)n.cx(), (int)n.cy(), right, withTop);
        if (tip.scale <= 0.01F) return;
        int ox = tip.ox, ay = tip.ay, x = tip.x, y = tip.y, w = tip.w, h = tip.h;
        MatrixStack pose = g;
        pose.push();
        pose.translate((float)ox, (float)ay, 700.0f);
        pose.scale(tip.scale, tip.scale, 1.0f);
        pose.translate((float)(-ox), (float)(-ay), 0.0f);
        FightScreen.backgroundHintText(g, x, y, w, h);
        tip.draw((value, px, py, color) -> this.text(g, value, px, py, color, true), (s, px, py) -> {
            MineScreen.color2(1.0, 1.0, 1.0, s.tail2A);
            MineScreen.picture2(g, TROLL, px, py, FightScreen.PICTURE_SH, 12.0, 0, 0, 68, 64, 68, 64);
            MineScreen.resetColor();
        });
        pose.pop();
    }

    static {
    }

}

