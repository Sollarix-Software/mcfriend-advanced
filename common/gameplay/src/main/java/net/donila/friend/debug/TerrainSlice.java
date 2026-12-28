package net.donila.friend.debug;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import net.donila.friend.McFriend;

/** Formats a vertical section and the eight horizontal layers from the same collision samples. */
final class TerrainSlice {
    interface Read {
        String mark(int x, int y, int z, Map<String, String> found);
    }

    static String describe(Map<String, String> found, String name, double hardness,
                           boolean empty, double top, double bottom) {
        String sign = empty ? "~" : top > 1.0 ? "T" : bottom > 0.01 ? "^" : top >= 0.999 ? "#" : top > 0.5 ? "=" : "_";
        String key = sign + " " + name;
        if (!found.containsKey(key)) {
            found.put(key, empty
                ? String.format("прочн %.2f · не держит и не мешает", hardness)
                : String.format("прочн %.2f · верх %.2f · низ %.2f%s", hardness, top, bottom,
                    hardness < 0.0 ? " · НЕ СЛОМАТЬ" : ""));
        }
        return sign;
    }

    static void dump(int cx, int cy, int cz, String centre, boolean alongX, String side, Read read) {
        Map<String, String> found = new LinkedHashMap<>();
        McFriend.LOGGER.info("=== СРЕЗ вокруг {} · вдоль {} · смотришь на {} ===", new Object[]{centre, alongX ? "X" : "Z", side});
        StringBuilder head = new StringBuilder("        ");

        for (int d = -4; d <= 4; d++) {
            head.append(String.format("%4d", (alongX ? cx : cz) + d));
        }

        McFriend.LOGGER.info(head.toString());

        for (int y = cy + 5; y >= cy - 2; y--) {
            StringBuilder row = new StringBuilder(String.format("%6d  ", y));

            for (int d = -4; d <= 4; d++) {
                String mark = alongX ? read.mark(cx + d, y, cz, found) : read.mark(cx, y, cz + d, found);
                boolean hit = d == 0 && y == cy;
                row.append(String.format(hit ? " [%s]" : "  %s ", mark));
            }

            McFriend.LOGGER.info(row.toString());
        }

        McFriend.LOGGER.info("        неподвижная ось: {} = {}", alongX ? "z" : "x", alongX ? cz : cx);
        layers(cx, cy, cz, read, found);
        McFriend.LOGGER.info("--- что стоит ---");

        for (Entry<String, String> e : found.entrySet()) {
            McFriend.LOGGER.info("{}  {}", e.getKey(), e.getValue());
        }

        if (found.isEmpty()) {
            McFriend.LOGGER.info("пусто, один воздух");
        }

        McFriend.LOGGER.info("--- знаки ---");
        McFriend.LOGGER.info(".  воздух    ~ проходимо, но не воздух    # полный блок");
        McFriend.LOGGER.info("=  верх 0,5..1    _ низкий, до 0,5    ^ висит сверху    T выше своей клетки");
    }

    private static void layers(int cx, int cy, int cz, Read read, Map<String, String> found) {
        McFriend.LOGGER.info("--- то же слоями, вид сверху ---");
        McFriend.LOGGER
            .info("столбцы: x от {} до {} · строки: z от {} до {}", new Object[]{cx - 4, cx + 4, cz - 4, cz + 4});

        for (int y = cy + 5; y >= cy - 2; y--) {
            McFriend.LOGGER.info("слой y={}:", y);

            for (int z = cz - 4; z <= cz + 4; z++) {
                StringBuilder row = new StringBuilder("  ");

                for (int x = cx - 4; x <= cx + 4; x++) {
                    String sign = read.mark(x, y, z, found);
                    row.append(' ').append(sign);
                }

                McFriend.LOGGER.info(row.toString());
            }
        }
    }

    static <P> String overJump(List<P> blocked, DoubleSupplier cost, Function<P, String> name) {
        if (blocked.isEmpty()) {
            return "   коридор чист";
        }

        double price = cost.getAsDouble();
        StringBuilder sb = new StringBuilder();

        for (P cell : blocked) {
            sb.append(sb.length() == 0 ? "" : " · ")
                .append(name.apply(cell));
        }

        return String.format(
            "   коридор: %d помех, убрать %s — %s",
            blocked.size(),
            price >= 1000000.0 ? "НЕЛЬЗЯ (не ломается или не дотянуться)" : String.format("%.1f тиков", price),
            sb
        );
    }
}
