package net.donila.friend.storykit;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/** Only the public Workshop owns an HTTP client here. The host supplies private responses. */
final class StoryCatalog {
    record Card(String storyId, String title, String author, String version, String summary,
                String avatar, String cover, List<String> screenshots) {
        Card { screenshots = List.copyOf(screenshots); }
        boolean available() { return !title.isEmpty(); }

        List<String> media() {
            List<String> gallery = new ArrayList<>();
            if (!cover.isEmpty()) gallery.add(cover);
            for (String url : screenshots) if (!gallery.contains(url)) gallery.add(url);
            return List.copyOf(gallery);
        }
    }
    record Page(List<Card> items, String nextCursor) {
        Page { items = List.copyOf(items); }
    }

    private static final String ENDPOINT = "http://127.0.0.1:18080/v1/stories?limit=20&previewLocale=";
    private static final int PAGE_BYTES = 256 * 1024;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,127}");
    private static final Pattern FORMATTING = Pattern.compile("§[0-9a-fk-orxA-FK-ORX]?");
    private static final Pattern SPACE = Pattern.compile("[\\p{Cc}\\p{Cf}\\p{Z}]+");

    private StoryCatalog() {}

    static Page library(String json, String cursor) throws IOException {
        return page(bytes(json), cursor, true);
    }

    static Card added(String body, String storyId) throws IOException {
        try (var json = reader(bytes(body))) {
            Card result = entry(json);
            require(result.available() && result.storyId().equals(storyId) && json.peek() == JsonToken.END_DOCUMENT);
            return result;
        } catch (IllegalStateException malformed) {
            throw new IOException("Invalid library item", malformed);
        }
    }

    private static byte[] bytes(String body) throws IOException {
        require(body != null && body.length() <= PAGE_BYTES);
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        require(bytes.length <= PAGE_BYTES);
        return bytes;
    }

    static Page workshop(String language, String query, String cursor) throws IOException {
        require(language != null && language.length() <= 128
                && language.matches("[A-Za-z]{2,8}([-_][A-Za-z0-9]{1,8})*"));
        String locale = language.split("[-_]", 2)[0].toLowerCase(Locale.ROOT);
        String url = ENDPOINT + locale;
        if (query != null && !query.isBlank()) url += "&q=" + parameter(query.strip());
        if (cursor != null && !cursor.isEmpty()) url += "&cursor=" + parameter(cursor);
        return page(fetch(URI.create(url)), cursor, false);
    }

    private static Page page(byte[] bytes, String cursor, boolean library) throws IOException {
        try (var json = reader(bytes)) {
            require(json.peek() == JsonToken.BEGIN_OBJECT);
            json.beginObject();
            List<Card> items = null;
            boolean hasCursor = false;
            String next = null;
            while (json.hasNext()) {
                switch (json.nextName()) {
                    case "items" -> {
                        require(items == null && json.peek() == JsonToken.BEGIN_ARRAY);
                        items = new ArrayList<>();
                        json.beginArray();
                        while (json.hasNext()) {
                            require(items.size() < 20);
                            items.add(library ? entry(json) : card(json));
                        }
                        json.endArray();
                    }
                    case "nextCursor" -> {
                        require(!hasCursor);
                        hasCursor = true;
                        if (json.peek() == JsonToken.NULL) json.nextNull();
                        else {
                            next = string(json, 128);
                            require(!next.equals(cursor) && next.codePoints().noneMatch(Character::isISOControl));
                        }
                    }
                    default -> throw new IOException("Unexpected story page field");
                }
            }
            json.endObject();
            require(json.peek() == JsonToken.END_DOCUMENT && items != null && hasCursor);
            return new Page(items, next);
        } catch (IllegalStateException malformed) {
            throw new IOException("Invalid story page", malformed);
        }
    }

    private static String parameter(String value) throws IOException {
        require(value.codePointCount(0, value.length()) <= 128
                && value.codePoints().noneMatch(c -> Character.isISOControl(c)
                        || Character.getType(c) == Character.SURROGATE));
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static JsonReader reader(byte[] bytes) {
        return new JsonReader(new InputStreamReader(new ByteArrayInputStream(bytes),
                StandardCharsets.UTF_8.newDecoder()));
    }

    private static String identifier(JsonReader json, String previous) throws IOException {
        String value = string(json, 128);
        require(previous == null && ID.matcher(value).matches());
        return value;
    }

    private static Card entry(JsonReader json) throws IOException {
        require(json.peek() == JsonToken.BEGIN_OBJECT);
        json.beginObject();
        String id = null;
        Card card = null;
        boolean added = false, unavailable = false;
        while (json.hasNext()) {
            switch (json.nextName()) {
                case "storyId" -> id = identifier(json, id);
                case "addedAt" -> {
                    require(!added);
                    try {
                        Instant.parse(string(json, 64));
                    } catch (DateTimeParseException invalid) {
                        throw new IOException("Invalid library timestamp");
                    }
                    added = true;
                }
                case "card" -> {
                    require(card == null);
                    card = card(json);
                }
                case "reason" -> {
                    require(!unavailable && "unavailable".equals(string(json, 128)));
                    unavailable = true;
                }
                default -> throw new IOException("Unexpected library item field");
            }
        }
        json.endObject();
        require(added && id != null && unavailable == (card == null));
        if (unavailable) return new Card(id, "", "", "", "", "", "", List.of());
        require(id.equals(card.storyId()));
        return card;
    }

    private static Card card(JsonReader json) throws IOException {
        require(json.peek() == JsonToken.BEGIN_OBJECT);
        json.beginObject();
        String id = null, title = null, author = null, version = null, summary = null;
        String avatar = null, cover = null;
        List<String> screenshots = null;
        while (json.hasNext()) {
            switch (json.nextName()) {
                case "storyId" -> id = identifier(json, id);
                case "title" -> title = label(json, title, 96);
                case "author" -> author = label(json, author, 128);
                case "version" -> version = label(json, version, 128);
                case "summary" -> summary = label(json, summary, 360);
                case "avatar" -> {
                    require(avatar == null);
                    avatar = string(json, 2048);
                }
                case "cover" -> {
                    require(cover == null);
                    cover = string(json, 2048);
                }
                case "screenshots" -> {
                    require(screenshots == null && json.peek() == JsonToken.BEGIN_ARRAY);
                    screenshots = new ArrayList<>();
                    json.beginArray();
                    while (json.hasNext()) {
                        require(screenshots.size() < 12);
                        screenshots.add(string(json, 2048));
                    }
                    json.endArray();
                }
                default -> json.skipValue();
            }
        }
        json.endObject();
        require(id != null && title != null && author != null && version != null && summary != null);
        return new Card(id, title, author, version, summary,
                avatar == null ? "" : avatar, cover == null ? "" : cover,
                screenshots == null ? List.of() : screenshots);
    }

    private static String label(JsonReader json, String previous, int max) throws IOException {
        require(previous == null);
        String plain = FORMATTING.matcher(string(json, max)).replaceAll("");
        String text = SPACE.matcher(plain).replaceAll(" ").strip();
        require(!text.isEmpty());
        return text;
    }

    private static String string(JsonReader json, int max) throws IOException {
        require(json.peek() == JsonToken.STRING);
        String value = json.nextString();
        require(!value.isBlank() && value.codePointCount(0, value.length()) <= max
                && value.codePoints().noneMatch(c -> Character.getType(c) == Character.SURROGATE));
        return value;
    }

    private static void require(boolean valid) throws IOException {
        if (!valid) throw new IOException("Invalid story index");
    }

    // Public Workshop requests never include a cookie or installation credential.
    private static final class Workshop {
        static final HttpClient CLIENT = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY)
                .followRedirects(HttpClient.Redirect.NEVER).version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3)).build();
    }

    private static byte[] fetch(URI uri) throws IOException {
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json").GET().build();
        var pending = Workshop.CLIENT.sendAsync(request, ignored -> new LimitedPage());
        try {
            // Include the body in the deadline, even when headers arrived immediately.
            var response = pending.get(8, TimeUnit.SECONDS);
            String type = response.headers().firstValue("Content-Type").orElse("").split(";", 2)[0];
            if (response.statusCode() != 200 || !type.strip().equalsIgnoreCase("application/json"))
                throw new IOException("Workshop unavailable");
            return response.body();
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new IOException("Workshop interrupted", stopped);
        } catch (TimeoutException | ExecutionException failed) {
            throw new IOException("Workshop unavailable", failed);
        } finally {
            pending.cancel(true);
        }
    }

    /** Bound the actual stream, including responses without Content-Length. */
    private static final class LimitedPage implements HttpResponse.BodySubscriber<byte[]> {
        private final HttpResponse.BodySubscriber<byte[]> bytes = HttpResponse.BodySubscribers.ofByteArray();
        private Flow.Subscription upstream;
        private int remaining = PAGE_BYTES;

        public CompletionStage<byte[]> getBody() { return bytes.getBody(); }
        public void onSubscribe(Flow.Subscription subscription) {
            upstream = subscription;
            bytes.onSubscribe(subscription);
        }
        public void onNext(List<ByteBuffer> buffers) {
            for (ByteBuffer buffer : buffers) {
                remaining -= buffer.remaining();
                if (remaining < 0) {
                    upstream.cancel();
                    bytes.onError(new IOException("Workshop page too large"));
                    return;
                }
            }
            bytes.onNext(buffers);
        }
        public void onComplete() { bytes.onComplete(); }
        public void onError(Throwable error) { bytes.onError(error); }
    }
}
