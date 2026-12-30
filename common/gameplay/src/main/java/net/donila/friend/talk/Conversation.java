package net.donila.friend.talk;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.donila.friend.platform.Platform;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;

/** State machine for a dialogue with one player. Game adapters only supply the clock, items and chat components. */
final class Conversation<L extends Conversation.Exchange> {
    interface Factory<L> {
        L create(long id, UUID player, UUID speaker, List<String> answers, boolean wantsGift, long until);
    }

    static class Exchange {
        final long id;
        final UUID player;
        final UUID asked;
        final List<String> answers;
        final boolean wantsGift;
        long until;
        String answer;
        Consumer<String> then;

        Exchange(long id, UUID player, UUID asked, List<String> answers, boolean wantsGift, long until) {
            this.id = id;
            this.player = player;
            this.asked = asked;
            this.answers = answers;
            this.wantsGift = wantsGift;
            this.until = until;
        }

        public String answer() { return answer; }
    }

    private final Map<Long, L> open = new HashMap<>();
    private final Factory<L> factory;
    private long nextId = 1L;

    Conversation(Factory<L> factory) {
        this.factory = factory;
    }

    static BoryaEntity nearestVisible(Iterable<BoryaEntity> companions,
            java.util.function.ToDoubleFunction<BoryaEntity> distance,
            java.util.function.Predicate<BoryaEntity> visible) {
        BoryaEntity nearest = null;
        double best = 10.0;
        for (BoryaEntity who : companions) {
            double away = distance.applyAsDouble(who);
            if (who.isAlive() && away <= best && visible.test(who)) {
                nearest = who;
                best = away;
            }
        }
        return nearest;
    }

    L prepare(UUID player, UUID speaker, List<String> answers, boolean wait, int seconds, long tick) {
        List<String> choices = new ArrayList<>();
        boolean wantsGift = false;
        for (String answer : answers) {
            if (Talk.SILENT.equals(answer)) continue;
            if (Talk.GAVE_THING.equals(answer)) wantsGift = true;
            else choices.add(answer);
        }
        long until = wait ? tick + 20L * Math.max(1, Math.min(Talk.LONGEST_WAIT, seconds)) : Long.MAX_VALUE;
        return factory.create(nextId++, player, speaker, choices, wait && wantsGift, until);
    }

    L begin(BoryaEntity who, UUID player, UUID speaker, boolean allowed, long tick, long worldTime,
            String name, String task, List<String> answers, boolean wait, int seconds, boolean llm,
            Object whose, Consumer<String> notice, Consumer<L> display) {
        L line = prepare(player, speaker, answers, wait, seconds, tick);
        if (!allowed) {
            line.answer = "";
            return line;
        }
        prompt(who, player, worldTime, name, task, line.answers, wait, line.wantsGift, line.id);
        if (llm) notice.accept(Language.translate(PlayerLanguage.code(player), "[ЛЛМ ещё не подключена — говорю по-тестовому]"));
        who.bubble().say2(task, "спокойно", whose);
        if (wait) {
            display.accept(line);
            track(line);
        } else {
            line.answer = "";
        }
        return line;
    }

    void track(L line) { open.put(line.id, line); }

    interface Button {
        void add(String label, String hint, String command, boolean silent);
    }

    static void buttons(Exchange line, String language, Button sink) {
        for (int i = 0; i <= line.answers.size(); i++) {
            boolean silent = i == line.answers.size();
            int index = silent ? Talk.SILENCE : i;
            String answer = silent ? "промолчать" : line.answers.get(i);
            String help = silent ? "ответить молчанием" : "ответить так";
            sink.add("[" + Language.translate(language, answer) + "]", Language.translate(language, help),
                "/" + Talk.COMMAND + " answer " + line.id + " " + index, silent);
        }
    }

    Talk.Reply answer(long id, int index, UUID from) {
        L line = open.get(id);
        if (line == null) return new Talk.Reply(false, "этот разговор уже кончился");
        if (!line.player.equals(from)) return new Talk.Reply(false, "спрашивали не тебя");
        if (index != Talk.SILENCE && (index < 0 || index >= line.answers.size())) {
            return new Talk.Reply(false, "такого ответа нет");
        }
        String chosen = index == Talk.SILENCE ? Talk.SILENT : line.answers.get(index);
        finish(line, chosen);
        return new Talk.Reply(true, chosen);
    }

