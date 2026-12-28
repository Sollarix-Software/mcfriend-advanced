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
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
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
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.SkillSync;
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
public class MineScreen extends Screen {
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
    static final float CX = 188.0F;
    static final float CY = 125.0F;
    private static final Map<String, ResourceLocation> PICTURE = new HashMap<>();
    static final ResourceLocation FRAME_BOX = tr("frame");
    static final ResourceLocation FRAME_BOX_WIDTH = tr("frame_wide");
    static final ResourceLocation TABLE = tr("plaque");
    static final ResourceLocation TABLE_LETTERS = tr("plaque_letters");
    static final ResourceLocation TABLE_SHADOW = tr("plaque_shadow");
    static final ResourceLocation HAT = tr("header");
    static final ResourceLocation STEP = tr("steps");
    static final ResourceLocation SHADOW_WINDOW = tr("window_shadow");
    static final ResourceLocation BRACKET_RACK = tr("bracket_post");
    static final ResourceLocation BRACKET_BEAM = tr("bracket_beam");
    static final ResourceLocation RAILS_L = tr("rails_left");
    static final ResourceLocation RAILS_P = tr("rails_right");
    static final ResourceLocation SHADOW_RAILS_L = tr("rails_shadow_left");
    static final ResourceLocation SHADOW_RAILS_P = tr("rails_shadow_right");
    static final ResourceLocation LEDGE_LOWER = tr("ledge_low");
    static final ResourceLocation LEDGE_PLANK = tr("ledge_top");
    static final ResourceLocation LANTERN = tr("lantern");
    static final ResourceLocation LIGHT_N = tr("lantern_light");
    static final ResourceLocation CORE = tr("lantern_core");
    static final ResourceLocation CHAIN = fight("chain");
    static final ResourceLocation TROLL = fight("troll");
    static final ResourceLocation DIMMING = fight("backdrop");
    static final ResourceLocation LOCK_ZERO = fight("lock_wall_0");
    private static final ResourceLocation[] CORNER = new ResourceLocation[]{tr("corner_tl"), tr("corner_tr"), tr("corner_bl"), tr("corner_br")};
    private static final ResourceLocation LOCK = ResourceLocation.withDefaultNamespace("container/cartography_table/locked");
    private static final ResourceLocation SHADOW_MUG = McFriend.id("skills/branch_shadow");
    private static final ResourceLocation EXPERIENCE_BACKGROUND = ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation EXPERIENCE = ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");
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
    private final Set<String> wasOpenShort = new HashSet<>();
    private boolean back;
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
    private final LanternMotion lamps = new LanternMotion();
    private static final int TRANSFER = 190;

    private static ResourceLocation tr(String name) {
        return PICTURE.computeIfAbsent(name, i2 -> McFriend.id("textures/gui/skills/mine/" + i2 + ".png"));
    }

    private static ResourceLocation fight(String name) {
        return McFriend.id("textures/gui/skills/fight/" + name + ".png");
    }

