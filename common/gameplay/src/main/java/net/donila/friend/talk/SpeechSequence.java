package net.donila.friend.talk;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.debug.ActionLog;
import net.donila.friend.debug.FromWhere;
import net.donila.friend.entity.BoryaEntity;
import java.util.function.DoubleSupplier;

/** Server-side timing, priority and delivery of spoken lines. */
public abstract class SpeechSequence {
    private final BoryaEntity speaker;
    private final boolean boundedQueue;

    SpeechSequence(BoryaEntity speaker, boolean boundedQueue) {
        this.speaker = speaker;
        this.boundedQueue = boundedQueue;
    }

    abstract long gameTime();
    abstract boolean clientSide();
    abstract void remember(Lines.Phrase phrase);
    abstract void placed2(String text, Map<String, String> translations);

    private final Deque<Lines.Piece> queue = new ArrayDeque<>();
    private int remained;
    int number;
    String mood = "спокойно";
    private int piece3 = -1;
    Object whose;
    private boolean faceSkinLead;
    private Lines.Phrase phraseNow;
    private int faceSkinNow = 0;
    private int faceSkinWait = 0;
    private long faceSkinWaitTo;
    private final Deque<Awaits> wait = new ArrayDeque<>();
    static final int BETWEEN = 10;
    private boolean between;
    private String fromWhere;
    private String place3;
    private Awaits youDatWait;
    private long youDatWaitTo;
    static final int YOU_DAT_WAIT = 100;
    private final Map<Object, Place> place2 = new IdentityHashMap<>();
    private boolean sleep;
    private static final long NOT_KNOW = Long.MIN_VALUE;
    private long soundedIn = Long.MIN_VALUE;
    private final ArrayDeque<Sounded> sounded2 = new ArrayDeque<>();
    static final int PURR = 70;

    public void sayStareQuestion(Lines.Phrase phrase, Object owner) {
        this.say2(phrase, owner, false, "stare");
    }

    public void say2(Lines.Phrase phrase, Object whose) {
        this.say2(phrase, whose, false);
    }

    public void sayWithFaceSkin(Lines.Phrase phrase, Object whose) {
        this.say2(phrase, whose, true, null);
    }

    public void sayWithFaceSkin(Lines.Phrase phrase, Object whose, String place3) {
        this.say2(phrase, whose, true, place3);
    }

    public String fromWhere() {
        return this.fromWhere;
    }

    private boolean placesFaceSkin(float seconds) {
        if (!speaker.eyes().hunt()) {
            return true;
        }

        if (!Lines.FIGHT_BEHIND_US.getPath().equals(this.place3)) {
            return false;
        }

        speaker.eyes().required(seconds);
        return true;
    }

    private void say2(Lines.Phrase phrase, Object whose, boolean faceSkin) {
        this.say2(phrase, whose, faceSkin, null);
    }

    private void say2(Lines.Phrase phrase, Object whose, boolean faceSkin, String place3) {
        if (!this.sleep && !phrase.piece2().isEmpty()) {
            String fromWhere = null;
            if (ActionLog.writer3()) {
                String where = FromWhere.where();
                fromWhere = place3 == null ? where : (where != null && !where.isEmpty() ? where + " · " + place3 : place3);
            }

            if (!(speaker != null && speaker.angrySilent(whose))) {
                if (speaker != null && speaker.silentWithoutYouDat()) {
                    this.inLogBook("не сказана: дома, тебя рядом нет", phrase, whose, place3);
                } else if (this.say()) {
                    this.wait.add(new Awaits(phrase, whose, faceSkin, fromWhere, place3, gameTime()));
                    this.inLogBook("ждёт очереди", phrase, whose, place3);
                } else {
                    this.began2(phrase, whose, faceSkin, fromWhere, place3);
                }
            }
        }
    }

    private void inLogBook(String what, Lines.Phrase phrase, Object whose, String place3) {
        if (speaker != null && phrase != null) {
            McFriend.LOGGER
                .info(
                    "Боря: фраза {} — «{}» ({}{}, {})",
                    new Object[]{
                        what,
                        phrase.text(),
                        place3 == null ? "" : place3 + ", ",
                        phrase.youDat() ? "тебе" : "в пространство",
                        whose == null ? "ничья" : whose.getClass().getSimpleName()
                    }
                );
        }
    }

    final void limitDistance(Object whose, DoubleSupplier distance, double block) {
        if (whose != null) {
            this.place2.put(whose, new Place(distance, block));
        }
    }

    public void withoutPlace(Object whose) {
        this.place2.remove(whose);
    }

