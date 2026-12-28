package net.donila.friend.debug;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meter;
import net.donila.friend.talk.Bubble;
import net.minecraft.server.MinecraftServer;

abstract class FieldMark<W, P, M> {
    static final double AROUND = 40.0;
    private static final AtomicInteger NUMBER = new AtomicInteger();

    abstract Iterable<P> players(MinecraftServer server);
    abstract Iterable<W> worlds(MinecraftServer server);
    abstract Iterable<?> companions(W world);
    abstract List<M> enemies(W world, BoryaEntity borya);
    abstract void player(int number, P player);
    abstract long tick(W world);
    abstract Object dimension(W world);
    abstract String attacker(BoryaEntity borya);
    abstract int slots(BoryaEntity borya);
    abstract String item(BoryaEntity borya, int index);
    abstract List<HomeGuess.Score> survey(W world, BoryaEntity borya);
    abstract void details(int number, W world, BoryaEntity borya);
    abstract String enemy(M mob, BoryaEntity borya);

    public static int next() { return NUMBER.incrementAndGet(); }

    final void collect(MinecraftServer server, int number) {
        for (P player : players(server)) player(number, player);
        int count = 0;
        for (W world : worlds(server)) {
            for (Object companion : companions(world)) {
                borya(number, world, (BoryaEntity)companion);
                count++;
            }
        }
        if (count == 0) lines(number, "Боря: рядом с тобой его нет, мир вокруг него не загружен");
    }

    static String place(double x, double y, double z) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f", x, y, z);
    }

    public static void text(int number, String text) {
        String word = text.trim().replaceAll("\\s*\\R\\s*", " / ");
        lines(number, word.isEmpty() ? "окно закрыто без слов" : "написал: " + word);
    }

    private void borya(int number, W world3, BoryaEntity borya) {
        HomeMemory.Home home = borya.home().home();
        StringBuilder metrics = new StringBuilder();

        for (Meter metric : borya.meters().all()) {
            metrics.append(String.format(Locale.ROOT, " %s %.1f", metric.name(), metric.value()));
        }

        lines(
            number,
            String.format(
                Locale.ROOT,
                "Боря: %s, %s, дело «%s», здоровье %.1f,%s",
                place(borya.getX(), borya.getY(), borya.getZ()),
                dimension(world3),
                borya.tasks().now(),
                borya.getHealth(),
                metrics
            )
        );
        lines(
            number,
            String.format(
                Locale.ROOT,
                "Боря: дом %s, у дома %s, проводы %s, по приказу %s, дорога ходов %d, бил его %s; в мешке: %s",
                home == null ? "нет" : String.format(Locale.ROOT, "%.0f %.0f", home.x(), home.z()),
                borya.byHome(),
                borya.conduct(),
                borya.ordered(),
                borya.getRoute().moves().size(),
                attacker(borya),
                sack(borya)
            )
        );
        lines(number, home(world3, borya));
        long silent = borya.bubble().silent() / 20L;
        StringBuilder remarks = new StringBuilder();

        for (Bubble.Sounded f : borya.bubble().sounded2()) {
            remarks.append(remarks.length() == 0 ? "" : "; ")
                .append(
                    String.format(
                        Locale.ROOT, "«%s» %d с назад%s", f.text(), (tick(world3) - f.whenName()) / 20L, f.place3() == null ? "" : " (" + f.place3() + ")"
                    )
                );
        }

        lines(number, String.format(Locale.ROOT, "Боря: молчит %d с; последние фразы: %s", silent, remarks.length() == 0 ? "нет" : remarks));
        details(number, world3, borya);
        List<M> angry2 = enemies(world3, borya);
        for (M angry : angry2) lines(number, enemy(angry, borya));
        if (angry2.isEmpty()) {
            lines(number, "злых ближе 40 блоков к Боре нет");
        }
    }

    private String home(W world3, BoryaEntity borya) {
        List<HomeGuess.Score> all = survey(world3, borya);
        HomeEvents events = borya.eventHome();
        String was = events.entry() == null ? "событий дома не было" : "последнее событие дома: «" + events.entry().name() + "»";
        if (all.isEmpty()) {
            return "Боря: дом на F9 — построек рядом с тобой нет; " + was;
        }

        HomeGuess.Score o = all.get(0);
        return String.format(
            Locale.ROOT,
            "Боря: дом на F9 — %.0f %%, ступень «%s»; улики: %s; материал: %s; зон %d; %s",
            100.0 * o.chance(),
            o.tier().word2,
            o.word(),
            o.material2(),
            all.size(),
            was
        );
    }

    private String sack(BoryaEntity borya) {
        StringBuilder what = new StringBuilder();
        for (int i = 0; i < slots(borya); i++) {
            String name = item(borya, i);
            if (name != null) what.append(what.length() == 0 ? "" : ", ").append(name);
        }
        return what.length() == 0 ? "пусто" : what.toString();
    }

    static void lines(int number, String what) {
        McFriend.LOGGER.info("ОТМЕТКА {} | {}", number, what);
    }
}
