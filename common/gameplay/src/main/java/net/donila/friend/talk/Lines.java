package net.donila.friend.talk;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import net.donila.friend.McFriend;
import net.donila.friend.face.Trick;

/** Shared parser, translations and playback data. The registry uses native game identifiers. */
public final class Lines extends LineWorld {
    private Lines() {}

    static Integer parseGaze(String word2) {
        Integer builtIn = GAZE2.get(word2);
        return builtIn != null ? builtIn : Trick.own(word2);
    }

    static List<String> readIt(String name) {
        return readItFrom(FOLDER, name);
    }

    /** Переводы файла реплик: язык → строки файла {@code lines_<код>/<имя>.md}. Нет файла — языка нет в карте. */
    static Map<String, List<String>> readTranslations(String name) {
        Map<String, List<String>> found = new LinkedHashMap<>();
        for (String lang : Language.LANGUAGES) {
            List<String> read = readItFrom(String.format(Locale.ROOT, TRANSLATED_FOLDER, lang), name);
            if (read != null) {
                found.put(lang, read);
            }
        }

        return found;
    }

    static List<String> readItFrom(String folder, String name) {
        String file = folder + name + ".md";

        try (InputStream in = Lines.class.getClassLoader().getResourceAsStream(file)) {
            return in == null ? null : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().collect(java.util.stream.Collectors.toList());
        } catch (Exception trouble) {
            McFriend.LOGGER.warn("Реплики: {} не прочитался — {}", file, trouble.toString());
            return null;
        }
    }

    static String group(List<String> lines2) {
        for (String lines : lines2) {
            Matcher m = GROUP_LINES.matcher(lines.trim().toLowerCase(Locale.ROOT));
            if (m.matches()) {
                return m.group(1);
            }
        }

        return null;
    }

    static List<String> number2(List<String> lines2) {
        List<String> number2 = new ArrayList<>();

        for (String raw2 : lines2) {
            Matcher number = WITH_NUMBER.matcher(raw2.trim());
            if (number.matches()) {
                number2.add(number.group(1).trim());
            }
        }

        return number2;
    }

    /** Русская реплика с переводами той же строки (по номеру) из каждого языка, где строка есть. */
    static Lines.SpokenLine withTranslations(Lines.SpokenLine russian, Map<String, List<String>> numbered, int number) {
        Map<String, Lines.SpokenLine> found = new LinkedHashMap<>();
        for (Entry<String, List<String>> translation : numbered.entrySet()) {
            if (number < translation.getValue().size()) {
                Lines.SpokenLine translated = line(translation.getValue().get(number));
                if (translated != null && !translated.text().isEmpty()) {
                    found.put(translation.getKey(), translated);
                }
            }
        }

        return found.isEmpty() ? russian : new Lines.SpokenLine(russian.text(), russian.condition(), russian.parts(), found);
    }