    private final SkillReveal reveal = new SkillReveal(true) {
        boolean request(String id) { return net.donila.friend.skills.SkillSync.request("mine", id); }
        void syncTree() {  }
        void reject() { z2((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.35, 0.7); }
        void soundCall() { MineScreen.this.soundCall(); }
        void soundOpens(double elapsed) { MineScreen.this.soundOpens(elapsed); }
        void soundTake(double elapsed) { MineScreen.this.soundTake(elapsed); }
        void soundUnlock(double elapsed) { MineScreen.this.soundUnlock(elapsed); }
        Node hovered() { return MineScreen.this.found(); }
        void showPickaxe() {
            MineProgress.showPickaxe();
        }
    };

    public MineScreen(SkillsScreen parent) {
        super(Component.literal(Language.tr("Шахта")));
        this.parent = parent;
        this.reveal.open();
        if (MineProgress.windowMineOpens()) SkillSync.mineView(false);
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

    private void arrangement() {
        Window window = this.minecraft.getWindow();
        int p = FightScreen.pixelsOnPrepPoint(window, 376, 250);
        double gs = window.getGuiScale();
        this.k = (float)(p / gs);
        this.x0 = (float)(Math.floor((window.getWidth() - 376 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((window.getHeight() - 250 * p) / 2.0 + 3 * p) / gs);
        this.p = p;
    }

    private double pks(double v) {
        return Math.round(v * this.p) / this.p;
    }

    private Node found() {
        return this.lamps.grip < 0 ? this.reveal.found(this.mouseX, this.mouseY) : null;
    }

    private void mouse(double mouseX, double mouseY) {
        this.arrangement();
        this.mouseX = Math.floor((mouseX - this.x0) / this.k);
        this.mouseY = Math.floor((mouseY - this.y0) / this.k);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.mouse(mouseX, mouseY);
            if (this.reveal.openShort == -1L && this.reveal.unlock == null) {
                int i = this.lamps.hit(this.reveal.openShort, this.reveal.unlock != null, this.mouseX, this.mouseY);
                if (i >= 0) {
                    this.lamps.grip = i;
                    this.reveal.under = null;
                    this.reveal.pointAt(null, Util.getMillis());
                    return true;
                }
            }

            Node n = this.found();
            if (n != null) {
                this.reveal.take2(n, Util.getMillis());
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.lamps.grip >= 0) {
            this.mouse(mouseX, mouseY);
            return true;
        } else {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.lamps.grip >= 0) {
            this.lamps.grip = -1;
            return true;
        } else {
            return super.mouseReleased(mouseX, mouseY, button);
        }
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
        if (this.lamps.grip < 0) {
            this.mouseX = Math.floor((mouseX - this.x0) / this.k);
            this.mouseY = Math.floor((mouseY - this.y0) / this.k);
        }

        this.reveal.clock(now);
        this.lamps.step(now, this.reveal.openShort, this.mouseX, this.mouseY);
        double t = this.reveal.openShort == -1L ? Double.POSITIVE_INFINITY : now - this.reveal.openShort;
        double sight = this.reveal.unlock != null && this.reveal.unlock.t0 >= 0L ? now - this.reveal.unlock.t0 : -1.0;
        double af = Double.isInfinite(t) ? 1.0 : SkillAnimation.smooth(SkillAnimation.heldDown(t / 300.0, 0.0, 1.0));
        this.background(context, delta, af);
        PoseStack pose = context.pose();
        pose.pushPose();
        pose.translate(this.x0, this.y0, 0.0F);
        pose.scale(this.k, this.k, 1.0F);
        this.scene(context, t, sight, now);
        if (Double.isInfinite(t) && this.reveal.unlock == null && this.reveal.under != null) {
            this.hintText(context, this.reveal.under, now, (this.width - this.x0) / this.k, -this.y0 / this.k);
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
            quad(g, x0, y0, x1, y1, (float)(u0 / tw), (float)(v0 / th), (float)(u1 / tw), (float)(v1 / th));
        }
    }

    private static void quad(GuiGraphics g, double x0, double y0, double x1, double y1, float a0, float b0, float a1, float b1) {
        Matrix4f m = g.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bb.addVertex(m, (float)x0, (float)y0, 0.0F).setUv(a0, b0);
        bb.addVertex(m, (float)x0, (float)y1, 0.0F).setUv(a0, b1);
        bb.addVertex(m, (float)x1, (float)y1, 0.0F).setUv(a1, b1);
        bb.addVertex(m, (float)x1, (float)y0, 0.0F).setUv(a1, b0);
        BufferUploader.drawWithShader(bb.buildOrThrow());
    }

    private static void picture2(GuiGraphics g, ResourceLocation tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
        piece3(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
    }

    private static void goals(GuiGraphics g, ResourceLocation tex, double x, double y, int w, int h) {
        picture2(g, tex, x, y, w, h, 0, 0, w, h, w, h);
    }

    private static void lightN(GuiGraphics g, ResourceLocation tex, double x0, double y0, double x1, double y1) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);
        quad(g, x0, y0, x1, y1, 0.0F, 0.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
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
        int black = SkillAnimation.withAlpha(-16777216, a);
        this.text(g, s, x + 1.0, y, black, false);
        this.text(g, s, x - 1.0, y, black, false);
        this.text(g, s, x, y + 1.0, black, false);
        this.text(g, s, x, y - 1.0, black, false);
        this.text(g, s, x, y, SkillAnimation.withAlpha(argb, a), false);
    }

    private void scene(GuiGraphics g, double t, double sight, long now) {
        PoseStack pose = g.pose();
        new SkillScene<ResourceLocation>(true, this.reveal, SHADOW_WINDOW, HAT, STEP, FRAME_BOX, CHAIN, LOCK, SHADOW_MUG) {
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
                object(g, name, handX, handY, x, y, scale, angle, darker, shadow, alpha);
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
            void rails(double x, double w, double ix, double iy, double iw, double ih) {
                railsInHat(g, x, w, ix, iy, iw, ih);
                ledgeHat(g, iy);
            }
            void brackets(double x, double y, double w, double h) { bracket(g, x, y, w, h); }
            void lantern(double x, double y, double w, double h) {
                g.flush();
                drawPicLantern(g, x, y, w, h);
            }
        }.draw(t, sight, now);
    }

    private void stripe(GuiGraphics g, double sx, double sy, double sw, double sh, double dx, double dy) {
        if (sw > 0.0 && sh > 0.0) {
            piece3(g, FRAME_BOX_WIDTH, this.pks(dx), this.pks(dy), this.pks(dx + sw), this.pks(dy + sh), sx, sy, sx + sw, sy + sh, 636, 510);
        }
    }

    private void corner(GuiGraphics g, int i, double x, double y) {
        picture2(g, CORNER[i], this.pks(x), this.pks(y), 30.0, 30.0, 0, 0, 30, 30, 30, 30);
    }

    private void bracket(GuiGraphics g, double X, double Y, double w, double h) {
        int floor2 = 3;

        for (double sy : new double[]{Y + 12.0 + 40.0 - floor2, Y + 12.0 + 40.0 + Math.floor((h - 24.0 - 40.0) / 2.0) - floor2}) {
            if (sy > Y + 30.0 && sy + 7.0 < Y + h - 30.0) {
                goals(g, BRACKET_RACK, this.pks(X - 2.0), this.pks(sy - 1.0), 16, 9);
                goals(g, BRACKET_RACK, this.pks(X + w - 12.0 - 2.0), this.pks(sy - 1.0), 16, 9);
            }
        }

        for (double sx : new double[]{X + Math.floor(w / 4.0) - floor2, X + Math.floor(3.0 * w / 4.0) - floor2}) {
            if (sx > X + 30.0 && sx + 7.0 < X + w - 30.0) {
                goals(g, BRACKET_BEAM, this.pks(sx - 1.0), this.pks(Y - 2.0), 9, 16);
                goals(g, BRACKET_BEAM, this.pks(sx - 1.0), this.pks(Y + h - 12.0 - 2.0), 9, 16);
            }
        }
    }

    private void railsInHat(GuiGraphics g, double X, double w, double inX, double inY, double inW, double shH) {
        if (!(shH <= 0.0)) {
            this.shears(g, inX, inY, inX + inW, inY + shH);
            double trW = 64.0;
            double trH = 34.0;
            double y = inY + 4.0;

            for (int sides = 0; sides < 2; sides++) {
                double cx = sides == 0 ? X + 74.0 : X + w - 74.0;
                double x = Math.round(cx - 28.0);
                double trX = sides == 0 ? x - 4.0 : x - 4.0 + 2.0;
                picture2(g, sides == 0 ? SHADOW_RAILS_L : SHADOW_RAILS_P, trX, y - 4.0, trW, trH, 0, 0, 256, 136, 256, 136);
                goals(g, sides == 0 ? RAILS_L : RAILS_P, this.pks(x), this.pks(y), 56, 26);
            }

            this.withoutShears(g);
        }
    }

    private void ledgeHat(GuiGraphics g, double inY) {
        picture2(g, LEDGE_LOWER, -116.0, this.pks(inY + 25.0), 608.0, 13.0, 0, 0, 608, 13, 608, 13);
        picture2(g, LEDGE_PLANK, -116.0, this.pks(inY), 608.0, 9.0, 0, 0, 608, 9, 608, 9);
    }

    private void table(GuiGraphics g, double x, double y) {
        picture2(g, TABLE, x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
        if (Language.isRussian()) {
            picture2(g, TABLE_SHADOW, x, y, 144.0, 26.0, 0, 0, 576, 104, 576, 104);
            picture2(g, TABLE_LETTERS, x, y, 144.0, 26.0, 0, 0, 144, 26, 144, 26);
        } else {
            // The shadow and letters pictures spell "Шахта" between x 39 and 108: keep only the pickaxes at the ends.
            picture2(g, TABLE_SHADOW, x, y, 39.0, 26.0, 0, 0, 156, 104, 576, 104);
            picture2(g, TABLE_SHADOW, x + 108.0, y, 36.0, 26.0, 432, 0, 144, 104, 576, 104);
            picture2(g, TABLE_LETTERS, x, y, 39.0, 26.0, 0, 0, 39, 26, 144, 26);
            picture2(g, TABLE_LETTERS, x + 108.0, y, 36.0, 26.0, 108, 0, 36, 26, 144, 26);
            g.drawCenteredString(this.font, this.title, (int)Math.round(x + 72), (int)Math.round(y + 9), 0xFFFFFFFF);
            g.flush();
        }
    }

    private void experience(GuiGraphics g, double a) {
        int ox = 188;
        int oy = 43;
        color2(1.0, 1.0, 1.0, a);
        sprite(g, EXPERIENCE_BACKGROUND, ox - 91, oy, 182, 5);
        int pW = (int)Math.floor(182.0F * MineProgress.share2());
        if (pW > 0) {
            spriteFromTheLeft(g, EXPERIENCE, ox - 91, oy, 182, 5, pW);
        }

        resetColor();
        String lvl = String.valueOf(MineProgress.levelN());
        this.traceAround(g, lvl, ox - this.font.width(lvl) / 2 + 1, oy - 9, -8323296, a);
        int points = MineProgress.points();
        if (points > 0) {
            String so = Language.tr("Очки: ") + points;
            this.text(g, so, 356 - this.font.width(so), oy - 2, SkillAnimation.withAlpha(-8323296, a), true);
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

    private void object(GuiGraphics g, String name, float handX, float handY, double x, double y, double scale, double corner2, boolean darker, double shadow, double a) {
        if (!(a <= 0.001)) {
            PoseStack pose = g.pose();
            pose.pushPose();
            double px = handX * scale;
            double py = handY * scale;
            pose.translate(x + px, y + py, 0.0);
            if (corner2 != 0.0) {
                pose.mulPose(Axis.ZP.rotationDegrees((float)corner2));
            }

            pose.translate(-16.0 * scale - px, -16.0 * scale - py, 0.0);
            ResourceLocation tex = tr("icon_" + name + (darker && shadow <= 0.0 ? "_dark" : ""));
            if (shadow > 0.0) {
                color2(0.0, 0.0, 0.0, shadow * a);
            } else {
                color2(1.0, 1.0, 1.0, a);
            }

            picture2(g, tex, 0.0, 0.0, 32.0 * scale, 32.0 * scale, 0, 0, 128, 128, 128, 128);
            resetColor();
            pose.popPose();
        }
    }

    private void drawPicLantern(GuiGraphics g, double X, double Y, double w, double h) {
        LanternMotion.Place[] place2 = LanternMotion.placeLantern(X, Y, w, h);

        for (int i = 0; i < 4; i++) {
            LanternMotion.Place m = place2[i];
            if (m != null) {
                double[] with = LanternMotion.glassLantern(m, this.lamps.lantern[i]);
                lightN(g, LIGHT_N, with[0] - 26.0, with[1] - 26.0, with[0] + 26.0, with[1] + 26.0);
                lightN(g, CORE, with[0] - 9.0, with[1] - 9.0, with[0] + 9.0, with[1] + 9.0);
            }
        }

        PoseStack pose = g.pose();

        for (int i = 0; i < 4; i++) {
            LanternMotion.Place m = place2[i];
            if (m != null) {
                LanternMotion.Lantern f = this.lamps.lantern[i];
                if (m.hook() != null) {
                    goals(g, tr(m.hook()), this.pks(m.kx()), this.pks(m.ky()), 11, 8);
                }

                if (f.x != null && !f.calm && f.x.length == m.link().length) {
                    double[] corner = LanternMotion.cornerLantern(m, f);
                    double x = m.px();
                    double y = m.py();

                    for (int k = 0; k < m.link().length; k++) {
                        LanternMotion.ChainLink z2 = m.link()[k];
                        pose.pushPose();
                        pose.translate(x, y, 0.0);
                        pose.mulPose(Axis.ZP.rotation((float)(-corner[k])));
                        picture2(g, tr(z2.tex()), z2.ox(), z2.oy(), z2.w(), z2.h(), 0, 0, z2.w(), z2.h(), z2.w(), z2.h());
                        pose.popPose();
                        x += z2.L() * Math.sin(corner[k]);
                        y += z2.L() * Math.cos(corner[k]);
                    }
                } else {
                    if (m.chain() > 0) {
                        goals(g, CHAIN, this.pks(m.px() - 3.0), this.pks(m.py()), 6, 12);
                    }

                    goals(g, LANTERN, this.pks(m.px() - 16.0), this.pks(m.py() + m.chain() - 2.0), 32, 32);
                }
            }
        }
    }

    private void hintText(GuiGraphics g, Node n, long now, float right, float withTop) {
        SkillTooltip tip = new SkillTooltip(this.reveal.rows(n, this.font::width), this.font::width,
            now, this.reveal.hintTextWith, (int)n.cx(), (int)n.cy(), right, withTop);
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
            picture2(g, TROLL, px, py, FightScreen.PICTURE_SH, 12.0, 0, 0, 68, 64, 68, 64);
            resetColor();
        });
        pose.popPose();
    }

    static {

    }

}
