package net.donila.friend.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.donila.friend.McFriend;

abstract class TraceStamp<W, U, P, S> {
    enum Colour { GOLD, YELLOW, GRAY, DARK_GRAY, RED, GREEN }

    abstract void say(U player, String text, Colour colour);
    abstract UUID id(U player);
    abstract S state(JsonObject block);
    abstract void set(W level, P point, S block);
    abstract void glass(W level, P point, boolean start);
    abstract int x(P point);
    abstract int y(P point);
    abstract int z(P point);
    abstract P pos(int x, int y, int z);

    private static final Path FOLDER = java.nio.file.Paths.get("Z:/polygon/следы");
    private static final Map<UUID, Integer> PICKED = new HashMap<>();
    private static final int MAX_BLOCKS = 20000;

    final void use(W level, U player, P where, boolean cycle) {
        List<Path> worlds = worlds(player);
        if (worlds.isEmpty()) return;
        if (cycle) next(player, worlds);
        else put(level, player, worlds.get(pick(player, worlds)), where);
    }

    final void list(U user) {
        List<Path> worlds = worlds(user);
        if (worlds.isEmpty()) return;
        int now = pick(user, worlds);
        say(user, "Оттиск. Выбран: " + name(worlds.get(now)), Colour.GOLD);

        for (int i = 0; i < worlds.size(); i++) {
            say(user, (i == now ? "  > " : "    ") + name(worlds.get(i)), i == now ? Colour.YELLOW : Colour.GRAY);
        }

        say(user, "тычок по блоку — поставить, шифт-тычок — следующий", Colour.DARK_GRAY);
    }

    private void put(W level, U player, Path file, P where) {
        JsonObject root;
        try {
            root = new JsonParser().parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            say(player, "не прочёлся файл: " + e.getMessage(), Colour.RED);
            return;
        }

        JsonArray blocks = root.getAsJsonObject("мир").getAsJsonArray("блоки");
        if (blocks.size() > MAX_BLOCKS) {
            say(player, "слишком большой мир: " + blocks.size() + " блоков, предел 20000", Colour.RED);
        } else {
            int lowX = Integer.MAX_VALUE;
            int lowY = Integer.MAX_VALUE;
            int lowZ = Integer.MAX_VALUE;

            for (JsonElement each : blocks) {
                JsonArray at = each.getAsJsonObject().getAsJsonArray("м");
                lowX = Math.min(lowX, at.get(0).getAsInt());
                lowY = Math.min(lowY, at.get(1).getAsInt());
                lowZ = Math.min(lowZ, at.get(2).getAsInt());
            }

            int shiftX = x(where) - lowX;
            int shiftY = y(where) - lowY;
            int shiftZ = z(where) - lowZ;
            int placed = 0;
            int failed = 0;

            for (JsonElement each : blocks) {
                JsonObject block = each.getAsJsonObject();
                JsonArray at = block.getAsJsonArray("м");
                P to = pos(at.get(0).getAsInt() + shiftX, at.get(1).getAsInt() + shiftY, at.get(2).getAsInt() + shiftZ);
                S state = state(block);
                if (state == null) {
                    failed++;
                } else {
                    set(level, to, state);
                    placed++;
                }
            }

            mark(level, root, "старт", shiftX, shiftY, shiftZ, true);
            mark(level, root, "цель", shiftX, shiftY, shiftZ, false);
            say(player, "Поставлен «" + name(file) + "»: блоков " + placed + (failed > 0 ? ", не понял " + failed : ""), Colour.GREEN);
            say(player, "зелёный столбик — начало, красный — цель", Colour.GRAY);
            McFriend.LOGGER.info("Оттиск: {} — {} блоков в {}", new Object[]{name(file), placed, where});
        }
    }

    private void mark(W level, JsonObject root, String which, int dx, int dy, int dz, boolean start) {
        JsonObject search = root.getAsJsonObject("поиск");
        if (search == null || !search.has(which)) return;
        JsonArray at = search.getAsJsonArray(which);
        for (int up = 0; up < 3; up++) {
            P point = pos(at.get(0).getAsInt() + dx, at.get(1).getAsInt() + dy + up, at.get(2).getAsInt() + dz);
            glass(level, point, start);
        }
    }

    private List<Path> worlds(U player) {
        List<Path> out = new ArrayList<>();

        try (Stream<Path> list = Files.list(FOLDER)) {
            list.filter(each -> {
                String name = each.getFileName().toString();
                return name.startsWith("след-") && name.endsWith(".json");
            }).sorted().forEach(out::add);
        } catch (IOException e) {
            say(player, "не читается папка " + FOLDER + ": " + e.getMessage(), Colour.RED);
        }

        if (out.isEmpty()) {
            say(player, "в " + FOLDER + " нет ни одного следа", Colour.RED);
        }

        return out;
    }

    private int pick(U player, List<Path> worlds) {
        return PICKED.getOrDefault(id(player), 0) % worlds.size();
    }

    private void next(U player, List<Path> worlds) {
        int now = (pick(player, worlds) + 1) % worlds.size();
        PICKED.put(id(player), now);
        say(player, "Оттиск: выбран «" + name(worlds.get(now)) + "»", Colour.YELLOW);
    }

    private static String name(Path file) {
        String full = file.getFileName().toString();
        return full.substring("след-".length(), full.length() - ".json".length());
    }

}
