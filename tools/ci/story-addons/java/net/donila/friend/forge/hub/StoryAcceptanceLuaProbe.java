package net.donila.friend.forge.hub;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** CI parent for a single BL v1 play session. No calls from the Minecraft thread. */
final class StoryAcceptanceLuaProbe implements AutoCloseable {
    private static final String WORKER = System.getenv("MCFRIEND_LUA_PROBE");
    private static final int VM = 1 << 20;
    private static final AtomicInteger RUNS = new AtomicInteger(6);
    private static final Gson JSON = new Gson();
    private static final String INIT = """
            {"api":"borya.v1","lua":"5.4","mode":"play","vmLimit":1048576}""";
    private static final String SEAL = """
            {"files":1,"objects":{"panel":{"kind":"object","type":"button"}}}""";
    private static final String STEP = """
            {"handler":"turn_on","event":{"kind":"use","target":"panel","data":{"role":"player"}},
             "state":{"lit":false},"world":{"panel":{"powered":true}},
             "instructionsLeft":100000,"microsLeft":5000,"vmLimit":1048576}""";

    private final int run = RUNS.incrementAndGet();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Process process;
    private final DataInputStream replies;
    private final DataOutputStream commands;
    private int request;

    StoryAcceptanceLuaProbe(boolean stall) throws IOException {
        if (WORKER == null || !Path.of(WORKER).isAbsolute()) throw new IOException("Missing Lua probe");
        var builder = new ProcessBuilder(stall ? List.of(WORKER, "--stall-on-step") : List.of(WORKER));
        builder.environment().clear();
        process = builder.start();
        replies = new DataInputStream(process.getInputStream());
        commands = new DataOutputStream(process.getOutputStream());
    }

    void register(String text, String expectedFailure) throws Exception {
        exchange(1, INIT, null);
        JsonObject source = new JsonObject();
        source.addProperty("file", "scripts/main.lua");
        source.addProperty("text", text);
        exchange(2, JSON.toJson(source), null);
        var body = exchange(3, SEAL, expectedFailure);
        if (expectedFailure != null) {
            finish();
            return;
        }
        check(JsonParser.parseString("[\"lit\",\"turn_on\"]").equals(body.remove("declarations")), "Wrong registry");
        usage(body);
    }

    boolean step(String expectedFailure) throws Exception {
        var body = exchange(4, STEP, expectedFailure);
        if (expectedFailure != null) {
            finish();
            return false;
        }
        check(body.keySet().equals(Set.of("calls", "usage", "result")) && body.get("result").isJsonNull(),
                "Unexpected continuation");
        usage(body.getAsJsonObject("usage"));
        var calls = body.getAsJsonArray("calls");
        check(calls.size() == 1, "Missing or duplicate call");
        var call = calls.get(0).getAsJsonObject();
        check(call.keySet().equals(Set.of("name", "args")) && new JsonPrimitive("state.set").equals(call.get("name")),
                "Disallowed action");
        var args = call.getAsJsonArray("args");
        check(args.size() == 2 && new JsonPrimitive("lit").equals(args.get(0))
                && args.get(1).getAsJsonPrimitive().isBoolean(), "Invalid state.set arguments");
        boolean value = args.get(1).getAsBoolean();
        exchange(6, "{}", null);
        finish();
        return value;
    }

    void expectTimeout() throws Exception {
        try {
            step(null);
            throw new IOException("Stalled worker replied");
        } catch (TimeoutException expected) {
            check(process.isAlive() && request == 4, "Expected a blocked call");
            terminate();
            System.out.println("CI_LUA_WATCHDOG_OK run=" + run);
        }
    }

    private void usage(JsonObject values) throws IOException {
        check(values.keySet().equals(Set.of("instructions", "vmBytes", "activeMicros")), "Invalid metrics");
        for (var entry : values.entrySet()) {
            check(entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isNumber(),
                    "Non-integer metric");
        }
        check(values.get("instructions").getAsInt() > 0 && values.get("instructions").getAsInt() <= 20_000
                && values.get("vmBytes").getAsInt() > 0 && values.get("vmBytes").getAsInt() <= VM
                && values.get("activeMicros").getAsInt() < 5000, "Over budget");
        System.out.println("CI_LUA_USAGE run=" + run + " request=" + request + " " + values);
    }

