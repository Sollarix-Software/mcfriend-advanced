package net.donila.friend.forge.hub;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Only the local, dedicated CI endpoint is trusted with the installation credential. */
final class HubMemoryWire {
    static final class Refusal extends IOException {
        final int status;
        final int retry;
        Refusal(int status, int retry) {
            super("cloud_" + status);
            this.status = status;
            this.retry = retry;
        }
    }

    private static final HttpClient CLIENT = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY)
            .connectTimeout(Duration.ofSeconds(3)).version(HttpClient.Version.HTTP_1_1)
            .followRedirects(HttpClient.Redirect.NEVER).build();

    static JsonObject call(HubClient.Access access, String method, String path, JsonObject body) throws IOException {
        var builder = HttpRequest.newBuilder(URI.create(HubClient.API + "/me/" + path))
                .header("Accept", "application/json").timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + access.accessToken());
        if (body != null) {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body.toString()));
        }
        try {
            var response = CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
            try (var in = response.body()) {
                int status = response.statusCode();
                if (status == 204 && path.equals("sync/ack")) return new JsonObject();
                if (status != 200) {
                    int retry = response.headers().firstValue("Retry-After").filter(v -> v.matches("[0-9]{1,5}"))
                            .map(Integer::parseInt).orElse(0);
                    throw new Refusal(status, retry);
                }
                byte[] data = in.readNBytes(65537);
                if (data.length > 65536) throw new IOException("cloud_response_too_large");
                JsonObject result = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
                if (path.equals("sync/capabilities") && result.has("settings")) {
                    result.addProperty("writeRevision", response.headers().firstValueAsLong("X-Settings-Revision").orElse(-1));
                }
                return result;
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new IOException("cloud_interrupted");
        } catch (RuntimeException invalid) {
            throw new IOException("invalid_cloud_response");
        }
    }
}
