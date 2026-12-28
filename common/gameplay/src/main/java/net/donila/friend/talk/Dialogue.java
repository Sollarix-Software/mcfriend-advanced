package net.donila.friend.talk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Structures;
import net.donila.friend.task.Enemies;

/** Dialogue eligibility, per-topic memory and timing of translated speech. */
abstract class Dialogue<E> {
    abstract boolean addressPlayer(E entity);
    abstract boolean another(E entity);
    abstract boolean sheep(E entity, boolean sheared);
    abstract boolean tame(E entity);
    abstract boolean sitting(E entity);
    abstract boolean traderNearby(E entity);
    abstract boolean flying(E entity);
    abstract boolean hanging(E entity);
    abstract boolean snow(E entity);
    abstract boolean highSun(E entity);
    abstract boolean fullMoon(E entity);

    static final Set<String> HABITS = Set.of(
        "пятится", "не моргает", "тебе", "храбрится", "прячется", "под кровать", "смотрит на вещи", "вена", "на рельсы"
    );
    static Set<String> situation() {
        Set<String> all = new LinkedHashSet<>(
            List.of(
                "близко",
                "рядом",
                "видел",
                "у реки",
                "есть кровать",
                "нет кровати",
                "есть укрытие",
                "под крышей",
                "не под крышей",
                "нарочно",
                "случайно",
                "сухой",
                "ты под дождём",
                "не дома",
                "есть печка",
                "печка горит",
                "под деревом",
                "не под деревом",
                "мокрый",
                "энергия 0-3",
                "энергия 3-5",
                "энергия 5-7",
                "энергия 7-9",
                "энергия 9-10",
                "бодрый",
                "уставший",
                "без сил",
                "лёг с тобой",
                "в обмороке",
                "дом далеко",
                "своя",
                "твоя",
                "ничья",
                "колесом",
                "сам",
                "кровати нет"
            )
        );
        all.addAll(Enemies.GROUP);
        all.addAll(Enemies.LANDMARK);
        all.addAll(List.of("ясно", "у дома", "на меня"));
        all.addAll(List.of("один злой", "много злых"));
        all.addAll(
            List.of(
                "неуверенный",
                "нейтральный",
                "уверенный",
                "кулаки",
                "много",
                "разные",
                "ранен",
                "ещё",
                "вместе",
                "меч",
                "броня",
                "лук",
                "стрелы",
                "щит",
                "умеет алмазный",
                "деревянный",
                "каменный",
                "железный",
                "золотой",
                "алмазный",
                "незеритовый",
                "кожаная",
                "кольчужная",
                "железная",
                "золотая",
                "алмазная",
                "незеритовая",
                "в воде",
                "на суше",
                "в деревне"
            )
        );
        all.addAll(List.of("деревянная", "каменная"));
        all.add("ты пришёл");
        all.add("под");
        all.addAll(List.of("первый такой", "раз 1", "раз 2", "раз 3"));
        all.addAll(List.of("охота", "выше", "ниже", "за преградой", "сырое", "ел сам"));
        all.addAll(
            List.of(
                "уголь",
                "железо",
                "золото",
                "красная пыль",
                "лазурит",
                "алмаз",
                "изумруд",
                "в темноте",
                "кто-то",
                "за стеной",
                "лава сверху",
                "лава звук",
                "гравий",
                "вода сверху",
                "пышная",
                "карстовая",
                "летучая мышь",
                "спрут",
                "аксолотль",
                "общее",
                "снова",
                "засвечусь"
            )
        );
        all.add("туда");
        all.addAll(List.of("зачарованное яблоко", "незерит", "тотем", "элитры", "свой в деревне"));
        all.addAll(List.of("дом", "первый взгляд", "зазвенел"));
        all.addAll(List.of("роща есть", "рощи нет"));
        all.add("железа нет");
        // Ad Astra: климат планеты (AdAstraConditions передаёт метку в exists и need).
        all.addAll(List.of("холод", "жара", "легко"));
        all.addAll(Structures.mark2());
        // Shared dialogue must also parse in versions without trail ruins.
        all.add("руины троп");

        for (HomeGuess.Tier with : HomeGuess.Tier.values()) {
            all.add(with.word2);
        }

        for (HomeEvents.Manner toward : HomeEvents.Manner.values()) {
            all.add(toward.word2);
        }

        return Collections.unmodifiableSet(all);
    }


