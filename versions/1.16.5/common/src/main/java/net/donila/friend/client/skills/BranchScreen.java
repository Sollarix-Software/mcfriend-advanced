/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;

import net.minecraft.text.LiteralText;
import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.McFriend;
import net.donila.friend.client.skills.Branches;
import net.donila.friend.client.skills.FightScreen;
import net.donila.friend.client.skills.SkillSounds;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BuildingProgress;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.HomeSkillNetwork;
import net.donila.friend.skills.BranchPoints;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3f;

@ClientOnly
public class BranchScreen
extends Screen {
    private static final int WIDTH = 370;
    private static final int HEIGHT = 244;
    private static final int FRAME_BOX = 9;
    private static final int HAT = 40;
    private static final int STAKE = 70;
    private static final int STEP2 = 46;
    private static final int MAP_SH = 374;
    private static final int MAP_IN = 253;
    private static final Identifier CRIT = new Identifier((String)"textures/particle/critical_hit.png");
    private static final Identifier SWING = new Identifier((String)"textures/particle/sweep_3.png");
    private static final Identifier EXPERIENCE_BACKGROUND = DrawableHelper.GUI_ICONS_TEXTURE;
    private static final Identifier EXPERIENCE = DrawableHelper.GUI_ICONS_TEXTURE;
    private final SkillsScreen parent;
    private boolean back;
    private final Branches.Branch branch;
    private final BranchHints hints;
    private final BranchMotion motion;

    public BranchScreen(SkillsScreen parent, Branches.Branch branch) {
        super((Text)new LiteralText((String)branch.name()));
        this.parent = parent;
        this.branch = branch;
        this.hints = new BranchHints(branch);
        this.motion = new BranchMotion(branch, node -> true);
    }

    public void resize(MinecraftClient client, int width, int height) {
        this.parent.resize(client, width, height);
        super.resize(client, width, height);
    }

    public void onClose() {
        this.back = true;
        this.client.openScreen(this.parent);
    }

    public void removed() {
        if (!this.back) {
            this.parent.release2();
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        motion.under = null;
        float k = this.scale();
        Window window = this.client.getWindow();
        double gs = window.getScaleFactor();
        double p = (double)k * gs;
        float x0 = (float)(Math.floor(((double)window.getFramebufferWidth() - 370.0 * p) / 2.0) / gs);
        float y0 = (float)(Math.floor(((double)window.getFramebufferHeight() - 244.0 * p) / 2.0 + 3.0 * p) / gs);
        motion.under = motion.found(((float)mouseX - x0) / k, ((float)mouseY - y0) / k);
        if (button == 0 && motion.under != null && this.hints.kind(motion.under) == Branches.Kind.MAY && this.hints.may(motion.under)) {
            boolean take = BoryaSkills.homeSkillIndex(motion.under.id()) >= 0 ? HomeSkillNetwork.buy(motion.under.id())
                : HomeSkillNetwork.buy(this.branch.id(), motion.under.id());
            if (take) {
                this.client.getSoundManager().play((SoundInstance)PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
                SkillSounds.sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.22, 1.1);
                SkillSounds.sound(SoundEvents.BLOCK_NOTE_BLOCK_CHIME, 0.5, 1.0);
            } else {
                SkillSounds.sound((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BASS, 0.35, 0.7);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private float scale() {
        Window window = this.client.getWindow();
        return (float)((double)FightScreen.pixelsOnPrepPoint(window, 370, 244) / window.getScaleFactor());
    }

    public void render(MatrixStack context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        long now = Util.getMeasuringTimeMs();
        float k = this.scale();
        Window window = this.client.getWindow();
        double gs = window.getScaleFactor();
        double p = (double)k * gs;
        float x0 = (float)(Math.floor(((double)window.getFramebufferWidth() - 370.0 * p) / 2.0) / gs);
        float y0 = (float)(Math.floor(((double)window.getFramebufferHeight() - 244.0 * p) / 2.0 + 3.0 * p) / gs);
        Branches.Node above = motion.found(((float)mouseX - x0) / k, ((float)mouseY - y0) / k);
        if (motion.hover(above, now)) {
            SkillSounds.sound((SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_HAT, 0.15, 1.6 * ((double)SkillSounds.scatter() * 0.05 + 1.0));
        }
        MatrixStack pose = context;
        pose.push();
        pose.translate(x0, y0, 0.0f);
        pose.scale(k, k, 1.0f);
        RenderSystem.enableBlend();
        RenderSystem.enableTexture();
        SkillPanel.window(context);
        SkillPanel.plaque(context, SkillPanel.PLAQUE_X, SkillPanel.PLAQUE_Y, 1.0f);
        drawCenteredText(
            context, this.textRenderer, this.branch.name(), SkillPanel.PLAQUE_X + SkillPanel.PLAQUE_W / 2, SkillPanel.PLAQUE_Y + 9, 0xFFFFFF
        );
        this.linkN(context);
        for (Branches.Node n : this.branch.node()) {
            this.mug(context, n, BranchMotion.growth(motion.zoom(n)));
        }
        for (Branches.Node n : motion.alongOrder()) {
            this.icon(context, n, motion.zoom(n));
        }
        this.experience(context);
        if (motion.under != null) {
            this.hintText(context, motion.under, now, ((float)this.width - x0) / k);
        }
        pose.pop();
        super.render(context, mouseX, mouseY, delta);
    }

    private void linkN(MatrixStack g) {
        for (int r = 0; r < 4; ++r) {
            if (this.branch.withoutLinkN().contains(r)) continue;
            Branches.Node item = null;
            for (int st = 1; st <= 5; ++st) {
                Branches.Node n = this.node(r, st);
                if (n == null || BoryaSkills.BUILD_UNLOCK.equals(n.id())) continue;
                if (item != null) {
                    int x1 = BranchMotion.ch(item);
                    int x2 = BranchMotion.ch(n);
                    int y = BranchMotion.tsu(n);
                    boolean on = this.hints.kind(item) == Branches.Kind.EXISTS && this.hints.kind(n) == Branches.Kind.EXISTS;
                    fill(g, x1 - 1, y - 1, x2 + 2, y + 2, -956301312);
                    fill(g, x1, y, x2 + 1, y + 1, on ? -1 : -8224120);
                }
                item = n;
            }
        }
    }

    private Branches.Node node(int row, int st) {
        for (Branches.Node n : this.branch.node()) {
            if (n.row() != row || n.st() != st) continue;
            return n;
        }
        return null;
    }

    private void mug(MatrixStack g, Branches.Node n, int growth) {
        int cx = BranchMotion.ch(n);
        int cy = BranchMotion.tsu(n);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        SkillArt.sprite(g, McFriend.id("skills/branch_shadow"), cx - 26, cy - 24, 52, 52);
        Branches.Kind in = this.hints.kind(n);
        if (in == Branches.Kind.EMPTY) {
            SkillArt.sprite(g, McFriend.id("skills/branch_empty_" + growth), cx - 24, cy - 24, 48, 48);
        } else {
            SkillArt.sprite(g, SkillPanel.ring(n.st(), growth, in == Branches.Kind.EXISTS), cx - 24, cy - 24, 48, 48);
        }
    }

    private void icon(MatrixStack g, Branches.Node n, double f) {
        boolean fan;
        if (n.kind() == Branches.Kind.EMPTY) {
            drawStringWithShadow(g, this.textRenderer, "?", BranchMotion.ch(n) - 2, BranchMotion.tsu(n) - 4, 0x9A9A9A);
            return;
        }
        float cx = (float)BranchMotion.ch(n) + n.sx();
        float cy = (float)BranchMotion.tsu(n) + n.sy() - (float)Math.max(0.0, f);
        float toward = 1.0f + 0.12f * (float)f;
        float kt = 1.0f + 0.04f * (float)f;
        float shift = 2.0f + (float)Math.max(0.0, f);
        float al = (float)Math.min(1.0, Math.max(0.0, f * 4.0));
        float shadow = 0.6f - 0.1f * (float)Math.max(0.0, f);
        float tone = this.hints.kind(n) == Branches.Kind.EXISTS ? 1.0f : 0.45f;
        boolean bl = fan = !n.fan().isEmpty() && f > 0.001;
        if (fan) {
            for (Branches.Fan in : n.fan()) {
                this.object(g, in.what(), cx + shift, cy + shift, kt, in.corner2() * (float)f, n.handX(), n.handY(), 0.0f, 0.0f, 0.0f, 0.0f, al * shadow);
            }
        }
        this.object(g, n.icon(), cx + shift, cy + shift, kt, 0.0f, n.handX(), n.handY(), 1.0f, 0.0f, 0.0f, 0.0f, shadow);
        if (fan) {
            for (Branches.Fan in : n.fan()) {
                this.object(g, in.what(), cx, cy, toward, in.corner2() * (float)f, n.handX(), n.handY(), 2.0f, tone, tone, tone, al);
            }
        }
        if (n.sign() == Branches.Sign.SWING) {
            this.alongTop(g, SWING, cx, cy, toward, 0, 0, 16, 32, 3.0f, 0.75f);
        }
        this.object(g, n.icon(), cx, cy, toward, 0.0f, n.handX(), n.handY(), 4.0f, tone, tone, tone, 1.0f);
        if (n.sign() == Branches.Sign.CRIT) {
            this.alongTop(g, CRIT, cx, cy, toward, 8, 0, 8, 8, 400.0f, 1.0f);
        }
    }

    private void object(MatrixStack g, ItemStack s, float x, float y, float scale, float corner2, float px, float py, float z, float r, float gg, float b, float a) {
        MatrixStack pose = g;
        pose.push();
        pose.translate(x + px * scale, y + py * scale, z);
        if (corner2 != 0.0f) {
            pose.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(corner2));
        }
        pose.translate(-16.0f * scale - px * scale, -16.0f * scale - py * scale, 0.0f);
        pose.scale(2.0f * scale, 2.0f * scale, 1.0f);
        RenderSystem.color4f((float)r, (float)gg, (float)b, (float)a);
        RenderSystem.pushMatrix();
        RenderSystem.multMatrix(pose.peek().getModel());
        this.itemRenderer.renderGuiItemIcon(s, 0, 0);
        this.itemRenderer.renderGuiItemOverlay(this.textRenderer, s, 0, 0, null);
        RenderSystem.popMatrix();
        RenderSystem.color4f((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        pose.pop();
    }

    private void alongTop(MatrixStack g, Identifier tex, float x, float y, float scale, int u, int v, int size, int texture2, float z, float a) {
        MatrixStack pose = g;
        pose.push();
        pose.translate(x - 16.0f * scale, y - 16.0f * scale, z);
        pose.scale(2.0f * scale, 2.0f * scale, 1.0f);
        RenderSystem.enableBlend();
        RenderSystem.enableTexture();
        this.client.getTextureManager().bindTexture(tex);
        RenderSystem.color4f((float)1.0f, (float)1.0f, (float)1.0f, (float)a);
        DrawableHelper.drawTexture(g, u, v, size, size, 0.0f, 0.0f, texture2, texture2, texture2, texture2);
        RenderSystem.color4f((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        pose.pop();
    }

    private void experience(MatrixStack g) {
        int ox = 185;
        int oy = 40;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableTexture();
        this.client.getTextureManager().bindTexture(EXPERIENCE_BACKGROUND);
        this.drawTexture(g, ox - 91, oy, 0, 64, 182, 5);
        boolean own2 = BranchPoints.own2(this.branch.id());
        boolean friendship = this.branch == Branches.FRIENDSHIP;
        boolean building = this.branch == Branches.BUILDING;
        int earned = friendship ? FriendshipProgress.earned() : building ? HomeSkillNetwork.buildingEarned() : own2 ? BranchPoints.earned(this.branch.id()) : BoryaProgress.earned();
        float share2 = friendship ? FriendshipProgress.share() : building ? earned / (float)BuildingProgress.MAX_POINTS : own2 ? (float)earned / 5.0f : BoryaProgress.share2();
        int pW = (int)Math.floor(182.0f * share2);
        if (pW > 0) {
            DrawableHelper.drawTexture(g, ox - 91, oy, 0, 0.0f, 69.0f, pW, 5, 256, 256);
        }
        int points = friendship ? FriendshipProgress.points() : building ? HomeSkillNetwork.buildingPoints() : own2 ? BranchPoints.points(this.branch.id()) : HomeSkillNetwork.points(BoryaProgress.points());
        if (points > 0) {
            String so = Language.tr("Очки: ") + points;
            drawStringWithShadow(g, this.textRenderer, so, 353 - this.textRenderer.getWidth(so), oy - 2, 8453920);
        }
        String lvl = String.valueOf(earned);
        int ux = ox - this.textRenderer.getWidth(lvl) / 2 + 1;
        int uy = oy - 9;
        this.textRenderer.draw(g,  lvl, ux + 1, uy, 0);
        this.textRenderer.draw(g,  lvl, ux - 1, uy, 0);
        this.textRenderer.draw(g,  lvl, ux, uy + 1, 0);
        this.textRenderer.draw(g,  lvl, ux, uy - 1, 0);
        this.textRenderer.draw(g,  lvl, ux, uy, 8453920);
    }

    static boolean supportsRecovery() { return false; }
    static boolean recoveryLearned(String id) { return false; }
    static boolean recoveryAvailable(String id) { return false; }
    static boolean friendshipLearned(String id) { return FriendshipProgress.learned(id); }
    static boolean friendshipReachable(String id) { return FriendshipProgress.reachable(id); }
    static String translate(String key) { return new net.minecraft.text.TranslatableText(key).getString(); }

    private void hintText(MatrixStack g, Branches.Node n, long now, float right) {
        SkillTooltip tip = new SkillTooltip(this.hints.rows(n, this.textRenderer::getWidth), this.textRenderer::getWidth,
            now, motion.hintTextWith, BranchMotion.ch(n), BranchMotion.tsu(n), right, Float.NEGATIVE_INFINITY);
        if (tip.scale <= 0.01F) return;
        int ox = tip.ox, ay = tip.ay, x = tip.x, y = tip.y, w = tip.w, h = tip.h;
        MatrixStack pose = g;
        pose.push();
        pose.translate((float)ox, (float)ay, 400.0f);
        pose.scale(tip.scale, tip.scale, 1.0f);
        pose.translate((float)(-ox), (float)(-ay), 0.0f);
        FightScreen.backgroundHintText(g, x, y, w, h);
        tip.draw((value, px, py, color) -> this.text(g, value, px, py, color), (s, px, py) -> {
            RenderSystem.color4f((float)1.0f, (float)1.0f, (float)1.0f, (float)((float)s.tail2A));
            FightScreen.picture2(g, FightScreen.TROLL, px, py, FightScreen.PICTURE_SH, 12.0, 0, 0, 68, 64, 68, 64);
            RenderSystem.color4f((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        });
        pose.pop();
    }

    private void text(MatrixStack g, String s, int x, int y, int argb) {
        if (argb >>> 24 >= 4) {
            drawStringWithShadow(g, this.textRenderer, s, x, y, argb);
        }
    }

}

