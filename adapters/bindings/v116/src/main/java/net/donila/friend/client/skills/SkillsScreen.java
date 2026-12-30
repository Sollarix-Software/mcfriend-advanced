/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.client.skills.SkillHub.Place;
import net.donila.friend.client.skills.SkillHub.Arrangement;

import net.minecraft.text.TranslatableText;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.McFriend;
import net.donila.friend.client.skills.BranchScreen;
import net.donila.friend.client.skills.Branches;
import net.donila.friend.client.skills.FightScreen;
import net.donila.friend.client.skills.MineScreen;
import net.donila.friend.client.skills.SkillArt;
import net.donila.friend.client.skills.SkillBranches;
import net.donila.friend.client.skills.SkillGaze;
import net.donila.friend.client.skills.SkillHover;
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Eyes;
import net.donila.friend.skills.HomeSkillNetwork;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.registry.Registry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ScreenTexts;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3f;
import net.minecraft.world.World;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Quaternion;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@ClientOnly
public class SkillsScreen
extends Screen {
    public static KeyBinding key;
    public static volatile boolean mineAtOnceNow;
    private SkillArt art;
    private final SkillHub hub = new SkillHub();
    private final Painter paint = new Painter();
    private final SkillGaze gaze = new SkillGaze();
    private final Eyes.Doll doll = new Eyes.Doll();
    private long opens = Long.MIN_VALUE;
    private int W = 400;
    private int H = 260;
    private int s = 1;
    private double f = 1.0;
    private Framebuffer sharp;
    private static final Identifier LOCK = McFriend.id("container/cartography_table/locked");
    private BoryaEntity borya;
    private Framebuffer layer2;
    private boolean behindUs;

    public SkillsScreen() {
        super(new TranslatableText("mcfriend.companion.skills", net.donila.friend.client.CompanionProfile.displayName()));
        paint.keyRelease = key == null || !key.isPressed();
    }

    private static boolean keyPressed(MinecraftClient game) {
        if (key == null) {
            return false;
        }
        InputUtil.Key toward = InputUtil.fromTranslationKey((String)key.getBoundKeyTranslationKey());
        return toward.getCategory() == InputUtil.Type.KEYSYM && toward.getCode() >= 0 && InputUtil.isKeyPressed((long)game.getWindow().getHandle(), (int)toward.getCode());
    }

    public void mineIfMay() {
        paint.openMine(client != null && client.currentScreen == this, Util::getMeasuringTimeMs);
    }

    public static boolean mayOpens(MinecraftClient game) {
        return SkillPainting.mayOpen(() -> keyPressed(game));
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return paint.pressed(key != null && key.matchesKey(keyCode, scanCode), shouldCloseOnEsc(), this::onClose)
                || super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (key != null && key.matchesKey(keyCode, scanCode)) {
            paint.keyRelease = true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    public boolean isPauseScreen() {
        return paint.occupied();
    }

    public boolean shouldCloseOnEsc() {
        return !this.locked2();
    }

    private boolean locked2() {
        return paint.occupied();
    }

    protected void init() {
        // init() runs on every openScreen(), including returning from a sub-screen; reset
        // the "behind" flag so the main menu renders and accepts input again.
        this.behindUs = false;
        if (this.art == null) {
            this.art = new SkillArt();
            this.paint.art = this.art;
            this.hub.init(this, SkillResources.loaded(this.client.getResourceManager()), net.donila.friend.skills.HomeSkillNetwork::showTier);
        }
    }

    SkillArt.Texture object(String name) {
        return this.art.texture2("пр_" + name, this.art.picture2(new Identifier((String)("textures/item/" + name + ".png"))), 1, 0, false);
    }

    SkillArt.Texture cube(String name) {
        return this.art.texture2("куб_" + name, this.art.picture2(McFriend.id("textures/gui/skills/cube_" + name + ".png")), 1, 0, true);
    }

    SkillArt.Texture slash(int i) {
        return this.art.texture2("slash_" + i, this.art.picture2(McFriend.id("textures/gui/skills/slash_" + i + ".png")), 1, 0, true);
    }

    SkillArt.Picture stage(int i) {
        return this.art.picture2(new Identifier((String)("textures/block/destroy_stage_" + i + ".png")));
    }

    SkillArt.Texture white2() {
        return this.art.texture2("белая", new SkillArt.Picture(1, 1, new int[]{-1}), 1, 0, false);
    }

    SkillArt.Texture flared() {
        return this.art.texture2("вспышка", SkillArt.circle(64), 1, 2, true);
    }

    SkillArt.Texture collar(int tier) {
        return this.art.texture2("ошейник" + tier, this.muzzle(tier, true), 2, 8, true);
    }

    SkillArt.Texture particleGame(String name) {
        return this.art.texture2("ч_" + name, this.art.picture2(new Identifier((String)("textures/particle/" + name + ".png"))), 1, 0, false);
    }

    private void scale() {
        Window window = this.client.getWindow();
        int PW = window.getFramebufferWidth();
        int PH = window.getFramebufferHeight();
        int s = SkillHub.scale(PW, PH);
        this.s = s;
        this.W = PW / s;
        this.H = PH / s;
        this.f = (double)s / window.getScaleFactor();
    }

    private double[] mouse() {
        Window window = client.getWindow();
        return SkillPainting.mouse(behindUs, client.mouse.getX(), client.mouse.getY(),
                window.getFramebufferWidth(), window.getFramebufferHeight(), window.getWidth(), window.getHeight(), s);
    }

    private int doneX() {
        return SkillPainting.plaqueX(W);
    }

    private int doneY() {
        return SkillPainting.doneY(H);
    }

    float alongPoint(double v) {
        return SkillPainting.align(v, s);
    }

    public void renderBackground(MatrixStack context) {
        // Simple background like BranchScreen/FightScreen: standard dim, no blur
        // ShaderEffect and no custom framebuffer (post-processing left GL state dirty).
        super.renderBackground(context);
    }

    public void render(MatrixStack context, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        if (this.opens == Long.MIN_VALUE) {
            this.opens = now;
        }
        this.renderBackground(context);
        this.scale();
        Arrangement L = SkillHub.arrangement(this.W, this.H);
        double[] mouse = this.mouse();
        double growthBorya = hub.frame(this, L, now, mouse, gaze, doll, behindUs,
            this.textRenderer::getWidth, () -> SkillSounds.sound(SoundEvents.BLOCK_CHEST_LOCKED, 0.35, 1.0));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        MatrixStack pose = context;
        pose.push();
        pose.scale((float)this.f, (float)this.f, 1.0f);
        paint.layers(context, L, growthBorya, now, mouse);
        pose.push();
        pose.translate(0.0f, 0.0f, 300.0f);
        paint.labels(context, L, now);
        int titleX = doneX();
        SkillPanel.plaque(context, titleX, 4, 1.0f);
        drawCenteredText(context, this.textRenderer, this.title, titleX + SkillPanel.PLAQUE_W / 2, 13, 0xFFFFFF);
        int bx = this.doneX();
        int by = this.doneY();
        boolean locked2 = this.locked2();
        RenderSystem.enableTexture();
        SkillPanel.plaque(context, bx, by, locked2 ? 0.55f : 1.0f);
        drawCenteredText(context, this.textRenderer, ScreenTexts.DONE, bx + SkillPanel.PLAQUE_W / 2, by + 9, locked2 ? 0xA0A0A0 : 0xFFFFFF);
        pose.pop();
        pose.pop();
        this.borya(context, L, growthBorya);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.scale();
            Window window = this.client.getWindow();
            double[] click = SkillPainting.mouse(behindUs, mouseX, mouseY,
                window.getFramebufferWidth(), window.getFramebufferHeight(), width, height, s);
            if (SkillSelection.click(this, click, W, H, locked2(), hub, paint::width)) return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    void finish() {
        this.client.getSoundManager().play((SoundInstance)PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
        this.onClose();
    }

    void openFight() {
        this.behindUs = true;
        this.client.openScreen((Screen)new FightScreen(this));
    }

    void openMine() {
        this.behindUs = true;
        this.client.openScreen((Screen)new MineScreen(this));
    }

    void openBranch(Branches.Branch window) {
        this.client.getSoundManager().play((SoundInstance)PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
        this.behindUs = true;
        this.client.openScreen((Screen)new BranchScreen(this, window));
    }

    static ItemStack tierIcon(SkillBranches.Tier with) {
        return SkillPainting.tierItem(with, name -> {
            Identifier rl = Identifier.tryParse((String)name);
            if (rl != null && Registry.ITEM.containsId(rl)) {
                Item object = (Item)Registry.ITEM.get(rl);
                return new ItemStack((ItemConvertible)object);
            }
            return null;
        }, ItemStack::isEmpty, () -> new ItemStack((ItemConvertible)Items.BOOK),
                icon -> icon.addEnchantment(Enchantments.UNBREAKING, 1));
    }

    SkillArt.Picture pictureIcon(SkillBranches.Tier with, int tier) {
        return paint.pictureIcon(with, tier);
    }

    SkillArt.Picture muzzle(int tier, boolean onlyCollar) {
        return paint.muzzle(tier, onlyCollar);
    }

    SkillArt.Texture iconAlongPoint(String key, SkillArt.Picture toward) {
        return paint.iconAlongPoint(key, toward);
    }

    SkillArt.Texture iconLarge(String key, SkillArt.Picture toward) {
        return paint.iconLarge(key, toward);
    }

    private SkillBadge badge(MatrixStack pose, Place place) {
        return new SkillBadge(this, hub, art, paint.iconDx, paint.iconDy) {
            void push() { pose.push(); }
            void pop() { pose.pop(); }
            void move(float x, float y) { pose.translate(x, y, 0.0F); }
            void rotate(float angle) { pose.multiply(Vec3f.POSITIVE_Z.getRadialQuaternion(angle)); }
            void scale(float factor) { pose.scale(factor, factor, 1.0F); }
            void quad(SkillArt.Texture texture, float x, float y, float x1, float y1, float r, float g,
                      float b, float alpha, boolean stack) {
                SkillArt.quad(pose.peek().getModel(), texture, x, y, x1, y1, r, g, b, alpha, stack);
            }
            void shine(SkillHover h, SkillBranches.Tier tier, int index, float x, float y, float x1, float y1, long now) {
                SkillsScreen.this.paint.shine(pose.peek().getModel(), h, tier, index, x, y, x1, y1, now);
            }
            boolean swordClip(Place m, SkillHover h, SkillBranches.Tier tier, int index, boolean above, long now) {
                return SkillsScreen.this.paint.swordClip(pose.peek().getModel(), m, h, tier, index, above, now);
            }
            void effectClip(Place m, SkillHover h, long now) {
                SkillsScreen.this.paint.effectClip(pose.peek().getModel(), m, h, now);
            }
            void turns(SkillArt.Texture tr, double x, double y, double z, double angle, double ox, double oy,
                       float r, float g, float b, float alpha) {
                SkillsScreen.this.turns(pose, tr, x, y, z, angle, ox, oy, r, g, b, alpha);
            }
        };
    }

    static int stageCracks(long tP) {
        return SkillPainting.stageCracks(tP);
    }

    SkillArt.Picture oldIcon(SkillHover h) {
        return paint.oldIcon(h);
    }

    SkillArt.Texture cracksIcon(String id, String key, SkillArt.Picture icon, int stage) {
        return paint.cracksIcon(id, key, icon, stage);
    }

    private void turns(MatrixStack pose, SkillArt.Texture tr, double x, double y, double z, double corner2, double ox, double oy, float r, float g, float b, float a) {
        pose.push();
        pose.translate((float)(x + ox), (float)(y + oy), 0.0f);
        pose.multiply(Vec3f.POSITIVE_Z.getRadialQuaternion((float)corner2));
        float h = (float)(z / 2.0);
        SkillArt.quad(pose.peek().getModel(), tr, (float)((double)(-h) - ox), (float)((double)(-h) - oy), (float)((double)h - ox), (float)((double)h - oy), r * a, g * a, b * a, a, false);
        pose.pop();
    }

    private static Matrix4f alongCorner(Matrix4f base, double[] tr, double dx, double dy) {
        SkillPainting.Basis basis = new SkillPainting.Basis(tr);
        double su = basis.width(), sv = basis.height(), a = basis.angle();
        Matrix4f m = new Matrix4f((Matrix4f)base);
        m.multiply(Matrix4f.translate((float)(tr[0] + dx), (float)(tr[1] + dy), 0.0f));
        m.multiply(new Quaternion(Vec3f.POSITIVE_Z, (float)a, false));
        m.multiply(Matrix4f.scale((float)su, (float)sv, 1.0f));
        return m;
    }

    SkillArt.Picture darkerIcon(SkillBranches.Tier with, int tier) {
        return paint.darkerIcon(with, tier);
    }

    private BoryaEntity ownBorya() {
        if (this.borya == null && this.client.world != null) {
            this.borya = (BoryaEntity)ModEntities.BORYA.create((World)this.client.world);
            if (this.borya != null) {
                this.borya.eyes().doll(this.doll);
            }
        }
        if (this.borya != null) {
            this.borya.age = (int)(Util.getMeasuringTimeMs() / 50L);
            float body = (float)(180.0 - this.gaze.body());
            float head = (float)(180.0 - this.gaze.head());
            float tilt = (float)(-this.gaze.tilt());
            this.borya.bodyYaw = this.borya.prevBodyYaw = body;
            this.borya.yaw = body;
            this.borya.prevYaw = body;
            this.borya.headYaw = this.borya.prevHeadYaw = head;
            this.borya.pitch = tilt;
            this.borya.prevPitch = tilt;
        }
        net.donila.friend.client.CompanionProfile.applyPreview(this.borya);
        return this.borya;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void borya(MatrixStack g, Arrangement L, double growth) {
        BoryaEntity borya = this.ownBorya();
        SkillPainting.Preview preview = SkillPainting.preview(L, growth, s, f);
        if (borya == null || preview == null) return;
        float K = preview.scale;
        float x0 = preview.left, x1 = preview.right, y0 = preview.top, y1 = preview.bottom;
        double scaleGames = this.client.getWindow().getScaleFactor();
        int tw = Math.max(1, (int)Math.ceil((double)(x1 - x0) * scaleGames * 3.0));
        int th = Math.max(1, (int)Math.ceil((double)(y1 - y0) * scaleGames * 3.0));
        if (this.layer2 == null || this.layer2.textureWidth != tw || this.layer2.textureHeight != th) {
            if (this.layer2 != null) {
                this.layer2.delete();
            }
            this.layer2 = new Framebuffer(tw, th, true, MinecraftClient.IS_SYSTEM_MAC);
        }
        this.client.getBufferBuilders().getEntityVertexConsumers().draw();
        this.layer2.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        this.layer2.clear(MinecraftClient.IS_SYSTEM_MAC);
        this.layer2.beginWrite(true);
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.ortho((double)x0, (double)x1, (double)y1, (double)y0, 1000.0, 21000.0);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.defaultBlendFunc();
        try {
            this.drawPicBorya((float)L.cx() * (float)this.f, (float)L.footY() * (float)this.f, (float)(16.0f * K * growth) * (float)this.f, borya);
        }
        finally {
            this.client.getFramebuffer().beginWrite(true);
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.popMatrix();
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        }
        RenderSystem.enableTexture();
        RenderSystem.bindTexture((int)this.layer2.getColorAttachment());
        GL30.glGenerateMipmap((int)3553);
        GL11.glTexParameteri((int)3553, (int)10241, (int)9987);
        GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc((GlStateManager.SrcFactor)GlStateManager.SrcFactor.ONE, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.bindTexture((int)this.layer2.getColorAttachment());
        g.push();
        g.translate(0.0f, 0.0f, 400.0f);
        Matrix4f m = g.peek().getModel();
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(7, VertexFormats.POSITION_TEXTURE);
        bb.vertex(m, x0, y0, 0.0f).texture(0.0f, 1.0f).next();
        bb.vertex(m, x0, y1, 0.0f).texture(0.0f, 0.0f).next();
        bb.vertex(m, x1, y1, 0.0f).texture(1.0f, 0.0f).next();
        bb.vertex(m, x1, y0, 0.0f).texture(1.0f, 1.0f).next();
        bb.end();
        BufferRenderer.draw(bb);
        g.pop();
        RenderSystem.defaultBlendFunc();
    }

    private void drawPicBorya(float x, float y, float size, BoryaEntity borya) {
        RenderSystem.pushMatrix();
        RenderSystem.translatef(x, y, 1050.0f);
        RenderSystem.scalef(1.0f, 1.0f, -1.0f);
        MatrixStack stack = new MatrixStack();
        stack.translate(0.0, 0.0, 1000.0);
        stack.scale(size, size, size);
        stack.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(180.0f));
        EntityRenderDispatcher dispatcher = this.client.getEntityRenderDispatcher();
        Quaternion old = dispatcher.getRotation().copy();
        dispatcher.setRotation(new Quaternion(0.0f, 0.0f, 0.0f, 1.0f));
        dispatcher.setRenderShadows(false);
        VertexConsumerProvider.Immediate consumers = this.client.getBufferBuilders().getEntityVertexConsumers();
        dispatcher.render(borya, 0.0, 0.0, 0.0, 0.0f, 1.0f, stack, consumers, 0xF000F0);
        consumers.draw();
        dispatcher.setRenderShadows(true);
        dispatcher.setRotation(old);
        RenderSystem.popMatrix();
    }

    public void onDisplayed() {
        this.behindUs = false;
    }

    void release2() {
        this.behindUs = false;
        this.removed();
    }

    public void removed() {
        if (this.behindUs) {
            return;
        }
        if (this.layer2 != null) {
            this.layer2.delete();
            this.layer2 = null;
        }
        if (this.sharp != null) {
            this.sharp.delete();
            this.sharp = null;
        }
        if (this.art != null) {
            this.art.close();
            this.art = null;
        }
        this.hub.aliveToward = null;
        this.hub.aliveTr = null;
        this.hub.aliveKey = null;
        this.paint.clear();
        super.removed();
    }

    private final class Painter extends SkillPainting<MatrixStack, Matrix4f> {
        Painter() { super(SkillsScreen.this, SkillsScreen.this.hub, true); }
        SkillArt.Picture portrait() { return art.picture2(McFriend.id("textures/entity/borya/black.png")); }
        SkillArt.Picture vanilla(String path) { return art.picture2(new Identifier(path)); }
        void push(MatrixStack g) { g.push(); }
        void pop(MatrixStack g) { g.pop(); }
        void move(MatrixStack g, float x, float y) {
            g.translate(x, y, 0.0F);
        }
        void scale(MatrixStack g, float factor) {
            g.scale(factor, factor, 1.0F);
        }
        Matrix4f matrix(MatrixStack g) { return g.peek().getModel(); }
        Matrix4f corner(Matrix4f base, double[] vertices, double dx, double dy) {
            return alongCorner(base, vertices, dx, dy);
        }
        void quad(Matrix4f matrix, SkillArt.Texture texture, float x0, float y0, float x1, float y1,
                  float r, float g, float b, float alpha, boolean stack) {
            SkillArt.quad(matrix, texture, x0, y0, x1, y1, r, g, b, alpha, stack);
        }
        void multiply(MatrixStack g, SkillArt.Texture texture, int x0, int y0, int x1, int y1) {
            SkillArt.quadMultiply(matrix(g), texture, x0, y0, x1, y1);
        }
        void sprite(MatrixStack g, String name, int x, int y, int width, int height) {
            SkillArt.sprite(g, McFriend.id("skills/" + name), x, y, width, height);
        }
        void fill(MatrixStack g, int x, int y, int x1, int y1, int color) {
            SkillsScreen.fill(g, x, y, x1, y1, color);
        }
        void centered(MatrixStack g, String text, int x, int y, int color) {
            SkillsScreen.drawCenteredText(g, textRenderer, text, x, y, color);
        }
        void text(MatrixStack g, String text, int x, int y, int color) {
            SkillsScreen.drawStringWithShadow(g, textRenderer, text, x, y, color);
        }
        int width(String text) { return textRenderer.getWidth(text); }
        void flush(MatrixStack g) {
            client.getBufferBuilders().getEntityVertexConsumers().draw();
        }
        void beginLock(MatrixStack g) {
            flush(g);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
        void drawLock(MatrixStack g, int cx, int cy, int dx, int dy) {
            RenderSystem.color4f((float)0.0f, (float)0.0f, (float)0.0f, (float)0.7f);
            SkillArt.sprite(g, LOCK, cx - 4 + dx, cy - 6 + dy, 10, 14);
            RenderSystem.color4f((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            SkillArt.sprite(g, LOCK, cx - 5 + dx, cy - 7 + dy, 10, 14);
        }
        void shard(MatrixStack g, double[] o, double timeOffset) {
            SkillArt.lock(g, LOCK, (int)o[0], (int)o[1], 0, 0);
        }
        void opacity(float alpha) {
            RenderSystem.color4f(1.0F, 1.0F, 1.0F, alpha);
        }
        SkillBadge badge(MatrixStack g, Place m) {
            MatrixStack pose = g;
            return SkillsScreen.this.badge(pose, m);
        }
    }
}
