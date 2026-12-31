/*
 * Decompiled with CFR 0.152.
 * Порт 1.21.1 -> 1.16.5 (yarn):
 * - Screen+ScreenHandlerProvider -> HandledScreen<ОкноБори> (SPI registerMenuScreen требует HandledScreen);
 *   render полностью переопределён (слоты/фон HandledScreen не рисуются, как в оригинале),
 *   mouseClicked/mouseDragged/mouseReleased не зовут super (в оригинале super = Screen без детей),
 *   tick/removed без super (HandledScreen добавил бы проверку смерти и handler.close).
 * - DrawContext -> MatrixStack + DrawableHelper/TextRenderer/ItemRenderer; drawGuiTexture -> drawTexture;
 *   drawBorder -> 4 fill; drawItemTooltip -> Screen.renderTooltip; drawSprite есть в 1.16.5 (javap).
 * - shouldPause -> isPauseScreen; close -> onClose; inventoryKey -> keyInventory;
 *   ScreenHandler.onClosed (1.21) -> close(PlayerEntity) (1.16.5, javap).
 * - InventoryScreen.drawEntity: 1.16.5 6-арг (центрX, низY, размер, mouseX-центрX, mouseY-низY, entity).
 * - SoundEvents.BLOCK_VAULT_* (1.21) -> BLOCK_CHEST_OPEN/CLOSE (ближайший аналог в 1.16.5).
 * - Иконки сердца/еды: 1.21 hud-спрайты -> регионы GUI_ICONS_TEXTURE (52,0)/(52,27) 9x9 -> 18x18.
 * - Identifier текстур: 1.16.5 bindTexture сам добавляет textures/ и .png.
 */
package net.donila.friend.client.okno;

import static net.donila.friend.client.okno.WindowSession.*;

import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtCompound;
import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;

import net.minecraft.text.LiteralText;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.World;
import net.minecraft.util.math.Matrix4f;
import org.lwjgl.opengl.GL11;

