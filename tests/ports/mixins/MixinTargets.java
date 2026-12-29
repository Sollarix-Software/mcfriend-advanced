import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Match required vanilla hooks against this loader's actual mapped Minecraft classes. */
public final class MixinTargets {
    private static InputStream resource(String name) throws IOException {
        var stream = MixinTargets.class.getResourceAsStream("/" + name);
        if (stream == null) throw new IOException("Missing " + name);
        return stream;
    }

    private static ClassNode read(String name) throws IOException {
        var node = new ClassNode();
        try (var stream = resource(name + ".class")) {
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    private static List<AnnotationNode> annotations(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        var result = new ArrayList<AnnotationNode>();
        if (visible != null) result.addAll(visible);
        if (invisible != null) result.addAll(invisible);
        return result;
    }

    private static Object value(AnnotationNode annotation, String key) {
        var values = annotation.values;
        if (values != null) {
            for (int i = 0; i < values.size(); i += 2) {
                if (values.get(i).equals(key)) return values.get(i + 1);
            }
        }
        return null;
    }

    private static List<?> list(Object value) {
        return value instanceof List<?> values ? values : value == null ? List.of() : List.of(value);
    }

    private static void require(boolean valid, ClassNode mixin, ClassNode game, String detail) {
        if (!valid) throw new AssertionError(mixin.name + " -> " + game.name + ": " + detail);
    }

    private static boolean invokes(MethodNode method, String selector) {
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call
                    && selector.equals("L" + call.owner + ";" + call.name + call.desc)) return true;
        }
        return false;
    }

    private static boolean matchesCallback(MethodNode handler, MethodNode target) {
        int callback = handler.desc.indexOf("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo");
        // A callback may omit all the target arguments. Local captures follow CallbackInfo.
        return callback >= 1 && (callback == 1 || target.desc.startsWith(handler.desc.substring(0, callback) + ")"))
                && target.desc.endsWith(")V") != handler.desc.contains("/CallbackInfoReturnable;")
                && ((target.access ^ handler.access) & org.objectweb.asm.Opcodes.ACC_STATIC) == 0;
    }

    private static void check(ClassNode mixin, ClassNode game) {
        for (var field : mixin.fields) {
            for (var annotation : annotations(field.visibleAnnotations, field.invisibleAnnotations)) {
                if (annotation.desc.endsWith("/Shadow;")) {
                    require(game.fields.stream().anyMatch(f -> f.name.equals(field.name) && f.desc.equals(field.desc)),
                            mixin, game, "missing field " + field.name + " " + field.desc);
                }
            }
        }
        for (var handler : mixin.methods) {
            for (var annotation : annotations(handler.visibleAnnotations, handler.invisibleAnnotations)) {
                if (!annotation.desc.startsWith("Lorg/spongepowered/asm/mixin/")) continue;
                var name = value(annotation, "value");
                if (annotation.desc.endsWith("/Accessor;")) {
                    var type = Type.getMethodType(handler.desc);
                    var args = type.getArgumentTypes();
                    var field = (args.length == 0 ? type.getReturnType() : args[0]).getDescriptor();
                    require(game.fields.stream().anyMatch(f -> f.name.equals(name) && f.desc.equals(field)),
                            mixin, game, "missing accessor target " + name + " " + field);
                }
                if (annotation.desc.endsWith("/Invoker;") || annotation.desc.endsWith("/Shadow;")) {
                    var method = name == null ? handler.name : name;
                    require(game.methods.stream().anyMatch(m -> m.name.equals(method) && m.desc.equals(handler.desc)),
                            mixin, game, "missing method " + method + handler.desc);
                }
                if (Integer.valueOf(0).equals(value(annotation, "require"))) continue;
                for (var selector : list(value(annotation, "method"))) {
                    var matches = game.methods.stream()
                            .filter(m -> m.name.equals(selector) || (m.name + m.desc).equals(selector)).toList();
                    require(!matches.isEmpty(), mixin, game, "missing target " + selector);
                    if (annotation.desc.endsWith("/Inject;")) {
                        require(matches.stream().anyMatch(m -> matchesCallback(handler, m)), mixin, game,
                                "wrong callback for " + selector + " in " + handler.name + handler.desc);
                    }
                    for (var item : list(value(annotation, "at"))) {
                        var at = (AnnotationNode)item;
                        if (!"INVOKE".equals(value(at, "value"))) continue;
                        var call = (String)value(at, "target");
                        require(matches.stream().anyMatch(m -> invokes(m, call)), mixin, game,
                                "missing invocation " + call + " in " + selector);
                    }
                }
            }
        }
    }

    private static int checkConfig(String path, String key) throws IOException {
        int checked = 0;
        try (var reader = new InputStreamReader(resource(path), StandardCharsets.UTF_8)) {
            var config = JsonParser.parseReader(reader).getAsJsonObject();
            var prefix = config.get("package").getAsString().replace('.', '/') + "/";
            for (var name : config.getAsJsonArray(key)) {
                var mixin = read(prefix + name.getAsString().replace('.', '/'));
                for (var annotation : annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations)) {
                    if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) continue;
                    var targets = new ArrayList<String>();
                    for (var type : list(value(annotation, "value"))) targets.add(((Type)type).getInternalName());
                    for (var target : list(value(annotation, "targets"))) targets.add(target.toString().replace('.', '/'));
                    for (var target : targets) {
                        if (!target.startsWith("net/minecraft/")) continue; // Optional third-party mods.
                        check(mixin, read(target));
                        checked++;
                    }
                }
            }
        }
        if (checked == 0) throw new AssertionError("No Minecraft targets in " + path);
        return checked;
    }

    public static void main(String[] args) throws IOException {
        int common = checkConfig("mcfriend.mixins.json", "mixins");
        int client = checkConfig("mcfriend.client.mixins.json", "client");
        System.out.println("CI_MIXIN_TARGETS_OK " + common + " common, " + client + " client");
    }
}