    private JsonObject exchange(int code, String json, String error) throws Exception {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        check(body.length >= 2 && body.length <= VM, "Frame too large");
        int tick = code == 4 ? 10 : 0;
        int step = code == 4 ? 1 : 0;
        int serial = ++request;
        long start = System.nanoTime();
        long limit = TimeUnit.MILLISECONDS.toNanos(code == 4 ? 250 : 2000);
        // Keep writes and reads under the same deadline. On timeout, close() kills the
        // process before closing its streams to release even a thread blocked in read.
        var sent = new AtomicBoolean();
        var future = io.submit(() -> {
            commands.writeInt(0x424c0100 | code);
            commands.writeInt(body.length);
            commands.writeInt(run);
            commands.writeInt(tick);
            commands.writeInt(step);
            commands.writeInt(serial);
            commands.write(body);
            commands.flush();
            sent.set(true);
            return reply(replies, error == null ? 0x80 | code : 0xff, run, tick, step, serial);
        });
        JsonObject result;
        try {
            result = future.get(limit - (System.nanoTime() - start), TimeUnit.NANOSECONDS);
        } catch (TimeoutException timeout) {
            // Queueing or writing too slowly does not demonstrate a blocked worker.
            check(sent.get() && !future.isDone(), "Timeout outside a pending reply");
            throw timeout;
        }
        long elapsed = System.nanoTime() - start;
        check(elapsed <= limit, "Late Lua reply");
        if (error != null) {
            check(result.size() == 1 && new JsonPrimitive(error).equals(result.get("reason")), "Expected " + error);
        } else if (code != 3 && code != 4) {
            check(result.size() == 0, "Unexpected response body");
        }
        System.out.println("CI_LUA_RESULT run=" + run + " request=" + serial + " elapsed_us=" + elapsed / 1000
                + " result=" + (error == null ? "ok" : error));
        return result;
    }

    static JsonObject reply(DataInputStream in, int code, int run, int tick, int step, int request) throws IOException {
        check(in.readInt() == (0x424c0100 | code), "Wrong BL header");
        int size = in.readInt();
        check(size >= 2 && size <= VM, "Invalid BL length");
        check(in.readInt() == run && in.readInt() == tick && in.readInt() == step && in.readInt() == request,
                "Response belongs to another request");
        byte[] bytes = new byte[size];
        in.readFully(bytes);
        String json = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        check(json.charAt(0) == '{' && json.endsWith("}"), "Expected JSON object");
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            var value = read(reader, 0);
            check(reader.peek() == JsonToken.END_DOCUMENT && value.isJsonObject(), "Trailing content");
            return value.getAsJsonObject();
        }
    }

    private static JsonElement read(JsonReader reader, int depth) throws IOException {
        return switch (reader.peek()) {
            case BEGIN_OBJECT -> {
                check(depth < 16, "Too deep");
                JsonObject obj = new JsonObject();
                reader.beginObject();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    check(!obj.has(name), "Duplicate key");
                    obj.add(name, read(reader, depth + 1));
                }
                reader.endObject();
                yield obj;
            }
            case BEGIN_ARRAY -> {
                check(depth < 16, "Too deep");
                JsonArray array = new JsonArray();
                reader.beginArray();
                while (reader.hasNext()) array.add(read(reader, depth + 1));
                reader.endArray();
                yield array;
            }
            case BOOLEAN -> new JsonPrimitive(reader.nextBoolean());
            case STRING -> new JsonPrimitive(reader.nextString());
            case NULL -> { reader.nextNull(); yield JsonNull.INSTANCE; }
            case NUMBER -> {
                String digits = reader.nextString();
                check(digits.matches("[0-9]{1,8}"), "Expected bounded unsigned integer");
                yield new JsonPrimitive(Integer.parseInt(digits));
            }
            default -> throw new IOException("Invalid response");
        };
    }

    private static void check(boolean ok, String reason) throws IOException {
        if (!ok) throw new IOException(reason);
    }

    private void finish() throws Exception {
        check(process.waitFor(2, TimeUnit.SECONDS) && process.exitValue() == 0 && replies.read() == -1,
                "Unexpected worker exit or unsolicited output");
    }

    private void terminate() throws InterruptedException, IOException {
        if (process.isAlive()) process.destroyForcibly();
        check(process.waitFor(2, TimeUnit.SECONDS), "Worker did not terminate");
    }

    @Override public void close() throws Exception {
        try {
            terminate();
        } finally {
            io.shutdownNow();
            replies.close();
            commands.close();
            process.getErrorStream().close();
        }
    }
}
