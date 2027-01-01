package net.donila.friend.forge.hub;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Blocking CI transport. The game calls it on a worker thread. */
public final class HubClient {
    static final String API = "http://127.0.0.1:18080/v1";
    public static final String VERIFICATION_URI = "http://127.0.0.1:4173/link";
    public static final List<String> SCOPES = List.of(
            "appearance:read", "appearance:write", "presence:read", "presence:publish",
            "settings:read", "settings:write", "relationship:read", "relationship:write",
            "library:read", "library:write");

    public record Link(String userCode, String deviceCode, String verificationUri, int expiresIn, int interval) {
        @Override public String toString() { return "Link[redacted]"; }
    }

    public record Access(String accessToken, String refreshToken, int expiresIn, String installationId,
                         List<String> scopes) {
        @Override public String toString() { return "Access[redacted]"; }
    }

    public record Device(String deviceId, String name, List<String> scopes, long revision) {}

    /** A null active preset means the account uses the default appearance. */
    public record Appearance(long appearanceRevision, String name, Preset active) {}

    /** Optional details stay null when the service omits them. */
    public record Preset(String id, String title, String skin, String scarf, String earShape, Boolean moving,
                         String shoulder) {}

    public static final class Failure extends IOException {
        private final int status;
        private final int retryAfter;

        private Failure(int status, String code, int retryAfter) {
            super(code);
            this.status = status;
            this.retryAfter = retryAfter;
        }

        public int status() { return status; }
        public String code() { return getMessage(); }
        public int retryAfter() { return retryAfter; }
    }

