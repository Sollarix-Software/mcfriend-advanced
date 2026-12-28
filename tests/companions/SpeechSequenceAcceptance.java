package net.donila.friend.talk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.donila.friend.platform.CompanionTag;

public final class SpeechSequenceAcceptance extends SpeechSequence {
    private final List<String> spoken = new ArrayList<>();
    private long clock;

    private SpeechSequenceAcceptance(boolean bounded) { super(null, bounded); }
    @Override long gameTime() { return clock; }
    @Override boolean clientSide() { return false; }
    @Override void placed2(String text, Map<String, String> translations) {}
    @Override void remember(Lines.Phrase phrase) { spoken.add(phrase.text()); }

    private void advance(int ticks) {
        while (ticks-- > 0) {
            clock++;
            tick();
        }
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    public static void verify() {
        check(slice("Привет?! Да… 好。").equals(List.of("Привет?!", "Да…", "好。")), "sentence boundaries");
        var parsed = Lines.line("[пауза 0,5] Привет! [мурчит]");
        check(parsed != null && parsed.parts().size() == 2 && parsed.parts().get(0).pause() == 10,
            "speech pause and purr");
        for (boolean legacy : new boolean[]{true, false}) {
            var sequence = new SpeechSequenceAcceptance(legacy);
            for (int i = 0; i < 6; i++) {
                var phrase = new Lines.Phrase(List.of(new Lines.Piece("Фраза " + i, 0, "спокойно")), 0, "спокойно");
                sequence.say2(phrase, new Object());
            }
            sequence.advance(400);
            check(!sequence.say() && sequence.spoken.size() == (legacy ? 5 : 6)
                && sequence.spoken.get(1).equals(legacy ? "Фраза 2" : "Фраза 1"), "speech queue " + sequence.spoken);
        }

        VoiceBank<String> voices = new VoiceBank<>();
        voices.register(name -> name);
        check("mad1".equals(voices.select("злой", n -> 0, true))
            && "mad2".equals(voices.select("ворчит", n -> 0, true))
            && "calm1".equals(voices.select("радость", n -> 0, false)), "voice fallback and repeats");

        CompanionTag counts = new CompanionTag();
        counts.putInt("mcfriend:foe_warn", 3);
        counts.putInt("invalid id", 7);
        CompanionTag data = new CompanionTag();
        data.put("сколько", counts);
        CompanionTag root = new CompanionTag();
        root.put("Встречи", data);
        Met encounters = new Met();
        encounters.readState(root);
        check(encounters.snapshot().size() == 1, "invalid speech key");
        var key = encounters.snapshot().keySet().iterator().next();
        encounters.deck(key).add("Привет");
        encounters.pastTense(key, "Где ты?");
        encounters.willSayTimeN(key, "Один раз");
        encounters.silent(true);
        encounters.met(key);
        encounters.writeState(root);
        Met after = new Met();
        after.readState(root);
        check(after.met2(key) == 3 && after.deck(key).contains("Привет")
            && "Где ты?".equals(after.pastTense(key)) && after.willSayTimeN2(key, "Один раз"), "encounters round trip");
        after.forgets(key);
        check(after.met2(key) == 0 && !after.willSayTimeN2(key, "Один раз"), "forgotten encounters");
        System.out.println("CI_SPEECH_SEQUENCE_OK");
    }
}
