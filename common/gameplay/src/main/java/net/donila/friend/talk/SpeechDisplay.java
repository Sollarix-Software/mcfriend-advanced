package net.donila.friend.talk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;

/** Shared speech layout and privacy boundary for the public entity tracker and the owner's packet. */
public abstract class SpeechDisplay extends SpeechSequence {
    private final BoryaEntity companion;
    private CompanionTag privateSpeech;
    private UUID lastRecipient;
    private final List<CompanionTag> history = new ArrayList<>();
    private static final int HISTORY_LIMIT = 32;
    private String text = "";
    private Map<String, String> translations = Map.of();
    private String howNow = "спокойно";
    private int numberNow;

    SpeechDisplay(BoryaEntity speaker, boolean bounded) {
        super(speaker, bounded);
        this.companion = speaker;
    }

    abstract String customName();
    abstract void publish(CompanionTag bundle);
    abstract CompanionTag tracker();
    abstract void sendPrivate(UUID owner, CompanionTag bundle);

    @Override void remember(Lines.Phrase phrase) {
        CompanionTag entry = new CompanionTag();
        entry.putString("text", phrase.text());
        if (whose instanceof CompanionChat.Recipient) {
            entry.putUuid("Recipient", ((CompanionChat.Recipient)whose).id);
        }
        String speaker = customName();
        if (speaker != null) entry.putString("speaker", speaker);
        entry.putLong("tick", gameTime());
        entry.putBoolean("addressed", phrase.youDat());
        CompanionTag translations = new CompanionTag();
        for (String language : Language.LANGUAGES) {
            StringBuilder line = new StringBuilder();
            for (Lines.Piece piece : phrase.piece2()) {
                String part = piece.translations().get(language);
                if (part != null && !part.trim().isEmpty()) {
                    if (line.length() > 0) line.append(' ');
                    line.append(part);
                }
            }
            if (line.length() > 0) translations.putString(language, line.toString());
        }
        entry.put("tr", translations);
        this.history.add(0, entry);
        if (this.history.size() > HISTORY_LIMIT) this.history.remove(HISTORY_LIMIT);
    }

    final CompanionTag snapshot() {
        CompanionTag copy = new CompanionTag();
        copy.putChildren("SpeechHistory", history);
        return copy;
    }

    final CompanionTag snapshotFor(UUID viewer) {
        CompanionTag copy = new CompanionTag();
        List<CompanionTag> visible = new ArrayList<>();
        for (CompanionTag entry : history) {
            UUID recipient = entry.uuid("Recipient");
            if (recipient == null || recipient.equals(viewer)) visible.add(entry);
        }
        copy.putChildren("SpeechHistory", visible);
        return copy;
    }

    final void restore(CompanionTag nbt) {
        history.clear();
        for (CompanionTag entry : nbt.children("SpeechHistory")) {
            if (history.size() >= HISTORY_LIMIT) break;
            history.add(new CompanionTag(entry.value().copy()));
        }
    }

    static CompanionTag emptySpeech() {
        return stackUp("", Map.of(), "спокойно", 0);
    }

    @Override void placed2(String text, Map<String, String> textTranslations) {
        CompanionTag bundle = stackUp(text, textTranslations, mood, number);
        boolean chat = whose instanceof CompanionChat.Recipient;
        if (chat || whose == BoryaChat.class) bundle.putBoolean("chatReply", true);
        boolean social = whose instanceof net.donila.friend.entity.CompanionMeetings;
        if (social) bundle.putBoolean("social", true);
        UUID recipient = chat ? ((CompanionChat.Recipient)whose).id
            : companion == null || social ? null : companion.ownerId().orElse(null);
        if (lastRecipient != null && !lastRecipient.equals(recipient)) sendPrivate(lastRecipient, emptySpeech());
        lastRecipient = recipient;
        if (recipient != null && !clientSide()) {
            sendPrivate(recipient, bundle);
            publish(emptySpeech());
            readSpeech(bundle);
        } else {
            publish(bundle);
        }
    }

    final void receivePrivate(CompanionTag bundle) {
        privateSpeech = bundle.getString("т").isEmpty() ? null : bundle;
        takesApart();
    }

    private CompanionTag visibleSpeech() { return privateSpeech == null ? tracker() : privateSpeech; }
    public boolean chatReplyForClient() { return visibleSpeech().getBoolean("chatReply"); }
    final void takesApart() { readSpeech(visibleSpeech()); }

    private static CompanionTag stackUp(String text, Map<String, String> textTranslations, String mood, int number) {
        CompanionTag bundle = new CompanionTag();
        bundle.putString("т", text);
        CompanionTag other = new CompanionTag();
        for (Map.Entry<String, String> translation : textTranslations.entrySet()) {
            if (Language.FALLBACK.equals(translation.getKey())) {
                bundle.putString("те", translation.getValue());
            } else {
                other.putString(translation.getKey(), translation.getValue());
            }
        }
        if (!other.isEmpty()) {
            bundle.put("tr", other);
        }
        bundle.putString("как", mood);
        bundle.putInt("н", number);
        return bundle;
    }

    private void readSpeech(CompanionTag bundle) {
        this.text = bundle.getString("т");
        Map<String, String> read = new HashMap<>();
        if (bundle.contains("те")) {
            read.put(Language.FALLBACK, bundle.getString("те"));
        }
        CompanionTag other = bundle.child("tr");
        for (String lang : other.keys()) {
            read.put(lang, other.getString(lang));
        }
        this.translations = read;
        this.howNow = bundle.getString("как");
        this.numberNow = bundle.getInt("н");
    }

    /** Русский текст сейчас: по нему решает игровая логика на сервере, язык игрока тут не причём. */
    public String text() {
        return this.text;
    }

    /**
     * Текст для показа на этом клиенте: на языке клиента, если перевод есть, иначе английский,
     * иначе русский. Вызывается только клиентским кодом.
     */
    public String textForClient() {
        return pick(this.text, this.translations, Language.code());
    }

    /** Текст для локали {@code locale} по цепочке: свой перевод → английский → русский. */
    public static String pick(String russian, Map<String, String> translations, String locale) {
        return Dialogue.pick(russian, translations, locale);
    }

    public String mood() {
        return this.howNow;
    }

    public int number() {
        return this.numberNow;
    }
}
