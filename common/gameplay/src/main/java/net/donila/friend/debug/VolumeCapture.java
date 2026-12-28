package net.donila.friend.debug;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.move.Moves;

abstract class VolumeCapture {
    interface Blocks { String read(int x, int y, int z); }
    static record Cell(int x, int y, int z) {}

    private static final Path FOLDER = java.nio.file.Paths.get("Z:/polygon/срезы");
    public static final long MAX_CELLS = 2000000L;

    static Cut.Done capture(Blocks blocks, Cell a, Cell b, Cell start, Cell goal, Moves.Body body, String tool, String name) throws IOException {
        Cell low = new Cell(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.min(a.z(), b.z()));
        Cell high = new Cell(Math.max(a.x(), b.x()), Math.max(a.y(), b.y()), Math.max(a.z(), b.z()));
        StringBuilder out = new StringBuilder(65536);
        out.append("{\n");
        out.append("  \"формат\": \"срез-из-игры\",\n");
        out.append("  \"версия\": 1,\n");
        out.append("  \"снят\": \"").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\",\n");
        out.append("  \"начало\": ").append(cell(start)).append(",\n");
        out.append("  \"цель\": ").append(cell(goal)).append(",\n");
        body(out, body, tool);
        Map<String, Integer> words = new LinkedHashMap<>();
        List<String> cells = new ArrayList<>();

        for (int x = low.x(); x <= high.x(); x++) {
            for (int y = low.y(); y <= high.y(); y++) {
                for (int z = low.z(); z <= high.z(); z++) {
                    String spec = blocks.read(x, y, z);
                    if (spec != null) {
                        int index = words.computeIfAbsent(spec, key -> words.size());
                        cells.add(String.format(Locale.ROOT, "[%d,%d,%d,%d]", x, y, z, index));
                    }
                }
            }
        }

        out.append("  \"мир\": {\n");
        out.append("    \"от\": ").append(cell(low)).append(",\n");
        out.append("    \"до\": ").append(cell(high)).append(",\n");
        out.append("    \"словарь\": [");
        int written = 0;

        for (String spec : words.keySet()) {
            out.append(written++ > 0 ? ",\n      " : "\n      ").append('"').append(spec.replace("\"", "\\\"")).append('"');
        }

        out.append("\n    ],\n");
        out.append("    \"блоки\": [");

        for (int i = 0; i < cells.size(); i++) {
            out.append(i > 0 ? "," : "").append(i % 8 == 0 ? "\n      " : " ").append(cells.get(i));
        }

        out.append("\n    ]\n");
        out.append("  }\n");
        out.append("}\n");
        Files.createDirectories(FOLDER);
        String file = name + ".json";
        byte[] bytes = out.toString().getBytes(StandardCharsets.UTF_8);
        Files.write(FOLDER.resolve(file), bytes);
        Files.write(FOLDER.resolve("последний.json"), bytes);
        long total = volume(low, high);
        return new Cut.Done(file, cells.size(), total);
    }

    static long volume(Cell a, Cell b) {
        return (long)(Math.abs(a.x() - b.x()) + 1) * (Math.abs(a.y() - b.y()) + 1) * (Math.abs(a.z() - b.z()) + 1);
    }

    private static void body(StringBuilder out, Moves.Body body, String tool) {
        out.append("  \"тело\": {\n");
        out.append(num("ценаШага", body.walkCost())).append(",\n");
        out.append(num("шаг", body.stepHeight())).append(",\n");
        out.append(num("рост", body.height())).append(",\n");
        out.append(num("ширина", body.width())).append(",\n");
        out.append(num("дольВВоздухе", body.airKeep())).append(",\n");
        out.append("    \"прыгает\": ").append(body.canJump()).append(",\n");
        out.append("    \"честнаяОпора\": ").append(body.honest()).append(",\n");
        out.append("    \"копает\": ").append(body.digging().allowed()).append(",\n");
        out.append(num("эффективность", body.digging().mining())).append(",\n");
        out.append(num("спешка", body.digging().haste())).append(",\n");
        out.append("    \"инструмент\": \"").append(tool == null ? "" : tool).append("\"\n");
        out.append("  },\n");
    }

    private static String num(String key, double value) {
        return String.format(Locale.ROOT, "    \"%s\": %.6f", key, value);
    }

    private static String cell(Cell pos) {
        return String.format(Locale.ROOT, "[%d, %d, %d]", pos.x(), pos.y(), pos.z());
    }
}
