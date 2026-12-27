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
