package net.donila.friend.client.skills;

import net.donila.friend.client.Blur;
import net.donila.friend.client.Sprites;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.client.skills.SkillHub.Place;
import net.donila.friend.client.skills.SkillHub.Arrangement;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Eyes;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@ClientOnly
public class SkillsScreen extends Screen {
    public static KeyMapping key;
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
    private TextureTarget sharp;
    private static final ResourceLocation LOCK = new ResourceLocation("minecraft", "container/cartography_table/locked");
    private BoryaEntity borya;
    private TextureTarget layer2;
    private boolean behindUs;

    public SkillsScreen() {
        super(Component.translatable("mcfriend.companion.skills", net.donila.friend.client.CompanionProfile.displayName()));
        paint.keyRelease = key == null || !key.isDown();
    }

    private static boolean keyPressed(Minecraft game) {
        if (key == null) {
            return false;
        }

        Key toward = InputConstants.getKey(key.saveString());
        return toward.getType() == Type.KEYSYM && toward.getValue() >= 0 && InputConstants.isKeyDown(game.getWindow().getWindow(), toward.getValue());
    }

    public void mineIfMay() {
        paint.openMine(minecraft != null && minecraft.screen == this, Util::getMillis);
    }

    public static boolean mayOpens(Minecraft game) {
        return SkillPainting.mayOpen(() -> keyPressed(game));
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return paint.pressed(key != null && key.matches(keyCode, scanCode), shouldCloseOnEsc(), this::onClose)
                || super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (key != null && key.matches(keyCode, scanCode)) {
            paint.keyRelease = true;
        }

        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    public boolean isPauseScreen() {
        return paint.occupied();
    }

    public boolean shouldCloseOnEsc() {
        return true;
    }

    private boolean locked2() {
        return paint.occupied();
    }

    protected void init() {
        if (this.art == null) {
            this.art = new SkillArt();
            this.paint.art = this.art;
            this.hub.init(this, SkillResources.loaded(this.minecraft.getResourceManager()), (branch, tier) -> {});
        }
    }

    SkillArt.Texture object(String name) {
        return this.art.texture2("пр_" + name, this.art.picture2(new ResourceLocation("minecraft", "textures/item/" + name + ".png")), 1, 0, false);
    }

    SkillArt.Texture cube(String name) {
        return this.art.texture2("куб_" + name, this.art.picture2(McFriend.id("textures/gui/skills/cube_" + name + ".png")), 1, 0, true);
    }

    SkillArt.Texture slash(int i) {
        return this.art.texture2("slash_" + i, this.art.picture2(McFriend.id("textures/gui/skills/slash_" + i + ".png")), 1, 0, true);
    }

    SkillArt.Picture stage(int i) {
        return this.art.picture2(new ResourceLocation("minecraft", "textures/block/destroy_stage_" + i + ".png"));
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
        return this.art.texture2("ч_" + name, this.art.picture2(new ResourceLocation("minecraft", "textures/particle/" + name + ".png")), 1, 0, false);
    }

    private void scale() {
        Window window = this.minecraft.getWindow();
        int PW = window.getWidth();
        int PH = window.getHeight();
        int s = SkillHub.scale(PW, PH);
        this.s = s;
        this.W = PW / s;
        this.H = PH / s;
        this.f = s / window.getGuiScale();
    }

    private double[] mouse() {
        Window window = minecraft.getWindow();
        return SkillPainting.mouse(behindUs, minecraft.mouseHandler.xpos(), minecraft.mouseHandler.ypos(),
                window.getWidth(), window.getHeight(), window.getScreenWidth(), window.getScreenHeight(), s);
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

    public void renderBackground(GuiGraphics context) {
        double q = SkillPainting.fade(Util.getMillis(), opens);
        if (!(q >= 1.0) && this.minecraft.level != null) {
            RenderTarget world3 = this.minecraft.getMainRenderTarget();
            if (this.sharp == null || this.sharp.width != world3.width || this.sharp.height != world3.height) {
                if (this.sharp != null) {
                    this.sharp.destroyBuffers();
                }

                this.sharp = new TextureTarget(world3.width, world3.height, false, Minecraft.ON_OSX);
            }

            context.flush();
            GlStateManager._glBindFramebuffer(36008, world3.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, this.sharp.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, world3.width, world3.height, 0, 0, world3.width, world3.height, 16384, 9728);
            this.sharp.bindWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(16384, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);
            Blur.applied(this.minecraft.getFrameTime());
            world3.bindWrite(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, this.sharp.getColorTextureId());
            Matrix4f m = context.pose().last().pose();
            float a = (float)(1.0 - q);
            BufferBuilder bb = Tesselator.getInstance().getBuilder();
            bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bb.vertex(m, 0.0F, 0.0F, 0.0F).uv(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            bb.vertex(m, 0.0F, this.height, 0.0F).uv(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            bb.vertex(m, this.width, this.height, 0.0F).uv(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            bb.vertex(m, this.width, 0.0F, 0.0F).uv(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            BufferUploader.drawWithShader(bb.end());
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)q);
            SkillPanel.backdrop(context, this.width, this.height);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            if (this.sharp != null) {
                this.sharp.destroyBuffers();
                this.sharp = null;
            }

            SkillPanel.backdrop(context, this.width, this.height);
        }
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        if (this.opens == Long.MIN_VALUE) {
            this.opens = now;
        }

        this.renderBackground(context);
        this.scale();
        Arrangement L = SkillHub.arrangement(this.W, this.H);
        double[] mouse = this.mouse();
        double growthBorya = hub.frame(this, L, now, mouse, gaze, doll, behindUs,
            this.font::width, () -> SkillSounds.sound(SoundEvents.CHEST_LOCKED, 0.35, 1.0));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = context.pose();
        pose.pushPose();
        pose.scale((float)this.f, (float)this.f, 1.0F);
        paint.layers(context, L, growthBorya, now, mouse);
        pose.pushPose();
        pose.translate(0.0F, 0.0F, 300.0F);
        paint.labels(context, L, now);
        int titleX = doneX();
        SkillPanel.plaque(context, titleX, 4, 1.0F);
        context.drawCenteredString(this.font, this.title, titleX + SkillPanel.PLAQUE_W / 2, 13, 16777215);
        int bx = this.doneX();
        int by = this.doneY();
        boolean locked2 = this.locked2();
        SkillPanel.plaque(context, bx, by, locked2 ? 0.55F : 1.0F);
        context.drawCenteredString(this.font, CommonComponents.GUI_DONE, bx + SkillPanel.PLAQUE_W / 2, by + 9, locked2 ? 10526880 : 16777215);
        pose.popPose();
        pose.popPose();
        this.borya(context, L, growthBorya);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.scale();
            if (SkillSelection.click(this, this.mouse(), this.doneX(), this.doneY(), this.locked2(), this.hub.above, this.hub.aim)) return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    void finish() {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        this.onClose();
    }

    void openFight() {
        this.behindUs = true;
        this.minecraft.setScreen(new FightScreen(this));
    }

    void openMine() {
        this.behindUs = true;
        this.minecraft.setScreen(new MineScreen(this));
    }

    void openBranch(Branches.Branch window) {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        this.behindUs = true;
        this.minecraft.setScreen(new BranchScreen(this, window));
    }

    static ItemStack tierIcon(SkillBranches.Tier with) {
        return SkillPainting.tierItem(with, name -> {
            ResourceLocation rl = ResourceLocation.tryParse(name);
            if (rl != null) {
                Item object = BuiltInRegistries.ITEM.get(rl);
                return new ItemStack(object);
            }
            return null;
        }, ItemStack::isEmpty, () -> new ItemStack(Items.BOOK),
                icon -> icon.enchant(Enchantments.UNBREAKING, 1));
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

    private SkillBadge badge(PoseStack pose, Place place) {
        return new SkillBadge(this, hub, art, paint.iconDx, paint.iconDy) {
            void push() { pose.pushPose(); }
            void pop() { pose.popPose(); }
            void move(float x, float y) { pose.translate(x, y, 0.0F); }
            void rotate(float angle) { pose.mulPose(Axis.ZP.rotation(angle)); }
            void scale(float factor) { pose.scale(factor, factor, 1.0F); }
            void quad(SkillArt.Texture texture, float x, float y, float x1, float y1, float r, float g,
                      float b, float alpha, boolean stack) {
                SkillArt.quad(pose.last().pose(), texture, x, y, x1, y1, r, g, b, alpha, stack);
            }
            void shine(SkillHover h, SkillBranches.Tier tier, int index, float x, float y, float x1, float y1, long now) {
                SkillsScreen.this.paint.shine(pose.last().pose(), h, tier, index, x, y, x1, y1, now);
            }
            boolean swordClip(Place m, SkillHover h, SkillBranches.Tier tier, int index, boolean above, long now) {
                return SkillsScreen.this.paint.swordClip(pose.last().pose(), m, h, tier, index, above, now);
            }
            void effectClip(Place m, SkillHover h, long now) {
                SkillsScreen.this.paint.effectClip(pose.last().pose(), m, h, now);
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

    private void turns(
        PoseStack pose, SkillArt.Texture tr, double x, double y, double z, double corner2, double ox, double oy, float r, float g, float b, float a
    ) {
        pose.pushPose();
        pose.translate((float)(x + ox), (float)(y + oy), 0.0F);
        pose.mulPose(Axis.ZP.rotation((float)corner2));
        float h = (float)(z / 2.0);
        SkillArt.quad(pose.last().pose(), tr, (float)(-h - ox), (float)(-h - oy), (float)(h - ox), (float)(h - oy), r * a, g * a, b * a, a, false);
        pose.popPose();
    }

    private static Matrix4f alongCorner(Matrix4f base, double[] tr, double dx, double dy) {
        SkillPainting.Basis basis = new SkillPainting.Basis(tr);
        return new Matrix4f(base)
            .mul(
                new Matrix4f(
                    (float)basis.ux,
                    (float)basis.uy,
                    0.0F,
                    0.0F,
                    (float)basis.vx,
                    (float)basis.vy,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    1.0F,
                    0.0F,
                    (float)(tr[0] + dx),
                    (float)(tr[1] + dy),
                    0.0F,
                    1.0F
                )
            );
    }

    SkillArt.Picture darkerIcon(SkillBranches.Tier with, int tier) {
        return paint.darkerIcon(with, tier);
    }

    private BoryaEntity ownBorya() {
        if (this.borya == null && this.minecraft.level != null) {
            this.borya = (BoryaEntity)ModEntities.BORYA.create(this.minecraft.level);
            if (this.borya != null) {
                this.borya.eyes().doll(this.doll);
            }
        }

        if (this.borya != null) {
            this.borya.tickCount = (int)(Util.getMillis() / 50L);
            float body = (float)(180.0 - this.gaze.body());
            float head = (float)(180.0 - this.gaze.head());
            float tilt = (float)(-this.gaze.tilt());
            this.borya.yBodyRot = this.borya.yBodyRotO = body;
            this.borya.setYRot(body);
            this.borya.yRotO = body;
            this.borya.yHeadRot = this.borya.yHeadRotO = head;
            this.borya.setXRot(tilt);
            this.borya.xRotO = tilt;
        }

        net.donila.friend.client.CompanionProfile.applyPreview(this.borya);
        return this.borya;
    }

    private void borya(GuiGraphics g, Arrangement L, double growth) {
        BoryaEntity borya = this.ownBorya();
        SkillPainting.Preview preview = SkillPainting.preview(L, growth, s, f);
        if (borya != null && preview != null) {
            float K = preview.scale;
            float x0 = preview.left, x1 = preview.right, y0 = preview.top, y1 = preview.bottom;
            double scaleGames = this.minecraft.getWindow().getGuiScale();
            int tw = Math.max(1, (int)Math.ceil((x1 - x0) * scaleGames * 3.0));
            int th = Math.max(1, (int)Math.ceil((y1 - y0) * scaleGames * 3.0));
            if (this.layer2 == null || this.layer2.width != tw || this.layer2.height != th) {
                if (this.layer2 != null) {
                    this.layer2.destroyBuffers();
                }

                this.layer2 = new TextureTarget(tw, th, true, Minecraft.ON_OSX);
            }

            g.flush();
            Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
            VertexSorting sorting = RenderSystem.getVertexSorting();
            this.layer2.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            this.layer2.clear(Minecraft.ON_OSX);
            this.layer2.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(x0, x1, y1, y0, 1000.0F, 21000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.defaultBlendFunc();

            try {
                g.pose().pushPose();
                g.pose().scale((float)this.f, (float)this.f, 1.0F);
                // 1.20.1: у renderEntityInInventory нет сдвига Vector3f (в 1.21 там передавался нулевой —
                // сдвига не было), а масштаб — int; якорь (cx, footY) — низ-центр фигуры, как в ванильном инвентаре.
                InventoryScreen.renderEntityInInventory(
                    g, L.cx(), L.footY(), (int)Math.round(16.0F * K * growth), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), borya
                );
                g.pose().popPose();
            } finally {
                this.minecraft.getMainRenderTarget().bindWrite(true);
                RenderSystem.setProjectionMatrix(projection, sorting);
            }

            RenderSystem.bindTexture(this.layer2.getColorTextureId());
            GL30.glGenerateMipmap(3553);
            GL11.glTexParameteri(3553, 10241, 9987);
            GL11.glTexParameteri(3553, 10240, 9729);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, this.layer2.getColorTextureId());
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 400.0F);
            Matrix4f m = g.pose().last().pose();
            BufferBuilder bb = Tesselator.getInstance().getBuilder();
            bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            bb.vertex(m, x0, y0, 0.0F).uv(0.0F, 1.0F).endVertex();
            bb.vertex(m, x0, y1, 0.0F).uv(0.0F, 0.0F).endVertex();
            bb.vertex(m, x1, y1, 0.0F).uv(1.0F, 0.0F).endVertex();
            bb.vertex(m, x1, y0, 0.0F).uv(1.0F, 1.0F).endVertex();
            BufferUploader.drawWithShader(bb.end());
            g.pose().popPose();
            RenderSystem.defaultBlendFunc();
        }
    }

    public void added() {
        this.behindUs = false;
    }

    void release2() {
        this.behindUs = false;
        this.removed();
    }

    public void removed() {
        if (!this.behindUs) {
            mineAtOnceNow = false;
            if (this.hub.promotion != null) {
                this.hub.promotion.counted();
            }
            if (this.layer2 != null) {
                this.layer2.destroyBuffers();
                this.layer2 = null;
            }

            if (this.sharp != null) {
                this.sharp.destroyBuffers();
                this.sharp = null;
            }

            if (this.art != null) {
                this.art.close();
                this.art = null;
            }

            this.hub.aliveTr = this.hub.aliveToward = null;
            this.hub.aliveKey = null;
            this.paint.clear();
            super.removed();
        }
    }

    private final class Painter extends SkillPainting<GuiGraphics, Matrix4f> {
        Painter() { super(SkillsScreen.this, SkillsScreen.this.hub, false); }
        SkillArt.Picture portrait() { return art.picture2(McFriend.id("textures/entity/borya2.png")); }
        SkillArt.Picture vanilla(String path) { return art.picture2(new ResourceLocation("minecraft", path)); }
        void push(GuiGraphics g) { g.pose().pushPose(); }
        void pop(GuiGraphics g) { g.pose().popPose(); }
        void move(GuiGraphics g, float x, float y) {
            g.pose().translate(x, y, 0.0F);
        }
        void scale(GuiGraphics g, float factor) {
            g.pose().scale(factor, factor, 1.0F);
        }
        Matrix4f matrix(GuiGraphics g) { return g.pose().last().pose(); }
        Matrix4f corner(Matrix4f base, double[] vertices, double dx, double dy) {
            return alongCorner(base, vertices, dx, dy);
        }
        void quad(Matrix4f matrix, SkillArt.Texture texture, float x0, float y0, float x1, float y1,
                  float r, float g, float b, float alpha, boolean stack) {
            SkillArt.quad(matrix, texture, x0, y0, x1, y1, r, g, b, alpha, stack);
        }
        void multiply(GuiGraphics g, SkillArt.Texture texture, int x0, int y0, int x1, int y1) {
            SkillArt.quadMultiply(matrix(g), texture, x0, y0, x1, y1);
        }
        void sprite(GuiGraphics g, String name, int x, int y, int width, int height) {
            Sprites.blitImage(g, McFriend.id("skills/" + name), x, y, width, height);
        }
        void fill(GuiGraphics g, int x, int y, int x1, int y1, int color) {
            g.fill( x, y, x1, y1, color);
        }
        void centered(GuiGraphics g, String text, int x, int y, int color) {
            g.drawCenteredString(font, text, x, y, color);
        }
        void text(GuiGraphics g, String text, int x, int y, int color) {
            g.drawString(font, text, x, y, color, true);
        }
        int width(String text) { return font.width(text); }
        void flush(GuiGraphics g) {
            g.flush();
        }
        void beginLock(GuiGraphics g) {
            flush(g);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
        }
        void drawLock(GuiGraphics g, int cx, int cy, int dx, int dy) {
            RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.7F);
            Sprites.blitImage(                g, LOCK, cx - 4 + dx, cy - 6 + dy, 10, 14);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            Sprites.blitImage(                g, LOCK, cx - 5 + dx, cy - 7 + dy, 10, 14);
        }
        void shard(GuiGraphics g, double[] o, double timeOffset) {
            g.blit(Sprites.texture2(LOCK), (int)o[0], (int)o[1], 2, 2, (float)(0), (float)(0), 2, 2, 10, 14);
        }
        void opacity(float alpha) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        }
        SkillBadge badge(GuiGraphics g, Place m) {
            PoseStack pose = g.pose();
            return SkillsScreen.this.badge(pose, m);
        }
    }
}