    private void began2(Lines.Phrase phrase, Object whose, boolean faceSkin, String fromWhere, String place3) {
        if (speaker != null && speaker.silentWithoutYouDat()) {
            this.inLogBook("не сказана: дома, тебя рядом нет", phrase, whose, place3);
            this.youDatWait = null;
            if (whose != null) {
                this.place2.remove(whose);
            }

            this.pauseBeforeNext();
        } else if (phrase.youDat() && speaker != null && speaker.youDatNotSaw(whose)) {
            if (this.youDatWait == null || this.youDatWait.phrase() != phrase) {
                this.youDatWait = new Awaits(phrase, whose, faceSkin, fromWhere, place3, gameTime());
                this.youDatWaitTo = gameTime() + 100L;
                this.inLogBook("ждёт, пока увидит тебя", phrase, whose, place3);
            }
        } else {
            Place place30 = whose == null ? null : this.place2.remove(whose);
            if (place30 != null && place30.distance().getAsDouble() > place30.block()) {
                McFriend.LOGGER
                    .info(
                        "Боря: фраза не сказана — отошёл от места на {} бл, а говорить её не дальше {}",
                        String.format(Locale.ROOT, "%.1f", place30.distance().getAsDouble()),
                        place30.block()
                    );
                this.youDatWait = null;
                this.pauseBeforeNext();
            } else {
                this.youDatWait = null;
                if (speaker != null && speaker.building22().darkness()) {
                    phrase = phrase.tone("страх", null);
                }

                this.fromWhere = fromWhere;
                this.place3 = place3;
                this.queue.clear();
                this.whose = whose;
                this.piece3 = -1;
                this.between = false;
                this.faceSkinLead = faceSkin;
                this.phraseNow = phrase;
                this.faceSkinNow = 0;
                this.inLogBook("говорит", phrase, whose, place3);
                this.remember(phrase);
                if ("stare".equals(place3) && speaker != null) {
                    speaker.watched().awaitAnswer(phrase.text());
                }
                this.sounded2.addFirst(new Sounded(phrase.text(), gameTime(), place3));

                while (this.sounded2.size() > 3) {
                    this.sounded2.removeLast();
                }

                if (phrase.vein() && speaker != null) {
                    speaker.vein(phrase.lasts());
                }

                if (faceSkin && phrase.notBlink() && speaker != null) {
                    speaker.eyes().notBlink(Math.round(phrase.lasts() * 20.0F) + 10);
                }

                this.queue.addAll(phrase.piece2());
                if (phrase.youDat() && speaker != null) {
                    speaker.youDatSounded(phrase, whose);
                }

                this.remained = 0;
                this.far2();
            }
        }
    }

    public void say2(String phrase, String mood, Object whose) {
        String how = mood != null && !mood.isBlank() ? mood : "спокойно";
        List<Lines.Piece> piece2 = new ArrayList<>();

        List<String> russian = slice(phrase);
        // Перевод берём только если в нём столько же предложений, сколько в русском: куски показываются по очереди.
        Map<String, List<String>> translated = new LinkedHashMap<>();
        for (String lang : Language.LANGUAGES) {
            String found = Language.lookup(lang, phrase);
            List<String> sentences = found == null || found.equals(phrase) ? List.of() : slice(found);
            if (!sentences.isEmpty() && sentences.size() == russian.size()) {
                translated.put(lang, sentences);
            }
        }

        for (int i = 0; i < russian.size(); i++) {
            Map<String, String> chunk = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> translation : translated.entrySet()) {
                chunk.put(translation.getKey(), translation.getValue().get(i));
            }
            piece2.add(new Lines.Piece(russian.get(i), 0, how, 0, false, chunk));
        }