    final <K> Lines.SpokenLine choose(List<Lines.SpokenLine> lines, K kind, E who, Encounters<K> memory, K trader,
                                     IntUnaryOperator random, Set<String> situations, Set<String> exists, Set<String> need) {
        List<Lines.SpokenLine> may = new ArrayList<>();

        for (Lines.SpokenLine r2 : lines) {
            if (r2.condition().containsAll(need) && matches(r2, kind, who, memory, trader, situations, exists)) {
                may.add(r2);
            }
        }

        if (may.isEmpty()) {
            return null;
        }

        if (who != null
            && may.stream().anyMatch(resultValue -> resultValue.condition().contains("тебе"))
            && !addressPlayer(who)) {
            List<Lines.SpokenLine> withoutYouDat = new ArrayList<>();

            for (Lines.SpokenLine r2 : may) {
                if (!r2.condition().contains("тебе")) {
                    withoutYouDat.add(r2);
                }
            }

            if (!withoutYouDat.isEmpty()) {
                may = withoutYouDat;
            }
        }

        List<Lines.SpokenLine> firstTime = new ArrayList<>();
        boolean firstMet = memory.met2(kind) == 0;

        for (Lines.SpokenLine r2 : may) {
            if (r2.condition().contains("впервые") || firstMet && r2.condition().contains("первой")) {
                firstTime.add(r2);
            }
        }

        if (!firstTime.isEmpty()) {
            may = firstTime;
        }

        Set<String> was = memory.deck(kind);
        List<Lines.SpokenLine> fresh = new ArrayList<>();

        for (Lines.SpokenLine r2 : may) {
            if (!was.contains(r2.text())) {
                fresh.add(r2);
            }
        }

        if (fresh.isEmpty()) {
            was.clear();
            String pastTense = memory.pastTense(kind);

            for (Lines.SpokenLine r2 : may) {
                if (!r2.text().equals(pastTense)) {
                    fresh.add(r2);
                }
            }

            if (fresh.isEmpty()) {
                fresh.addAll(may);
            }
        }

        Lines.SpokenLine chosen = fresh.get(random.applyAsInt(fresh.size()));
        String taken = chosen.text();
        was.add(taken);
        memory.pastTense(kind, taken);
        if (chosen.condition().contains("один раз")) {
            memory.willSayTimeN(kind, taken);
        }

        return chosen;
    }

    private <K> boolean matches(Lines.SpokenLine line, K kind, E who, Encounters<K> memory, K trader,
                                Set<String> situations, Set<String> exists) {
        for (String condition : line.condition()) {
            if (!matches(condition, line.text(), kind, who, memory, trader, situations, exists)) return false;
        }
        return true;
    }

    private <K> boolean matches(String condition, String text, K kind, E who, Encounters<K> memory, K trader,
                                Set<String> situations, Set<String> exists) {
        switch (condition) {
            case "нет других": return !another(who);
            case "впервые": return memory.met2(kind) == 0;
            case "уже видел": return memory.met2(kind) > 0;
            case "один раз": return !memory.willSayTimeN2(kind, text);
            case "есть шерсть": return sheep(who, false);
            case "стриженая": return sheep(who, true);
            case "ручной": return tame(who);
            case "дикий": return !tame(who);
            case "сидит": return sitting(who);
            case "не сидит": return !sitting(who);
            case "с торговцем": return traderNearby(who);
            case "без торговца": return !traderNearby(who);
            case "встречал торговца": return memory.met2(trader) > 0;
            case "не встречал торговца": return memory.met2(trader) == 0;
            case "первой": return true;
            case "летает": return flying(who);
            case "висит": return hanging(who);
            case "в снегу": return snow(who);
            case "не в снегу": return !snow(who);
            case "высоко": return highSun(who);
            case "полнолуние": return fullMoon(who);
            default: return HABITS.contains(condition) || situations.contains(condition) && exists.contains(condition);
        }
    }

