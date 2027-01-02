package net.donila.friend.forge.hub;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

/** CI only. No path, script, environment or credentials are taken from a map or account. */
final class StoryAcceptanceLua {
    private static final String WORKER = System.getenv("MCFRIEND_LUA_PROBE");
    private static final byte[] READY = "READY\n".getBytes(StandardCharsets.US_ASCII);

    private StoryAcceptanceLua() {}

    static CompletableFuture<Void> start(String kit) {
        return CompletableFuture.runAsync(() -> {
            try {
                if (WORKER == null || !Path.of(WORKER).isAbsolute()) throw new IOException("Missing Lua probe");
                expect("local n = 21; return n * 2", "OK 42");
                expect("if io or os or debug or require or load or package or coroutine or _G then return 0 end return 1", "OK 1");
                expect("return missing()", "ERROR runtime");
                expect("return (", "ERROR syntax");
                expect("\033Lua", "ERROR syntax");
                expect("while true do end", "ERROR budget");
                expect("local s='a'; for i=1,20 do s=s..s end; return 42", "ERROR memory");
                expect("return 42", "OK 42");
                System.out.println("CI_LUA_PROBE_OK " + kit);
            } catch (Exception failure) {
                throw new CompletionException(failure);
            }
        });
    }

    private static void expect(String text, String expected) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(WORKER);
        builder.environment().clear();
        Process process = builder.start();
        try {
            var output = process.getInputStream();
            var ready = CompletableFuture.supplyAsync(() -> {
                try { return output.readNBytes(READY.length); }
                catch (IOException e) { throw new CompletionException(e); }
            });
            if (!java.util.Arrays.equals(ready.get(2, TimeUnit.SECONDS), READY)) {
                throw new IOException("Isolation unavailable");
            }
            // Fixed, tiny input fits a pipe. Never wait for process I/O on the game thread.
            long started = System.nanoTime();
            try (var input = process.getOutputStream()) {
                input.write(text.getBytes(StandardCharsets.UTF_8));
            }
            if (!process.waitFor(250, TimeUnit.MILLISECONDS)) throw new IOException("Worker timed out");
            String response = new String(output.readNBytes(65), StandardCharsets.US_ASCII);
            if (process.exitValue() != 0 || !response.equals(expected + "\n")) {
                throw new IOException("Expected " + expected + ", got " + response + " exit=" + process.exitValue());
            }
            System.out.println("CI_LUA_RESULT " + expected + " elapsed_us=" + (System.nanoTime() - started) / 1000);
        } finally {
            if (process.isAlive()) process.destroyForcibly();
            if (!process.waitFor(2, TimeUnit.SECONDS)) throw new IOException("Worker did not terminate");
            process.getInputStream().close();
            process.getErrorStream().close();
            process.getOutputStream().close();
        }
    }
}
