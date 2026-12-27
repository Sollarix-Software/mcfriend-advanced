import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.donila.friend.debug.DepartureWorld;

class DepartureWorldAcceptance {
    private static void refuse(boolean development, Path folder) throws IOException {
        if (DepartureWorld.deleteIfOwned(development, folder, () -> {
            throw new AssertionError("unexpected cleanup of " + folder);
        })) throw new AssertionError("reported deletion");
    }

    public static void main(String[] args) throws Exception {
        Path saves = Files.createTempDirectory("mcfriend-saves-");
        Path other = Files.createDirectory(saves.resolve("borya-uhod-proverka"));
        Path witness = Files.writeString(other.resolve("keep"), "intact");
        Path own = DepartureWorld.create(saves);
        Path marker = own.resolve(".mcfriend-departure");
        byte[] token = Files.readAllBytes(marker);
        refuse(false, own);
        refuse(true, other);
        Path alias = Files.createSymbolicLink(saves.resolve("alias"), own);
        refuse(true, alias);
        Files.delete(alias);
        Files.write(marker, new byte[token.length]);
        refuse(true, own);
        Files.delete(marker);
        refuse(true, own);
        Files.createSymbolicLink(marker, witness);
        refuse(true, own);
        Files.delete(marker);
        Files.delete(own);
        Files.createSymbolicLink(own, other);
        refuse(true, own);
        Files.delete(own);
        DepartureWorld.forget();

        Path fresh = DepartureWorld.create(saves);
        try {
            DepartureWorld.deleteIfOwned(true, fresh, () -> { throw new IOException("locked"); });
            throw new AssertionError("lost deletion error");
        } catch (IOException expected) {
            if (!DepartureWorld.owns(fresh)) throw new AssertionError("cannot retry");
        }
        if (!DepartureWorld.deleteIfOwned(true, fresh, () -> {
            Files.delete(fresh.resolve(".mcfriend-departure"));
            Files.delete(fresh);
        })) throw new AssertionError("cleanup refused");
        if (DepartureWorld.current() != null || Files.exists(fresh) || !Files.readString(witness).equals("intact"))
            throw new AssertionError("cleanup");
        Files.delete(witness);
        Files.delete(other);
        Files.delete(saves);
        System.out.println("CI_DEPARTURE_WORLD_OK");
    }
}
