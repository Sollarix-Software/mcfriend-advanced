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
import net.donila.friend.debug.Откуда;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class Bubble {
    private final Mob who;
    private final EntityDataAccessor<CompoundTag> КЛЮЧ;
    private final Deque<Lines.Кусок> очередь = new ArrayDeque<>();
    private int осталось;
    private int номер;
    private String настроение = "спокойно";
    private int кусок = -1;
    private Object чья;
    private boolean лицоВедёт;
    private Lines.Фраза фразаСейчас;
    private int лицоСейчас = 0;
    private int лицоЖдёт = 0;
    private long лицоЖдётДо;
    private final Deque<Bubble.Ждёт> ждут = new ArrayDeque<>();
    static final int МЕЖДУ = 10;
    private boolean между;
    private String откуда;
    private String место;
    private Bubble.Ждёт тебеЖдёт;
    private long тебеЖдётДо;
    static final int ТЕБЕ_ЖДАТЬ = 100;
    private final Map<Object, Bubble.Место> места = new IdentityHashMap<>();
    private boolean спит;
    private static final long НЕ_ЗНАЕМ = Long.MIN_VALUE;
    private long звучалоВ = Long.MIN_VALUE;
    private final ArrayDeque<Bubble.Прозвучала> прозвучали = new ArrayDeque<>();
    static final int МУРЧАТЬ = 70;
    private String текст = "";
    private Map<String, String> translations = Map.of();
    private String какСейчас = "спокойно";
    private int номерСейчас;

    private static final int HISTORY_LIMIT = 32;
    private final ListTag history = new ListTag();

    private void remember(Lines.Фраза phrase) {
        CompoundTag entry = new CompoundTag();
        entry.putString("text", phrase.текст());
        entry.putLong("tick", this.who.level().getGameTime());
        entry.putBoolean("addressed", phrase.тебе());
        CompoundTag translations = new CompoundTag();
        for (String language : Язык.LANGUAGES) {
            StringBuilder line = new StringBuilder();
            for (Lines.Кусок piece : phrase.куски()) {
                String part = piece.translations().get(language);
                if (part != null && !part.isBlank()) {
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

    public ListTag historySnapshot() {
        return this.history.copy();
    }

    public void readHistory(CompoundTag nbt) {
        this.history.clear();
        ListTag entries = nbt.getList("SpeechHistory", 10);
        for (int i = 0; i < Math.min(entries.size(), HISTORY_LIMIT); i++) {
            this.history.add(entries.getCompound(i).copy());
        }
    }

    public Bubble(Mob who, EntityDataAccessor<CompoundTag> ключ) {
        this.who = who;
        this.КЛЮЧ = ключ;
    }

    public static CompoundTag начало() {
        return сложить("", Map.of(), "спокойно", 0);
    }

    public void sayStareQuestion(Lines.Фраза phrase, Object owner) {
        this.сказать(phrase, owner, false, "stare");
    }

    public void сказать(Lines.Фраза фраза, Object чья) {
        this.сказать(фраза, чья, false);
    }

    public void сказатьСЛицом(Lines.Фраза фраза, Object чья) {
        this.сказать(фраза, чья, true, null);
    }

    public void сказатьСЛицом(Lines.Фраза фраза, Object чья, String место) {
        this.сказать(фраза, чья, true, место);
    }

    public String откуда() {
        return this.откуда;
    }

    private boolean ставитьЛицо(BoryaEntity боря, float секунд) {
        if (!боря.eyes().охотится()) {
            return true;
        }

        if (!Lines.БОЙ_СЗАДИ.getPath().equals(this.место)) {
            return false;
        }

        боря.eyes().обязательное(секунд);
        return true;
    }

    private void сказать(Lines.Фраза фраза, Object чья, boolean лицо) {
        this.сказать(фраза, чья, лицо, null);
    }

    private void сказать(Lines.Фраза фраза, Object чья, boolean лицо, String место) {
        if (!this.спит && !фраза.куски().isEmpty()) {
            String откуда = null;
            if (ActionLog.пишет()) {
                String где = Откуда.где();
                откуда = место == null ? где : (где != null && !где.isEmpty() ? где + " · " + место : место);
            }

            if (!(this.who instanceof BoryaEntity боря && боря.злитсяМолчит(чья))) {
                if (this.who instanceof BoryaEntity тихий && тихий.молчитБезТебя()) {
                    this.вЛог("не сказана: дома, тебя рядом нет", фраза, чья, место);
                } else if (this.говорит()) {
                    this.ждут.add(new Bubble.Ждёт(фраза, чья, лицо, откуда, место));
                    this.вЛог("ждёт очереди", фраза, чья, место);
                } else {
                    this.начать(фраза, чья, лицо, откуда, место);
                }
            }
        }
    }

    private void вЛог(String что, Lines.Фраза фраза, Object чья, String место) {
        if (this.who instanceof BoryaEntity && фраза != null) {
            McFriend.LOGGER
                .info(
                    "Боря: фраза {} — «{}» ({}{}, {})",
                    new Object[]{
                        что,
                        фраза.текст(),
                        место == null ? "" : место + ", ",
                        фраза.тебе() ? "тебе" : "в пространство",
                        чья == null ? "ничья" : чья.getClass().getSimpleName()
                    }
                );
        }
    }

    public void неДальше(Object чья, Vec3 точка, double блоков) {
        if (чья != null) {
            this.места.put(чья, new Bubble.Место(точка, блоков));
        }
    }

    public void безМеста(Object чья) {
        this.места.remove(чья);
    }

    private void начать(Lines.Фраза фраза, Object чья, boolean лицо, String откуда, String место) {
        if (this.who instanceof BoryaEntity тихий && тихий.молчитБезТебя()) {
            this.вЛог("не сказана: дома, тебя рядом нет", фраза, чья, место);
            this.тебеЖдёт = null;
            if (чья != null) {
                this.места.remove(чья);
            }

            this.паузаПередСледующей();
        } else if (фраза.тебе() && this.who instanceof BoryaEntity боря && боря.тебяНеВидит(чья)) {
            if (this.тебеЖдёт == null || this.тебеЖдёт.фраза() != фраза) {
                this.тебеЖдёт = new Bubble.Ждёт(фраза, чья, лицо, откуда, место);
                this.тебеЖдётДо = this.who.level().getGameTime() + 100L;
                this.вЛог("ждёт, пока увидит тебя", фраза, чья, место);
            }
        } else {
            Bubble.Место место0 = чья == null ? null : this.места.remove(чья);
            if (место0 != null && this.who.position().distanceTo(место0.точка()) > место0.блоков()) {
                McFriend.LOGGER
                    .info(
                        "Боря: фраза не сказана — отошёл от места на {} бл, а говорить её не дальше {}",
                        String.format(Locale.ROOT, "%.1f", this.who.position().distanceTo(место0.точка())),
                        место0.блоков()
                    );
                this.тебеЖдёт = null;
                this.паузаПередСледующей();
            } else {
                this.тебеЖдёт = null;
                if (this.who instanceof BoryaEntity вТьме && вТьме.постройки().тьма()) {
                    фраза = фраза.тон("страх", null);
                }

                this.откуда = откуда;
                this.место = место;
                this.очередь.clear();
                this.чья = чья;
                this.кусок = -1;
                this.между = false;
                this.лицоВедёт = лицо;
                this.фразаСейчас = фраза;
                this.лицоСейчас = 0;
                this.вЛог("говорит", фраза, чья, место);
                this.remember(фраза);
                if ("stare".equals(место) && this.who instanceof BoryaEntity) {
                    ((BoryaEntity) this.who).watched().awaitAnswer(фраза.текст());
                }
                this.прозвучали.addFirst(new Bubble.Прозвучала(фраза.текст(), this.who.level().getGameTime(), место));

                while (this.прозвучали.size() > 3) {
                    this.прозвучали.removeLast();
                }

                if (фраза.вена() && this.who instanceof BoryaEntity злой) {
                    злой.вена(фраза.длится());
                }

                if (лицо && фраза.неМоргает() && this.who instanceof BoryaEntity боря) {
                    боря.eyes().неМоргать(Math.round(фраза.длится() * 20.0F) + 10);
                }

                this.очередь.addAll(фраза.куски());
                if (фраза.тебе() && this.who instanceof BoryaEntity тебеБоря) {
                    тебеБоря.тебеЗазвучала(фраза, чья);
                }

                this.осталось = 0;
                this.дальше();
            }
        }
    }

    public void сказать(String фраза, String настроение, Object чья) {
        String как = настроение != null && !настроение.isBlank() ? настроение : "спокойно";
        List<Lines.Кусок> куски = new ArrayList<>();

        List<String> русские = нарезать(фраза);
        // Перевод берём только если в нём столько же предложений, сколько в русском: куски показываются по очереди.
        Map<String, List<String>> translated = new LinkedHashMap<>();
        for (String lang : Язык.LANGUAGES) {
            String found = Язык.lookup(lang, фраза);
            List<String> sentences = found == null || found.equals(фраза) ? List.of() : нарезать(found);
            if (!sentences.isEmpty() && sentences.size() == русские.size()) {
                translated.put(lang, sentences);
            }
        }

        for (int i = 0; i < русские.size(); i++) {
            Map<String, String> chunk = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> translation : translated.entrySet()) {
                chunk.put(translation.getKey(), translation.getValue().get(i));
            }
            куски.add(new Lines.Кусок(русские.get(i), 0, как, 0, false, chunk));
        }

        this.сказать(new Lines.Фраза(куски, 0, как), чья);
    }

    public void сказать(String фраза, String настроение) {
        this.сказать(фраза, настроение, null);
    }

    public void сказать(String фраза) {
        this.сказать(фраза, "спокойно", null);
    }

    public static float секунд(String фраза) {
        int тиков = 0;

        for (String кусок : нарезать(фраза)) {
            тиков += висеть(кусок);
        }

        return тиков / 20.0F;
    }

    public Lines.Фраза фразаСейчас() {
        return this.фразаСейчас;
    }

    public boolean говорит() {
        return this.осталось > 0 || !this.очередь.isEmpty() || !this.ждут.isEmpty() || this.тебеЖдёт != null;
    }

    private boolean звучит() {
        return !this.между && (this.осталось > 0 || !this.очередь.isEmpty());
    }

    public Object чья() {
        return this.звучит() ? this.чья : null;
    }

    public boolean моя(Object чья) {
        if (чья == null) {
            return false;
        }

        if ((!this.звучит() || this.чья != чья) && (this.тебеЖдёт == null || this.тебеЖдёт.чья() != чья)) {
            for (Bubble.Ждёт ж : this.ждут) {
                if (ж.чья() == чья) {
                    return true;
                }
            }

            return false;
        } else {
            return true;
        }
    }

    public int кусок() {
        return this.звучит() ? this.кусок : -1;
    }

    public void спит(boolean спит) {
        this.спит(спит, false);
    }

    public void спит(boolean спит, boolean досказать) {
        this.спит = спит;
        if (спит) {
            if (досказать) {
                this.ждут.clear();
            } else {
                this.замолчать();
            }
        }
    }

    public void замолчать() {
        if (this.фразаСейчас != null) {
            this.вЛог("оборвана (замолчал)", this.фразаСейчас, this.чья, this.место);
        }

        for (Bubble.Ждёт ж : this.ждут) {
            this.вЛог("выброшена из очереди (замолчал)", ж.фраза(), ж.чья(), ж.место());
        }

        if (this.тебеЖдёт != null) {
            this.вЛог("выброшена, ждала тебя (замолчал)", this.тебеЖдёт.фраза(), this.тебеЖдёт.чья(), this.тебеЖдёт.место());
        }

        this.ждут.clear();
        this.тебеЖдёт = null;
        this.стихнуть();
    }

    private void стихнуть() {
        if (this.лицоВедёт && this.лицоСейчас != 0 && this.who instanceof BoryaEntity боря) {
            боря.eyes().погасить(this.лицоСейчас);
        }

        this.лицоВедёт = false;
        this.фразаСейчас = null;
        this.лицоСейчас = 0;
        this.лицоЖдёт = 0;
        this.очередь.clear();
        this.осталось = 0;
        this.чья = null;
        this.кусок = -1;
        this.между = false;
        this.положить("");
    }

    public void оборвать(Object чья) {
        if (чья != null) {
            for (Bubble.Ждёт ж : this.ждут) {
                if (ж.чья() == чья) {
                    this.вЛог("выброшена из очереди (дело кончилось)", ж.фраза(), ж.чья(), ж.место());
                }
            }

            this.ждут.removeIf(жx -> жx.чья() == чья);
            this.места.remove(чья);
            if (this.тебеЖдёт != null && this.тебеЖдёт.чья() == чья) {
                this.вЛог("выброшена, ждала тебя (дело кончилось)", this.тебеЖдёт.фраза(), чья, this.тебеЖдёт.место());
                this.тебеЖдёт = null;
                this.паузаПередСледующей();
            }

            if (this.звучит() && this.чья == чья) {
                this.вЛог("оборвана (дело кончилось)", this.фразаСейчас, чья, this.место);
                this.стихнуть();
                this.паузаПередСледующей();
            }
        }
    }

    public long молчит() {
        long сейчас = this.who.level().getGameTime();
        if (this.звучалоВ == Long.MIN_VALUE || this.звучалоВ > сейчас) {
            this.звучалоВ = сейчас;
        }

        return this.звучит() ? 0L : сейчас - this.звучалоВ;
    }

    public void молчитДляПроверки(long тиков) {
        this.звучалоВ = this.who.level().getGameTime() - тиков;
    }

    public List<Bubble.Прозвучала> прозвучали() {
        return List.copyOf(this.прозвучали);
    }

    public void tick() {
        if (!this.who.level().isClientSide) {
            if (this.звучит() || this.звучалоВ == Long.MIN_VALUE) {
                this.звучалоВ = this.who.level().getGameTime();
            }

            if (this.лицоЖдёт != 0 && this.who instanceof BoryaEntity боря && !боря.eyes().испугИграет()) {
                long осталосьТиков = this.лицоЖдётДо - this.who.level().getGameTime();
                if (осталосьТиков > 10L && this.ставитьЛицо(боря, (float)осталосьТиков / 20.0F)) {
                    боря.eyes().откудаЛица(this.откуда == null ? null : "фраза: " + this.откуда);
                    боря.eyes().лицоРеплики(this.лицоЖдёт, (float)осталосьТиков / 20.0F);
                }

                this.лицоЖдёт = 0;
            }

            if (this.тебеЖдёт == null) {
                if (this.осталось > 0) {
                    if (--this.осталось <= 0) {
                        this.дальше();
                    }
                }
            } else {
                Bubble.Ждёт ж = this.тебеЖдёт;
                if (!(this.who instanceof BoryaEntity боря && боря.тебяНеВидит(ж.чья()))) {
                    this.тебеЖдёт = null;
                    this.начать(ж.фраза(), ж.чья(), ж.лицо(), ж.откуда(), ж.место());
                } else if (this.who.level().getGameTime() >= this.тебеЖдётДо) {
                    this.тебеЖдёт = null;
                    this.места.remove(ж.чья());
                    McFriend.LOGGER.info("Боря: фраза тебе не сказана — 5 с не видел тебя");
                    this.паузаПередСледующей();
                }
            }
        }
    }

    private void паузаПередСледующей() {
        if (!this.ждут.isEmpty()) {
            this.между = true;
            this.осталось = 10;
        }
    }

    private void дальше() {
        if (this.между) {
            this.между = false;
            Bubble.Ждёт следующая = this.ждут.poll();
            if (следующая != null) {
                this.начать(следующая.фраза(), следующая.чья(), следующая.лицо(), следующая.откуда(), следующая.место());
            }
        } else {
            Lines.Кусок часть = this.очередь.poll();
            if (часть != null && часть.пауза() > 0) {
                this.очередь.addFirst(new Lines.Кусок(часть.текст(), часть.взгляд(), часть.голос(), 0, часть.моргнуть(), часть.translations()));
                this.осталось = часть.пауза();
            } else if (часть == null) {
                this.чья = null;
                this.кусок = -1;
                this.лицоВедёт = false;
                this.фразаСейчас = null;
                this.лицоСейчас = 0;
                this.лицоЖдёт = 0;
                this.положить("");
                this.паузаПередСледующей();
            } else {
                String кусок = часть.текст();
                this.настроение = часть.голос() != null && !часть.голос().isBlank() ? часть.голос() : "спокойно";
                this.осталось = висеть(часть);
                this.номер++;
                this.кусок++;
                this.положить(кусок, часть.translations());
                if (this.лицоВедёт) {
                    this.лицоКуска(часть);
                }
            }
        }
    }

    private void лицоКуска(Lines.Кусок часть) {
        if (this.who instanceof BoryaEntity боря && this.фразаСейчас != null) {
            if (часть.моргнуть()) {
                боря.eyes().моргнутьСейчас();
            }

            int лицо = часть.взгляд();
            if (лицо != this.лицоСейчас || лицо != 0 && this.лицоЖдёт == 0 && боря.eyes().выходкаСейчас() != лицо) {
                this.лицоЖдёт = 0;
                if (лицо != 0 && лицо != 5 && боря.eyes().испугИграет()) {
                    this.лицоЖдёт = лицо;
                    this.лицоЖдётДо = this.who.level().getGameTime() + Math.round(this.фразаСейчас.держать(this.кусок) * 20.0F);
                    this.лицоСейчас = лицо;
                } else {
                    if (лицо != 0) {
                        float секунд = this.фразаСейчас.держать(this.кусок);
                        if (!this.ставитьЛицо(боря, секунд)) {
                            this.лицоСейчас = 0;
                            return;
                        }

                        боря.eyes().откудаЛица(this.откуда == null ? null : "фраза: " + this.откуда);
                        if (боря.eyes().выходкаСейчас() == лицо) {
                            боря.eyes().продлитьРеплики(лицо, секунд);
                        } else {
                            боря.eyes().лицоРеплики(лицо, секунд);
                        }
                    } else if (this.лицоСейчас != 0) {
                        боря.eyes().погасить(this.лицоСейчас);
                    }

                    this.лицоСейчас = лицо;
                }
            }
        }
    }

    public int лицоРеплики() {
        return this.лицоВедёт && this.звучит() ? this.лицоСейчас : 0;
    }

    private void положить(String текст) {
        this.положить(текст, Map.of());
    }

    private void положить(String текст, Map<String, String> textTranslations) {
        this.who.getEntityData().set(this.КЛЮЧ, сложить(текст, textTranslations, this.настроение, this.номер));
    }

    static int висеть(String кусок) {
        int тиков = 10 + Math.round(кусок.length() * 3.2F);
        return Math.max(24, Math.min(240, тиков));
    }

    static int висеть(Lines.Кусок кусок) {
        return кусок.мурчит() ? 70 : висеть(кусок.текст());
    }

    /** Концы предложений: русские и европейские знаки, многоточие и полноширинные «。！？» китайского и японского. */
    private static final String SENTENCE_ENDS = ".!?…。！？";

    static List<String> нарезать(String фраза) {
        List<String> куски = new ArrayList<>();
        if (фраза == null) {
            return куски;
        }

        StringBuilder кусок = new StringBuilder();

        for (int i = 0; i < фраза.length(); i++) {
            char з = фраза.charAt(i);
            кусок.append(з);
            if (SENTENCE_ENDS.indexOf(з) >= 0) {
                while (i + 1 < фраза.length() && SENTENCE_ENDS.indexOf(фраза.charAt(i + 1)) >= 0) {
                    кусок.append(фраза.charAt(++i));
                }

                добавить(куски, кусок);
            }
        }

        добавить(куски, кусок);
        return куски;
    }

    private static void добавить(List<String> куски, StringBuilder кусок) {
        String готово = кусок.toString().trim();
        if (!готово.isEmpty() && готово.chars().anyMatch(Character::isLetterOrDigit)) {
            куски.add(готово);
        }

        кусок.setLength(0);
    }

    /**
     * Данные облачка для клиентов: «т» — русский текст, «те» — английский (как и раньше), «tr» — остальные
     * переводы (код языка → текст). Клиент без поддержки других языков просто не читает «tr».
     */
    private static CompoundTag сложить(String текст, Map<String, String> textTranslations, String настроение, int номер) {
        CompoundTag свёрток = new CompoundTag();
        свёрток.putString("т", текст);
        CompoundTag other = new CompoundTag();
        for (Map.Entry<String, String> translation : textTranslations.entrySet()) {
            if (Язык.FALLBACK.equals(translation.getKey())) {
                свёрток.putString("те", translation.getValue());
            } else {
                other.putString(translation.getKey(), translation.getValue());
            }
        }
        if (!other.isEmpty()) {
            свёрток.put("tr", other);
        }

        свёрток.putString("как", настроение);
        свёрток.putInt("н", номер);
        return свёрток;
    }

    public void число(EntityDataAccessor<?> ключ) {
        if (this.КЛЮЧ.equals(ключ)) {
            this.разобрать();
        }
    }

    public void числа(List<DataValue<?>> список) {
        for (DataValue<?> ч : список) {
            if (ч.id() == this.КЛЮЧ.getId()) {
                this.разобрать();
                return;
            }
        }
    }

    private void разобрать() {
        CompoundTag свёрток = (CompoundTag)this.who.getEntityData().get(this.КЛЮЧ);
        this.текст = свёрток.getString("т");
        Map<String, String> read = new HashMap<>();
        if (свёрток.contains("те")) {
            read.put(Язык.FALLBACK, свёрток.getString("те"));
        }
        CompoundTag other = свёрток.getCompound("tr");
        for (String lang : other.getAllKeys()) {
            read.put(lang, other.getString(lang));
        }
        this.translations = read;
        this.какСейчас = свёрток.getString("как");
        this.номерСейчас = свёрток.getInt("н");
    }

    /** Русский текст сейчас: по нему решает игровая логика на сервере, язык игрока тут не причём. */
    public String текст() {
        return this.текст;
    }

    /**
     * Текст для показа на этом клиенте: на языке клиента, если перевод есть, иначе английский,
     * иначе русский. Вызывается только клиентским кодом.
     */
    public String текстДляКлиента() {
        return pick(this.текст, this.translations, Язык.код());
    }

    /** Текст для локали {@code locale} по цепочке: свой перевод → английский → русский. */
    public static String pick(String русский, Map<String, String> translations, String locale) {
        String lang = Язык.lang(locale);
        if (Язык.SOURCE.equals(lang) || translations == null) {
            return русский;
        }
        String found = translations.get(lang);
        if (found == null) {
            found = translations.get(Язык.FALLBACK);
        }
        return found == null ? русский : found;
    }

    public String настроение() {
        return this.какСейчас;
    }

    public int номер() {
        return this.номерСейчас;
    }

    private record Ждёт(Lines.Фраза фраза, Object чья, boolean лицо, String откуда, String место) {
    }

    private record Место(Vec3 точка, double блоков) {
    }

    public record Прозвучала(String текст, long когда, String место) {
    }
}
