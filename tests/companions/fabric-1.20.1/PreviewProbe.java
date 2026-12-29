package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.InvocationHandler;
import org.joml.Quaternionf;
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
        rotatedNormals();
    }

    private static void rotatedNormals() {
        var stack = new PoseStack();
        stack.mulPose(new Quaternionf().rotateY((float)(Math.PI / 2)));
        List<Float> normals = new ArrayList<>();
        VertexConsumer brush = (VertexConsumer)Proxy.newProxyInstance(PreviewProbe.class.getClassLoader(),
            new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
                if (method.getName().equals("normal")) {
                    normals.add((Float)args[0]);
                    if (Math.abs((Float)args[2]) > 1e-5F) throw new AssertionError("normal still in model space");
                }
                return proxy;
            });
        SceneVertices.texture(brush, stack.last(), 0, 0, 0, 0, 0, 0, 0, 0, -1);
        SceneVertices.line(brush, stack.last(), 0, 0, 0, 1, 1, 1, 1, 0, 0, -1);
        SceneVertices.line(brush, stack.last(), 0, 0, 0, 1F, 1F, 1F, 1F, 0, 0, -1);
        if (normals.size() != 3 || normals.stream().anyMatch(x -> Math.abs(x + 1) > 1e-5F)) {
            throw new AssertionError("rotated face and line normals " + normals);
        }
    }

    private static void check(boolean allowed, int channel) {
        List<List<?>> colors = new ArrayList<>();
        VertexConsumer brush = (VertexConsumer)Proxy.newProxyInstance(PreviewProbe.class.getClassLoader(),
            new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
                if (method.getName().equals("color") && method.getParameterCount() == 4) colors.add(List.of(args));
                return proxy;
            });
        PreviewVertices preview = new PreviewVertices(brush, allowed);
        preview.color(255, 255, 255, 255);
        preview.vertex(0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0, 1, 0);
        var once = List.of(255, channel, channel, 120);
        if (!colors.equals(List.of(once, once))) throw new AssertionError("preview tint " + colors);
    }
}
