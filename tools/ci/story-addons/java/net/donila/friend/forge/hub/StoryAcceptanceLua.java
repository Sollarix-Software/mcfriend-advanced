package net.donila.friend.forge.hub;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

/** CI only. No path, script, environment or credentials are taken from a map or account. */
final class StoryAcceptanceLua {
    private static final String SET = "state.set(\"lit\", true)";

    private StoryAcceptanceLua() {}

    private static String script(String body) {
        return "map.flag(\"lit\", false)\nmap.on(\"turn_on\", event.use(\"panel\"), function(e)\n"
                + "    " + body + "\nend)\n";
    }

    static CompletableFuture<Void> start(String kit) {
        return CompletableFuture.runAsync(() -> {
            try {
                rejectWrongReplies();
                if (!play(SET, null) || play("state.set('lit', false)", null)) {
                    throw new IOException("Wrong flag value");
                }
                if (!play("if io or os or debug or require or load or package or coroutine or _G "
                        + "or e.tick ~= 10 or e.data.role ~= 'player' or 21 * 2 ~= 42 then missing() end; " + SET, null)) {
                    throw new IOException("Invalid Lua environment");
                }
                registrationFailure("return (", "syntax");
                registrationFailure("\033Lua", "syntax");
                registrationFailure("while true do end", "budget_exceeded");
                registrationFailure("local n = 1", "registration");
                play(SET + "; missing()", "runtime");
                play(SET + "; " + SET, "runtime");
                play("while true do end", "budget_exceeded");
                play("local s='a'; for i=1,20 do s=s..s end", "memory");
                if (!play(SET, null)) throw new IOException("Could not recover");
                System.out.println("CI_LUA_PROBE_OK " + kit);
            } catch (Exception failure) {
                throw new CompletionException(failure);
            }
        });
    }

    static CompletableFuture<Void> worldFailure(String kit, CompletableFuture<Void> started,
                                                 CompletableFuture<Void> observed) {
        return CompletableFuture.runAsync(() -> {
            try {
                play(SET + "; while true do end", "budget_exceeded");
                try (var probe = new StoryAcceptanceLuaProbe(true)) {
                    probe.register(script(SET), null);
                    // The client must tick in this world while the isolated worker is alive.
                    // Synchronize before sending step, so slow rendering cannot extend its deadline.
                    started.complete(null);
                    observed.get(15, TimeUnit.SECONDS);
                    probe.expectTimeout();
                }
                System.out.println("CI_LUA_DISCARD_OK " + kit);
            } catch (Exception failure) {
                throw new CompletionException(failure);
            }
        });
    }

    static CompletableFuture<Boolean> worldSuccess(String kit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                boolean lit = play(SET, null);
                System.out.println("CI_LUA_PLAN " + kit + " lit=" + lit);
                return lit;
            } catch (Exception failure) {
                throw new CompletionException(failure);
            }
        });
    }

    private static boolean play(String body, String error) throws Exception {
        try (var probe = new StoryAcceptanceLuaProbe(false)) {
            probe.register(script(body), null);
            return probe.step(error);
        }
    }

    private static void registrationFailure(String source, String error) throws Exception {
        try (var probe = new StoryAcceptanceLuaProbe(false)) {
            probe.register(source, error);
        }
    }

    private static void rejectWrongReplies() throws IOException {
        for (int field = 0; field < 6; field++) {
            var bytes = ByteBuffer.allocate(26).putInt(0x424c0181).putInt(2).putInt(7).putInt(0).putInt(0)
                    .putInt(1).putShort((short) 0x7b7d);
            bytes.putInt(field * 4, -1);
            reject(bytes.array());
        }
        for (String invalid : new String[] {"{\"a\":1,\"a\":2}", "{}{}", "{\"a\":NaN}", "{\"a\":1}\n"}) {
            byte[] data = invalid.getBytes(StandardCharsets.UTF_8);
            reject(ByteBuffer.allocate(24 + data.length).putInt(0x424c0181).putInt(data.length)
                    .putInt(7).putInt(0).putInt(0).putInt(1).put(data).array());
        }
    }

    private static void reject(byte[] bytes) throws IOException {
        try {
            StoryAcceptanceLuaProbe.reply(new DataInputStream(new ByteArrayInputStream(bytes)), 0x81, 7, 0, 0, 1);
        } catch (IOException expected) {
            return;
        }
        throw new IOException("Accepted a corrupt or stale reply");
    }
}
