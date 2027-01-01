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
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/** Blocking index reads for the world picker. Never opens a world, archive or cover URL. */
final class StoryCatalog {
    record Card(String title, String author, String version, String summary) {}
    record Page(List<Card> items, String nextCursor) {
        Page { items = List.copyOf(items); }
    }

    private static final String ENDPOINT = "http://127.0.0.1:18080/v1/stories?limit=20&previewLocale=";
    private static final int CARD_BYTES = 32 * 1024;
    private static final int PAGE_BYTES = 256 * 1024;
    private static final Pattern DIGEST = Pattern.compile("[a-f0-9]{64}");
    private static final Pattern FORMATTING = Pattern.compile("§[0-9a-fk-orxA-FK-ORX]?");
    private static final Pattern SPACE = Pattern.compile("[\\p{Cc}\\p{Cf}\\p{Z}]+");

    private StoryCatalog() {}

    static Page installed(Path gameDir) throws IOException {
        var items = new ArrayList<Card>();
        Path root = gameDir;
        for (String segment : List.of("boryasystem", "stories", "packages")) {
            if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) return new Page(items, null);
            root = root.resolve(segment);
        }
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) return new Page(items, null);
        try (var packages = Files.newDirectoryStream(root)) {
            for (Path dir : packages) {
                if (!DIGEST.matcher(dir.getFileName().toString()).matches()
                        || !Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) continue;
                try {
                    Path index = dir.resolve("card.json");
                    if (!file(dir.resolve("release.zip"), Long.MAX_VALUE) || !file(index, CARD_BYTES)) continue;
                    try (var stream = Files.newInputStream(index, LinkOption.NOFOLLOW_LINKS)) {
                        byte[] bytes = stream.readNBytes(CARD_BYTES + 1);
                        if (bytes.length > CARD_BYTES) continue;
                        try (var json = reader(bytes)) {
                            Card item = card(json);
                            require(json.peek() == JsonToken.END_DOCUMENT);
                            items.add(item);
                        }
                    }
                } catch (IOException | IllegalStateException damaged) {
                    // A broken index or a concurrent uninstall affects only this package.
                }
                if (items.size() == 512) break;
            }
        } catch (DirectoryIteratorException failed) {
            throw failed.getCause();
        }
        items.sort(Comparator.comparing(Card::title, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Card::author).thenComparing(Card::version));
        return new Page(items, null);
    }

    private static boolean file(Path path, long limit) throws IOException {
        var attrs = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        return attrs.isRegularFile() && attrs.size() > 0 && attrs.size() <= limit;
    }

    static Page workshop(String language, String query, String cursor) throws IOException {
        require(language != null && language.length() <= 128
                && language.matches("[A-Za-z]{2,8}([-_][A-Za-z0-9]{1,8})*"));
        String locale = language.split("[-_]", 2)[0].toLowerCase(Locale.ROOT);
        String url = ENDPOINT + locale;
        if (query != null && !query.isBlank()) url += "&q=" + parameter(query.strip());
        if (cursor != null && !cursor.isEmpty()) url += "&cursor=" + parameter(cursor);
        try (var json = reader(fetch(URI.create(url)))) {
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
                            items.add(card(json));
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

    private static Card card(JsonReader json) throws IOException {
        require(json.peek() == JsonToken.BEGIN_OBJECT);
        json.beginObject();
        String title = null, author = null, version = null, summary = null;
        while (json.hasNext()) {
            switch (json.nextName()) {
                case "title" -> title = label(json, title, 96);
                case "author" -> author = label(json, author, 128);
                case "version" -> version = label(json, version, 128);
                case "summary" -> summary = label(json, summary, 360);
                default -> json.skipValue();
            }
        }
        json.endObject();
        require(title != null && author != null && version != null && summary != null);
        return new Card(title, author, version, summary);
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

    // Local browsing does not need an HTTP client. This client has no cookie handler or credentials.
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
