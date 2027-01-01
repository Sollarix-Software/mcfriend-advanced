package net.donila.friend.forge.hub;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Reject malformed and ambiguous messages before changing any route. */
final class PresenceJson {
    static final int MAX_BYTES = 64 * 1024;

    private PresenceJson() {}

    static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException("Invalid presence frame");
    }

    static JsonObject parse(String text) {
        require(text.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES);
        try (JsonReader input = new JsonReader(new StringReader(text))) {
            JsonElement value = value(input, 0);
            require(value.isJsonObject() && input.peek() == JsonToken.END_DOCUMENT);
            return value.getAsJsonObject();
        } catch (IOException error) {
            throw new IllegalArgumentException("Malformed presence JSON");
        }
    }

    private static JsonElement value(JsonReader input, int depth) throws IOException {
        require(depth <= 4);
        return switch (input.peek()) {
            case BEGIN_OBJECT -> {
                JsonObject object = new JsonObject();
                input.beginObject();
                while (input.hasNext()) {
                    String key = input.nextName();
                    require(!object.has(key) && object.size() < 16);
                    object.add(key, value(input, depth + 1));
                }
                input.endObject();
                yield object;
            }
            case BEGIN_ARRAY -> {
                // In this direction only welcome.grants can be an array.
                JsonArray array = new JsonArray();
                input.beginArray();
                while (input.hasNext()) {
                    require(array.size() < 2);
                    array.add(value(input, depth + 1));
                }
                input.endArray();
                yield array;
            }
            case STRING -> new JsonPrimitive(input.nextString());
            case BOOLEAN -> new JsonPrimitive(input.nextBoolean());
            case NUMBER -> {
                String digits = input.nextString();
                require(digits.matches("[0-9]{1,16}"));
                yield new JsonPrimitive(Long.parseLong(digits));
            }
            default -> throw new IllegalArgumentException("Unsupported JSON value");
        };
    }

    static JsonObject message(String type) {
        JsonObject object = new JsonObject();
        object.addProperty("type", type);
        return object;
    }

    static void fields(JsonObject object, String... allowed) {
        require(List.of(allowed).containsAll(object.keySet()));
    }

    static JsonObject object(JsonObject parent, String key) {
        require(parent.has(key) && parent.get(key).isJsonObject());
        return parent.getAsJsonObject(key);
    }

    static String id(JsonObject object, String key) {
        return string(object.get(key));
    }

    static String string(JsonElement value) {
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString());
        String result = value.getAsString();
        require(!result.isBlank() && result.codePointCount(0, result.length()) <= 128);
        require(result.codePoints().noneMatch(c -> Character.isISOControl(c)
                || Character.getType(c) == Character.SURROGATE));
        return result;
    }

    static boolean flag(JsonObject object, String key) {
        JsonElement value = object.get(key);
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean());
        return value.getAsBoolean();
    }

    static long number(JsonObject object, String key, long minimum) {
        JsonElement value = object.get(key);
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber());
        long n = value.getAsLong();
        require(n >= minimum && n <= 9_007_199_254_740_991L);
        return n;
    }

    static String option(JsonObject object, String key, String... choices) {
        String result = id(object, key);
        require(List.of(choices).contains(result));
        return result;
    }

    static PresenceClient.Look appearance(JsonObject frame) {
        JsonObject look = object(frame, "appearance");
        fields(look, "skin", "name", "scarf", "shoulder", "ears", "badge");
        String skin = option(look, "skin", "black", "ginger", "silver", "calico", "siamese", "tuxedo");
        String name = look.has("name") ? id(look, "name") : "";
        require(name.codePointCount(0, name.length()) <= 24 && name.indexOf('§') < 0
                && name.codePoints().noneMatch(c -> Character.getType(c) == Character.FORMAT));
        String scarf = look.has("scarf") ? option(look, "scarf", "none", "red", "orange", "yellow",
                "lime", "cyan", "blue", "purple", "pink", "white", "black") : "orange";
        String shoulder = look.has("shoulder") ? option(look, "shoulder", "left", "right") : "left";
        String shape = "auto";
        boolean moving = true;
        if (look.has("ears")) {
            JsonObject ears = object(look, "ears");
            fields(ears, "shape", "moving");
            shape = option(ears, "shape", "none", "auto", "classic", "small", "large", "folded",
                    "tufted", "fluffy", "bent", "notched");
            if (ears.has("moving")) moving = flag(ears, "moving");
        }
        if (look.has("badge")) {
            JsonObject badge = object(look, "badge");
            fields(badge, "id", "storyId");
            id(badge, "id");
            id(badge, "storyId");
        }
        return new PresenceClient.Look(name, skin, scarf, shoulder, shape, moving);
    }
}
