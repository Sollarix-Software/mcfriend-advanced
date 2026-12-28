package net.donila.friend;

import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.ModItems;
import net.donila.friend.talk.Talk;
import net.minecraft.server.MinecraftServer;

/** Event order and player-specific selection are independent of the loader's event API. */
final class CompanionEvents {
    private CompanionEvents() {}

    static int radius(int requested) {
        return Math.max(8, Math.min(64, requested));
    }

    static BoryaEntity nearest(Iterable<? extends BoryaEntity> companions, Predicate<BoryaEntity> allowed,
                               ToDoubleFunction<BoryaEntity> distance) {
        BoryaEntity result = null;
        double best = Double.MAX_VALUE;
        for (BoryaEntity who : companions) {
            if (!who.isAlive() || !allowed.test(who)) continue;
            double current = distance.applyAsDouble(who);
            if (current < best) {
                best = current;
                result = who;
            }
        }
        return result;
    }

    static boolean yieldBed(Iterable<? extends BoryaEntity> nearby, Predicate<BoryaEntity> allowed,
                            Predicate<BoryaEntity> release) {
        for (BoryaEntity who : nearby) {
            if (allowed.test(who) && release.test(who)) return true;
        }
        return false;
    }

    static void endTick(MinecraftServer server, BiConsumer<String, Runnable> run) {
        run.accept("разговоры", () -> Talk.tick(server));
        run.accept("тест скорости", SpeedTest::tickAll);
        run.accept("тест прыжка", JumpTest::tickAll);
        run.accept("указка", () -> ModItems.Wand.watchTools(server));
        run.accept("замер тиков", TickMeter::end);
    }
}