    static Lines.SpokenLine line(String lines) {
        List<String> condition = new ArrayList<>();
        List<Lines.Part> parts = new ArrayList<>();
        Integer gaze = null;
        String voice = null;
        int pause = 0;
        boolean blink2 = false;
        Integer gazeWhole = null;
        String voiceWhole = null;
        String body = lines.trim();
        List<String> tail = new ArrayList<>();

        for (Matcher end = TAIL.matcher(body); end.find(); end = TAIL.matcher(body)) {
            tail.add(0, end.group(1));
            body = body.substring(0, end.start()).trim();
        }

        boolean purrInEnd = false;

        for (String raw2 : tail) {
            if ("мурчит".equals(raw2.trim().toLowerCase(Locale.ROOT))) {
                purrInEnd = true;
            } else {
                Lines.What what = takesApart(raw2, lines);
                if (what == null) {
                    return null;
                }

                gazeWhole = what.gaze() != null ? what.gaze() : gazeWhole;
                voiceWhole = what.voice() != null ? what.voice() : voiceWhole;
                if (what.condition() != null) {
                    condition.add(what.condition());
                }
            }
        }

        for (String raw : Bubble.slice(body)) {
            Matcher m = MARK.matcher(raw);

            while (m.find()) {
                Matcher howPause = PAUSE.matcher(m.group(1).trim().toLowerCase(Locale.ROOT));
                if (howPause.matches()) {
                    pause = Math.round(Float.parseFloat(howPause.group(1).replace(',', '.')) * 20.0F);
                } else if ("моргнуть".equals(m.group(1).trim().toLowerCase(Locale.ROOT))) {
                    blink2 = true;
                } else if ("мурчит".equals(m.group(1).trim().toLowerCase(Locale.ROOT))) {
                    parts.add(new Lines.Part("", gaze, "мурчит", pause, blink2));
                    pause = 0;
                    blink2 = false;
                } else {
                    Lines.What what = takesApart(m.group(1), lines);
                    if (what == null) {
                        return null;
                    }

                    gaze = what.gaze() != null ? what.gaze() : gaze;
                    voice = what.voice() != null ? what.voice() : voice;
                    if (what.condition() != null) {
                        condition.add(what.condition());
                    }
                }
            }

            String text = MARK.matcher(raw).replaceAll("").trim();
            if (!text.isEmpty()) {
                parts.add(new Lines.Part(text, gaze, voice, pause, blink2));
                pause = 0;
                blink2 = false;
            }
        }

        if (purrInEnd) {
            parts.add(new Lines.Part("", gaze, "мурчит", pause, blink2));
        }

        if (gazeWhole != null || voiceWhole != null) {
            for (int i = 0; i < parts.size(); i++) {
                Lines.Part ch = parts.get(i);
                parts.set(
                    i,
                    new Lines.Part(ch.text(), ch.gaze() != null ? ch.gaze() : gazeWhole, ch.voice() != null ? ch.voice() : voiceWhole, ch.pause(), ch.blink2())
                );
            }
        }

        StringBuilder text = new StringBuilder();

        for (Lines.Part ch : parts) {
            text.append(text.length() == 0 ? "" : " ").append(ch.text().isEmpty() && "мурчит".equals(ch.voice()) ? "(мурчит)" : ch.text());
        }

        return new Lines.SpokenLine(text.toString(), List.copyOf(condition), List.copyOf(parts), Map.of());
    }

    private static Lines.What takesApart(String raw2, String lines) {
        String mark = raw2.trim().toLowerCase(Locale.ROOT);
        Matcher howGaze = GAZE_LINES.matcher(mark);
        if (howGaze.matches()) {
            Integer gaze = parseGaze(howGaze.group(1).trim());
            if (gaze == null) {
                McFriend.LOGGER.warn("Реплики: [{}] — такого взгляда мод не знает, знает {}; «{}» пока молчит", new Object[]{mark, GAZE2.keySet(), lines});
                return null;
            } else {
                return new Lines.What(gaze, null, null);
            }
        } else {
            Matcher howVoice = VOICE_LINES.matcher(mark);
            if (howVoice.matches()) {
                String voice = howVoice.group(1).trim();
                if (!Sounds.know(voice)) {
                    McFriend.LOGGER.warn("Реплики: [{}] — такого голоса мод не знает; «{}» пока молчит", mark, lines);
                    return null;
                } else {
                    return new Lines.What(null, voice, null);
                }
            } else if (HABITS.contains(mark)) {
                return new Lines.What(null, null, mark);
            } else if (!CONDITION.contains(mark) && !SITUATION.contains(mark)) {
                McFriend.LOGGER.warn("Реплики: метку [{}] мод не знает — «{}» пока молчит", mark, lines);
                return null;
            } else {
                return new Lines.What(null, null, mark);
            }
        }
    }

    public record Piece(String text, int gaze, String voice, int pause, boolean blink2, Map<String, String> translations) {
        public Piece(String text, int gaze, String voice) {
            this(text, gaze, voice, 0, false, Map.of());
        }

