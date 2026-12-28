package net.donila.friend.item;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Surface;
import net.donila.friend.McFriend;

final class WalkerControls {
    private static boolean writing;

    private WalkerControls() {}

    static WalkerEntity nearest(List<WalkerEntity> walkers, ToDoubleFunction<WalkerEntity> distance) {
        return walkers.stream().min(Comparator.comparingDouble(distance)).orElse(null);
    }

    static boolean mode(List<WalkerEntity> walkers, ToDoubleFunction<WalkerEntity> distance, Consumer<String> say) {
        WalkerEntity walker = nearest(walkers, distance);
        say.accept(walker == null ? "[ходок] Ходока рядом нет" : "[ходок] Поиск: " + walker.flipMode().label());
        return walker != null;
    }

    static boolean dispatch(List<WalkerEntity> walkers, ToDoubleFunction<WalkerEntity> distance,
            Consumer<WalkerEntity> order, String destination, Consumer<String> say) {
        WalkerEntity walker = nearest(walkers, distance);
        if (walker == null) {
            say.accept("Ходока рядом нет");
            return false;
        }
        order.accept(walker);
        say.accept("Думаю, как дойти до " + destination);
        return true;
    }

    static boolean call(List<WalkerEntity> walkers, ToDoubleFunction<WalkerEntity> distance, boolean summon,
                        BiConsumer<WalkerEntity, Integer> bring, BiConsumer<WalkerEntity, Integer> go,
                        Consumer<String> say) {
        WalkerEntity walker = nearest(walkers, distance);
        if (walker == null) {
            say.accept("Ходока поблизости нет — может, кусок мира не загружен");
            return false;
        }
        int away = (int)Math.round(Math.sqrt(distance.applyAsDouble(walker)));
        (summon ? bring : go).accept(walker, away);
        return true;
    }

    interface Guide<P> {
        void go(WalkerEntity walker, P where, Surface.Exit exit);
    }

    static <P> boolean exit(WalkerEntity walker, Function<WalkerEntity, P> position, Predicate<P> outside,
            Function<P, Surface.Exit> near, Function<P, CompletionStage<Surface.Exit>> far,
            Executor server, BooleanSupplier gone, Guide<P> guide, Consumer<String> say) {
        if (walker == null) {
            say.accept("Ходока рядом нет");
            return false;
        }
        P where = position.apply(walker);
        if (outside.test(where)) {
            say.accept("Он и так под открытым небом");
            return false;
        }
        Surface.Exit exit = near.apply(where);
        if (exit != null) {
            guide.go(walker, where, exit);
        } else {
            say.accept("Рядом выхода нет — ищу сушу по карте мира…");
            far.apply(where).thenAcceptAsync(found -> {
                if (!walker.isAlive() || gone.getAsBoolean()) return;
                if (found == null) say.accept("Выхода наверх не нашёл даже по карте мира — вокруг вода");
                else guide.go(walker, where, found);
            }, server);
        }
        return true;
    }

    static void chisel(boolean shift, Runnable dump, Runnable toggle) {
        if (shift) dump.run();
        else toggle.run();
    }

    static boolean toggle(Consumer<String> say) {
        writing = !writing;
        String line = writing ? "самописец: пишу каждый тик — иди и прыгай" : "самописец: остановлен, итог в логе";
        McFriend.LOGGER.info(line);
        say.accept(line);
        return writing;
    }
}
