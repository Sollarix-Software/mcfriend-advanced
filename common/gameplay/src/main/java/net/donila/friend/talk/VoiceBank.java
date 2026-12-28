package net.donila.friend.talk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;

/** Mood fallback and clip selection. A local meow never repeats the previous clip. */
final class VoiceBank<S> {
    private final Map<String, List<S>> clips = new LinkedHashMap<>();
    private final Map<String, Integer> previous = new LinkedHashMap<>();

    void register(Function<String, S> registerSound) {
        add("спокойно", "calm", 6, registerSound);
        add("радость", "joy", 0, registerSound);
        add("испуг", "fear", 0, registerSound);
        add("вопрос", "ask", 0, registerSound);
        add("ворчит", "mad", 5, registerSound);
        add("злой", "angry", 0, registerSound);
    }

    private void add(String mood, String name, int count, Function<String, S> registerSound) {
        List<S> sounds = new ArrayList<>();
        for (int i = 1; i <= count; i++) sounds.add(registerSound.apply(name + i));
        clips.put(mood, sounds);
    }

    boolean knows(String mood) {
        return "урон".equals(mood) || clips.containsKey(mood);
    }

    private boolean available(String mood) {
        return clips.containsKey(mood) && !clips.get(mood).isEmpty();
    }

    S spoken(String mood, S hurt, IntUnaryOperator random) {
        return "урон".equals(mood) ? hurt : select(mood, random, false);
    }

    S local(String mood, S hurt, S purr, IntUnaryOperator random) {
        if ("урон".equals(mood)) return hurt;
        if ("мурчит".equals(mood)) return purr;
        return select(mood, random, true);
    }

    S select(String mood, IntUnaryOperator random, boolean avoidRepeat) {
        String group = available(mood) ? mood
            : "злой".equals(mood) && available("ворчит") ? "ворчит" : "спокойно";
        List<S> sounds = clips.get(group);
        if (sounds == null || sounds.isEmpty()) return null;
        if (!avoidRepeat) return sounds.get(random.applyAsInt(sounds.size()));
        if (sounds.size() == 1) return sounds.get(0);
        Integer last = previous.get(group);
        int index = random.applyAsInt(sounds.size() - (last == null ? 0 : 1));
        if (last != null && index >= last) index++;
        previous.put(group, index);
        return sounds.get(index);
    }
}
