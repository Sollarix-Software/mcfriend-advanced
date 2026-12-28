package net.donila.friend.talk;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.donila.friend.platform.CompanionTag;

/** Encounters and per-topic decks of previously spoken lines. */
public abstract class Encounters<K> implements CompanionTag.Stored {
    protected abstract K parse(String key);

    private final Map<K, Integer> howMany = new LinkedHashMap<>();
    private final Set<String> saidTimeN = new HashSet<>();
    private final Map<K, Set<String>> deck = new LinkedHashMap<>();
    private final Map<K, String> pastTense = new LinkedHashMap<>();
    private boolean silent;

    public Set<String> deck(K kind) {
        return this.deck.computeIfAbsent(kind, any -> new HashSet<>());
    }

    public String pastTense(K kind) {
        return this.pastTense.get(kind);
    }

    public void silent(boolean yes) {
        this.silent = yes;
    }

    public void pastTense(K kind, String text) {
        if (!this.silent) {
            this.pastTense.put(kind, text);
        }
    }

    public int met2(K kind) {
        return this.howMany.getOrDefault(kind, 0);
    }

    public void met(K kind) {
        if (!this.silent) {
            this.howMany.merge(kind, 1, Integer::sum);
        }
    }

    public boolean willSayTimeN2(K kind, String text) {
        return this.saidTimeN.contains(key(kind, text));
    }

    public void willSayTimeN(K kind, String text) {
        if (!this.silent) {
            this.saidTimeN.add(key(kind, text));
        }
    }

    public void forgets(K kind) {
        this.howMany.remove(kind);
        this.saidTimeN.removeIf(toward -> toward.startsWith(kind + "|"));
        this.deck.remove(kind);
        this.pastTense.remove(kind);
    }

    public Map<K, Integer> snapshot() {
        return new LinkedHashMap<>(this.howMany);
    }

    private static <K> String key(K kind, String text) {
        return kind + "|" + text;
    }

    @Override public void writeState(CompanionTag tag) {
        CompanionTag all = new CompanionTag();
        CompanionTag counts = new CompanionTag();
        howMany.forEach((key, count) -> counts.putInt(key.toString(), count));
        all.put("сколько", counts);
        all.putStrings("один раз", saidTimeN);
        CompanionTag decks = new CompanionTag();
        deck.forEach((key, lines) -> decks.putStrings(key.toString(), lines));
        all.put("колода", decks);
        CompanionTag last = new CompanionTag();
        pastTense.forEach((key, text) -> last.putString(key.toString(), text));
        all.put("прошлая", last);
        tag.put("Встречи", all);
    }

    @Override public void readState(CompanionTag tag) {
        howMany.clear();
        saidTimeN.clear();
        deck.clear();
        pastTense.clear();
        if (!tag.contains("Встречи")) return;
        CompanionTag all = tag.child("Встречи");
        CompanionTag counts = all.child("сколько");
        for (String key : counts.keys()) {
            K kind = parse(key);
            if (kind != null) howMany.put(kind, counts.getInt(key));
        }
        saidTimeN.addAll(all.strings("один раз"));
        CompanionTag decks = all.child("колода");
        for (String key : decks.keys()) {
            K kind = parse(key);
            if (kind != null) {
                for (String text : decks.strings(key)) deck(kind).add(text);
            }
        }
        CompanionTag last = all.child("прошлая");
        for (String key : last.keys()) {
            K kind = parse(key);
            if (kind != null) pastTense.put(kind, last.getString(key));
        }
    }
}
