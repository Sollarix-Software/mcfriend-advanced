package net.donila.friend.client.skills;

import net.donila.friend.talk.Language;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.ResourceIds;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.donila.friend.McFriend;
import net.donila.friend.module.recovery.RecoveryNetwork;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.HomeSkillNetwork;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BuildingProgress;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.FriendshipNetwork;
import net.donila.friend.skills.FriendshipProgress;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.opengl.GL11;

@ClientOnly
public class BranchScreen extends Screen {
    private static final int WIDTH = 370;
    private static final int HEIGHT = 244;
    private static final int FRAME_BOX = 9;
    private static final int HAT = 40;
    private static final int STAKE = 70;
    private static final int STEP2 = 46;
    private static final int MAP_SH = 374;
    private static final int MAP_IN = 253;
    private static final ResourceLocation CRIT = ResourceIds.vanilla("textures/particle/critical_hit.png");
    private static final ResourceLocation SWING = ResourceIds.vanilla("textures/particle/sweep_3.png");
    private static final ResourceLocation EXPERIENCE_BACKGROUND = ResourceIds.vanilla("hud/experience_bar_background");
    private static final ResourceLocation EXPERIENCE = ResourceIds.vanilla("hud/experience_bar_progress");
    private final SkillsScreen parent;
    private boolean back;
    private final Branches.Branch branch;
    private final BranchHints hints;
    private final BranchMotion motion;
    private float frameX;
    private float frameY;
    private float frameScale;

    public BranchScreen(SkillsScreen parent, Branches.Branch branch) {
        super(Component.literal(branch.name()));
        this.parent = parent;
        this.branch = branch;
        this.hints = new BranchHints(branch);
        this.motion = new BranchMotion(branch, this::shown);
    }

    public void resize(Minecraft client, int width, int height) {
        this.parent.resize(client, width, height);
        super.resize(client, width, height);
    }

    @Override
    protected void init() {
        Window window = this.minecraft.getWindow();
        int pixels = FightScreen.pixelsOnPrepPoint(window, WIDTH, HEIGHT);
        double guiScale = window.getGuiScale();
        this.frameScale = (float)(pixels / guiScale);
        double span = SkillPlatform.FIXED_BRANCH_BUTTON ? this.frameScale * guiScale : pixels;
        this.frameX = (float)(Math.floor((window.getWidth() - WIDTH * span) / 2.0) / guiScale);
        this.frameY = (float)(Math.floor((window.getHeight() - HEIGHT * span) / 2.0 + 3.0 * span) / guiScale);

        if (this.branch == Branches.BORYA && HomeSkillNetwork.taczAvailable()) {
            addBranchButton("mcfriend.tacz.branch", () -> {
                this.back = true;
                this.minecraft.setScreen(new BranchScreen(this.parent, Branches.TACZ));
            });
        }
    }

    private void addBranchButton(String key, Runnable action) {
        Component label = Component.translatable(key);
        if (SkillPlatform.FIXED_BRANCH_BUTTON) {
            this.addRenderableWidget(Button.builder(label, button -> action.run()).bounds(this.width - 132, 4, 128, 20).build());
            return;
        }
        int width = Math.max(this.font.width(label) + 10, Math.round(120 * this.frameScale));
        int height = Math.max(14, Math.round(20 * this.frameScale));
        int x = Math.round(this.frameX + 16 * this.frameScale);
        int y = Math.round(this.frameY + 13 * this.frameScale);
        this.addRenderableWidget(Button.builder(label, button -> action.run()).bounds(x, y, width, height).build());
    }