        public Piece(String text, int gaze, String voice, int pause) {
            this(text, gaze, voice, pause, false, Map.of());
        }

        public Piece(String text, int gaze, String voice, int pause, boolean blink2) {
            this(text, gaze, voice, pause, blink2, Map.of());
        }

        /** Тот же кусок по-английски или {@code null}, если английского перевода нет. */
        public String english() {
            return this.translations.get(Language.FALLBACK);
        }

        /** Тот же кусок с другим текстом и его переводами. */
        Piece withText(String newName, Map<String, String> newTranslations) {
            return new Piece(newName, this.gaze, this.voice, this.pause, this.blink2, newTranslations);
        }

        /** Что увидит игрок с локалью {@code locale}: свой перевод, иначе английский, иначе русский. */
        public String textFor(String locale) {
            return Bubble.pick(this.text, this.translations, locale);
        }

        public boolean purr() {
            return this.text.isEmpty() && "мурчит".equals(this.voice);
        }

        String word2() {
            return this.purr() ? "(мурчит)" : this.text;
        }
    }

    record SpokenLine(String text, List<String> condition, List<Lines.Part> parts, Map<String, Lines.SpokenLine> translations) {
    }

    public record Phrase(List<Lines.Piece> piece2, int gaze, String voice, Set<String> habits) {
        public Phrase(List<Lines.Piece> piece2, int gaze, String voice) {
            this(piece2, gaze, voice, Set.of());
        }

        public boolean empty() {
            return this.piece2.isEmpty();
        }

        public boolean backsAway() {
            return this.habits.contains("пятится");
        }

        public boolean notBlink() {
            return this.habits.contains("не моргает");
        }

        public boolean vein() {
            return this.habits.contains("вена");
        }

        public boolean youDat() {
            return this.habits.contains("тебе");
        }

        public boolean actsBrave() {
            return this.habits.contains("храбрится");
        }

        public boolean hid() {
            return this.habits.contains("прячется");
        }

        public boolean underBed() {
            return this.habits.contains("под кровать");
        }

        public boolean onPrepRails() {
            return this.habits.contains("на рельсы");
        }

        public boolean onPrepThing() {
            return this.habits.contains("смотрит на вещи");
        }

        public Lines.Phrase tone(String gaze, String voice) {
            Integer faceSkin = gaze == null ? null : parseGaze(gaze);
            List<Lines.Piece> cameOut = new ArrayList<>();

            for (Lines.Piece toward : this.piece2) {
                cameOut.add(new Lines.Piece(toward.text(), faceSkin != null ? faceSkin : toward.gaze(), voice != null ? voice : toward.voice(), toward.pause(), toward.blink2(), toward.translations()));
            }

            return new Lines.Phrase(List.copyOf(cameOut), faceSkin != null ? faceSkin : this.gaze, voice != null ? voice : this.voice, this.habits);
        }

        public Lines.Phrase withoutFright() {
            List<Lines.Piece> quiet = new ArrayList<>();

            for (Lines.Piece toward : this.piece2) {
                quiet.add(
                    new Lines.Piece(toward.text(), toward.gaze() == 5 ? 15 : toward.gaze(), "урон".equals(toward.voice()) ? "ворчит" : toward.voice(), toward.pause(), toward.blink2(), toward.translations())
                );
            }

            return new Lines.Phrase(List.copyOf(quiet), this.gaze == 5 ? 15 : this.gaze, "урон".equals(this.voice) ? "ворчит" : this.voice, this.habits);
        }

        public Lines.Phrase putUnder(Map<String, String> word) {
            if (word.isEmpty()) {
                return this;
            }

            List<Lines.Piece> cameOut = new ArrayList<>();

            for (Lines.Piece toward : this.piece2) {
                Map<String, String> translated = new LinkedHashMap<>();
                for (Entry<String, String> translation : toward.translations().entrySet()) {
                    translated.put(translation.getKey(), insert(translation.getValue(), word, translation.getKey()));
                }
                cameOut.add(toward.withText(insert(toward.text(), word, null), translated));
            }

            return new Lines.Phrase(List.copyOf(cameOut), this.gaze, this.voice, this.habits);
        }

