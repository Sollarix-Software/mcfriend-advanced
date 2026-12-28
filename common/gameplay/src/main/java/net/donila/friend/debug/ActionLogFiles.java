package net.donila.friend.debug;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;

/** Client and integrated server keep their state and file handles independent. */
final class ActionLogFiles<W, V> {
    final Map<Integer, W> previous = new HashMap<>();
    final Map<Integer, float[]> angles = new HashMap<>();
    final Map<Integer, V> positions = new HashMap<>();
    final Log server = new Log(false);
    final Log client = new Log(true);

    void forget(int entityId, boolean clientSide) {
        if (clientSide) {
            angles.remove(entityId);
            positions.remove(entityId);
        } else {
            previous.remove(entityId);
        }
    }

    void close(boolean clientSide) {
        if (clientSide) {
            angles.clear();
            positions.clear();
            client.close();
        } else {
            previous.clear();
            server.close();
        }
    }

    static final class Log {
        private static final int STORAGE = 10;
        private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
        private final boolean client;
        private BufferedWriter writer;
        private int lines;
        boolean failed;

        Log(boolean client) {
            this.client = client;
        }

        BufferedWriter writer() {
            if (writer != null || failed) return writer;
            try {
                Path folder = Platform.get().gameDir().resolve("mcfriend").resolve("действия");
                if (client) folder = folder.resolve("клиент");
                Files.createDirectories(folder);
                try (Stream<Path> files = Files.list(folder)) {
                    List<Path> old = files.filter(f -> f.getFileName().toString().endsWith(".txt"))
                        .sorted().collect(Collectors.toList());
                    for (int i = 0; i + STORAGE - 1 < old.size(); i++) Files.deleteIfExists(old.get(i));
                }
                Path file = folder.resolve(LocalDateTime.now().format(NAME) + ".txt");
                writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
                McFriend.LOGGER.info(client ? "Логи действий Бори, клиент: {}" : "Логи действий Бори: {}", file);
            } catch (IOException error) {
                fail(error);
            }
            return writer;
        }

        void lineWritten() throws IOException {
            if (++lines % 20 == 0) writer.flush();
        }

        void flush() {
            if (writer == null) return;
            try {
                writer.flush();
            } catch (IOException error) {
                fail(error);
            }
        }

        void fail(IOException error) {
            failed = true;
            McFriend.LOGGER.warn(client ? "Логи действий Бори (клиент) выключены: {}" : "Логи действий Бори выключены: {}", error.toString());
        }

        void close() {
            BufferedWriter log = writer;
            writer = null;
            lines = 0;
            failed = false;
            if (log == null) return;
            try {
                log.close();
            } catch (IOException error) {
                McFriend.LOGGER.warn("Не удалось закрыть журнал действий Бори", error);
            }
        }
    }
}