    void gift(UUID speaker, UUID from, Consumer<L> give) {
        for (L line : open.values()) {
            if (line.wantsGift && line.player.equals(from) && line.asked.equals(speaker)) {
                give.accept(line);
                finish(line, Talk.GAVE_THING);
                return;
            }
        }
    }

    void cancel(L line) {
        if (line != null) open.remove(line.id);
    }

    void hold(L line) {
        if (line != null && line.answer == null && line.until != Long.MAX_VALUE) line.until++;
    }

    void cancelFor(UUID player) {
        open.values().removeIf(line -> {
            if (player != null && !player.equals(line.player)) return false;
            line.answer = Talk.SILENT;
            return true;
        });
    }

    void tick(long now) {
        // A callback may open another prompt or cancel a pending one.
        List<L> expired = null;
        for (L line : open.values()) {
            if (now <= line.until) continue;
            if (expired == null) expired = new ArrayList<>();
            expired.add(line);
        }
        if (expired == null) return;
        for (L line : expired) {
            if (now > line.until && open.containsKey(line.id)) finish(line, Talk.SILENT);
        }
    }

    private void finish(L line, String answer) {
        open.remove(line.id);
        line.answer = answer;
        McFriend.LOGGER.info("Разговор {}: кончился ответом «{}»", line.id, answer);
        if (line.then != null) line.then.accept(answer);
    }

    private static void prompt(BoryaEntity who, UUID player, long now, String name, String task, List<String> answers, boolean wait, boolean gift, long id) {
        StringBuilder text = new StringBuilder();
        text.append("# разговор «")
            .append(name)
            .append("», ")
            .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
            .append("\n\n");
        text.append("=== задача ===\n").append(task).append("\n\n");
        text.append("=== кто говорит ===\n").append(who.getName().getString()).append('\n');

        for (Meter meter : who.meters().all()) {
            if (net.donila.friend.meter.Meters.RELATIONS.equals(meter.name())) meter = who.relations().trust(player);
            text.append(String.format("%s %.1f из %.0f%n", meter.name(), meter.value(), meter.max()));
        }

        text.append("\n=== чем может кончиться ===\n");
        if (!wait) {
            text.append("(ответа не ждём — просто сказать)\n");
        } else {
            for (String answer : answers) {
                text.append("- ").append(answer).append('\n');
            }

            if (gift) {
                text.append("- ").append("дал вещь").append("   (не ответил словами, а дал вещь в руки или бросил под ноги)\n");
            }

            text.append("- ").append("молчит").append("   (не ответил вовремя)\n");
        }

        List<Diary.Entry> recent = who.diary().all(now);
        text.append("\n=== недавнее из журнала ===\n");
        if (recent.isEmpty()) {
            text.append("(пусто)\n");
        }

        for (int i = 0; i < recent.size() && i < 10; i++) {
            Diary.Entry entry = recent.get(i);
            String situation = String.join("; ", Stream.of(entry.place(), entry.daytime()).filter(s -> !s.isEmpty()).collect(java.util.stream.Collectors.toList()));
            text.append(
                String.format(
                    "%d мин назад%s: %s%s %s%s%s%n",
                    (now - entry.when()) / 1200L,
                    situation.isEmpty() ? "" : " (" + situation + ")",
                    entry.what(),
                    entry.whom().isEmpty() ? "" : " (" + entry.whom() + ")",
                    entry.detail(),
                    entry.count() > 1 ? " ×" + entry.count() : "",
                    entry.why().isEmpty() ? "" : " — " + entry.why()
                )
            );
        }

        try {
            Path folder = Platform.get().gameDir().resolve("mcfriend").resolve("разговор");
            Files.createDirectories(folder);
            String file = name.replaceAll("[\\\\/:*?\"<>|]", "_").trim() + ".txt";
            Files.write(folder.resolve(file), text.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException fault) {
            McFriend.LOGGER.warn("Разговор {}: промт не записался — {}", id, fault.toString());
        }
    }
}
