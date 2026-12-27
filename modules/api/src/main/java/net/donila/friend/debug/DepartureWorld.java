package net.donila.friend.debug;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.UUID;

/** Only the process that allocated this directory may remove it. */
public final class DepartureWorld {
    private static final String MARKER = ".mcfriend-departure";
    private static final byte[] TOKEN = UUID.randomUUID().toString().getBytes(StandardCharsets.US_ASCII);
    private static volatile Path active;

    private DepartureWorld() {}

    public static Path create(Path saves) throws IOException {
        Path directory = Files.createTempDirectory(saves.toRealPath(), "borya-uhod-proverka-");
        Files.write(directory.resolve(MARKER), TOKEN, StandardOpenOption.CREATE_NEW);
        active = directory;
        return directory;
    }

    public static boolean owns(Path folder) {
        Path expected = active;
        if (expected == null || folder == null) return false;
        try {
            Path normalized = folder.toAbsolutePath().normalize();
            Path marker = normalized.resolve(MARKER);
            return !Files.isSymbolicLink(normalized) && normalized.toRealPath().equals(expected)
                && Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)
                && Files.size(marker) == TOKEN.length && Arrays.equals(Files.readAllBytes(marker), TOKEN);
        } catch (IOException e) {
            return false;
        }
    }

    @FunctionalInterface
    public interface DeleteAction {
        void delete() throws IOException;
    }

    /** Recheck after opening the level, immediately before deleting it. */
    public static boolean deleteIfOwned(boolean development, Path folder, DeleteAction action) throws IOException {
        if (!development || !owns(folder)) return false;
        action.delete();
        forget();
        return true;
    }

    public static Path current() {
        return active;
    }

    public static void forget() {
        active = null;
    }
}