@ClientOnly
public final class BoryaWindowScreen
extends HandledScreen<BoryaWindow> {
    static volatile BoryaWindowState state;
    final WindowSession session = new WindowSession();
    private final WindowPortrait portrait = new WindowPortrait();
    private static final int WIDTH = 370;
    private static final int HEIGHT = 244;
    private static final int MAP_SH = 374;
    private static final int MAP_IN = 253;
    private static final Identifier FRAME_BOX;
    private static final Identifier TABLE;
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
    private Framebuffer sharp;
    private static final Identifier HEART;
    private static final Identifier FOOD;
    private static final Identifier LIGHTNING;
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
    private static final Identifier[] STRENGTH;
    private final BoryaWindow menu;
    NbtList history = new NbtList();

    static void figure(BoryaWindowFigure f) {
        MinecraftClient game = MinecraftClient.getInstance();
        if (game.world == null || !(game.currentScreen instanceof BoryaWindowScreen)) return;
        BoryaDoll doll = WindowPortrait.doll;
        WindowPortrait.offer(f, doll != null && doll.getEntityWorld() == game.world, () -> new BoryaDoll(game.world));
    }

    static void forgetsDoll() {
        WindowPortrait.clear();
    }

    public BoryaWindowScreen(BoryaWindow menu, PlayerInventory your, Text title) {
        super(menu, your, title);
        this.menu = menu;
        WorldCopy.HE.clearAway();
        BeingsInWindow.clearAway();
    }

    @Override
    public BoryaWindow getScreenHandler() {
        return this.menu;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /* HandledScreen требует abstract drawBackground; render переопределён целиком и не зовёт его. */
    @Override
    protected void drawBackground(MatrixStack g, float delta, int mouseX, int mouseY) {
    }

    private void drawHistory(MatrixStack g) {
        WindowPanel.<net.minecraft.text.OrderedText>history(new Canvas(g), session, session.count(history.size()), i -> {
            if (session.tab != 0) return this.textRenderer.wrapLines(new net.minecraft.text.LiteralText(session.rows().get(i)), 326);
            NbtCompound entry = history.getCompound(i);
            NbtCompound translations = entry.getCompound("tr");
            String text = WindowSession.message(entry.getString("text"), translations.getString(Language.lang()),
                translations.getString("en"), entry.getString("speaker"), this.title.getString(),
                entry.getBoolean("addressed"), this.client.world.getTime(), entry.getLong("tick"));
            return this.textRenderer.wrapLines(new net.minecraft.text.LiteralText(text), 326);
        }, (line, y) -> this.textRenderer.drawWithShadow(g, line, 21, y, -1));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return session.scroll(amount) || super.mouseScrolled(mouseX, mouseY, amount);
    }

    private void arrangement() {
        Window window = this.client.getWindow();
        session.arrange(window.getFramebufferWidth(), window.getFramebufferHeight(), window.getScaleFactor());
    }

    @Override
    public void render(MatrixStack g, int mouseX, int mouseY, float delta) {
        double t = this.moment();
        if (session.close >= 0L && t <= 0.0) {
            return;
        }
        this.background(g, mouseX, mouseY, delta, smooth(heldDown(t / 150.0, 0.0, 1.0)));
        this.arrangement();
        BoryaWindowState with = state;
        boolean opened = t >= 160.0;
        MatrixStack pose = g;
        pose.push();
        pose.translate(session.x0, session.y0, 0.0f);
        pose.scale(session.k, session.k, 1.0f);
        RenderSystem.enableBlend();
        if (opened) {
            this.texture2(g, FRAME_BOX, -2, -7, 0.0f, 0.0f, 374, 253, 374, 253);
            if (!session.historyOpen) {
                this.boxN(g, 53, 30, 197, 176);
                WindowPanel.equipment(new Canvas(g), with);
                WindowPanel.right(new Canvas(g), with);
            }
            this.drawHistory(g);
        } else {
            WindowPanel.frameBox(new Canvas(g), t);
        }
        pose.pop();
        if (opened) {
            if (!session.historyOpen) this.borya(g, with, mouseX, mouseY);
            double a = 1.0 - smooth(heldDown((t - 165.0) / 150.0, 0.0, 1.0));
            if (a > 0.002) {
                pose.push();
                pose.translate(session.x0, session.y0, 400.0f);
                pose.scale(session.k, session.k, 1.0f);
                DrawableHelper.fill(g, 10, 10, 360, 233, (int)Math.round(a * 255.0) << 24 | 0x131313);
                pose.pop();
            }
        }
        this.table(g, t);
        if (t >= END && session.close < 0L) {
            if (!session.historyOpen) this.hintText(g, mouseX, mouseY);
        }
    }

    /* 1.16.5: bindTexture + DrawableHelper.drawTexture вместо DrawContext.drawTexture(Identifier,...). */
    private void texture2(MatrixStack g, Identifier id, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        this.client.getTextureManager().bindTexture(id);
        DrawableHelper.drawTexture(g, x, y, u, v, w, h, texW, texH);
    }

    /*
     * 1.16.5: drawGuiTexture(спрайт/файл) -> регионы icons.png (сердце/еда) или файл МОЛНИЯ 9x9.
     * СЕРДЦЕ/ЕДА оставлены маркерами как в оригинале; МОЛНИЯ — модовый файл 9x9 -> 18x18.
     */
    private void icon(MatrixStack g, Identifier id, int x, int y, int w, int h) {
        // Спрайт источника — 9x9. Рисуем ровно 9x9 в текстурных координатах и растягиваем
        // матрицей до w x h: иначе drawTexture(w,h,...) захватывает соседние спрайты из
        // icons.png (розовая каша) и тайлит 9x9-молнию.
        g.push();
        g.translate((double)x, (double)y, 0.0);
        g.scale((float)w / 9.0f, (float)h / 9.0f, 1.0f);
        if (id == LIGHTNING) {
            this.client.getTextureManager().bindTexture(LIGHTNING);
            DrawableHelper.drawTexture(g, 0, 0, 0.0f, 0.0f, 9, 9, 9, 9);
        } else if (id == HEART) {
            this.client.getTextureManager().bindTexture(DrawableHelper.GUI_ICONS_TEXTURE);
            DrawableHelper.drawTexture(g, 0, 0, 52.0f, 0.0f, 9, 9, 256, 256);
        } else {
            this.client.getTextureManager().bindTexture(DrawableHelper.GUI_ICONS_TEXTURE);
            DrawableHelper.drawTexture(g, 0, 0, 52.0f, 27.0f, 9, 9, 256, 256);
        }
        g.pop();
    }

    private double moment() {
        return session.moment(Util.getMeasuringTimeMs(),
            () -> sound(SoundEvents.BLOCK_CHEST_OPEN, 0.25, 1.0),
            () -> sound(SoundEvents.ENTITY_ITEM_PICKUP, 0.15, 0.8));
    }

    static double heldDown(double x, double a, double b) { return WindowSession.heldDown(x, a, b); }
    static String far2(double blocks) { return WindowSession.far2(blocks); }

    private static void sound(SoundEvent z2, double thunder, double height) {
        MinecraftClient.getInstance().getSoundManager().play((SoundInstance)PositionedSoundInstance.master((SoundEvent)z2, (float)height, (float)thunder));
    }

    private void table(MatrixStack g, double t) {
        double m;
        double pt = (t - 125.0) / 210.0;
        if (pt <= 0.0) {
            return;
        }
        double d = m = pt >= 1.0 ? 1.0 : springy(pt, 1.25, 0.8);
        if (Math.abs(m - 1.0) < 0.005) {
            m = 1.0;
        }
        if (m <= 0.001) {
            return;
        }
        int top = t >= 160.0 ? -2 : 122 - size(t)[1];
        int trY = top - 5;
        MatrixStack pose = g;
        pose.push();
        pose.translate(session.x0, session.y0, 500.0f);
        pose.scale(session.k, session.k, 1.0f);
        RenderSystem.enableBlend();
        if (m == 1.0) {
            this.texture2(g, TABLE, 143, trY, 0.0f, 0.0f, 84, 26, 84, 26);
        } else {
            pose.translate(185.0, (double)trY + 13.0, 0.0);
            pose.scale((float)m, (float)m, 1.0f);
            this.texture2(g, TABLE, -42, -13, 0.0f, 0.0f, 84, 26, 84, 26);
        }
        pose.pop();
    }

    private void background(MatrixStack g, int mouseX, int mouseY, float share2, double af) {
        boolean melt;
        Framebuffer world3 = this.client.getFramebuffer();
        boolean bl = melt = af < 1.0;
        if (melt) {
            if (this.sharp == null || this.sharp.textureWidth != world3.textureWidth || this.sharp.textureHeight != world3.textureHeight) {
                if (this.sharp != null) {
                    this.sharp.delete();
                }
                this.sharp = new Framebuffer(world3.textureWidth, world3.textureHeight, false, MinecraftClient.IS_SYSTEM_MAC);
            }
            GlStateManager.bindFramebuffer(36008, world3.fbo);
            GlStateManager.bindFramebuffer(36009, this.sharp.fbo);
            GlStateManager.blitFramebuffer(0, 0, world3.textureWidth, world3.textureHeight, 0, 0, world3.textureWidth, world3.textureHeight, 16384, 9728);
            this.sharp.beginWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 1.0f);
            RenderSystem.clear(16384, MinecraftClient.IS_SYSTEM_MAC);
            RenderSystem.colorMask(true, true, true, true);
            world3.beginWrite(false);
        } else if (this.sharp != null) {
            this.sharp.delete();
            this.sharp = null;
        }
        this.renderBackground(g);
        if (melt) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableTexture();
            RenderSystem.bindTexture(this.sharp.getColorAttachment());
            RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
            Matrix4f m = g.peek().getModel();
            float a = (float)(1.0 - af);
            BufferBuilder bb = Tessellator.getInstance().getBuffer();
            bb.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            bb.vertex(m, 0.0f, 0.0f, 0.0f).texture(0.0f, 1.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(m, 0.0f, (float)this.height, 0.0f).texture(0.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(m, (float)this.width, (float)this.height, 0.0f).texture(1.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(m, (float)this.width, 0.0f, 0.0f).texture(1.0f, 1.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.end();
            BufferRenderer.draw(bb);
        }
    }

    @Override
    public void tick() {
        BeingsInWindow.tick();
        BoryaDoll doll = WindowPortrait.doll;
        if (doll != null && doll.getEntityWorld() == this.client.world) WindowPortrait.applyFrame();
        LivingEntity alive = live(state);
        portrait.liveTick(alive == null ? -1 : alive.age);
        if (session.close >= 0L && this.moment() <= 0.0 && this.client.player != null) {
            this.client.player.closeHandledScreen();
        }
    }

    private LivingEntity live(BoryaWindowState with) {
        int whose = WindowPortrait.owner(with);
        if (whose < 0 || this.client.world == null) return null;
        net.minecraft.entity.Entity found = this.client.world.getEntityById(whose);
        return found instanceof LivingEntity ? (LivingEntity) found : null;
    }

    private void far(MatrixStack g, BoryaWindowState with, int x, int y) {
        if (this.client.player == null) {
            return;
        }
        String word = WindowPanel.distance(with, this.client.player.getX(), this.client.player.getY(), this.client.player.getZ());
        int fits = 348 - x;
        int width = this.textRenderer.getWidth(word);
        if (width <= fits) {
            this.textRenderer.drawWithShadow(g, word, x, y, -1);
            return;
        }
        float smaller = (float)fits / (float)width;
        g.push();
        g.translate(x, y + (1.0f - smaller) * 9.0f / 2.0f, 0.0f);
        g.scale(smaller, smaller, 1.0f);
        this.textRenderer.drawWithShadow(g, word, 0, 0, -1);
        g.pop();
    }

    private boolean inEdge() {
        return this.client.world != null && OtherWorld.World.which2((World)this.client.world) == OtherWorld.World.EDGE;
    }

    private boolean inOtherWorld() {
        return this.client.world != null && !OtherWorld.top((World)this.client.world);
    }

    private void noise(MatrixStack g, int x1, int y1, int x2, int y2) {
        WindowPanel.noise(new Canvas(g), session.k, Util.getMeasuringTimeMs(), x1, y1, x2, y2);
    }

    private void boxN(MatrixStack g, int x1, int y1, int x2, int y2) {
        DrawableHelper.fill(g, x1, y1, x2, y2, -10855846);
        DrawableHelper.fill(g, x1, y1, x2 - 1, y2 - 1, -16053493);
        DrawableHelper.fill(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, -1072557550);
    }

    private void cellN(MatrixStack g, int x, int y, int ya) {
        DrawableHelper.fill(g, x, y, x + ya, y + ya, -9539986);
        DrawableHelper.fill(g, x, y, x + ya - 1, y + ya - 1, -15066598);
        DrawableHelper.fill(g, x + 1, y + 1, x + ya - 1, y + ya - 1, -13750738);
    }

    private void thing2(MatrixStack g, ItemStack what, int x, int y, float scale) {
        if (what.isEmpty()) {
            return;
        }
        // 1.16.5 ItemRenderer.renderInGui НЕ читает MatrixStack — он рисует в RenderSystem
        // model-view. Поэтому переносим текущую позу панели в RenderSystem, иначе предметы
        // улетают в (0,0) экрана (голова-Боря/инструменты в левом верхнем углу).
        RenderSystem.pushMatrix();
        RenderSystem.multMatrix(g.peek().getModel());
        RenderSystem.translatef((float)x, (float)y, 0.0f);
        RenderSystem.scalef(scale, scale, 1.0f);
        this.itemRenderer.renderInGui(what, 0, 0);
        this.itemRenderer.renderGuiItemOverlay(this.textRenderer, what, 0, 0);
        RenderSystem.popMatrix();
    }

    /*
     * Slot outlines are stored as short sprite ids. 1.16.5 bindTexture needs a full
     * path, and the bow/arrows/blocks outlines ship with the mod, not with vanilla.
     */
    private static Identifier pathOutline(Identifier sp) {
        String p = sp.getPath();
        String name = p.substring(p.lastIndexOf('/') + 1);
        // Tool outlines are 1.21 vanilla sprites; they were copied into the mod's own
        // textures so 1.16.5 has them too. Armor outlines exist in 1.16.5 vanilla.
        if (name.startsWith("empty_armor_slot_")) {
            return new Identifier("minecraft", "textures/" + p + ".png");
        }
        return new Identifier("mcfriend", "textures/" + p + ".png");
    }

    /* DrawContext.drawBorder (1.21) -> 4 полоски fill (1.16.5). */
    private void border(MatrixStack g, int x, int y, int w, int h, int color2) {
        DrawableHelper.fill(g, x, y, x + w, y + 1, color2);
        DrawableHelper.fill(g, x, y + h - 1, x + w, y + h, color2);
        DrawableHelper.fill(g, x, y + 1, x + 1, y + h - 1, color2);
        DrawableHelper.fill(g, x + w - 1, y + 1, x + w, y + h - 1, color2);
    }

    private void iconDoes(MatrixStack g, BoryaWindowState with, int x, int y) {
        if (with.iconSpecial() == 1 || with.iconSpecial() == 2) {
            RenderSystem.enableBlend();
            this.icon(g, with.iconSpecial() == 1 ? HEART : LIGHTNING, x - 1, y - 1, 18, 18);
        } else {
            this.thing2(g, with.icon(), x, y, 1.0f);
        }
    }

    final class Canvas implements WindowPanel.Equipment<ItemStack> {
        private final MatrixStack g;

        Canvas(MatrixStack g) { this.g = g; }

        public ItemStack slot(int index) { return menu.getSlot(index).getStack(); }
        public ItemStack main(BoryaWindowState state) { return state.inHand(); }
        public ItemStack offhand(BoryaWindowState state) { return state.inLeftSide(); }
        public boolean empty(ItemStack stack) { return stack.isEmpty(); }
        public int own(ItemStack stack) { return BoryaSack.own2(stack); }
        public void cell(int x, int y, int size) { cellN(g, x, y, size); }
        public void item(ItemStack stack, int x, int y, float scale) { thing2(g, stack, x, y, scale); }
        public void highlight(int x, int y) {
            border(g, x + 1, y + 1, 20, 20, -1522361);
        }

        public void armorIcon(int i, int x, int y) {
                RenderSystem.enableBlend();
                // 1.16.5: bind the slot silhouette directly instead of an atlas sprite lookup.
                texture2(g, STRENGTH[i], x + 8, y + 8, 0.0f, 0.0f, 16, 16, 16, 16);
        }

        public void toolIcon(int i, int x, int y) {
            Identifier outline = pathOutline(BoryaSack.outline(BoryaSack.IN_WINDOW[i]));
            if (outline == null) return;
            RenderSystem.enableBlend();
            texture2(g, outline, x + 3, y + 3, 0.0f, 0.0f, 16, 16, 16, 16);
        }

        void frame(int x, int y, float u, float v, int width, int height) {
            texture2(g, FRAME_BOX, x, y, u, v, width, height, 374, 253);
        }

        void fill(int x, int y, int x2, int y2, int color) {
            DrawableHelper.fill(g, x, y, x2, y2, color);
        }

        void label(String text, int x, int y, int color) {
            textRenderer.drawWithShadow(g, text, x, y, color);
        }

        void task(String text, int x, int y, int maxWidth) {
            List<OrderedText> lines = textRenderer.wrapLines(new LiteralText(text), maxWidth);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                int top = y + (lines.size() == 1 ? 4 : i * 10);
                textRenderer.drawWithShadow(g, lines.get(i), x, top, -1);
            }
        }

        void meterIcon(WindowPanel.Meter type, int x, int y) {
            Identifier icon = type == WindowPanel.Meter.HEALTH ? HEART : type == WindowPanel.Meter.FOOD ? FOOD : LIGHTNING;
            RenderSystem.enableBlend();
            BoryaWindowScreen.this.icon(g, icon, x, y, 18, 18);
        }

        boolean inEdge() { return BoryaWindowScreen.this.inEdge(); }
        boolean inOtherWorld() { return BoryaWindowScreen.this.inOtherWorld(); }
        int width(String text) { return textRenderer.getWidth(text); }
        void box(int x, int y, int x2, int y2) { boxN(g, x, y, x2, y2); }
        void distance(BoryaWindowState state, int x, int y) { far(g, state, x, y); }
        void icon(BoryaWindowState state, int x, int y) { iconDoes(g, state, x, y); }
        void dirt(int x, int y) { thing2(g, new ItemStack(Items.DIRT), x, y, 1.0F); }
        void wood(WoodenThings.Order item, int x, int y, float scale) { thing2(g, new ItemStack(item.object()), x, y, scale); }
        void armor(IronThings.ArmorPiece item, int x, int y, float scale) { thing2(g, new ItemStack(item.object()), x, y, scale); }
    }

    private void borya(MatrixStack g, BoryaWindowState with, int mouseX, int mouseY) {
        BoryaDoll copies = WindowPortrait.doll;
        LivingEntity alive = live(with);
        LivingEntity whomGen = alive != null && (copies == null || !portrait.onDoll) ? alive : copies;
        if (alive != null && portrait.restoreAngles(alive.getEntityId(), alive.age, alive.headYaw, alive.bodyYaw,
                alive.prevHeadYaw, alive.prevBodyYaw)) {
            alive.prevHeadYaw = portrait.oldHead;
            alive.prevBodyYaw = portrait.oldBody;
        }
        if (this.inEdge()) {
            this.noise(g, Math.round(session.x0 + 54.0f * session.k), Math.round(session.y0 + 31.0f * session.k), Math.round(session.x0 + 196.0f * session.k), Math.round(session.y0 + 175.0f * session.k));
            return;
        }
        if (whomGen == null) {
            return;
        }
        if (BoryaCamera.may()) {
            double gs = this.client.getWindow().getScaleFactor();
            BoryaCamera.drawPic(g, (LivingEntity)whomGen, (int)Math.round((double)(session.x0 + 54.0f * session.k) * gs), (int)Math.round((double)(session.y0 + 31.0f * session.k) * gs), (int)Math.round((double)(session.x0 + 196.0f * session.k) * gs), (int)Math.round((double)(session.y0 + 175.0f * session.k) * gs), this.client.getTickDelta());
            return;
        }
        int x1 = Math.round(session.x0 + 55.0f * session.k);
        int y1 = Math.round(session.y0 + 32.0f * session.k);
        int x2 = Math.round(session.x0 + 195.0f * session.k);
        int y2 = Math.round(session.y0 + 174.0f * session.k);
        int scale = Math.round((float)(y2 - y1) * 0.42f);
        int cx = (x1 + x2) / 2;
        // 1.16.5 drawEntity() places the model's FEET at (x, y); to centre the model in the
        // panel rect, drop the feet by half the model height below the rect centre.
        int cy = (y1 + y2) / 2 + Math.round((float)scale * 0.85f);
        InventoryScreen.drawEntity(cx, cy, scale, (float)(cx - mouseX), (float)(cy - mouseY), (LivingEntity)whomGen);
    }

    private void hintText(MatrixStack g, int mouseX, int mouseY) {
        ItemStack above = WindowPanel.hover(new Canvas(g), state, session, mouseX, mouseY);
        if (above != null && !above.isEmpty()) {
            this.renderTooltip(g, above, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return session.click(mouseX, mouseY, button == 0);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return session.drag(deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return session.release(button == 0);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (WindowPanel.key(session, BoryaWindowClient.key != null && BoryaWindowClient.key.matchesKey(keyCode, scanCode),
                BoryaWindowClient.heldDownWas, this.client.options.keyInventory.matchesKey(keyCode, scanCode), this::onClose)) return true;
        /* Хвост Screen.keyPressed (1.16.5): ESC; детей-виджетов у экрана нет, Tab-навигация пуста. */
        if (keyCode == 256 && this.shouldCloseOnEsc()) {
            this.onClose();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        session.close(Util.getMeasuringTimeMs(), () -> this.client.player.closeHandledScreen(),
            () -> sound(SoundEvents.BLOCK_CHEST_CLOSE, 0.25, 1.0));
    }

    @Override
    public void removed() {
        if (this.client.player != null) {
            this.menu.close((PlayerEntity)this.client.player);
        }
        state = null;
        forgetsDoll();
        WorldCopy.HE.clearAway();
        BeingsInWindow.clearAway();
        BoryaCamera.closes2();
        if (this.sharp != null) {
            this.sharp.delete();
            this.sharp = null;
        }
    }

    static {
        // 1.16.5 bindTexture takes the full texture path; the short sprite form
        // ("gui/okno/x") only resolves on 1.21.2+, and here it yields the missing texture.
        FRAME_BOX = McFriend.id("textures/gui/okno/borya_window_frame.png");
        TABLE = McFriend.id("textures/gui/okno/borya_window_plaque.png");
        HEART = new Identifier("hud/heart/full");
        FOOD = new Identifier("hud/food_full");
        LIGHTNING = McFriend.id("textures/gui/sprites/okno/energy.png");
        // Vanilla stores these as short sprite ids; 1.16.5 bindTexture needs the full path.
        STRENGTH = new Identifier[]{
                new Identifier("textures/item/empty_armor_slot_helmet.png"),
                new Identifier("textures/item/empty_armor_slot_chestplate.png"),
                new Identifier("textures/item/empty_armor_slot_leggings.png"),
                new Identifier("textures/item/empty_armor_slot_boots.png")};
    }
}
