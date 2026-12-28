package net.donila.friend.item;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.entity.WalkerEntity;

abstract class RouteGauge<U, P> {
    private final Map<UUID, P> starts = new HashMap<>();
    private final Map<UUID, P> finishes = new HashMap<>();

    abstract void say(U user, String text);
    abstract void start(U user, P from, P to, boolean jump);
    abstract double distance(P from, P to);
    abstract String label(P point);

    final boolean mark(U user, UUID id, P spot) {
        P from = starts.get(id);
        if (from != null && !finishes.containsKey(id)) {
            finishes.put(id, spot);
            say(user, "Финиш: " + label(spot) + ", длина " + String.format("%.0f", distance(from, spot)) + " бл. Шифт — поехали");
        } else {
            starts.put(id, spot);
            finishes.remove(id);
            say(user, from == null ? "Старт: " + label(spot) + ". Теперь ткни в конец" : "Начинаю заново. Старт: " + label(spot));
        }
        return true;
    }

    final boolean jump(U user, UUID id, boolean trace) {
        if (!trace) return begin(user, id, true);
        WalkerEntity.tracing = !WalkerEntity.tracing;
        say(user, WalkerEntity.tracing ? "След включён — теперь каждый тик пишется в лог" : "След выключен");
        return true;
    }

    final boolean begin(U user, UUID id, boolean jump) {
        if (jump ? JumpTest.running() : SpeedTest.running()) {
            if (jump) JumpTest.stop();
            else SpeedTest.stop();
            say(user, jump ? "Прежний замер прыжка оборван" : "Прежний замер оборван");
            return true;
        }
        P from = starts.get(id);
        P to = finishes.get(id);
        if (from == null || to == null) {
            say(user, jump ? "Нужны обе точки: начало разбега и черта, с которой прыгать"
                : "Нужны обе точки: ткни в начало, потом в конец");
            return false;
        }
        start(user, from, to, jump);
        return true;
    }
}
