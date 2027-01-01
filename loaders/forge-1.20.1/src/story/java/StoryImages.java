package net.donila.friend.storykit;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Public Hub images only. No account headers, filesystem cache or requests to author-controlled hosts. */
final class StoryImages implements AutoCloseable {
    private static final String ORIGIN = "http://127.0.0.1:18080/v1/story-media/";
    private static final int LIMIT = 512 * 1024;
    private static final Semaphore SLOTS = new Semaphore(4);
    private final Map<String, Picture> cache = new LinkedHashMap<>(16, .75F, true);
    private boolean closed;

    private static final class Picture {
        ResourceLocation texture;
        int width, height;
        void release() {
            if (texture != null) Minecraft.getInstance().getTextureManager().release(texture);
            texture = null;
        }
    }

    private static NativeImage read(String url) throws IOException {
        var connection = (HttpURLConnection) new URL(url).openConnection(Proxy.NO_PROXY);
        try {
            connection.setUseCaches(false);
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(2500);
            connection.setReadTimeout(3500);
            connection.setRequestProperty("Accept", "image/png");
            if (connection.getResponseCode() != 200 || !"image/png".equalsIgnoreCase(connection.getContentType())
                    || connection.getContentLengthLong() > LIMIT) throw new IOException("Image rejected");
            try (var stream = connection.getInputStream()) {
                byte[] bytes = stream.readNBytes(LIMIT + 1);
                if (bytes.length > LIMIT || bytes.length < 33) throw new IOException("Invalid image length");
                var header = ByteBuffer.wrap(bytes);
                if (header.getLong() != 0x89504e470d0a1a0aL || header.getInt() != 13 ||
                        header.getInt() != 0x49484452) throw new IOException("Invalid PNG");
                int w = header.getInt(), h = header.getInt();
                if (w < 1 || h < 1 || w > 1024 || h > 1024 || w * h > 524288) throw new IOException("Image too large");
                return NativeImage.read(bytes);
            }
        } finally {
            connection.disconnect();
        }
    }

    private Picture load(String url) {
        if (!SLOTS.tryAcquire()) return null;
        if (cache.size() >= 24) {
            var iterator = cache.values().iterator();
            iterator.next().release();
            iterator.remove();
        }
        var result = new Picture();
        cache.put(url, result);
        var game = Minecraft.getInstance();
        CompletableFuture.supplyAsync(() -> {
            try { return read(url); }
            catch (IOException | RuntimeException rejected) { return null; }
            finally { SLOTS.release(); }
        }).thenAcceptAsync(image -> {
            if (image == null) return;
            if (closed || cache.get(url) != result) { image.close(); return; }
            result.width = image.getWidth();
            result.height = image.getHeight();
            result.texture = game.getTextureManager().register("story_card", new DynamicTexture(image));
        }, game);
        return result;
    }

    boolean draw(GuiGraphics g, String url, int x, int y, int width, int height) {
        if (closed || width <= 0 || height <= 0 || url == null || !url.startsWith(ORIGIN)
                || !url.substring(ORIGIN.length()).matches("[a-zA-Z0-9_-]{1,96}\\.png")) return false;
        Picture picture = cache.get(url);
        if (picture == null) picture = load(url);
        if (picture == null || picture.texture == null) return false;
        double scale = Math.min((double)width / picture.width, (double)height / picture.height);
        int w = Math.max(1, (int)Math.round(scale * picture.width));
        int h = Math.max(1, (int)Math.round(scale * picture.height));
        g.blit(picture.texture, x + (width - w) / 2, y + (height - h) / 2, w, h, 0f, 0f,
                picture.width, picture.height, picture.width, picture.height);
        return true;
    }

    @Override public void close() {
        closed = true;
        cache.values().forEach(Picture::release);
        cache.clear();
    }
}