    static Lines.Phrase phrase(Lines.SpokenLine chosen, int gazeBeast, String voiceBeast, String voiceWithBegan, boolean vein) {
        List<Lines.Piece> piece2 = new ArrayList<>();
        Map<String, List<String>> translated = new LinkedHashMap<>();
        for (Entry<String, Lines.SpokenLine> translation : chosen.translations().entrySet()) {
            translated.put(translation.getKey(), englishText(chosen, translation.getValue()));
        }

        for (Lines.Part ch : chosen.parts()) {
            String voicePiece = ch.voice() != null ? ch.voice() : (piece2.isEmpty() && voiceWithBegan != null ? voiceWithBegan : voiceBeast);
            piece2.add(
                new Lines.Piece(
                    ch.text(), ch.gaze() != null ? ch.gaze() : gazeBeast, voicePiece, ch.pause(), ch.blink2(), chunkTranslations(translated, piece2.size())
                )
            );
        }

        Set<String> habits = new HashSet<>(chosen.condition());
        habits.retainAll(HABITS);
        if (vein) {
            habits.add("вена");
        }

        return new Lines.Phrase(List.copyOf(piece2), gazeBeast, voiceBeast, Set.copyOf(habits));
    }

    /** Тексты одного куска на всех языках, где у реплики есть перевод. */
    private static Map<String, String> chunkTranslations(Map<String, List<String>> translated, int index) {
        Map<String, String> chunk = new LinkedHashMap<>();
        for (Entry<String, List<String>> translation : translated.entrySet()) {
            chunk.put(translation.getKey(), translation.getValue().get(index));
        }

        return chunk;
    }

    /**
     * Текст перевода для каждого куска русской реплики.
     *
     * <p>Время, лицо и голос ведут русские куски, а перевод лишь подменяет текст. Предложений
     * в переводе обычно столько же, сколько по-русски. Если больше, лишние идут в последний кусок,
     * если меньше, у хвоста русской реплики текста перевода нет и он остаётся пустым.
     */
    private static List<String> englishText(Lines.SpokenLine russian, Lines.SpokenLine translation) {
        List<String> english = new ArrayList<>();

        for (Lines.Part ch : translation.parts()) {
            if (!ch.text().isEmpty()) {
                english.add(ch.text());
            }
        }

        List<String> cameOut = new ArrayList<>();
        int slot = 0;
        int slots = (int)russian.parts().stream().filter(ch -> !ch.text().isEmpty()).count();

        for (Lines.Part ch : russian.parts()) {
            if (ch.text().isEmpty()) {
                cameOut.add("");
            } else {
                String text = "";
                if (slot < english.size()) {
                    text = slot == slots - 1 ? String.join(" ", english.subList(slot, english.size())) : english.get(slot);
                }

                cameOut.add(text);
                slot++;
            }
        }

        return cameOut;
    }

    static Set<String> text(List<Lines.SpokenLine> lines, String condition) {
        Set<String> all = new HashSet<>();
        for (Lines.SpokenLine line : lines) {
            if (line.condition().contains(condition)) all.add(line.text());
        }
        return all;
    }

    static String pick(String russian, Map<String, String> translations, String locale) {
        String lang = Language.lang(locale);
        if (Language.SOURCE.equals(lang) || translations == null) {
            return russian;
        }
        String found = translations.get(lang);
        if (found == null) {
            found = translations.get(Language.FALLBACK);
        }
        return found == null ? russian : found;
    }
}
