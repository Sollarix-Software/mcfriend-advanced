package net.donila.friend.mind;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.io.ByteArrayOutputStream;

public final class Llm {
    private static final int MAX_PENDING_REQUESTS = 8;
    private static final int MAX_RESPONSE_BYTES = 256 * 1024;

    private static final ExecutorService POOL = new ThreadPoolExecutor(
        1, 1, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(MAX_PENDING_REQUESTS),
        runnable -> {
            Thread thread = new Thread(runnable, "mcfriend-mind");
            thread.setDaemon(true);
            return thread;
        },
        new ThreadPoolExecutor.AbortPolicy()
    );

    private Llm() {
    }

    public static CompletableFuture<String> ask(Llm.Settings settings, String system, String user) {
        return CompletableFuture.supplyAsync(() -> call(settings, system, user), POOL);
    }

    private static String call(Llm.Settings settings, String system, String user) {
        byte[] body = buildBody(settings, system, user).getBytes(StandardCharsets.UTF_8);
        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection)URI.create(settings.url()).toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setInstanceFollowRedirects(false);
            connection.setDoOutput(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(Math.max(1, Math.min(120, settings.timeoutSeconds())) * 1000);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            String apiKey = settings.apiKey();
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + apiKey);
            }
            connection.setFixedLengthStreamingMode(body.length);

            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }

            int code = connection.getResponseCode();
            if (code != 200) {
                throw new Llm.LlmUnavailable("модель ответила кодом " + code);
            } else {
                return extractText(read(connection.getInputStream()));
            }
        } catch (Llm.LlmUnavailable e) {
            throw e;
        } catch (Exception e) {
            throw new Llm.LlmUnavailable("не достучался до модели");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String read(InputStream in) throws Exception {
        if (in == null) {
            return "";
        }

        try (InputStream stream = in) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                if (bytes.size() + count > MAX_RESPONSE_BYTES) {
                    throw new LlmUnavailable("ответ модели больше " + MAX_RESPONSE_BYTES + " байт");
                }
                bytes.write(buffer, 0, count);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String buildBody(Llm.Settings settings, String system, String user) {
        JsonArray messages = new JsonArray();
        messages.add(message("system", system));
        messages.add(message("user", user));
        JsonObject root = new JsonObject();
        root.addProperty("model", settings.model());
        root.addProperty("temperature", settings.temperature());
        root.addProperty("max_tokens", settings.maxTokens());
        root.addProperty("stream", false);
        root.add("messages", messages);
        return root.toString();
    }

    private static JsonObject message(String role, String content) {
        JsonObject m = new JsonObject();
        m.addProperty("role", role);
        m.addProperty("content", content);
        return m;
    }

    private static String extractText(String json) {
        try {
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            JsonArray choices = root.getAsJsonArray("choices");
            if (choices != null && choices.size() > 0) {
                String text = choices.get(0).getAsJsonObject().getAsJsonObject("message").get("content").getAsString();
                return tidy(text);
            } else {
                throw new Llm.LlmUnavailable("модель вернула пустой ответ");
            }
        } catch (Llm.LlmUnavailable e) {
            throw e;
        } catch (Exception e) {
            throw new Llm.LlmUnavailable("не разобрал ответ модели");
        }
    }

    private static String tidy(String raw) {
        String text = raw.trim();

        while (text.length() > 1 && (text.startsWith("\"") && text.endsWith("\"") || text.startsWith("«") && text.endsWith("»") || text.startsWith("“") && text.endsWith("”"))) {
            text = text.substring(1, text.length() - 1).trim();
        }

        while (text.startsWith("—") || text.startsWith("–") || text.startsWith("-")) {
            text = text.substring(1).trim();
        }

        return text;
    }

    public static class LlmUnavailable extends RuntimeException {
        public LlmUnavailable(String message) {
            super(message);
        }

        public LlmUnavailable(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public record Settings(String url, String model, double temperature, int maxTokens, int timeoutSeconds, String apiKey) {
        public boolean matches(Settings other) {
            return java.util.Objects.equals(url, other.url()) && java.util.Objects.equals(model, other.model())
                    && java.util.Objects.equals(apiKey, other.apiKey()) && temperature == other.temperature()
                    && maxTokens == other.maxTokens() && timeoutSeconds == other.timeoutSeconds();
        }
    }
}
