import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * javac does not run the loader. Apply the two menu access rules from Forge's
 * own runtime AT to a compile-only directory. Never change the installed jar.
 */
class MenuAccess {
    static final String MENUS = "net/minecraft/client/gui/screens/MenuScreens";
    static final String CTOR = MENUS + "$ScreenConstructor";
    static final String SIG = "(Lnet/minecraft/world/inventory/MenuType;L" + CTOR + ";)V";

    public static void main(String[] args) throws Exception {
        try (var forge = new JarFile(args[0]); var game = new JarFile(args[1])) {
            var config = forge.getJarEntry("META-INF/accesstransformer.cfg");
            String rules = new String(forge.getInputStream(config).readAllBytes());
            String owner = "public " + MENUS.replace('/', '.');
            if (!rules.contains(owner + "$ScreenConstructor") ||
                    !(rules.contains(owner + " register" + SIG) || rules.contains(owner + " m_96206_" + SIG))) {
                throw new IllegalStateException("Missing Forge menu access rules");
            }
            for (String name : List.of(MENUS, CTOR)) {
                String entry = name + ".class";
                ClassReader reader = new ClassReader(game.getInputStream(game.getJarEntry(entry)));
                ClassWriter writer = new ClassWriter(reader, 0);
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                    int expose(int access) {
                        return (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
                    }

                    @Override public void visit(int version, int access, String type, String signature,
                                                String parent, String[] interfaces) {
                        super.visit(version, type.equals(CTOR) ? expose(access) : access, type, signature, parent, interfaces);
                    }

                    @Override public void visitInnerClass(String type, String outer, String simple, int access) {
                        super.visitInnerClass(type, outer, simple, type.equals(CTOR) ? expose(access) : access);
                    }

                    @Override public MethodVisitor visitMethod(int access, String method, String desc,
                                                               String signature, String[] exceptions) {
                        if (method.equals("register") && desc.equals(SIG)) access = expose(access);
                        return super.visitMethod(access, method, desc, signature, exceptions);
                    }
                }, 0);
                Path output = Path.of(args[2], entry);
                Files.createDirectories(output.getParent());
                Files.write(output, writer.toByteArray());
            }
        }
    }
}
