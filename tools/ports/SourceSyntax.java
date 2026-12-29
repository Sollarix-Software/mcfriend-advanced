import com.sun.source.util.JavacTask;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.ToolProvider;

/** Parse generated sources without configuring any loader dependency or running processors. */
final class SourceSyntax {
    public static void main(String[] args) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var manager = compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8);
             var paths = Files.walk(Path.of(args[0]))) {
            var files = paths.filter(path -> path.toString().endsWith(".java")).sorted().toList();
            if (files.isEmpty()) throw new IllegalStateException("No generated Java files");
            int[] errors = {0};
            for (int first = 0; first < files.size(); first += 200) {
                var batch = files.subList(first, Math.min(files.size(), first + 200));
                var task = (JavacTask) compiler.getTask(null, manager, diagnostic -> {
                    if (diagnostic.getKind() == javax.tools.Diagnostic.Kind.ERROR) {
                        ++errors[0];
                        System.err.println(diagnostic);
                    }
                }, List.of("-proc:none"), null, manager.getJavaFileObjectsFromPaths(batch));
                task.parse();
            }
            if (errors[0] != 0) throw new IllegalArgumentException(errors[0] + " syntax errors in generated sources");
            System.out.println("CI_PORT_SYNTAX_OK " + files.size());
        }
    }
}
