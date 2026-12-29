import java.nio.file.Path;
import net.fabricmc.mappingio.MappingReader;
import net.fabricmc.mappingio.tree.MemoryMappingTree;
import net.fabricmc.tinyremapper.OutputConsumerPath;
import net.fabricmc.tinyremapper.TinyRemapper;
import net.fabricmc.tinyremapper.TinyUtils;

/** Apply the client's own Mojang mappings to a temporary compile-only classpath. */
final class NamedClient {
    public static void main(String[] args) throws Exception {
        var names = new MemoryMappingTree();
        MappingReader.read(Path.of(args[1]), names);
        var provider = TinyUtils.createMappingProvider(names, names.getDstNamespaces().get(0), names.getSrcNamespace());
        var mapper = TinyRemapper.newRemapper().withMappings(provider).ignoreConflicts(true).threads(2).build();
        try (var output = new OutputConsumerPath.Builder(Path.of(args[2])).build()) {
            mapper.readInputs(Path.of(args[0]));
            mapper.apply(output);
        } finally {
            mapper.finish();
        }
    }
}
