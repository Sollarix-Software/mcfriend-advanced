package net.donila.friend.debug;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

abstract class ChiselTrial {
    private static boolean measuring;
    private static final Map<String, Long> STARTED = new HashMap<>();

    public static boolean measuring() { return measuring; }

    static boolean toggle(Consumer<String> message) {
        measuring = !measuring;
        STARTED.clear();
        message.accept(measuring ? "зубило: замер включён — бей блоки чем угодно" : "зубило: замер выключен");
        return measuring;
    }

    static void start(UUID player, long position, long tick) {
        STARTED.put(player + "@" + position, tick);
    }

    static long elapsed(UUID player, long position, long tick) {
        Long began = STARTED.remove(player + "@" + position);
        return began == null ? -1L : tick - began;
    }

    static <I, S> void report(Consumer<String> tell, long actual, String block, String held, double hardness,
                              double speed, double bonus, boolean needs, boolean suitable, double predicted,
                              I[] samples, Function<I, S> stackOf, Function<S, String> name, ToDoubleFunction<S> ticks) {
        tell.accept(String.format("=== %s · %s ===", block, held == null ? "рукой" : held));
        boolean fits = !needs || held != null && suitable;
        tell.accept(
            String.format(
                "прочность %.2f | скорость предмета %.1f%s | требует инструмент: %s | годится: %s",
                hardness,
                speed,
                bonus > 0.0 ? String.format(" + %.0f за чары", bonus) : "",
                needs ? "да" : "нет",
                fits ? "да" : "НЕТ, делитель штрафной"
            )
        );
        if (predicted >= 1000000.0) {
            tell.accept("ПРЕДСКАЗАНО: сломать нельзя");
        } else if (actual < 0L) {
            tell.accept(String.format("ПРЕДСКАЗАНО %.2f тиков | начало удара не поймано", predicted));
        } else {
            double off = actual - predicted;
            tell.accept(
                String.format(
                    "ПРЕДСКАЗАНО %.2f | вышло %d | расхождение %+.2f (%s)",
                    predicted,
                    actual,
                    off,
                    predicted < 0.01 ? "мгновенный" : String.format("%+.0f%%", off / predicted * 100.0)
                )
            );
        }

        tell.accept("--- чем ломать этот блок ---");
        for (I item : samples) {
            S stack = stackOf.apply(item);
            double t = ticks.applyAsDouble(stack);
            tell.accept(String.format("%-20s %s", item == null ? "рукой" : name.apply(stack),
                t >= 1000000.0 ? "нельзя" : String.format("%7.2f тика = %.2f сек", t, t / 20.0)));
        }
    }
}
