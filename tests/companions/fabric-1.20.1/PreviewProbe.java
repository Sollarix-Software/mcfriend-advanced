package net.donila.friend.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public final class PreviewProbe {
    private PreviewProbe() {}

    public static void verify() {
        if (PortraitRenderer.feetY(40, 1.5F, 10) != 48 || PortraitRenderer.feetY(-5, 2, 8) != 3) {
            throw new AssertionError("portrait anchor");
        }
        check(true, 255);
        check(false, 102);
    }

    private static void check(boolean allowed, int channel) {
        List<List<?>> colors = new ArrayList<>();
        VertexConsumer brush = (VertexConsumer)Proxy.newProxyInstance(PreviewProbe.class.getClassLoader(),
            new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                if (method.getParameterCount() == 4) colors.add(List.of(args));
                return proxy;
            });
        PreviewVertices preview = new PreviewVertices(brush, allowed);
        preview.color(255, 255, 255, 255);
        preview.vertex(0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0, 1, 0);
        var once = List.of(255, channel, channel, 120);
        if (!colors.equals(List.of(once, once))) throw new AssertionError("preview tint " + colors);
    }
}
