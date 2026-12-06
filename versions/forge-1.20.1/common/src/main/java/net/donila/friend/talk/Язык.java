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
 * Язык интерфейса клиента и словарь переводов.
 *
 * <p>Состояние здесь — язык <b>этого клиента</b>, его ставит клиент из настроек игры. Оно нужно
 * только для рисования интерфейса: {@link #т(String)} подставляет перевод из {@code lang/ui_en.json}.
 * Сервер им не пользуется: язык игрока на сервере хранит {@link ЯзыкИгрока}, а реплики Бори
 * выбираются по русскому тексту, а в данные Бори кладутся оба текста: показывает нужный клиент. Иначе в одиночной игре
 * встроенный сервер и клиент делили бы один язык, а гости по сети не получили бы свой.
 *
 * <p>Русский остаётся языком по умолчанию: неизвестные строки возвращаются как есть.
 */
public final class Язык {
    private static final String СЛОВАРЬ = "assets/mcfriend/lang/ui_en.json";
    private static final Gson GSON = new Gson();
    private static volatile String код = "ru_ru";
    private static volatile Map<String, String> словарь;

    private Язык() {
    }

    /** Запомнить язык клиента (только на клиенте). */
    public static void установить(String язык) {
        if (язык == null || язык.isBlank()) {
            return;
        }
        String новый = язык.trim().toLowerCase(Locale.ROOT);
        if (!новый.equals(код)) {
            код = новый;
            McFriend.LOGGER.info("Боря: язык клиента — {}", новый);
        }
    }

    public static String код() {
        return код;
    }

    /** Английский ли язык этого клиента. Серверному коду это не нужно: см. {@link ЯзыкИгрока}. */
    public static boolean английский() {
        return английский(код);
    }

    /** Английский ли язык с таким кодом ({@code en_us}, {@code en_gb}…). */
    public static boolean английский(String код) {
        return код != null && код.toLowerCase(Locale.ROOT).startsWith("en");
    }

    /** Перевод для интерфейса клиента: по его языку. Русский и незнакомые строки не трогаем. */
    public static String т(String русский) {
        return английский() ? англ(русский) : русский;
    }

    /** Английский перевод строки из словаря, какой бы язык ни был выбран. Нет перевода — исходная строка. */
    public static String англ(String русский) {
        if (русский == null || русский.isEmpty()) {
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
