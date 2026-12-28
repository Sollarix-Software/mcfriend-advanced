package net.donila.friend.client;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.CarrySpeech;
import net.donila.friend.talk.Speaks;

/** Selection, visibility and layout of speech share one policy across HUD, entity and viewfinder rendering. */
@ClientOnly
abstract class SpeechOverlay extends SpeechDisplay {
    static final double FAR = 24.0;
    static final int WIDTH = 220;
    static final int WHITE = -1;
    static final int BACKGROUND = Integer.MIN_VALUE;
    private static final int ABOVE_LOWER = 62;
    private static double lifts;
    private static long liftsIn;
    private static WeakReference<Object> listener = new WeakReference<>(null);
    private static String carryText = "";
    private static int carryUntil;
    private static final WeakHashMap<Speaks, Integer> lastSpeech = new WeakHashMap<>();

    static void carry(Object player, int tick, CarrySpeech speech) {
        listener = new WeakReference<>(player);
        carryText = speech.text();
        carryUntil = tick + Math.max(24, Math.min(240, 10 + Math.round(carryText.length() * 3.2F)));
    }

    static <E, T> List<T> select(Object player, int tick, boolean viewfinder, Supplier<List<E>> nearby,
                                 Predicate<E> living, ToDoubleFunction<E> distance, Predicate<Bubble> allowed,
                                 Predicate<E> looking, Function<String, T> plain, BiFunction<E, String, T> named) {
        if (listener.get() == player && tick < carryUntil) return java.util.Collections.singletonList(plain.apply(carryText));
        List<E> speakers = new ArrayList<>();
        for (E entity : nearby.get()) {
            if (!(entity instanceof Speaks) || !living.test(entity) || distance.applyAsDouble(entity) > FAR * FAR) continue;
            Bubble bubble = ((Speaks)entity).bubble();
            if (!allowed.test(bubble) || bubble.textForClient().isEmpty() || !caption(bubble.chatReplyForClient())) continue;
            if (viewfinder || where != Where.ABOVE_HEAD || !looking.test(entity)) speakers.add(entity);
        }
        speakers.sort(Comparator.comparingDouble(distance));
        List<T> result = new ArrayList<>();
        for (E speaker : speakers) {
            result.add(named.apply(speaker, ((Speaks)speaker).bubble().textForClient()));
            if (result.size() == 2) break;
        }
        return result;
    }

    static boolean visible(double length, java.util.function.DoubleSupplier dot, BooleanSupplier lineOfSight) {
        if (length < 1.0E-4) return true;
        double cosine = Math.max(-1.0, Math.min(1.0, dot.getAsDouble()));
        return Math.toDegrees(Math.acos(cosine)) <= 40.0 && lineOfSight.getAsBoolean();
    }

    interface Painter<L> {
        void line(L line, int x, int y, int width);
    }

    static <T,L> void drawLines(List<T> captions, Function<T, List<L>> wrap, ToIntFunction<L> measure,
                                int width, int height, boolean viewfinder, boolean itemName, boolean action,
                                boolean noBars, long now, Painter<L> draw) {
        List<L> lines = new ArrayList<>();
        for (T text : captions) lines.addAll(wrap.apply(text));
        int top = viewfinder ? 16
            : height - ABOVE_LOWER - (int)Math.round(lift(height, 9, itemName, action, noBars, now))
                - Math.max(0, lines.size() - 1) * 11;
        for (int i = 0; i < lines.size(); i++) {
            L line = lines.get(i);
            int length = measure.applyAsInt(line);
            draw.line(line, width / 2 - length / 2, top + i * 11, length);
        }
    }

    static <E> void listen(Iterable<E> nearby, ToDoubleFunction<E> distance, Predicate<Bubble> allowed,
                           BiConsumer<E, String> sound) {
        for (E entity : nearby) {
            if (!(entity instanceof Speaks) || distance.applyAsDouble(entity) > 32.0 * 32.0) continue;
            Speaks speaker = (Speaks)entity;
            Bubble cloud = speaker.bubble();
            int number = cloud.number();
            Integer was = lastSpeech.put(speaker, number);
            if (was != null && was != number && allowed.test(cloud)
                && (!cloud.textForClient().isEmpty() || "мурчит".equals(cloud.mood()))) {
                sound.accept(entity, cloud.mood());
            }
        }
    }

    static String overhead(Object who, boolean invisible, double squared, Predicate<Bubble> allowed, Supplier<String> name) {
        if (!(who instanceof Speaks) || invisible || squared > FAR * FAR) return "";
        Bubble cloud = ((Speaks)who).bubble();
        if (!allowed.test(cloud)) return "";
        String words = cloud.textForClient();
        if (words == null || words.isEmpty()) return "";
        return who instanceof net.donila.friend.entity.BoryaEntity ? name.get() + ": " + words : words;
    }

    private static double lift(int height, int lines, boolean itemName, boolean action, boolean noBars, long now2) {
        double need = 0.0;
        int top = height - 62 - 2;
        int lowerPlate = height - 62 + lines;
        if (itemName) {
            int name = height - 59 + (noBars ? 14 : 0);
            if (lowerPlate > name - 3 && top < name + lines + 2) {
                need = Math.max(need, lowerPlate - (name - 3));
            }
        }

        if (action) {
            int linesActions = height - 68 - 4;
            if (lowerPlate - need > linesActions - 4 && top - need < linesActions + lines + 2) {
                need = lowerPlate - (linesActions - 4);
            }
        }

        double step2 = Math.min(1.0, (now2 - liftsIn) / 1000.0);
        liftsIn = now2;
        // The action bar and the item name appear at full opacity at once, so the line jumps up
        // to clear them in the same frame; only the way back down is smooth.
        if (need > lifts) {
            lifts = need;
        } else {
            lifts = lifts + (need - lifts) * (1.0 - Math.exp(-step2 / 0.08));
        }
        if (Math.abs(need - lifts) < 0.3) {
            lifts = need;
        }

        return lifts;
    }
}
