package net.donila.friend.forge.hub;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/** Non-blocking, one per game client. Token rotation belongs to the existing Hub session. */
public final class PresenceClient implements AutoCloseable {
    private static final URI URI_CI = URI.create("wss://127.0.0.1:18443/v1/presence");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(8);

    public enum Status { OFF, CONNECTING, ONLINE, RETRYING, DENIED, EXPIRED, INCOMPATIBLE }
    public record Look(String name, String skin, String scarf, String shoulder, String earShape, boolean moving) {}

    // Build the default JVM TLS context off the game thread. No cookies, proxy, redirects or custom trust.
    private static final class Transport {
        static final HttpClient HTTP = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(CONNECT_TIMEOUT).followRedirects(HttpClient.Redirect.NEVER)
                .proxy(HttpClient.Builder.NO_PROXY).build();
    }

    private final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "MCFriend presence");
        thread.setDaemon(true);
        return thread;
    });
    private boolean started, closed;
    private Status status = Status.OFF;
    private String bearer, installation, host, endpoint;
    private int port, failures;
    private UUID self;
    private PresenceProtocol.Targets targets;
    private Connection current;
    private long retryAt;

    private static long now() { return System.nanoTime() / 1_000_000; }

    public synchronized Status status() { return status; }

    public synchronized Look look(UUID player) {
        return current == null ? null : current.protocol.look(player);
    }

    public void update(HubClient.Access access, String host, int port, UUID self, Set<UUID> visible,
                       boolean publish, boolean watch) {
        update(access, host, port, self, visible, publish, watch, true, true);
    }

    /** Visible players must be ordered by priority. The connection never sends UUIDs or the game address. */
    public synchronized void update(HubClient.Access access, String host, int port, UUID self, Set<UUID> visible,
                                    boolean publish, boolean watch, boolean showName, boolean showBadge) {
        if (closed) return;
        if (access == null || self == null || visible == null || !publish && !watch) {
            disconnect();
            return;
        }
        publish &= access.scopes().contains("presence:publish");
        watch &= access.scopes().contains("presence:read");
        if (!publish && !watch) {
            disconnect();
            status = Status.DENIED;
            return;
        }
        if (!self.equals(this.self) || !access.accessToken().equals(bearer)
                || !access.installationId().equals(installation) || !Objects.equals(this.host, host) || port != this.port) {
            disconnect();
            try {
                endpoint = PresenceTags.endpoint(host, port);
            } catch (IllegalArgumentException invalid) {
                return;
            }
            this.self = self;
            this.host = host;
            this.port = port;
            bearer = access.accessToken();
            installation = access.installationId();
            status = Status.CONNECTING;
            if (!started) {
                started = true;
                clock.scheduleWithFixedDelay(this::tick, 0, 250, TimeUnit.MILLISECONDS);
            }
        }
        List<UUID> players = new ArrayList<>();
        for (UUID player : visible) {
            if (player != null && !player.equals(self)) players.add(player);
            if (players.size() == 256) break;
        }
        PresenceProtocol.Targets next = new PresenceProtocol.Targets(List.copyOf(players), publish, watch,
                showName, showBadge);
        if (!next.equals(targets)) {
            if (status == Status.DENIED && targets != null
                    && (targets.publish() != publish || targets.watch() != watch)) {
                // A refreshed installation may retain just one of the two permissions.
                status = Status.CONNECTING;
            }
            targets = next;
            if (current != null && !current.protocol.permits(next)) {
                current.end(true);
                status = Status.DENIED;
            } else if (current != null) current.protocol.update(next);
        }
    }

    /** Invalidate an old TAB row immediately, even when its replacement has the same profile ID. */
    public synchronized void remove(UUID player) {
        if (targets == null || !targets.players().contains(player)) return;
        List<UUID> players = new ArrayList<>(targets.players());
        players.remove(player);
        targets = new PresenceProtocol.Targets(List.copyOf(players), targets.publish(), targets.watch(),
                targets.showName(), targets.showBadge());
        if (current != null) current.protocol.update(targets);
    }

    public synchronized void disconnect() {
        if (current != null) current.end(true);
        status = Status.OFF;
        bearer = installation = host = endpoint = null;
        self = null;
        targets = null;
        failures = 0;
    }

    @Override public synchronized void close() {
        closed = true;
        disconnect();
        clock.shutdownNow();
    }

    private synchronized void tick() {
        if (closed || targets == null) return;
        long time = now();
        if (current == null && (status == Status.CONNECTING || status == Status.RETRYING && time >= retryAt)) {
            status = Status.CONNECTING;
            current = new Connection();
            current.open(bearer);
        }
        Connection active = current;
        if (active != null) {
            try {
                active.protocol.tick(time);
            } catch (PresenceProtocol.Stop stop) {
                active.fail(stop.status, stop.retryMillis);
            } catch (RuntimeException invalid) {
                active.fail(Status.INCOMPATIBLE, 0);
            }
        }
    }

    // All state changes share the outer lock. Callbacks from a replaced socket cannot touch its successor.
    private final class Connection implements WebSocket.Listener {
        final PresenceProtocol protocol = new PresenceProtocol(endpoint, self, targets, this::send, now());
        final StringBuilder input = new StringBuilder();
        WebSocket socket;
        CompletableFuture<WebSocket> opening;
        CompletableFuture<WebSocket> sent;
        volatile boolean ended;
        int outstanding;

        void open(String token) {
            CompletableFuture.supplyAsync(() -> Transport.HTTP).thenCompose(http -> {
                synchronized (PresenceClient.this) {
                    if (ended) return CompletableFuture.completedFuture(null);
                    opening = http.newWebSocketBuilder().connectTimeout(CONNECT_TIMEOUT)
                            .subprotocols(PresenceTags.PROTOCOL)
                            .header("Authorization", "Bearer " + token)
                            .buildAsync(URI_CI, this);
                    return opening;
                }
            }).whenComplete((ws, error) -> {
                if (error == null) return;
                synchronized (PresenceClient.this) {
                    if (ended) return;
                    Throwable cause = error;
                    while (cause instanceof java.util.concurrent.CompletionException && cause.getCause() != null) {
                        cause = cause.getCause();
                    }
                    if (cause instanceof WebSocketHandshakeException handshake) {
                        var response = handshake.getResponse();
                        switch (response.statusCode()) {
                            case 401 -> fail(Status.EXPIRED, 0);
                            case 403 -> fail(Status.DENIED, 0);
                            case 101, 426 -> fail(Status.INCOMPATIBLE, 0);
                            default -> {
                                String after = response.headers().firstValue("Retry-After").orElse("");
                                fail(Status.RETRYING, after.matches("[0-9]{1,9}") ? Long.parseLong(after) * 1000 : 0);
                            }
                        }
                    } else fail(Status.RETRYING, 0);
                }
            });
        }

        @Override public void onOpen(WebSocket ws) {
            synchronized (PresenceClient.this) {
                if (ended) {
                    ws.abort();
                    return;
                }
                socket = ws;
                if (!PresenceTags.PROTOCOL.equals(ws.getSubprotocol())) {
                    fail(Status.INCOMPATIBLE, 0);
                    return;
                }
                sent = CompletableFuture.completedFuture(ws);
                ws.request(1);
            }
        }

        @Override public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            synchronized (PresenceClient.this) {
                if (ended) return null;
                try {
                    PresenceJson.require(data.length() <= PresenceJson.MAX_BYTES - input.length());
                    input.append(data);
                    if (last) {
                        String frame = input.toString();
                        input.setLength(0);
                        protocol.receive(frame, now());
                        if (!ended && protocol.ready()) status = Status.ONLINE;
                        if (!ended && protocol.acknowledged()) failures = 0;
                    }
                    if (!ended) ws.request(1);
                } catch (PresenceProtocol.Stop stop) {
                    fail(stop.status, stop.retryMillis);
                } catch (RuntimeException invalid) {
                    fail(Status.INCOMPATIBLE, 0);
                }
                return null;
            }
        }

        @Override public CompletionStage<?> onBinary(WebSocket ws, ByteBuffer data, boolean last) {
            synchronized (PresenceClient.this) {
                fail(Status.INCOMPATIBLE, 0);
                return null;
            }
        }

        @Override public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
            synchronized (PresenceClient.this) {
                Status next = switch (code) {
                    case 1002, 1003 -> Status.INCOMPATIBLE;
                    case 1008 -> Status.DENIED;
                    default -> Status.RETRYING;
                };
                fail(next, 0);
                return null;
            }
        }

        @Override public void onError(WebSocket ws, Throwable error) {
            synchronized (PresenceClient.this) { fail(Status.RETRYING, 0); }
        }

        private void send(String frame) {
            if (ended) return;
            if (++outstanding > 1024) throw new PresenceProtocol.Stop(Status.RETRYING, 0);
            // java.net.http permits only one outstanding text write. Chain, never wait on a network thread.
            sent = sent.thenCompose(ws -> ended ? CompletableFuture.completedFuture(ws) : ws.sendText(frame, true));
            sent.whenComplete((ws, problem) -> {
                synchronized (PresenceClient.this) {
                    outstanding--;
                    if (problem != null) fail(Status.RETRYING, 0);
                }
            });
        }

        void fail(Status next, long requestedDelay) {
            if (ended) return;
            end(false);
            status = next;
            if (next == Status.RETRYING) {
                int backoff = Math.min(30, 1 << failures);
                failures = Math.min(5, failures + 1);
                long delay = backoff * 1000L + ThreadLocalRandom.current().nextLong(1000);
                retryAt = now() + Math.max(delay, requestedDelay);
            }
        }

        void end(boolean graceful) {
            ended = true;
            current = null;
            if (socket == null) {
                if (opening != null) opening.cancel(true);
                return;
            }
            if (!graceful || sent == null || !protocol.ready()) {
                socket.abort();
                return;
            }
            sent.thenCompose(ws -> ws.sendText(PresenceJson.message("leave").toString(), true))
                    .thenCompose(ws -> ws.sendClose(WebSocket.NORMAL_CLOSURE, ""))
                    .orTimeout(2, TimeUnit.SECONDS)
                    .whenComplete((ws, problem) -> {
                        if (problem != null) socket.abort();
                    });
        }
    }
}