    public void onClose() {
        this.back = true;
        this.minecraft.setScreen(this.branch == Branches.TACZ ? new BranchScreen(this.parent, Branches.BORYA) : this.parent);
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
        float k = this.frameScale;
        float x0 = this.frameX;
        float y0 = this.frameY;
        motion.under = motion.found((mouseX - x0) / k, (mouseY - y0) / k);
        if (button == 0 && motion.under != null && this.hints.kind(motion.under) == Branches.Kind.MAY && this.hints.may(motion.under)) {
            boolean take = BoryaSkills.homeSkillIndex(motion.under.id()) >= 0 ? HomeSkillNetwork.buy(motion.under.id())
                : this.hints.recovery(motion.under) ? RecoveryNetwork.buy(motion.under.id())
                : FriendshipProgress.BRANCH.equals(this.branch.id()) ? FriendshipNetwork.buy(motion.under.id())
                : SkillPlatform.branch(this.branch.id(), motion.under.id());
            if (take) {
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                SkillSounds.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.22, 1.1);
                SkillSounds.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.5, 1.0);
            } else {
                SkillSounds.sound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.35, 0.7);
            }

            return true;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        this.backdrop(context, delta);
        if (SkillPlatform.CLEAR_AFTER_BLUR) {
            context.flush();
            RenderSystem.depthMask(true);
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        }
        long now = Util.getMillis();
        float k = this.frameScale;
        float x0 = this.frameX;
        float y0 = this.frameY;
        Branches.Node above = motion.found((mouseX - x0) / k, (mouseY - y0) / k);
        if (motion.hover(above, now)) {
            SkillSounds.sound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value(), 0.15, 1.6 * (SkillSounds.scatter() * 0.05 + 1.0));
        }
        PoseStack pose = context.pose();
        pose.pushPose();
        pose.translate(x0, y0, 0.0F);
        pose.scale(k, k, 1.0F);
        RenderSystem.enableBlend();
        SkillPanel.window(context);
        SkillPanel.plaque(context, SkillPanel.PLAQUE_X, SkillPanel.PLAQUE_Y, 1.0F);
        context.drawCenteredString(
            this.font, this.branch.name(), SkillPanel.PLAQUE_X + SkillPanel.PLAQUE_W / 2, SkillPanel.PLAQUE_Y + 9, 0xFFFFFFFF
        );
        this.linkN(context);

        for (Branches.Node n : this.branch.node()) {
            if (this.shown(n)) {
                this.mug(context, n, BranchMotion.growth(motion.zoom(n)));
            }
        }

        for (Branches.Node n : motion.alongOrder()) {
            this.icon(context, n, motion.zoom(n));
        }

        this.experience(context);
        if (motion.under != null) {
            this.hintText(context, motion.under, now, (this.width - x0) / k);
        }

        pose.popPose();
        super.render(context, mouseX, mouseY, delta);
    }

    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        // The tree is drawn and dimmed in backdrop without the vanilla menu effect.
    }

    private void backdrop(GuiGraphics g, float partialTick) {
        if (this.parent != null) {
            this.parent.render(g, -10000, -10000, partialTick);
        }
        g.flush();
        SkillGraphics.branchBackdrop(g, this.minecraft, this.width, this.height, partialTick);
    }

    private void linkN(GuiGraphics g) {
        for (int r = 0; r < 4; r++) {
            if (!this.branch.withoutLinkN().contains(r)) {
                Branches.Node item = null;

                for (int st = 1; st <= 5; st++) {
                    Branches.Node n = this.node(r, st);
                    if (n != null && this.shown(n) && !BoryaSkills.BUILD_UNLOCK.equals(n.id())) {
                        if (item != null) {
                            int x1 = BranchMotion.ch(item);
                            int x2 = BranchMotion.ch(n);
                            int y = BranchMotion.tsu(n);
                            boolean on = this.hints.kind(item) == Branches.Kind.EXISTS && this.hints.kind(n) == Branches.Kind.EXISTS;
                            g.fill(x1 - 1, y - 1, x2 + 2, y + 2, -956301312);
                            g.fill(x1, y, x2 + 1, y + 1, on ? -1 : -8224120);
                        }

                        item = n;
                    }
                }
            }
        }
    }

    private Branches.Node node(int row, int st) {
        for (Branches.Node n : this.branch.node()) {
            if (n.row() == row && n.st() == st) {
                return n;
            }
        }

        return null;
    }

    private void mug(GuiGraphics g, Branches.Node n, int growth) {
        int cx = BranchMotion.ch(n);
        int cy = BranchMotion.tsu(n);
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        SkillGraphics.blit(g, McFriend.id("skills/branch_shadow"), cx - 26, cy - 24, 52, 52);
        Branches.Kind in = this.hints.kind(n);
        if (in == Branches.Kind.EMPTY) {
            SkillGraphics.blit(g, McFriend.id("skills/branch_empty_" + growth), cx - 24, cy - 24, 48, 48);
        } else {
            SkillGraphics.blit(g, SkillPanel.ring(n.st(), growth, in == Branches.Kind.EXISTS), cx - 24, cy - 24, 48, 48);
        }
    }

    private void icon(GuiGraphics g, Branches.Node n, double f) {
        if (n.kind() == Branches.Kind.EMPTY) {
            g.drawString(this.font, "?", BranchMotion.ch(n) - 2, BranchMotion.tsu(n) - 4, 10132122, true);
        } else {
            float cx = BranchMotion.ch(n) + n.sx();
            float cy = BranchMotion.tsu(n) + n.sy() - (float)Math.max(0.0, f);
            float toward = 1.0F + 0.12F * (float)f;
            float kt = 1.0F + 0.04F * (float)f;
            float shift = 2.0F + (float)Math.max(0.0, f);
            float al = (float)Math.min(1.0, Math.max(0.0, f * 4.0));
            float shadow = 0.6F - 0.1F * (float)Math.max(0.0, f);
            float tone = this.hints.kind(n) == Branches.Kind.EXISTS ? 1.0F : 0.45F;
            boolean fan = !n.fan().isEmpty() && f > 0.001;
            if (fan) {
                for (Branches.Fan in : n.fan()) {
                    this.object(g, in.what(), cx + shift, cy + shift, kt, in.corner2() * (float)f, n.handX(), n.handY(), 0.0F, 0.0F, 0.0F, 0.0F, al * shadow);
                }
            }

            this.object(g, n.icon(), cx + shift, cy + shift, kt, 0.0F, n.handX(), n.handY(), 1.0F, 0.0F, 0.0F, 0.0F, shadow);
            if (fan) {
                for (Branches.Fan in : n.fan()) {
                    this.object(g, in.what(), cx, cy, toward, in.corner2() * (float)f, n.handX(), n.handY(), 2.0F, tone, tone, tone, al);
                }
            }

            if (n.sign() == Branches.Sign.SWING) {
                this.alongTop(g, SWING, cx, cy, toward, 0, 0, 16, 32, 3.0F, 0.75F);
            }

            this.object(g, n.icon(), cx, cy, toward, 0.0F, n.handX(), n.handY(), 4.0F, tone, tone, tone, 1.0F);
            if (n.sign() == Branches.Sign.CRIT) {
                this.alongTop(g, CRIT, cx, cy, toward, 8, 0, 8, 8, 400.0F, 1.0F);
            }
        }
    }

    private void object(GuiGraphics g, ItemStack s, float x, float y, float scale, float corner2, float px, float py, float z, float r, float gg, float b, float a) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + px * scale, y + py * scale, z);
        if (corner2 != 0.0F) {
            pose.mulPose(Axis.ZP.rotationDegrees(corner2));
        }

        pose.translate(-16.0F * scale - px * scale, -16.0F * scale - py * scale, 0.0F);
        pose.scale(2.0F * scale, 2.0F * scale, 1.0F);
        RenderSystem.setShaderColor(r, gg, b, a);
        g.renderItem(s, 0, 0);
        g.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }

    private void alongTop(GuiGraphics g, ResourceLocation tex, float x, float y, float scale, int u, int v, int size, int texture2, float z, float a) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x - 16.0F * scale, y - 16.0F * scale, z);
        pose.scale(2.0F * scale, 2.0F * scale, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, a);
        g.blit(tex, u, v, size, size, 0.0F, 0.0F, texture2, texture2, texture2, texture2);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }

    private void experience(GuiGraphics g) {
        int ox = 185;
        int oy = 40;
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        SkillGraphics.blit(g, EXPERIENCE_BACKGROUND, ox - 91, oy, 182, 5);
        boolean own2 = BranchPoints.own2(this.branch.id());
        boolean building = this.branch == Branches.BUILDING;
        boolean friendship = this.branch == Branches.FRIENDSHIP;
        int earned = friendship ? FriendshipNetwork.earned() : building ? HomeSkillNetwork.buildingEarned() : own2 ? BranchPoints.earned(this.branch.id()) : BoryaProgress.earned();
        float share2 = friendship ? FriendshipNetwork.share() : building ? earned / (float)BuildingProgress.MAX_POINTS : own2 ? (float)earned / 5.0F : BoryaProgress.share2();
        int pW = (int)Math.floor(182.0F * share2);
        if (pW > 0) {
            SkillGraphics.progress(g, EXPERIENCE, ox - 91, oy, pW);
        }

        int points = friendship ? FriendshipNetwork.points() : building ? HomeSkillNetwork.buildingPoints() : own2 ? BranchPoints.points(this.branch.id()) : BoryaProgress.points();
        if (points > 0) {
            String so = Language.tr("Очки: ") + points;
            g.drawString(this.font, so, 353 - this.font.width(so), oy - 2, 8453920, true);
        }

        String lvl = String.valueOf(earned);
        int ux = ox - this.font.width(lvl) / 2 + 1;
        int uy = oy - 9;
        g.drawString(this.font, lvl, ux + 1, uy, 0, false);
        g.drawString(this.font, lvl, ux - 1, uy, 0, false);
        g.drawString(this.font, lvl, ux, uy + 1, 0, false);
        g.drawString(this.font, lvl, ux, uy - 1, 0, false);
        g.drawString(this.font, lvl, ux, uy, 8453920, false);
    }

    /** Без Corpse, GraveStone и PlayerRevive узлы помощи не рисуются. Очки и сохранения не трогаем. */
    private boolean shown(Branches.Node n) {
        return !this.hints.recovery(n) || RecoveryNetwork.modsPresent();
    }

    static boolean supportsRecovery() { return true; }
    static boolean recoveryLearned(String id) { return RecoveryNetwork.learned(id); }
    static boolean recoveryAvailable(String id) { return RecoveryNetwork.available(id); }
    static boolean friendshipLearned(String id) { return FriendshipNetwork.learned(id); }
    static boolean friendshipReachable(String id) { return FriendshipNetwork.reachable(id); }
    static String translate(String key) { return Component.translatable(key).getString(); }

    private void hintText(GuiGraphics g, Branches.Node n, long now, float right) {
        SkillTooltip tip = new SkillTooltip(this.hints.rows(n, this.font::width), this.font::width,
            now, motion.hintTextWith, BranchMotion.ch(n), BranchMotion.tsu(n), right, Float.NEGATIVE_INFINITY);
        if (tip.scale <= 0.01F) return;
        int ox = tip.ox, ay = tip.ay, x = tip.x, y = tip.y, w = tip.w, h = tip.h;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(ox, ay, 400.0F);
        pose.scale(tip.scale, tip.scale, 1.0F);
        pose.translate(-ox, -ay, 0.0F);
        TooltipRenderUtil.renderTooltipBackground(g, x, y, w, h, 0);
        tip.draw((value, px, py, color) -> this.text(g, value, px, py, color), (s, px, py) -> {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)s.tail2A);
            FightScreen.picture2(
            g, FightScreen.TROLL, px, py, FightScreen.PICTURE_SH, 12.0, 0, 0, 68, 64, 68, 64
            );
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        });
        pose.popPose();
    }

    private void text(GuiGraphics g, String s, int x, int y, int argb) {
        if (argb >>> 24 >= 4) {
            g.drawString(this.font, s, x, y, argb, true);
        }
    }

}