        this.say2(new Lines.Phrase(piece2, 0, how), whose);
    }

    public void say2(String phrase, String mood) {
        this.say2(phrase, mood, null);
    }

    public void say2(String phrase) {
        this.say2(phrase, "спокойно", null);
    }

    public static float seconds(String phrase) {
        int tick2 = 0;

        for (String piece3 : slice(phrase)) {
            tick2 += hang(piece3);
        }

        return tick2 / 20.0F;
    }

    public Lines.Phrase phraseNow() {
        return this.phraseNow;
    }

    public boolean say() {
        return this.remained > 0 || !this.queue.isEmpty() || !this.wait.isEmpty() || this.youDatWait != null;
    }

    private boolean sounded() {
        return !this.between && (this.remained > 0 || !this.queue.isEmpty());
    }

    public Object whose() {
        return this.sounded() ? this.whose : null;
    }

    public boolean my(Object whose) {
        if (whose == null) {
            return false;
        }

        if ((!this.sounded() || this.whose != whose) && (this.youDatWait == null || this.youDatWait.whose() != whose)) {
            for (Awaits emph : this.wait) {
                if (emph.whose() == whose) {
                    return true;
                }
            }

            return false;
        } else {
            return true;
        }
    }

    public int piece3() {
        return this.sounded() ? this.piece3 : -1;
    }

    public void sleep(boolean sleep) {
        this.sleep(sleep, false);
    }

    public void sleep(boolean sleep, boolean finishedSaying) {
        this.sleep = sleep;
        if (sleep) {
            if (finishedSaying) {
                this.wait.clear();
            } else {
                this.fallSilent();
            }
        }
    }

    public void fallSilent() {
        if (this.phraseNow != null) {
            this.inLogBook("оборвана (замолчал)", this.phraseNow, this.whose, this.place3);
        }

        for (Awaits emph : this.wait) {
            this.inLogBook("выброшена из очереди (замолчал)", emph.phrase(), emph.whose(), emph.place3());
        }

        if (this.youDatWait != null) {
            this.inLogBook("выброшена, ждала тебя (замолчал)", this.youDatWait.phrase(), this.youDatWait.whose(), this.youDatWait.place3());
        }

        this.wait.clear();
        this.youDatWait = null;
        this.quietDown();
    }

    private void quietDown() {
        if (this.faceSkinLead && this.faceSkinNow != 0 && speaker != null) {
            speaker.eyes().extinguish(this.faceSkinNow);
        }

        this.faceSkinLead = false;
        this.phraseNow = null;
        this.faceSkinNow = 0;
        this.faceSkinWait = 0;
        this.queue.clear();
        this.remained = 0;
        this.whose = null;
        this.piece3 = -1;
        this.between = false;
        this.placed2("");
    }

    public void breakOff(Object whose) {
        if (whose != null) {
            for (Awaits emph : this.wait) {
                if (emph.whose() == whose) {
                    this.inLogBook("выброшена из очереди (дело кончилось)", emph.phrase(), emph.whose(), emph.place3());
                }
            }

            this.wait.removeIf(yellowValue -> yellowValue.whose() == whose);
            this.place2.remove(whose);
            if (this.youDatWait != null && this.youDatWait.whose() == whose) {
                this.inLogBook("выброшена, ждала тебя (дело кончилось)", this.youDatWait.phrase(), whose, this.youDatWait.place3());
                this.youDatWait = null;
                this.pauseBeforeNext();
            }

            if (this.sounded() && this.whose == whose) {
                this.inLogBook("оборвана (дело кончилось)", this.phraseNow, whose, this.place3);
                this.quietDown();
                this.pauseBeforeNext();
            }
        }
    }

    public long silent() {
        long now2 = gameTime();
        if (this.soundedIn == Long.MIN_VALUE || this.soundedIn > now2) {
            this.soundedIn = now2;
        }

        return this.sounded() ? 0L : now2 - this.soundedIn;
    }

    public void silentForCheck(long tick2) {
        this.soundedIn = gameTime() - tick2;
    }

    public List<Sounded> sounded2() {
        return List.copyOf(this.sounded2);
    }

    public void tick() {
        if (!clientSide()) {
            // Legacy companions previously discarded old remarks during long conversations.
            if (boundedQueue) {
                long now = gameTime();
                wait.removeIf(entry -> now - entry.queuedAt() > 200L);
                while (wait.size() > 4) {
                    Awaits excess = wait.pollFirst();
                    inLogBook("выброшена из очереди (слишком много)", excess.phrase(), excess.whose(), excess.place3());
                }
            }
            if (this.sounded() || this.soundedIn == Long.MIN_VALUE) {
                this.soundedIn = gameTime();
            }

            if (this.faceSkinWait != 0 && speaker != null && !speaker.eyes().frightPlays()) {
                long remainedTick2 = this.faceSkinWaitTo - gameTime();
                if (remainedTick2 > 10L && this.placesFaceSkin((float)remainedTick2 / 20.0F)) {
                    speaker.eyes().fromWhereFaceSkin(this.fromWhere == null ? null : "фраза: " + this.fromWhere);
                    speaker.eyes().faceSkinLineSpoken(this.faceSkinWait, (float)remainedTick2 / 20.0F);
                }

                this.faceSkinWait = 0;
            }

            if (this.youDatWait == null) {
                if (this.remained > 0) {
                    if (--this.remained <= 0) {
                        this.far2();
                    }
                }
            } else {
                Awaits emph = this.youDatWait;
                if (!(speaker != null && speaker.youDatNotSaw(emph.whose()))) {
                    this.youDatWait = null;
                    this.began2(emph.phrase(), emph.whose(), emph.faceSkin(), emph.fromWhere(), emph.place3());
                } else if (gameTime() >= this.youDatWaitTo) {
                    this.youDatWait = null;
                    this.place2.remove(emph.whose());
                    McFriend.LOGGER.info("Боря: фраза тебе не сказана — 5 с не видел тебя");
                    this.pauseBeforeNext();
                }
            }
        }
    }

    private void pauseBeforeNext() {
        if (!this.wait.isEmpty()) {
            this.between = true;
            this.remained = 10;
        }
    }

    private void far2() {
        if (this.between) {
            this.between = false;
            Awaits next = this.wait.poll();
            if (next != null) {
                this.began2(next.phrase(), next.whose(), next.faceSkin(), next.fromWhere(), next.place3());
            }
        } else {
            Lines.Piece parts2 = this.queue.poll();
            if (parts2 != null && parts2.pause() > 0) {
                this.queue.addFirst(new Lines.Piece(parts2.text(), parts2.gaze(), parts2.voice(), 0, parts2.blink2(), parts2.translations()));
                this.remained = parts2.pause();
            } else if (parts2 == null) {
                this.whose = null;
                this.piece3 = -1;
                this.faceSkinLead = false;
                this.phraseNow = null;
                this.faceSkinNow = 0;
                this.faceSkinWait = 0;
                this.placed2("");
                this.pauseBeforeNext();
            } else {
                String piece3 = parts2.text();
                this.mood = parts2.voice() != null && !parts2.voice().isBlank() ? parts2.voice() : "спокойно";
                this.remained = hang(parts2);
                this.number++;
                this.piece3++;
                this.placed2(piece3, parts2.translations());
                if (this.faceSkinLead) {
                    this.faceSkinPiece(parts2);
                }
            }
        }
    }

    private void faceSkinPiece(Lines.Piece parts2) {
        if (speaker != null && this.phraseNow != null) {
            if (parts2.blink2()) {
                speaker.eyes().blinkNow();
            }

            int faceSkin = parts2.gaze();
            if (faceSkin != this.faceSkinNow || faceSkin != 0 && this.faceSkinWait == 0 && speaker.eyes().anticNow() != faceSkin) {
                this.faceSkinWait = 0;
                if (faceSkin != 0 && faceSkin != 5 && speaker.eyes().frightPlays()) {
                    this.faceSkinWait = faceSkin;
                    this.faceSkinWaitTo = gameTime() + Math.round(this.phraseNow.hold(this.piece3) * 20.0F);
                    this.faceSkinNow = faceSkin;
                } else {
                    if (faceSkin != 0) {
                        float seconds = this.phraseNow.hold(this.piece3);
                        if (!this.placesFaceSkin(seconds)) {
                            this.faceSkinNow = 0;
                            return;
                        }

                        speaker.eyes().fromWhereFaceSkin(this.fromWhere == null ? null : "фраза: " + this.fromWhere);
                        if (speaker.eyes().anticNow() == faceSkin) {
                            speaker.eyes().extendLineSpoken(faceSkin, seconds);
                        } else {
                            speaker.eyes().faceSkinLineSpoken(faceSkin, seconds);
                        }
                    } else if (this.faceSkinNow != 0) {
                        speaker.eyes().extinguish(this.faceSkinNow);
                    }

                    this.faceSkinNow = faceSkin;
                }
            }
        }
    }

    public int faceSkinLineSpoken() {
        return this.faceSkinLead && this.sounded() ? this.faceSkinNow : 0;
    }

    private void placed2(String text) {
        this.placed2(text, Map.of());
    }

    static int hang(String piece3) {
        int tick2 = 10 + Math.round(piece3.length() * 3.2F);
        return Math.max(24, Math.min(240, tick2));
    }

    static int hang(Lines.Piece piece3) {
        return piece3.purr() ? 70 : hang(piece3.text());
    }

    /** Концы предложений: русские и европейские знаки, многоточие и полноширинные «。！？» китайского и японского. */
    private static final String SENTENCE_ENDS = ".!?…。！？";

    static List<String> slice(String phrase) {
        List<String> piece2 = new ArrayList<>();
        if (phrase == null) {
            return piece2;
        }

        StringBuilder piece3 = new StringBuilder();

        for (int i = 0; i < phrase.length(); i++) {
            char z2 = phrase.charAt(i);
            piece3.append(z2);
            if (SENTENCE_ENDS.indexOf(z2) >= 0) {
                while (i + 1 < phrase.length() && SENTENCE_ENDS.indexOf(phrase.charAt(i + 1)) >= 0) {
                    piece3.append(phrase.charAt(++i));
                }

                add(piece2, piece3);
            }
        }

        add(piece2, piece3);
        return piece2;
    }

    private static void add(List<String> piece2, StringBuilder piece3) {
        String ready = piece3.toString().trim();
        if (!ready.isEmpty() && ready.chars().anyMatch(Character::isLetterOrDigit)) {
            piece2.add(ready);
        }

        piece3.setLength(0);
    }

    private record Awaits(Lines.Phrase phrase, Object whose, boolean faceSkin, String fromWhere, String place3, long queuedAt) {}
    private record Place(DoubleSupplier distance, double block) {}
    public record Sounded(String text, long whenName, String place3) {}
}
