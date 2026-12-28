package net.donila.friend.client.okno;

import static net.donila.friend.client.okno.WindowSession.*;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.CompoundTag;
import net.donila.friend.client.Sprites;import net.donila.friend.talk.Language;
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
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.okno.BoryaDoll;
import net.donila.friend.okno.BoryaWindow;
import net.donila.friend.okno.BoryaWindowState;
import net.donila.friend.okno.BoryaWindowFigure;
import net.donila.friend.task.WoodenThings;
import net.donila.friend.task.OtherWorld;
import net.donila.friend.task.IronThings;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;

@ClientOnly
public final class BoryaWindowScreen extends Screen implements MenuAccess<BoryaWindow> {
    static volatile BoryaWindowState state;
    private final WindowSession session = new WindowSession();
    private final WindowPortrait portrait = new WindowPortrait();
    private static final int WIDTH = 370;
    private static final int HEIGHT = 244;
    private static final int MAP_SH = 374;
    private static final int MAP_IN = 253;
    private static final ResourceLocation FRAME_BOX = McFriend.id("textures/gui/okno/borya_window_frame.png");
    private static final ResourceLocation TABLE = McFriend.id("textures/gui/okno/borya_window_plaque.png");
    private static final int TABLE_SH = 84;
    private static final int TABLE_IN = 26;
    private static final int TABLE_X = 143;
    private static final int FRAME_BOX_SH = 374;
    private static final int FRAME_BOX_IN = 248;
    private static final int STRIPE = 12;
    private static final int STRIPE_LOWER = 13;
    private static final int CORNER2 = 26;
    private static final int STEP_DRAW_PIC = 16;
    private static final int CX = 185;
    private static final int CY = 122;
    private static final int SQUEEZE = 14;
    private static final double BACKGROUND_MS = 150.0;
    private static final double CORNER_MS = 160.0;
    private static final double FLIGHT = 1.4;
    private static final double TABLE_WITH = 125.0;
    private static final double TABLE_MS = 210.0;
    private static final double INSIDE_WITH = 165.0;
    private static final double INSIDE_MS = 150.0;
    private static final double SPRINGY = 1.25;
    private static final double PERIOD = 0.8;
    private static final int DARKER = -15527149;
    private static final long BEGAN = Long.MIN_VALUE;
    private TextureTarget sharp;
    private static final ResourceLocation HEART = new ResourceLocation("minecraft", "hud/heart/full");
    private static final ResourceLocation FOOD = new ResourceLocation("minecraft", "hud/food_full");
    private static final ResourceLocation LIGHTNING = McFriend.id("okno/energy");
    private static final int ARMOR_X = 17;
    private static final int ARMOR_Y = 30;
    private static final int ARMOR_I = 32;
    private static final int ARMOR_STEP = 38;
    private static final int BORYA_X1 = 53;
    private static final int BORYA_Y1 = 30;
    private static final int BORYA_X2 = 197;
    private static final int BORYA_Y2 = 176;
    private static final int TOOL_SHORT_X = 17;
    private static final int TOOL_SHORT_Y = 184;
    private static final int TOOL_SHORT_I = 22;
    private static final int SHIELD_X = 175;
    private static final int P_X1 = 203;
    private static final int P_X2 = 353;
    private static final int WHERE_Y1 = 30;
    private static final int WHERE_Y2 = 58;
    private static final int TASK_Y1 = 62;
    private static final int TASK_Y2 = 104;
    private static final int STRIPE_Y1 = 108;
    private static final int STRIPE_Y2 = 170;
    private static final int NEED_Y1 = 174;
    private static final int NEED_Y2 = 206;
    private static final int PARTS = 10;
    private static final int PARTS2 = 12;
    private static final int SIGNATURE = -4934476;
    private static final int WHITE = -1;
    private static final int HAND = -1522361;
    private static final ResourceLocation[] STRENGTH = new ResourceLocation[]{
        InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
        InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
        InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
        InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS
    };
    private final BoryaWindow menu;
    ListTag history = new ListTag();

