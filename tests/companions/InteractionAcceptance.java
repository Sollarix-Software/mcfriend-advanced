package net.donila.friend.talk;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.UUID;
import java.util.Collections;
import java.util.List;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Face;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Listens;
import net.donila.friend.task.LooksOver;
import net.donila.friend.task.RainTalk;
import net.donila.friend.task.Separation;

/** Deterministic interaction checks without a running client or world. */
public final class InteractionAcceptance {
    private InteractionAcceptance() {}

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    private static final class Memory extends Encounters<String> {
        protected String parse(String key) { return key; }
    }

    private static final Dialogue<Boolean> dialogue = new Dialogue<Boolean>() {
        boolean addressPlayer(Boolean visible) { return visible; }
        boolean another(Boolean visible) { return false; }
        boolean sheep(Boolean visible, boolean sheared) { return false; }
        boolean tame(Boolean visible) { return false; }
        boolean sitting(Boolean visible) { return false; }
        boolean traderNearby(Boolean visible) { return false; }
        boolean flying(Boolean visible) { return false; }
        boolean hanging(Boolean visible) { return false; }
        boolean snow(Boolean visible) { return false; }
        boolean highSun(Boolean visible) { return false; }
        boolean fullMoon(Boolean visible) { return false; }
    };

    private static Lines.Part part(String text) {
        return new Lines.Part(text, null, null, 0, false);
    }

    private static Lines.SpokenLine line(String text, String... marks) {
        return new Lines.SpokenLine(text, Arrays.asList(marks), Collections.singletonList(part(text)), Collections.emptyMap());
    }

    private static Lines.SpokenLine choose(Memory memory, boolean nearby, Lines.SpokenLine... lines) {
        return dialogue.choose(Arrays.asList(lines), "test", nearby, memory, "trader", bound -> 0,
            Collections.singleton("рядом"), Collections.emptySet(), Collections.emptySet());
    }

    private static void replies() {
        Memory memory = new Memory();
        Lines.SpokenLine first = line("first", "впервые", "один раз");
        Lines.SpokenLine normal = line("normal");
        Lines.SpokenLine personal = line("personal", "тебе");
        check(choose(memory, true, normal, first) == first, "first encounter");
        CompanionTag tag = new CompanionTag();
        memory.writeState(tag);
        Memory restored = new Memory();
        restored.readState(tag);
        check(choose(restored, true, first) == null, "one-time line after reload");
        check(choose(restored, false, personal, normal) == normal, "unseen listener");
        check(choose(restored, true, normal, personal) == personal, "fresh line");
        check(choose(restored, true, personal, normal) == normal, "avoid previous line on deck reset");
        check(choose(restored, true, line("near", "рядом")) == null, "missing situation");
        restored.met("test");
        check(choose(restored, true, line("other", "впервые")) == null, "second encounter");
    }

    private static void translation() {
        Lines.SpokenLine translated = new Lines.SpokenLine("translation", Collections.emptyList(),
            Arrays.asList(part("one"), part("two"), part("three")), Collections.emptyMap());
        Lines.SpokenLine original = new Lines.SpokenLine("source", Collections.singletonList("не моргает"),
            Arrays.asList(part("раз"), new Lines.Part("", 2, "мурчит", 7, true), part("два")),
            Collections.singletonMap("en", translated));
        Lines.Phrase phrase = Dialogue.phrase(original, 1, "voice", "start", true);
        List<Lines.Piece> parts = phrase.piece2();
        check(phrase.notBlink() && phrase.habits().contains("вена"), "dialogue habits");
        check(parts.get(0).voice().equals("start") && parts.get(2).voice().equals("voice"), "opening voice");
        check(parts.get(1).purr() && parts.get(1).pause() == 7 && parts.get(1).blink2(), "silent cue");
        check("".equals(parts.get(1).english()) && "two three".equals(parts.get(2).english()), "translation alignment");
        check("two three".equals(parts.get(2).textFor("de_de")), "English fallback");
        check("два".equals(parts.get(2).textFor("ru_ru")), "source language");
        check("vi".equals(Language.lang("vi_vn")), "Vietnamese locale");
    }

    private static void tasks() {
        Separation reunion = new Separation();
        reunion.apart(12345L);
        check(reunion.apart() == 12345L, "remember time apart");
        RainTalk rain = new RainTalk();
        check(!rain.holdGaze() && rain.story().isEmpty(), "no weather story before rain");
        Boom blast = new Boom();
        check(blast.done(null) && "READY".equals(blast.move2()), "no threat before fuse");
        check(new Fear().done(null), "calm before first scare");
        check(new Listens().done(null) && new LooksOver().done(null), "no stale listener");
    }

