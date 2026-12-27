package net.donila.friend.platform;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/** Keep the old source and destination rectangle ordering at shared call sites. */
public final class FabricPortGui {
    public static final KeyMapping.Category KEYS = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("mcfriend", "general"));

    private FabricPortGui() {}

    /** GUI extraction uses a 2D stack. Preserve the depth passed to custom skill vertices. */
    public static final class Pose {
        private final org.joml.Matrix3x2fStack stack;
        private final java.util.Deque<Float> depths = new java.util.ArrayDeque<>();
        private float depth;

        public Pose(org.joml.Matrix3x2fStack stack) {
            this.stack = stack;
        }

        public void pushPose() {
            stack.pushMatrix();
            depths.push(depth);
        }

        public void popPose() {
            stack.popMatrix();
            depth = depths.pop();
        }

        public void translate(double x, double y, double z) {
            stack.translate((float)x, (float)y);
            depth += (float)z;
        }

        public void scale(float x, float y, float z) {
            stack.scale(x, y);
        }

        public void mulPose(org.joml.Quaternionf rotation) {
            // Shared screens only rotate around Z.
            stack.rotate(2.0F * (float)Math.atan2(rotation.z, rotation.w));
        }

        public org.joml.Matrix4f matrix() {
            return FabricPortGui.matrix(stack).m32(depth);
        }
    }

    public static org.joml.Matrix4f matrix(org.joml.Matrix3x2fc m) {
        return new org.joml.Matrix4f().m00(m.m00()).m01(m.m01()).m10(m.m10()).m11(m.m11())
                .m30(m.m20()).m31(m.m21());
    }

    public static void blit(GuiGraphicsExtractor gui, Identifier image, int x, int y, int u, int v,
                            int width, int height) {
        gui.blit(GuiPipeline.TEXTURED, image, x, y, u, v, width, height, 256, 256);
    }

    public static void blit(GuiGraphicsExtractor gui, Identifier image, int x, int y, float u, float v,
                            int width, int height, int textureWidth, int textureHeight) {
        gui.blit(GuiPipeline.TEXTURED, image, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public static void blit(GuiGraphicsExtractor gui, Identifier image, int x, int y, int width, int height,
                            float u, float v, int sourceWidth, int sourceHeight, int textureWidth, int textureHeight) {
        gui.blit(GuiPipeline.TEXTURED, image, x, y, u, v, width, height, sourceWidth, sourceHeight,
            textureWidth, textureHeight);
    }

    public static void blit(GuiGraphicsExtractor gui, int x, int y, int z, int width, int height,
                            TextureAtlasSprite sprite) {
        gui.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
    }

    /** EditBox no longer provides setFilter. Validate typed, pasted and restored text. */
    public static final class QuantityBox extends net.minecraft.client.gui.components.EditBox {
        public QuantityBox(net.minecraft.client.gui.Font font, int x, int y, int width, int height,
                           net.minecraft.network.chat.Component label) {
            super(font, x, y, width, height, label);
        }

        private static boolean digits(String text) {
            return text.chars().allMatch(ch -> ch >= '0' && ch <= '9');
        }

        @Override public void insertText(String text) {
            if (digits(text)) super.insertText(text);
        }

        @Override public void setValue(String text) {
            if (digits(text)) super.setValue(text);
        }
    }
}