    static void figure(BoryaWindowFigure f) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || !(game.screen instanceof BoryaWindowScreen)) return;
        BoryaDoll doll = WindowPortrait.doll;
        WindowPortrait.offer(f, doll != null && doll.level() == game.level, () -> new BoryaDoll(game.level));
    }

    static void forgetsDoll() {
        WindowPortrait.clear();
    }

    public BoryaWindowScreen(BoryaWindow menu, Inventory your, Component title) {
        super(title);
        this.menu = menu;
        WorldCopy.HE.clearAway();
        BeingsInWindow.clearAway();
    }

    public BoryaWindow getMenu() {
        return this.menu;
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void drawHistory(GuiGraphics g) {
        WindowPanel.<net.minecraft.util.FormattedCharSequence>history(new Canvas(g), session, history.size(), i -> {
            CompoundTag entry = history.getCompound(i);
            CompoundTag translations = entry.getCompound("tr");
            String text = WindowSession.message(entry.getString("text"), translations.getString(Language.lang()),
                translations.getString("en"), entry.getString("speaker"), this.title.getString(),
                entry.getBoolean("addressed"), this.minecraft.level.getGameTime(), entry.getLong("tick"));
            return this.font.split(Component.literal(text), 326);
        }, (line, y) -> g.drawString(this.font, line, 21, y, -1, true));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return session.scroll(amount) || super.mouseScrolled(mouseX, mouseY, amount);
    }

    private void arrangement() {
        Window window = this.minecraft.getWindow();
        session.arrange(window.getWidth(), window.getHeight(), window.getGuiScale());
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        double t = this.moment();
        if (session.close < 0L || !(t <= 0.0)) {
            this.background(context, mouseX, mouseY, delta, smooth(heldDown(t / 150.0, 0.0, 1.0)));
            this.arrangement();
            BoryaWindowState with = state;
            boolean opened = t >= 160.0;
            PoseStack pose = context.pose();
            pose.pushPose();
            pose.translate(session.x0, session.y0, 0.0F);
            pose.scale(session.k, session.k, 1.0F);
            RenderSystem.enableBlend();
            if (opened) {
                context.blit(FRAME_BOX, -2, -7, 0.0F, 0.0F, 374, 253, 374, 253);
                if (!session.historyOpen) {
                    this.boxN(context, 53, 30, 197, 176);
                    WindowPanel.equipment(new Canvas(context), with);
                    WindowPanel.right(new Canvas(context), with);
                }
                this.drawHistory(context);
            } else {
                WindowPanel.frameBox(new Canvas(context), t);
            }

            pose.popPose();
            if (opened) {
                if (!session.historyOpen) this.borya(context, with, mouseX, mouseY);
                double a = 1.0 - smooth(heldDown((t - 165.0) / 150.0, 0.0, 1.0));
                if (a > 0.002) {
                    pose.pushPose();
                    pose.translate(session.x0, session.y0, 400.0F);
                    pose.scale(session.k, session.k, 1.0F);
                    context.fill(10, 10, 360, 233, (int)Math.round(a * 255.0) << 24 | 1250067);
                    pose.popPose();
                }
            }

            this.table(context, t);
            if (t >= END && session.close < 0L) {
                if (!session.historyOpen) this.hintText(context, mouseX, mouseY);
            }
        }
    }

    private double moment() {
        return session.moment(Util.getMillis(),
            () -> sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.25, 1.0),
            () -> sound(SoundEvents.ITEM_PICKUP, 0.15, 0.8));
    }

    static double heldDown(double x, double a, double b) { return WindowSession.heldDown(x, a, b); }
    static String far2(double blocks) { return WindowSession.far2(blocks); }

    private static void sound(SoundEvent z2, double thunder, double height) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(z2, (float)height, (float)thunder));
    }

    private void table(GuiGraphics g, double t) {
        double pt = (t - 125.0) / 210.0;
        if (!(pt <= 0.0)) {
            double m = pt >= 1.0 ? 1.0 : springy(pt, 1.25, 0.8);
            if (Math.abs(m - 1.0) < 0.005) {
                m = 1.0;
            }

            if (!(m <= 0.001)) {
                int top = t >= 160.0 ? -2 : 122 - size(t)[1];
                int trY = top - 5;
                PoseStack pose = g.pose();
                pose.pushPose();
                pose.translate(session.x0, session.y0, 500.0F);
                pose.scale(session.k, session.k, 1.0F);
                RenderSystem.enableBlend();
                pose.translate(185.0, trY + 13.0, 0.0);
                pose.scale((float)m, (float)m, 1.0F);
                if (Language.isRussian()) {
                    g.blit(TABLE, -42, -13, 0.0F, 0.0F, 84, 26, 84, 26);
                } else {
                    // Repeat the unlettered panel between the original end caps.
                    g.blit(TABLE, -42, -13, 0.0F, 0.0F, 16, 26, 84, 26);
                    for (int x = -26; x < 26; x += 8) {
                        g.blit(TABLE, x, -13, 6.0F, 0.0F, Math.min(8, 26 - x), 26, 84, 26);
                    }
                    g.blit(TABLE, 26, -13, 68.0F, 0.0F, 16, 26, 84, 26);
                    g.drawCenteredString(this.font, Language.tr("Боря"), 0, -4, 0xFFFFFFFF);
                }
                pose.popPose();
            }
        }
    }

    private void background(GuiGraphics g, int mouseX, int mouseY, float share2, double af) {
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
            world3.bindWrite(false);
        } else if (this.sharp != null) {
            this.sharp.destroyBuffers();
            this.sharp = null;
        }

        this.renderBackground(g);
        g.flush();
        if (melt) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, this.sharp.getColorTextureId());
            Matrix4f m = g.pose().last().pose();
            float a = (float)(1.0 - af);
            BufferBuilder bb = Tesselator.getInstance().getBuilder();
            bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bb.vertex(m, 0.0F, 0.0F, 0.0F).uv(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            bb.vertex(m, 0.0F, this.height, 0.0F).uv(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            bb.vertex(m, this.width, this.height, 0.0F).uv(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            bb.vertex(m, this.width, 0.0F, 0.0F).uv(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, a).endVertex();
            BufferUploader.drawWithShader(bb.end());
        }
    }

    public void tick() {
        super.tick();
        BeingsInWindow.tick();
        BoryaDoll doll = WindowPortrait.doll;
        if (doll != null && doll.level() == this.minecraft.level) WindowPortrait.applyFrame();
        LivingEntity alive = live(state);
        portrait.liveTick(alive == null ? -1 : alive.tickCount);
        if (session.close >= 0L && this.moment() <= 0.0 && this.minecraft.player != null) {
            this.minecraft.player.closeContainer();
        }
    }

    private LivingEntity live(BoryaWindowState with) {
        int whose = WindowPortrait.owner(with);
        if (whose < 0 || this.minecraft.level == null) return null;
        net.minecraft.world.entity.Entity found = this.minecraft.level.getEntity(whose);
        return found instanceof LivingEntity ? (LivingEntity) found : null;
    }

    private void far(GuiGraphics g, BoryaWindowState with, int x, int y) {
        if (this.minecraft.player != null) {
            String word = WindowPanel.distance(with, this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ());
            int fits = 348 - x;
            int width = this.font.width(word);
            if (width <= fits) {
                g.drawString(this.font, word, x, y, -1, true);
            } else {
                float smaller = (float)fits / width;
                this.scaledWithShadow(g, word, x, y + (1.0F - smaller) * 9.0F / 2.0F, smaller, -1);
            }
        }
    }

    /**
     * Уменьшенный текст с тенью. Ванильная тень ({@code drawString(..., true)}) сдвинута на 1 пиксель шрифта, а при
     * дробном масштабе это дробная доля экранного пикселя: тень выбирает пиксели шрифта (nearest) с другой фазой, чем
     * сам текст, и её тёмные пиксели проступают в буквах, где у текста выпал столбец. Поэтому тень рисуется отдельно
     * со сдвигом на целые экранные пиксели, а начало строки прижато к сетке пикселей: тень - точная копия текста.
     */
    private void scaledWithShadow(GuiGraphics g, String text, int x, float y, float scale, int color) {
        float top = (float)Math.round(y * session.pixelsPerUnit) / session.pixelsPerUnit;
        float shadowShift = (float)Math.max(1, (int)Math.floor(session.pixelsPerUnit * scale)) / session.pixelsPerUnit;
        // Цвет тени как у ванильного Font: каждый канал в четыре раза темнее, прозрачность та же.
        int shadowColor = color & 0xFF000000 | (color & 0xFCFCFC) >> 2;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + shadowShift, top + shadowShift, 0.0F);
        pose.scale(scale, scale, 1.0F);
        g.drawString(this.font, text, 0, 0, shadowColor, false);
        pose.popPose();
        pose.pushPose();
        // Текст над тенью, как в ванильном Font (SHADOW_OFFSET по z).
        pose.translate(x, top, 0.03F);
        pose.scale(scale, scale, 1.0F);
        g.drawString(this.font, text, 0, 0, color, false);
        pose.popPose();
    }

    private boolean inEdge() {
        return this.minecraft.level != null && OtherWorld.World.which2(this.minecraft.level) == OtherWorld.World.EDGE;
    }

    private boolean inOtherWorld() {
        return this.minecraft.level != null && !OtherWorld.top(this.minecraft.level);
    }

    private void noise(GuiGraphics g, int x1, int y1, int x2, int y2) {
        WindowPanel.noise(new Canvas(g), session.k, Util.getMillis(), x1, y1, x2, y2);
    }

    private void boxN(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, -10855846);
        g.fill(x1, y1, x2 - 1, y2 - 1, -16053493);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, -1072557550);
    }

    private void cellN(GuiGraphics g, int x, int y, int ya) {
        g.fill(x, y, x + ya, y + ya, -9539986);
        g.fill(x, y, x + ya - 1, y + ya - 1, -15066598);
        g.fill(x + 1, y + 1, x + ya - 1, y + ya - 1, -13750738);
    }

    private void thing2(GuiGraphics g, ItemStack what, int x, int y, float scale) {
        if (!what.isEmpty()) {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x, y, 0.0F);
            pose.scale(scale, scale, 1.0F);
            g.renderItem(what, 0, 0);
            g.renderItemDecorations(this.font, what, 0, 0);
            pose.popPose();
        }
    }

    private void iconDoes(GuiGraphics g, BoryaWindowState with, int x, int y) {
        if (with.iconSpecial() != 1 && with.iconSpecial() != 2) {
            this.thing2(g, with.icon(), x, y, 1.0F);
        } else {
            RenderSystem.enableBlend();
            Sprites.blitImage(            g, with.iconSpecial() == 1 ? HEART : LIGHTNING, x - 1, y - 1, 18, 18);
        }
    }

    final class Canvas implements WindowPanel.Equipment<ItemStack> {
        private final GuiGraphics g;

        Canvas(GuiGraphics g) { this.g = g; }

        public ItemStack slot(int index) { return menu.getSlot(index).getItem(); }
        public ItemStack main(BoryaWindowState state) { return state.inHand(); }
        public ItemStack offhand(BoryaWindowState state) { return state.inLeftSide(); }
        public boolean empty(ItemStack stack) { return stack.isEmpty(); }
        public int own(ItemStack stack) { return BoryaSack.own2(stack); }
        public void cell(int x, int y, int size) { cellN(g, x, y, size); }
        public void item(ItemStack stack, int x, int y, float scale) { thing2(g, stack, x, y, scale); }
        public void highlight(int x, int y) {
            g.renderOutline( x + 1, y + 1, 20, 20, -1522361);
        }

        public void armorIcon(int i, int x, int y) {
                RenderSystem.enableBlend();
                g.blit(x + 4, y + 4, 0, 24, 24, (TextureAtlasSprite)minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(STRENGTH[i]));
        }

        public void toolIcon(int i, int x, int y) {
                    RenderSystem.enableBlend();
                    g.blit(
                        x + 3,
                        y + 3,
                        0,
                        16,
                        16,
                        (TextureAtlasSprite)minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(BoryaSack.outline(BoryaSack.IN_WINDOW[i]))
                    );
        }

        void frame(int x, int y, float u, float v, int width, int height) {
            g.blit(FRAME_BOX, x, y, u, v, width, height, 374, 253);
        }

        void fill(int x, int y, int x2, int y2, int color) {
            g.fill(x, y, x2, y2, color);
        }

        void label(String text, int x, int y, int color) {
            g.drawString(font, text, x, y, color, true);
        }

        void task(String text, int x, int y, int maxWidth) {
            List<FormattedCharSequence> lines = font.split(Component.literal(text), maxWidth);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                int top = y + (lines.size() == 1 ? 4 : i * 10);
                g.drawString(font, lines.get(i), x, top, -1, true);
            }
        }

        void meterIcon(WindowPanel.Meter type, int x, int y) {
            ResourceLocation icon = type == WindowPanel.Meter.HEALTH ? HEART : type == WindowPanel.Meter.FOOD ? FOOD : LIGHTNING;
            RenderSystem.enableBlend();
            Sprites.blitImage(g, icon, x, y, 18, 18);
        }

        boolean inEdge() { return BoryaWindowScreen.this.inEdge(); }
        boolean inOtherWorld() { return BoryaWindowScreen.this.inOtherWorld(); }
        int width(String text) { return font.width(text); }
        void box(int x, int y, int x2, int y2) { boxN(g, x, y, x2, y2); }
        void distance(BoryaWindowState state, int x, int y) { far(g, state, x, y); }
        void icon(BoryaWindowState state, int x, int y) { iconDoes(g, state, x, y); }
        void dirt(int x, int y) { thing2(g, new ItemStack(Items.DIRT), x, y, 1.0F); }
        void wood(WoodenThings.Order item, int x, int y, float scale) { thing2(g, new ItemStack(item.object()), x, y, scale); }
        void armor(IronThings.ArmorPiece item, int x, int y, float scale) { thing2(g, new ItemStack(item.object()), x, y, scale); }
    }

    private void borya(GuiGraphics g, BoryaWindowState with, int mouseX, int mouseY) {
        BoryaDoll copies = WindowPortrait.doll;
        LivingEntity alive = live(with);
        LivingEntity whomGen = alive != null && (copies == null || !portrait.onDoll) ? alive : copies;
        if (alive != null && portrait.restoreAngles(alive.getId(), alive.tickCount, alive.yHeadRot, alive.yBodyRot,
                alive.yHeadRotO, alive.yBodyRotO)) {
            alive.yHeadRotO = portrait.oldHead;
            alive.yBodyRotO = portrait.oldBody;
        }
        if (this.inEdge()) {
            this.noise(
                g,
                Math.round(session.x0 + 54.0F * session.k),
                Math.round(session.y0 + 31.0F * session.k),
                Math.round(session.x0 + 196.0F * session.k),
                Math.round(session.y0 + 175.0F * session.k)
            );
        } else if (whomGen != null) {
            if (BoryaCamera.may() && !BoryaWindowScreen.imageDropped) {
                try {
                    BoryaWindowScreen.liveImage(this, g, whomGen);
                    return;
                } catch (RuntimeException fault) {
                    BoryaWindowScreen.imageDropped = true;
                    McFriend.LOGGER.warn("Окно Бори: картинка мира не рисуется, показываю фигуру", fault);
                }
            }

            int x1 = Math.round(session.x0 + 55.0F * session.k);
            int y1 = Math.round(session.y0 + 32.0F * session.k);
            int x2 = Math.round(session.x0 + 195.0F * session.k);
            int y2 = Math.round(session.y0 + 174.0F * session.k);
            int scale = Math.round((y2 - y1) * 0.42F);
            // 1.20.1 принимает якорь низ-центра вместо прямоугольника (как (leftPos+51, topPos+75) в ванили):
            // x — середина по горизонтали, y — линия ступней. Два последних float тут уже не абсолютные
            // координаты мыши, а смещения от центра (внутри считается atan(смещение / 40)); в 1.21 этот центр
            // выводился из прямоугольника, поэтому здесь он вычитается заранее.
            int cx = (x1 + x2) / 2;
            int cy = (y1 + y2) / 2;
            // 1.21 центрировал фигуру в прямоугольнике, 1.20.1 ставит её ступнями на y: чтобы фигура
            // стояла там же, ступни опускаются на половину роста в пикселях.
            int feetPos = cy + Math.round(whomGen.getBbHeight() * scale / 2.0F);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, feetPos, scale, (float)(cx - mouseX), (float)(cy - mouseY), whomGen);
        }
    }

    /** Один раз упавшая картинка мира больше не пытается рисоваться — окно живёт дальше. */
    private static boolean imageDropped;

    /**
     * Живая картинка мира внутри окна.
     *
     * <p>Вынесена отдельным методом, чтобы сбой отрисовки можно было поймать в одном месте:
     * картинка — самая хрупкая часть окна (свой рендер мира, свой шейдер, свой буфер), и её
     * падение не должно закрывать игру.
     */
    private static void liveImage(BoryaWindowScreen SCREEN_N, GuiGraphics g, LivingEntity whomGen) {
        double gs = SCREEN_N.minecraft.getWindow().getGuiScale();
        try {
            BoryaCamera.drawPic(
            g,
            whomGen,
            (int)Math.round((SCREEN_N.session.x0 + 54.0F * SCREEN_N.session.k) * gs),
            (int)Math.round((SCREEN_N.session.y0 + 31.0F * SCREEN_N.session.k) * gs),
            (int)Math.round((SCREEN_N.session.x0 + 196.0F * SCREEN_N.session.k) * gs),
            (int)Math.round((SCREEN_N.session.y0 + 175.0F * SCREEN_N.session.k) * gs),
                SCREEN_N.minecraft.getFrameTime()
            );
        } finally {
            // Картинка гасит слой света под себя; если не вернуть его (в том числе после сбоя),
            // весь мир и сущности после окна рисуются чёрными.
            SCREEN_N.minecraft.gameRenderer.lightTexture().turnOnLightLayer();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private void hintText(GuiGraphics g, int mouseX, int mouseY) {
        ItemStack above = WindowPanel.hover(new Canvas(g), state, session, mouseX, mouseY);
        if (above != null && !above.isEmpty()) {
            g.renderTooltip(this.font, above, mouseX, mouseY);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return session.click(mouseX, mouseY, button == 0) || super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return session.drag(deltaX, deltaY) || super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return session.release(button == 0) || super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (WindowPanel.key(session, BoryaWindowClient.key != null && BoryaWindowClient.key.matches(keyCode, scanCode),
                BoryaWindowClient.heldDownWas, this.minecraft.options.keyInventory.matches(keyCode, scanCode), this::onClose)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void onClose() {
        session.close(Util.getMillis(), () -> this.minecraft.player.closeContainer(),
            () -> sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 0.25, 1.0));
    }

    public void removed() {
        if (this.minecraft.player != null) {
            this.menu.removed(this.minecraft.player);
        }

        forgetsDoll();
        WorldCopy.HE.clearAway();
        BeingsInWindow.clearAway();
        BoryaCamera.closes2();
        if (this.sharp != null) {
            this.sharp.destroyBuffers();
            this.sharp = null;
        }
    }
}
