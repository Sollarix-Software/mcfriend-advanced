package net.donila.friend.forge.hub;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** All state transitions run on the Minecraft thread. Secrets live only in this process. */
final class HubSession {
    enum Status {
        READY, REQUESTING, WAITING, SLOW, DENIED, EXPIRED, UNAVAILABLE, LIMITED,
        CHECKING, CONNECTED, THROTTLED, OFFLINE, REVOKED, RELINK, FORGOTTEN
    }

    private final HubClient api = new HubClient();
    private final Executor game;
    private HubClient.Link link;
    private HubClient.Access access;
    private HubClient.Device device;
    private HubClient.Appearance appearance;
    private Status status = Status.READY;
    private boolean busy;
    private long generation;
    private long expiresAt;
    private long nextRequest;
    private int interval;

    HubSession(Executor game) { this.game = game; }

    Status status() { return status; }
    HubClient.Access access() { return access; }
    boolean renewing() { return paired() && now() >= expiresAt; }

    void expireAccess() {
        if (canRefresh()) {
            expiresAt = nextRequest = now();
        }
    }
    HubClient.Device device() { return device; }
    HubClient.Appearance appearance() { return appearance; }
    boolean canRefresh() { return paired() && !busy && status != Status.THROTTLED; }
    boolean paired() { return access != null; }
    String code() {
        if (link == null) return "";
        String code = link.userCode();
        return code.substring(0, 4) + "-" + code.substring(4);
    }
    String installationId() { return paired() ? access.installationId() : ""; }
    long retryIn() { return Math.max(0, (nextRequest - now() + 999) / 1000); }
    int secondsLeft() { return (int) Math.max(0, (expiresAt - now() + 999) / 1000); }

    private static long now() { return System.nanoTime() / 1_000_000; }

    void open() {
        if (canRefresh()) {
            appearance = null;
            status = Status.CHECKING;
            nextRequest = now();
        }
    }

    void start() {
        if (busy || paired() || link != null) return;
        status = Status.REQUESTING;
        request(() -> api.start("MCFriend Advanced · Forge 1.20.1"), result -> {
            link = result;
            interval = result.interval();
            expiresAt = now() + result.expiresIn() * 1000L;
            nextRequest = now() + interval * 1000L;
            status = Status.WAITING;
        }, error -> clear(error instanceof HubClient.Failure f && f.status() == 429
                ? Status.LIMITED : Status.UNAVAILABLE));
    }

    void close() {
        if (!paired()) clear(Status.READY);
    }

    void forget() { clear(Status.FORGOTTEN); }

    private void clear(Status message) {
        generation++;
        busy = false;
        access = null;
        link = null;
        device = null;
        appearance = null;
        status = message;
    }

    void tick() {
        if (busy) return;
        if (link != null && now() >= expiresAt) {
            clear(Status.EXPIRED);
        } else if (now() >= nextRequest) {
            if (link != null) {
                HubClient.Link pending = link;
                request(() -> api.poll(pending), this::remember, this::pollFailed);
            } else if (paired()) {
                HubClient.Access current = access;
                if (now() >= expiresAt) {
                    request(() -> api.refresh(current), this::remember, error -> accessFailed(error, true));
                } else {
                    request(() -> api.installation(current), this::readAppearance, error -> accessFailed(error, false));
                }
            }
        }
    }

    private void readAppearance(HubClient.Device result) {
        device = result;
        if (!device.scopes().contains("appearance:read")) {
            connected(null);
            return;
        }
        HubClient.Access current = access;
        request(() -> api.appearance(current), this::connected, error -> {
            if (error instanceof HubClient.Failure failure && failure.status() == 403) {
                connected(null);
            } else {
                accessFailed(error, false);
            }
        });
    }

    private void connected(HubClient.Appearance result) {
        appearance = result;
        status = Status.CONNECTED;
        nextRequest = Math.min(now() + 15_000, expiresAt);
    }

    private void accessFailed(Exception error, boolean refreshing) {
        appearance = null;
        if (error instanceof HubClient.Failure failure && failure.status() == 429) {
            // The server rejects the request before consuming the refresh token.
            status = Status.THROTTLED;
            nextRequest = now() + (failure.retryAfter() > 0 ? failure.retryAfter() : 5) * 1000L;
        } else if (error instanceof HubClient.Failure failure && failure.status() == 401) {
            clear(Status.REVOKED);
        } else if (refreshing) {
            // A lost response may have already rotated the pair. Never retry an uncertain refresh.
            clear(Status.RELINK);
        } else {
            status = Status.OFFLINE;
            nextRequest = now() + 5000;
        }
    }

    private void remember(HubClient.Access result) {
        link = null;
        device = null;
        appearance = null;
        access = result;
        int lifetime = result.expiresIn();
        expiresAt = now() + (lifetime - Math.min(30, lifetime / 4)) * 1000L;
        nextRequest = now();
        status = Status.CHECKING;
    }

    private void pollFailed(Exception error) {
        if (error instanceof HubClient.Failure failure) {
            switch (failure.code()) {
                case "authorization_pending" -> status = Status.WAITING;
                case "slow_down", "rate_limited" -> {
                    interval = Math.max(interval + 5, failure.retryAfter());
                    status = Status.SLOW;
                }
                case "access_denied" -> clear(Status.DENIED);
                case "expired_token" -> clear(Status.EXPIRED);
                default -> clear(Status.UNAVAILABLE);
            }
        } else {
            clear(Status.UNAVAILABLE);
        }
        nextRequest = now() + interval * 1000L;
    }

    @FunctionalInterface
    private interface Call<T> { T run() throws IOException; }

    private <T> void request(Call<T> call, Consumer<T> success, Consumer<Exception> failed) {
        busy = true;
        long ticket = generation;
        CompletableFuture.runAsync(() -> {
            try {
                T result = call.run();
                game.execute(() -> finish(ticket, () -> success.accept(result)));
            } catch (IOException | RuntimeException error) {
                game.execute(() -> finish(ticket, () -> failed.accept(error)));
            }
        });
    }

    private void finish(long ticket, Runnable completion) {
        if (ticket != generation) return;
        busy = false;
        completion.run();
    }
}
