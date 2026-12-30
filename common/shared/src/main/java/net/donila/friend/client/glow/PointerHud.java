package net.donila.friend.client.glow;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.glow.Locator;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@ClientOnly
public final class PointerHud extends Tracking {
    private static final int RANGE = 128;
    private static final ResourceLocation BAR = McFriend.id("textures/gui/glow/bar.png");
    private static final ResourceLocation ARROW_UP = McFriend.id("textures/gui/glow/arrow_up.png");
    private static final ResourceLocation ARROW_DOWN = McFriend.id("textures/gui/glow/arrow_down.png");
    private static final ResourceLocation[] DOTS = {
        McFriend.id("textures/gui/glow/dot_0.png"),
        McFriend.id("textures/gui/glow/dot_1.png"),
        McFriend.id("textures/gui/glow/dot_2.png"),
        McFriend.id("textures/gui/glow/dot_3.png")
    };
    private PointerHud() {}

    static void tell(String text) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.literal(text), true);
        }
    }

    public static void render(GuiGraphics graphics, float partialTick) {
        if (!enabled && !searching) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.options.hideGui || minecraft.screen != null) {
            return;
        }

        BoryaEntity borya = nearest(player);
        Vec3 target;
        if (borya != null) {
            double x = Mth.lerp(partialTick, borya.xo, borya.getX());
            double y = Mth.lerp(partialTick, borya.yo, borya.getY());
            double z = Mth.lerp(partialTick, borya.zo, borya.getZ());
            target = new Vec3(x, y, z);
        } else if (remote(minecraft.level)) {
            target = new Vec3(remoteX, remoteY, remoteZ);
        } else {
            return;
        }

        net.donila.friend.module.impostor.ImpostorModule.View story = net.donila.friend.module.impostor.ImpostorModule.view();
        if (story != null && story.decoy && !searching) target = new Vec3(story.x, story.y, story.z);
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 at = camera.getPosition();
        double yaw = Locator.yaw(target.x - at.x, target.z - at.z, camera.getYRot());
        if (yaw <= -60.0F || yaw > 60.0F) {
            return;
        }

        int guiWidth = graphics.guiWidth();
        int guiHeight = graphics.guiHeight();
        int top = guiHeight - 29;
        int left = (guiWidth - 182) / 2;
        bar(graphics, left, top);

        float distance = (float) player.position().distanceTo(target);
        int dotX = Locator.markerX(guiWidth, yaw);
        int dotY = top - 2;
        int marker = GlowSettings.marker();
        graphics.setColor(GlowSettings.red(marker) / 255.0F, GlowSettings.green(marker) / 255.0F, GlowSettings.blue(marker) / 255.0F, 1.0F);
        graphics.blit(dotSprite(distance), dotX, dotY, 0.0F, 0.0F, 9, 9, 9, 9);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);

        int pitch = pitch(minecraft, camera, target);
        if (pitch != 0) {
            int frame = arrowFrame(minecraft);
            ResourceLocation arrow = pitch < 0 ? ARROW_DOWN : ARROW_UP;
            int arrowY = top + (pitch < 0 ? 6 : -6);
            graphics.blit(arrow, dotX + 1, arrowY, 0.0F, frame * 5.0F, 7, 5, 7, 10);
        }

        if (player.experienceLevel > 0 && experienceBarVisible(minecraft)) {
            level(graphics, minecraft.font, guiWidth, guiHeight, player.experienceLevel);
        }
    }

    private static int pitch(Minecraft minecraft, Camera camera, Vec3 target) {
        Vec3 at = camera.getPosition();
        Vector3f delta = new Vector3f((float) (target.x - at.x), (float) (target.y - at.y), (float) (target.z - at.z));
        Matrix4f matrix = minecraft.gameRenderer.getProjectionMatrix(minecraft.options.fov().get().doubleValue());
        matrix.mul(new Matrix4f().rotation(new Quaternionf(camera.rotation()).conjugate()));
        Vector3f projected = matrix.transformProject(delta);
        boolean behind = projected.z > 1.0F;
        float screenY = behind ? -projected.y : projected.y;
        if (screenY < -1.0F) {
            return -1;
        }
        if (screenY > 1.0F) {
            return 1;
        }
        return 0;
    }

    private static void bar(GuiGraphics graphics, int x, int y) {
        graphics.blit(BAR, x, y, 0.0F, 0.0F, 5, 5, 12, 5);
        graphics.blit(BAR, x + 5, y, 172, 5, 5.0F, 0.0F, 2, 5, 12, 5);
        graphics.blit(BAR, x + 177, y, 7.0F, 0.0F, 5, 5, 12, 5);
    }

    private static void level(GuiGraphics graphics, Font font, int width, int height, int level) {
        String text = Integer.toString(level);
        int x = (width - font.width(text)) / 2;
        int y = height - 31 - 4;
        graphics.drawString(font, text, x + 1, y, 0, false);
        graphics.drawString(font, text, x - 1, y, 0, false);
        graphics.drawString(font, text, x, y + 1, 0, false);
        graphics.drawString(font, text, x, y - 1, 0, false);
        graphics.drawString(font, text, x, y, 8453920, false);
    }

    private static ResourceLocation dotSprite(float distance) {
        return DOTS[Locator.dot(distance)];
    }

    private static int arrowFrame(Minecraft minecraft) {
        long time = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        return Math.floorMod(time, 14L) < 10L ? 0 : 1;
    }

    private static boolean experienceBarVisible(Minecraft minecraft) {
        var player = minecraft.player;
        return player != null
            && player.jumpableVehicle() == null
            && minecraft.gameMode != null
            && minecraft.gameMode.hasExperience()
            && player.getXpNeededForNextLevel() > 0;
    }

    private static BoryaEntity nearest(Player player) {
        BoryaEntity best = null;
        double bestDistance = RANGE * RANGE;
        for (BoryaEntity borya : player.level().getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(RANGE))) {
            if (!borya.isAlive() || !borya.allowsControl(player)) {
                continue;
            }
            double distance = player.distanceToSqr(borya);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = borya;
            }
        }
        return best;
    }
}