    public Link start(String name) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        JsonArray scopes = new JsonArray();
        SCOPES.forEach(scopes::add);
        body.add("scopes", scopes);
        return link(request("/device-links", body, null));
    }

    /** Request the complete desired set. The current credential remains usable until exchange. */
    public Link extension(Access access, long baseRevision, List<String> scopes) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("baseRevision", baseRevision);
        JsonArray desired = new JsonArray();
        scopes.forEach(desired::add);
        body.add("scopes", desired);
        JsonObject result = request("/device-links/extension", body, access.accessToken());
        if (revision(result, "baseRevision") != baseRevision) throw invalid();
        return link(result);
    }

    private static Link link(JsonObject result) throws IOException {
        String code = string(result, "user_code");
        if (!code.matches("[A-Z]{8}") || !VERIFICATION_URI.equals(string(result, "verification_uri"))) {
            throw invalid();
        }
        return new Link(code, string(result, "device_code"), VERIFICATION_URI,
                positiveInt(result, "expires_in"), positiveInt(result, "interval"));
    }

    public Access poll(Link link) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("device_code", link.deviceCode());
        return access(request("/device-links/token", body, null));
    }

    /** Single-use rotation. Never retry a refresh token after an uncertain outcome. */
    public Access refresh(Access old) throws IOException {
        JsonObject body = new JsonObject();
        body.addProperty("refresh_token", old.refreshToken());
        Access next = access(request("/device-tokens/refresh", body, null));
        if (!old.installationId().equals(next.installationId())
                || old.refreshToken().equals(next.refreshToken()) || old.accessToken().equals(next.accessToken())) {
            throw invalid();
        }
        return next;
    }

    public Device installation(Access access) throws IOException {
        JsonObject result = request("/me/installation", null, access.accessToken());
        if (!access.installationId().equals(string(result, "deviceId"))) throw invalid();
        return new Device(access.installationId(), string(result, "name"), scopes(result), revision(result, "revision"));
    }

    public Appearance appearance(Access access) throws IOException {
        JsonObject result = request("/me/appearance", null, access.accessToken());
        if (positiveInt(result, "schemaVersion") != 1) throw invalid();
        long revision = revision(result, "appearanceRevision");
        JsonObject appearance = object(result.get("appearance"));
        JsonElement name = appearance.get("name");
        if (name != null && (!name.isJsonPrimitive() || !name.getAsJsonPrimitive().isString())) throw invalid();
        String display = name == null ? "" : name.getAsString();
        JsonElement selected = appearance.get("activePresetId");
        JsonElement presets = appearance.get("presets");
        if (selected == null || presets == null || !presets.isJsonArray()) throw invalid();
        if (selected.isJsonNull()) return new Appearance(revision, display, null);

        String id = string(appearance, "activePresetId");
        Preset active = null;
        for (JsonElement entry : presets.getAsJsonArray()) {
            JsonObject item = object(entry);
            if (!id.equals(string(item, "id"))) continue;
            if (active != null) throw invalid();
            JsonObject ears = item.has("ears") ? object(item.get("ears")) : new JsonObject();
            JsonElement moving = ears.get("moving");
            if (moving != null && (!moving.isJsonPrimitive() || !moving.getAsJsonPrimitive().isBoolean())) {
                throw invalid();
            }
            active = new Preset(id, string(item, "title"), optional(item, "skin"), optional(item, "scarf"),
                    optional(ears, "shape"), moving == null ? null : moving.getAsBoolean(), optional(item, "shoulder"));
        }
        if (active == null) throw invalid();
        return new Appearance(revision, display, active);
    }

    private static JsonObject object(JsonElement value) throws IOException {
        if (value == null || !value.isJsonObject()) throw invalid();
        return value.getAsJsonObject();
    }

    private static String optional(JsonObject object, String key) throws IOException {
        return object.has(key) ? string(object, key) : null;
    }

    private static Access access(JsonObject result) throws IOException {
        if (!"Bearer".equals(string(result, "token_type"))) throw invalid();
        String bearer = string(result, "access_token");
        if (!bearer.matches("[a-zA-Z0-9._~+/-]+=*")) throw invalid();
        return new Access(bearer, string(result, "refresh_token"), positiveInt(result, "expires_in"),
                string(result, "installationId"), scopes(result));
    }

    private static List<String> scopes(JsonObject object) throws IOException {
        JsonElement list = object.get("scopes");
        if (list == null || !list.isJsonArray()) throw invalid();
        List<String> scopes = new ArrayList<>();
        for (JsonElement element : list.getAsJsonArray()) {
            if (!element.isJsonPrimitive() || !SCOPES.contains(element.getAsString())
                    || scopes.contains(element.getAsString())) throw invalid();
            scopes.add(element.getAsString());
        }
        return List.copyOf(scopes);
    }

    private static String string(JsonObject object, String key) throws IOException {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()
                || value.getAsString().isBlank()) throw invalid();
        return value.getAsString();
    }

    private static int positiveInt(JsonObject object, String key) throws IOException {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()
                || !value.getAsString().matches("[1-9][0-9]{0,8}")) throw invalid();
        return value.getAsInt();
    }

    private static long revision(JsonObject object, String key) throws IOException {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()
                || !value.getAsString().matches("[0-9]{1,16}") || value.getAsLong() > 9007199254740991L) {
            throw invalid();
        }
        return value.getAsLong();
    }

    private static IOException invalid() { return new IOException("invalid_hub_response"); }

    private static JsonObject request(String path, JsonObject body, String bearer) throws IOException {
        return request(path, body, bearer, body == null ? "GET" : "POST", 65536);
    }

    /** Only metadata from the account library can be requested by the story menu. */
    public String library(Access access, String method, String storyId, String query, String cursor,
                          String language) throws IOException {
        boolean listing = "GET".equals(method);
        if (!access.scopes().contains(listing ? "library:read" : "library:write")) {
            throw new Failure(403, "scope_required", 0);
        }
        String path = "/me/library";
        if (listing) {
            if (storyId != null) throw invalid();
            path += "?limit=20";
            if (language != null) {
                if (!language.matches("[A-Za-z]{2,8}([-_][A-Za-z0-9]{1,8})*")) throw invalid();
                path += "&previewLocale=" + language.split("[-_]", 2)[0].toLowerCase(java.util.Locale.ROOT);
            }
            if (query != null && !query.isBlank()) path += "&q=" + encode(query.strip());
            if (cursor != null && !cursor.isEmpty()) path += "&cursor=" + encode(cursor);
        } else {
            if (!("PUT".equals(method) || "DELETE".equals(method)) || storyId == null ||
                    !storyId.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}") || query != null || cursor != null) throw invalid();
            path += "/" + storyId;
        }
        return request(path, null, access.accessToken(), method, 256 * 1024).toString();
    }

    private static String encode(String value) throws IOException {
        if (value.codePointCount(0, value.length()) > 128 || value.codePoints().anyMatch(Character::isISOControl)) throw invalid();
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static JsonObject request(String path, JsonObject body, String bearer, String method, int limit) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(API + path).openConnection(Proxy.NO_PROXY);
        try {
            connection.setRequestMethod(method);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(5000);
            connection.setRequestProperty("Accept", "application/json");
            if (bearer != null) connection.setRequestProperty("Authorization", "Bearer " + bearer);
            if (body != null) {
                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(bytes.length);
                connection.setRequestProperty("Content-Type", "application/json");
                try (var out = connection.getOutputStream()) {
                    out.write(bytes);
                }
            }

            int status = connection.getResponseCode();
            if (method.equals("DELETE")) {
                if (status == 204) return new JsonObject();
                if (status == 200) throw invalid();
            }
            try (InputStream stream = status == 200 ? connection.getInputStream() : connection.getErrorStream()) {
                if (status != 200) {
                    String code = "hub_error";
                    if (stream != null) {
                        try {
                            String value = string(read(stream), "code");
                            code = switch (value) {
                                case "authorization_pending", "slow_down", "access_denied", "expired_token",
                                     "authentication_required", "rate_limited", "temporarily_unavailable",
                                     "revision_conflict", "validation_failed", "scope_required" -> value;
                                default -> code;
                            };
                        } catch (IOException ignored) {
                            // Even a bodyless 401 must invalidate the local session.
                        }
                    }
                    throw new Failure(status, code, Math.max(0, connection.getHeaderFieldInt("Retry-After", 0)));
                }
                return read(stream, limit);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static JsonObject read(InputStream stream) throws IOException {
        return read(stream, 65536);
    }

    private static JsonObject read(InputStream stream, int limit) throws IOException {
        byte[] bytes = stream.readNBytes(limit + 1);
        if (bytes.length > limit) throw invalid();
        try {
            return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException malformed) {
            throw invalid();
        }
    }
}
