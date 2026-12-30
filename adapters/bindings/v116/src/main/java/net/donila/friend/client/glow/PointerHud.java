package net.donila.friend.client.glow;

import com.mojang.blaze3d.systems.RenderSystem;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.glow.Locator;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@ClientOnly
public final class PointerHud extends Tracking {
    private static final Identifier BAR = sprite("bar");
    private static final Identifier UP = sprite("arrow_up");
    private static final Identifier DOWN = sprite("arrow_down");
    private static final Identifier[] DOTS = {sprite("dot_0"), sprite("dot_1"), sprite("dot_2"), sprite("dot_3")};

    private PointerHud() {}

    private static Identifier sprite(String name) {
        return McFriend.id("textures/gui/glow/" + name + ".png");
    }

    static void tell(String text) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) client.player.sendMessage(new LiteralText(text), true);
    }

    private static Vec3d target(MinecraftClient client, float delta) {
        BoryaEntity nearest = null;
        double best = 128 * 128;
        for (BoryaEntity borya : client.world.getEntitiesByClass(BoryaEntity.class,
                client.player.getBoundingBox().expand(128), b -> b.isAlive() && b.allowsControl(client.player))) {
            double distance = client.player.squaredDistanceTo(borya);
            if (distance < best) {
                best = distance;
                nearest = borya;
            }
        }
        if (nearest == null) return remote(client.world) ? new Vec3d(remoteX, remoteY, remoteZ) : null;
        return new Vec3d(MathHelper.lerp(delta, nearest.prevX, nearest.getX()),
            MathHelper.lerp(delta, nearest.prevY, nearest.getY()), MathHelper.lerp(delta, nearest.prevZ, nearest.getZ()));
    }

    public static void render(float delta) {
        if (!enabled && !searching) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden || client.currentScreen != null) return;
        Vec3d target = target(client, delta);
        net.donila.friend.module.impostor.ImpostorModule.View story = net.donila.friend.module.impostor.ImpostorModule.view();
        if (story != null && story.decoy && !searching) target = new Vec3d(story.x, story.y, story.z);
        if (target == null) return;
        Camera camera = client.gameRenderer.getCamera();
        Vec3d offset = target.subtract(camera.getPos());
        double yaw = Locator.yaw(offset.x, offset.z, camera.getYaw());
        if (yaw <= -60 || yaw > 60) return;
        int width = client.getWindow().getScaledWidth();
        int x = (width - 182) / 2;
        int y = client.getWindow().getScaledHeight() - 29;
        int dot = Locator.markerX(width, yaw);
        MatrixStack matrices = new MatrixStack();
        RenderSystem.enableBlend();
        client.getTextureManager().bindTexture(BAR);
        DrawableHelper.drawTexture(matrices, x, y, 0, 0F, 0F, 5, 5, 12, 5);
        DrawableHelper.drawTexture(matrices, x + 5, y, 172, 5, 5F, 0F, 2, 5, 12, 5);
        DrawableHelper.drawTexture(matrices, x + 177, y, 0, 7F, 0F, 5, 5, 12, 5);
        int color = GlowSettings.marker();
        client.getTextureManager().bindTexture(DOTS[Locator.dot(client.player.getPos().distanceTo(target))]);
        RenderSystem.color4f(GlowSettings.red(color) / 255F, GlowSettings.green(color) / 255F, GlowSettings.blue(color) / 255F, 1F);
        DrawableHelper.drawTexture(matrices, dot, y - 2, 0, 0F, 0F, 9, 9, 9, 9);
        RenderSystem.color4f(1F, 1F, 1F, 1F);
        double forward = Math.hypot(offset.x, offset.z) * Math.cos(Math.toRadians(yaw));
        double pitch = Math.toDegrees(Math.atan2(offset.y, forward)) + camera.getPitch();
        if (Math.abs(pitch) > client.options.fov / 2) {
            client.getTextureManager().bindTexture(pitch > 0 ? UP : DOWN);
            float frame = client.world.getTime() % 14 < 10 ? 0F : 5F;
            DrawableHelper.drawTexture(matrices, dot + 1, y + (pitch > 0 ? -6 : 6), 0, 0F, frame, 7, 5, 7, 10);
        }
        RenderSystem.disableBlend();
        if (client.player.experienceLevel > 0 && !client.player.isCreative() && !client.player.isSpectator()) {
            String level = Integer.toString(client.player.experienceLevel);
            int left = (width - client.textRenderer.getWidth(level)) / 2;
            client.textRenderer.drawWithShadow(matrices, level, left, y - 6, 8453920);
        }
    }
}
