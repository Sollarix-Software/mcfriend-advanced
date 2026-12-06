package net.donila.friend.talk;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;

/**
 * Язык интерфейса и реплик.
 *
 * <p>Клиент и сервер сообщают сюда язык игрока ({@code en_us}, {@code ru_ru}, …). Для английского
 * {@link #т(String)} подставляет перевод из {@code lang/ui_en.json}, а {@link Lines} читает реплики
 * из {@code lines_en}. Русский остаётся языком по умолчанию: неизвестные строки возвращаются как есть,
 * а если английского файла реплик нет, берётся русский.
 *
 * <p>Состояние одно на процесс. На выделенном сервере это язык последнего вошедшего игрока.
 */
public final class Язык {
    private static final String СЛОВАРЬ = "assets/mcfriend/lang/ui_en.json";
    private static final Gson GSON = new Gson();
    private static volatile String код = "ru_ru";
    private static volatile Map<String, String> словарь;

    private Язык() {
    }

    /** Запомнить язык игры. Возвращает {@code true}, если английский стал или перестал быть выбранным. */
    public static boolean установить(String язык) {
        if (язык == null || язык.isBlank()) {
            return false;
        }
        String новый = язык.trim().toLowerCase(Locale.ROOT);
        if (новый.equals(код)) {
            return false;
        }
        boolean былАнглийский = английский();
        код = новый;
        McFriend.LOGGER.info("Боря: язык — {}", новый);
        return былАнглийский != английский();
    }

    public static String код() {
        return код;
    }

    public static boolean английский() {
        return код.startsWith("en");
    }

    /** Перевод строки интерфейса. Незнакомые строки и русский язык не трогаем. */
    public static String т(String русский) {
        if (русский == null || русский.isEmpty() || !английский()) {
            return русский;
        }
        String перевод = словарь().get(русский);
        return перевод == null || перевод.isEmpty() ? русский : перевод;
    }

    private static Map<String, String> словарь() {
        Map<String, String> готовый = словарь;
        if (готовый != null) {
            return готовый;
        }
        Map<String, String> новый = new HashMap<>();
        try (InputStream in = Язык.class.getClassLoader().getResourceAsStream(СЛОВАРЬ)) {
            if (in == null) {
                McFriend.LOGGER.warn("Боря: {} не найден, интерфейс останется русским", СЛОВАРЬ);
            } else {
                Map<String, String> прочитанный = GSON.fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}.getType());
                if (прочитанный != null) {
                    новый.putAll(прочитанный);
                }
            }
        } catch (Exception беда) {
            McFriend.LOGGER.warn("Боря: {} не прочитался — {}", СЛОВАРЬ, беда.toString());
        }
        словарь = Collections.unmodifiableMap(новый);
        return словарь;
    }
}
