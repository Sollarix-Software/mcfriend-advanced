package net.donila.friend.forge.hub;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** An installation never reuses another link's outbox. Access and refresh tokens are not serialized. */
final class HubMemoryJournal {
    private static final Gson JSON = new Gson();
    private static final int LIMIT = 4096;
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    record Copy(int version, List<JsonObject> events, JsonObject legacy, JsonObject patch,
                List<JsonObject> rejected, boolean conflict) {}

    final List<JsonObject> events = new ArrayList<>();
    final List<JsonObject> rejected = new ArrayList<>();
    JsonObject legacy;
    JsonObject patch;
    boolean conflict;

    boolean full() { return events.size() + rejected.size() + (legacy == null ? 0 : 1) >= LIMIT; }

    Copy snapshot() {
        // Published command objects never change after insertion.
        return new Copy(1, List.copyOf(events), legacy, patch, List.copyOf(rejected), conflict);
    }

    private static Path file(Path root, String id) {
        return root.resolve(UUID.fromString(id).toString()).resolve("pending.json");
    }

    static HubMemoryJournal read(Path root, String id) throws IOException {
        var path = file(root, id);
        var journal = new HubMemoryJournal();
        if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) return journal;
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > MAX_BYTES)
            throw new IOException("invalid_cloud_file");
        var copy = JSON.fromJson(Files.readString(path), Copy.class);
        if (copy == null || copy.version() != 1 || copy.events() == null || copy.rejected() == null
                || copy.events().size() > LIMIT || copy.rejected().size() > LIMIT) throw new IOException("bad_outbox");
        for (var event : copy.events()) {
            if (event == null || !event.has("eventId") || !event.has("type") || !event.has("occurredAt"))
                throw new IOException("bad_event");
            journal.events.add(event);
        }
        journal.rejected.addAll(copy.rejected());
        journal.patch = copy.patch();
        journal.legacy = copy.legacy();
        journal.conflict = copy.conflict();
        return journal;
    }

    static void write(Path root, String id, Copy copy) throws IOException {
        var path = file(root, id);
        var parent = Files.createDirectories(path.getParent());
        if (Files.isSymbolicLink(parent)) throw new IOException("invalid_cloud_directory");
        var tmp = Files.createTempFile(parent, "pending-", ".tmp");
        try {
            var bytes = java.nio.charset.StandardCharsets.UTF_8.encode(JSON.toJson(copy));
            if (bytes.remaining() > MAX_BYTES) throw new IOException("outbox_full");
            try (var channel = FileChannel.open(tmp, StandardOpenOption.WRITE)) {
                while (bytes.hasRemaining()) channel.write(bytes);
                channel.force(true);
            }
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
