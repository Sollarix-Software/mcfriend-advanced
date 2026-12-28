package net.donila.friend.item;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;

abstract class RouteMarkers<U, P> {
    private final Map<UUID, List<P>> pointsByPlayer = new HashMap<>();

    abstract String label(P point);
    abstract void say(U player, String text);
    abstract void draw(U player, List<P> points);
    abstract Route find(U player, P from, P to, Moves.Body body);

    final boolean add(U player, P spot, UUID id) {
        List<P> points = pointsByPlayer.computeIfAbsent(id, key -> new ArrayList<>());
        if (points.size() >= 16) {
            say(player, "Точек уже 16. Заверши шифтом");
            return false;
        } else {
            points.add(spot);
            draw(player, points);
            say(player, "Точка " + points.size() + ": " + label(spot) + " (шифт — закончить)");
            return true;
        }
    }

    final boolean finish(U player, UUID id) {
        List<P> points = pointsByPlayer.remove(id);
        if (points != null && !points.isEmpty()) {
            if (points.size() < 2) {
                say(player, "Нужно хотя бы две точки");
                draw(player, java.util.Collections.emptyList());
                return false;
            } else {
                report(player, points);
                say(player, "Разметка из " + points.size() + " точек — разбор в логе");
                return true;
            }
        } else {
            say(player, "Разметка пуста");
            return false;
        }
    }

    private void report(U player, List<P> points) {
        Moves.Body body = WalkerEntity.defaultBody().jumping();
        McFriend.LOGGER.info("=== РАЗМЕТКА ЧЕЛОВЕКА: {} точек ===", points.size());

        for (int i = 0; i < points.size(); i++) {
            McFriend.LOGGER.info("точка {}: {}", i + 1, label(points.get(i)));
        }

        McFriend.LOGGER.info("--- проверка по отрезкам ---");
        int passed = 0;
        double total = 0.0;

        for (int i = 0; i + 1 < points.size(); i++) {
            P from = points.get(i);
            P to = points.get(i + 1);
            Route leg = find(player, from, to, body);
            if (leg.reached()) {
                passed++;
                total += leg.cost();
            }

            McFriend.LOGGER
                .info(
                    "отрезок {} ({} -> {}): {} | {} ходов, цена {}, клеток {}",
                    new Object[]{i + 1, label(from), label(to), leg.why(), leg.size(), String.format("%.1f", leg.cost()), leg.visited()}
                );
        }

        int legs = points.size() - 1;
        McFriend.LOGGER.info("ИТОГ РАЗМЕТКИ: прошло {} отрезков из {}, суммарная цена {} тиков", new Object[]{passed, legs, String.format("%.1f", total)});
        if (passed == legs) {
            McFriend.LOGGER.info("ВЫВОД: по частям дорога есть вся. Значит целиком её не находит сам ПОИСК, а не мир.");
        } else {
            McFriend.LOGGER.info("ВЫВОД: {} отрезков не проходятся и по отдельности. Значит дело в каталоге ходов, а не в поиске.", legs - passed);
        }
    }

}