    private static void friendshipCatalog() {
        LineCatalog<String> catalog = new LineCatalog<>(id -> id, id -> id, id -> "minecraft");
        catalog.topics.removeIf(topic -> !topic.startsWith("relation_"));
        catalog.load(Collections.emptySet(), Collections.emptySet(), Collections.emptySet(), Collections.emptySet());
        for (String suffix : Arrays.asList("first", "known", "warm", "close", "wary", "distrust")) {
            List<Lines.SpokenLine> greetings = catalog.lines.get("relation_" + suffix);
            check(greetings != null && !greetings.isEmpty(), "missing greeting " + suffix);
            for (Lines.SpokenLine line : greetings) {
                Lines.Piece part = Dialogue.phrase(line, 1, "voice", "start", false)
                    .putUnder(Collections.singletonMap("player", "aliCe_7")).piece2().get(0);
                check(part.textFor("ru_ru").contains("aliCe_7") && part.textFor("en_us").contains("aliCe_7"),
                    "literal player name in greeting " + suffix);
            }
        }
        catalog = new LineCatalog<>(id -> id, id -> id, id -> "minecraft");
        List<String> topics = Arrays.asList("food", "torch", "creeper", "lava", "cliff", "loot_saved", "loot_return",
            "loot_chest", "loot_bag", "loot_partial", "gift", "purr", "careful", "apology", "treat");
        catalog.topics.removeIf(topic -> !topic.startsWith("friendship_"));
        catalog.load(Collections.emptySet(), Collections.emptySet(), Collections.emptySet(), Collections.emptySet());
        for (String suffix : topics) {
            String id = "friendship_" + suffix;
            List<Lines.SpokenLine> loaded = catalog.lines.get(id);
            check(loaded != null && !loaded.isEmpty(), "missing dialogue " + id);
            for (Lines.SpokenLine line : loaded) {
                for (String lang : Language.LANGUAGES) {
                    check(line.translations().containsKey(lang), "missing " + lang + " translation " + id);
                }
            }
        }
        catalog.parse("test", Arrays.asList("# Имя", "боится", "издалека", "приоритет -4", "значок вена",
            "взгляд радость", "1. (условие)", "2. Привет"), Collections.singletonMap("en", Arrays.asList("1. skip", "2. Hi")));
        check(catalog.feared.contains("test") && catalog.veins.contains("test") && catalog.distances.get("test") == 16.0
            && catalog.priorities.get("test") == -4 && catalog.gazes.get("test") == 9, "dialogue metadata");
        check(catalog.lines.get("test").get(0).translations().get("en").text().equals("Hi"), "deferred translation index");
    }

    private static void conversation() {
        Conversation<Conversation.Exchange> session = new Conversation<>(Conversation.Exchange::new);
        UUID owner = new UUID(0L, 1L), speaker = new UUID(0L, 2L);
        List<String> options = Arrays.asList("да", Talk.GAVE_THING, Talk.SILENT);
        Conversation.Exchange line = session.prepare(owner, speaker, options, true, 0, 100);
        check(line.until == 120 && line.wantsGift && line.answers.equals(Collections.singletonList("да")), "answer filtering");
        List<String> hints = new ArrayList<>();
        for (String locale : Arrays.asList("ru_ru", "en_us", "vi_vn")) {
            Conversation.buttons(line, locale, (label, hint, command, silent) -> {
                if (silent) hints.add(label + " " + hint + " " + command);
            });
        }
        check(hints.equals(Arrays.asList("[промолчать] ответить молчанием /mcfriend answer 1 -1",
            "[stay silent] reply with silence /mcfriend answer 1 -1",
            "[im lặng] đáp lại bằng im lặng /mcfriend answer 1 -1")), "localized silence buttons");
        session.track(line);
        check(!session.answer(line.id, 0, speaker).taken() && !session.answer(line.id, 1, owner).taken(), "foreign or invalid reply");
        session.hold(line);
        session.tick(121L);
        check(line.answer() == null, "inclusive held timeout");
        session.tick(122L);
        check(Talk.SILENT.equals(line.answer()) && !session.answer(line.id, 0, owner).taken(), "timeout settled once");

        Conversation.Exchange gift = session.prepare(owner, speaker, options, true, 999, 0);
        check(gift.until == 12000L, "maximum wait");
        session.track(gift);
        session.gift(owner, speaker, ignored -> { throw new AssertionError("foreign gift"); });
        session.gift(speaker, owner, accepted -> check(accepted == gift, "matching gift"));
        check(Talk.GAVE_THING.equals(gift.answer()), "gift settled");
        Conversation.Exchange other = session.prepare(owner, speaker, options, true, 1, 0);
        session.track(other);
        session.cancelFor(owner);
        check(Talk.SILENT.equals(other.answer()) && !session.answer(other.id, 0, owner).taken(), "disconnect cancels");
    }

    public static void verify() {
        friendshipCatalog();
        conversation();
        tasks();
        replies();
        translation();
        Eyes eyes = new Eyes(null, null);
        Eyes.Doll preview = new Eyes.Doll();
        preview.pupil[0][0] = 0.75F;
        preview.blink = 10.0F;
        eyes.doll(preview);
        check(eyes.face() == Face.CALM && eyes.pupilH(true) == 0.75F && eyes.blinkAmount() == 10.0F, "portrait preview");
        eyes.doll(null);
        check(eyes.blinkAmount() == 0.0F && !eyes.lookedAround(), "reset portrait");
    }
}