        /**
         * Подставить слова в метки {@code {где}}. В переводах ({@code lang} — код языка, {@code null} —
         * русский текст) метки названы по-английски ({@code {where}}), а сами слова берутся из словаря
         * {@code ui_<код>.json} с запасным английским: русское слово из кода остаётся ключом, как и
         * у остальных строк интерфейса. Артикль a/an правится только в английском.
         */
        private static String insert(String text, Map<String, String> word, String lang) {
            boolean translated = lang != null;
            String tr = text;

            for (Entry<String, String> with : word.entrySet()) {
                String mark = "{" + (translated ? ENGLISH_MARK.getOrDefault(with.getKey(), with.getKey()) : with.getKey()) + "}";
                if ("player".equals(with.getKey())) {
                    // Names are literal, including their case, even in translated lines.
                    tr = tr.replace(mark, with.getValue());
                    continue;
                }

                int i;
                while ((i = tr.indexOf(mark)) >= 0) {
                    int end = i;
                    while (end > 0 && Character.isWhitespace(tr.charAt(end - 1))) end--;
                    String to = tr.substring(0, end);
                    boolean withBIG = to.isEmpty() || to.endsWith(".") || to.endsWith("!") || to.endsWith("?");
                    String word2 = translated ? Language.translate(lang, with.getValue()) : with.getValue();
                    if (withBIG && !word2.isEmpty()) {
                        word2 = Character.toUpperCase(word2.charAt(0)) + word2.substring(1);
                    }

                    String BEFORE = tr.substring(0, i);
                    if (Language.FALLBACK.equals(lang) && !word2.isEmpty() && "aeiouAEIOU".indexOf(word2.charAt(0)) >= 0) {
                        BEFORE = BEFORE.replaceFirst("(^|[^A-Za-z])([Aa]) $", "$1$2n ");
                    }

                    tr = BEFORE + word2 + tr.substring(i + mark.length());
                }
            }

            return tr;
        }

        public String text() {
            StringBuilder all = new StringBuilder();

            for (Lines.Piece toward : this.piece2) {
                all.append(all.length() == 0 ? "" : " ").append(toward.word2());
            }

            return all.toString();
        }

        public int gazeBegan() {
            return this.piece2.isEmpty() ? this.gaze : this.piece2.get(0).gaze();
        }

        public int gazePiece(int with) {
            return with >= 0 && with < this.piece2.size() ? this.piece2.get(with).gaze() : this.gaze;
        }

        public float runThrough(int with) {
            if (with >= 0 && with < this.piece2.size()) {
                int faceSkin = this.piece2.get(with).gaze();
                int tick2 = 0;

                for (int i = with; i < this.piece2.size() && this.piece2.get(i).gaze() == faceSkin; i++) {
                    tick2 += Bubble.hang(this.piece2.get(i));
                }

                return tick2 / 20.0F;
            } else {
                return 0.0F;
            }
        }

        public float hold(int with) {
            if (with >= 0 && with < this.piece2.size()) {
                int faceSkin = this.piece2.get(with).gaze();
                int tick2 = 0;

                for (int i = with; i < this.piece2.size() && this.piece2.get(i).gaze() == faceSkin; i++) {
                    tick2 += Bubble.hang(this.piece2.get(i)) + this.piece2.get(i).pause();
                }

                return tick2 / 20.0F;
            } else {
                return 0.0F;
            }
        }

        public float lasts() {
            int tick2 = 0;

            for (Lines.Piece toward : this.piece2) {
                tick2 += Bubble.hang(toward) + toward.pause();
            }

            return tick2 / 20.0F;
        }
    }

    record Part(String text, Integer gaze, String voice, int pause, boolean blink2) {
    }

    record What(Integer gaze, String voice, String condition) {
    }
}
