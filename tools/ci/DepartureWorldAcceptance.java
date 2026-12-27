import java.nio.file.Files;
import java.nio.file.Path;
import net.donila.friend.debug.DepartureWorld;

class DepartureWorldAcceptance {
    public static void main(String[] args) throws Exception {
        Path saves = Files.createTempDirectory("mcfriend-saves-");
        Path other = Files.createDirectory(saves.resolve("borya-uhod-proverka"));
        Path witness = Files.writeString(other.resolve("keep"), "intact");
        Path own = DepartureWorld.create(saves);
        if (!DepartureWorld.owns(own) || DepartureWorld.owns(other)) throw new AssertionError("ownership");
        Path alias = Files.createSymbolicLink(saves.resolve("alias"), own);
        if (DepartureWorld.owns(alias)) throw new AssertionError("symlink");
        Files.delete(own.resolve(".mcfriend-departure"));
        if (DepartureWorld.owns(own)) throw new AssertionError("missing marker");
        Files.delete(own);
        Files.createSymbolicLink(own, other);
        if (DepartureWorld.owns(own) || !Files.readString(witness).equals("intact")) throw new AssertionError("replacement");
        System.out.println("CI_DEPARTURE_WORLD_OK");
    }
}
