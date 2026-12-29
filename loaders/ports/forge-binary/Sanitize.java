import java.nio.file.Path;
import net.minecraftforge.srgutils.IMappingFile;

class Sanitize {
    public static void main(String[] args) throws Exception {
        IMappingFile.load(Path.of(args[0]).toFile()).write(Path.of(args[1]), IMappingFile.Format.TSRG, false);
    }
}
