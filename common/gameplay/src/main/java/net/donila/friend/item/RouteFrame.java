package net.donila.friend.item;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Cut;

abstract class RouteFrame<U, P> {
    private final Map<UUID, P[]> boxes = new HashMap<>();

    abstract void show(U player, P[] box);
    abstract void say(U player, String text);
    abstract P[] empty();
    abstract P[] route(U player);
    abstract Cut.Done write(U player, P[] box, P[] pair, String name) throws IOException;
    abstract String label(P point);
    abstract int x(P point);
    abstract int y(P point);
    abstract int z(P point);
    abstract long cells(P a, P b);

    final void mark(U server, UUID id, boolean clear, P at) {
        if (clear) {
            boxes.remove(id);
            show(server, null);
            say(server, "выделение сброшено");
            return;
        }
        P[] box = boxes.computeIfAbsent(id, key -> empty());
        if (box[0] == null || box[1] != null) {
            box[0] = at;
            box[1] = null;
            say(server, "угол A: " + label(at));
        } else {
            box[1] = at;
            say(server, String.format("угол B: %s · коробка %s", label(at), size(box[0], box[1])));
        }
        show(server, box);
    }

    final void save(U player, UUID id) {
        P[] box = boxes.get(id);
        if (box == null || box[0] == null || box[1] == null) {
            say(player, "сперва обведи область: два тычка по блокам");
            return;
        }
        P[] pair = route(player);
        if (pair == null) {
            say(player, "сперва проложи маршрут Указкой: шифт-тычок начало, шифт-тычок конец");
            return;
        }
        long cells = cells(box[0], box[1]);
        if (cells > 2000000L) {
            say(player, String.format("коробка великовата: %d клеток, больше %d нельзя", cells, 2000000L));
            return;
        }
        if (!inside(box, pair[0]) || !inside(box, pair[1])) {
            say(player, "начало или цель вне рамки — расширь её");
            return;
        }
        String name = "срез-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd-HH-mm-ss"));
        try {
            Cut.Done done = write(player, box, pair, name);
            say(player, String.format("записано: %s · %d блоков из %d клеток", done.name(), done.blocks(), done.cells()));
            McFriend.LOGGER.info("Рамка: записан срез {} — {} блоков, коробка {} клеток, начало {}, цель {}", new Object[]{done.name(), done.blocks(), done.cells(), label(pair[0]), label(pair[1])});
        }
        catch (IOException problem) {
            say(player, "не записалось: " + problem.getMessage());
            McFriend.LOGGER.warn("Рамка: не записалось", (Throwable)problem);
        }
    }

    private boolean inside(P[] box, P at) {
        return x(at) >= Math.min(x(box[0]), x(box[1]))
            && x(at) <= Math.max(x(box[0]), x(box[1]))
            && y(at) >= Math.min(y(box[0]), y(box[1]))
            && y(at) <= Math.max(y(box[0]), y(box[1]))
            && z(at) >= Math.min(z(box[0]), z(box[1]))
            && z(at) <= Math.max(z(box[0]), z(box[1]));
    }

    private String size(P a, P b) {
        return String.format(
            "%d×%d×%d = %d клеток", Math.abs(x(a) - x(b)) + 1, Math.abs(y(a) - y(b)) + 1, Math.abs(z(a) - z(b)) + 1, cells(a, b)
        );
    }

}
