package net.donila.friend.forge.hub;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** All state transitions run on the Minecraft thread. Secrets live only in this process. */
final class HubSession {
    enum Status {
        READY, REQUESTING, WAITING, SLOW, DENIED, EXPIRED, UNAVAILABLE, LIMITED,
        CHECKING, CONNECTED, THROTTLED, OFFLINE, REVOKED, RELINK, FORGOTTEN, CONFLICT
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
    private long codeExpiresAt;
    private long reviewAt;
    private boolean uncertain;
    private boolean rotating;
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
    boolean canRefresh() { return paired() && !busy && link == null && status != Status.THROTTLED; }
    boolean canExtend() {
        return canRefresh() && !renewing() && !uncertain && device != null
                && !device.scopes().containsAll(HubClient.SCOPES);
    }
    boolean paired() { return access != null; }
    String code() {
        if (link == null) return "";
        String code = link.userCode();
        return code.substring(0, 4) + "-" + code.substring(4);
    }
    String installationId() { return paired() ? access.installationId() : ""; }
    long retryIn() { return Math.max(0, (nextRequest - now() + 999) / 1000); }
    int secondsLeft() { return (int) Math.max(0, (codeExpiresAt - now() + 999) / 1000); }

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
        request(() -> api.start("MCFriend Advanced · Forge 1.20.1"), this::waitForCode,
                error -> clear(error instanceof HubClient.Failure f && f.status() == 429
                ? Status.LIMITED : Status.UNAVAILABLE));
    }

    void extend() {
        if (!canExtend()) return;
        var current = access;
        long base = device.revision();
        status = Status.REQUESTING;
        request(() -> api.extension(current, base, HubClient.SCOPES), this::waitForCode, error -> {
            if (error instanceof HubClient.Failure f && f.status() == 409) endLink(Status.CONFLICT);
            else accessFailed(error, false);
        });
    }

    private void waitForCode(HubClient.Link result) {
        link = result;
        interval = result.interval();
        codeExpiresAt = now() + result.expiresIn() * 1000L;
        nextRequest = now() + interval * 1000L;
        reviewAt = now() + 15_000;
        status = Status.WAITING;
    }

    private void endLink(Status reason) {
        if (!paired()) {
            clear(reason);
            return;
        }
        link = null;
        status = reason;
        if (reason == Status.CONFLICT) device = null;
        nextRequest = reason == Status.CONFLICT || uncertain ? now() : Math.min(now() + 5000, expiresAt);
    }

    void close() {
        if (!paired()) clear(Status.READY);
        else if (rotating) {
            // Stop the extension, but accept the in-flight response to the single-use refresh.
            link = null;
            status = Status.CHECKING;
        }
        else if (link != null || status == Status.REQUESTING) {
            generation++;
            uncertain = link != null && busy;
            busy = false;
            endLink(Status.CONNECTED);
        }
    }

    void forget() { clear(Status.FORGOTTEN); }

    private void clear(Status message) {
        generation++;
        busy = false;
        access = null;
        link = null;
        device = null;
        appearance = null;
        uncertain = false;
        rotating = false;
        status = message;
    }

    void tick() {
        if (busy) return;
        if (link != null && now() >= codeExpiresAt) {
            endLink(Status.EXPIRED);
        } else if (link != null && paired() && (renewing() || now() >= reviewAt)) {
            var old = access;
            if (renewing()) {
                rotating = true;
                request(() -> api.refresh(old), result -> {
                    rotating = false;
                    if (link == null || !result.scopes().equals(old.scopes())) {
                        remember(result);
                        return;
                    }
                    replaceAccess(result);
                    reviewAt = now();
                }, error -> {
                    rotating = false;
                    accessFailed(error, true);
                });
            } else {
                request(() -> api.installation(old), result -> {
                    reviewAt = now() + 15_000;
                    if (result.revision() != device.revision() || !result.scopes().equals(device.scopes())) {
                        endLink(Status.CONFLICT);
                        readAppearance(result);
                    }
                }, error -> accessFailed(error, false));
            }
        } else if (now() >= nextRequest) {
            if (link != null) {
                HubClient.Link pending = link;
                request(() -> api.poll(pending), result -> {
                    if (paired() && (!access.installationId().equals(result.installationId())
                            || !result.scopes().containsAll(access.scopes())
                            || result.scopes().size() <= access.scopes().size()
                            || access.accessToken().equals(result.accessToken())
                            || access.refreshToken().equals(result.refreshToken()))) {
                        clear(Status.RELINK);
                        return;
                    }
                    remember(result);
                }, this::pollFailed);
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
        uncertain = false;
        device = result;
        if (!access.scopes().equals(result.scopes())) {
            access = new HubClient.Access(access.accessToken(), access.refreshToken(), access.expiresIn(),
                    access.installationId(), result.scopes());
            appearance = null;
        }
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
        if (status != Status.CONFLICT) status = Status.CONNECTED;
        nextRequest = Math.min(now() + 15_000, expiresAt);
    }

    private void accessFailed(Exception error, boolean refreshing) {
        appearance = null;
        link = null;
        if (error instanceof HubClient.Failure failure && failure.status() == 429) {
            // The server rejects the request before consuming the refresh token.
            status = Status.THROTTLED;
            nextRequest = now() + (failure.retryAfter() > 0 ? failure.retryAfter() : 5) * 1000L;
        } else if (error instanceof HubClient.Failure failure && failure.status() == 401) {
            clear(uncertain ? Status.RELINK : Status.REVOKED);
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
        uncertain = false;
        device = null;
        appearance = null;
        replaceAccess(result);
        nextRequest = now();
        status = Status.CHECKING;
    }

    private void replaceAccess(HubClient.Access result) {
        access = result;
        int lifetime = result.expiresIn();
        expiresAt = now() + (lifetime - Math.min(30, lifetime / 4)) * 1000L;
    }

    private void pollFailed(Exception error) {
        if (error instanceof HubClient.Failure failure) {
            switch (failure.code()) {
                case "authorization_pending" -> status = Status.WAITING;
                case "slow_down", "rate_limited" -> {
                    interval = Math.max(interval + 5, failure.retryAfter());
                    status = Status.SLOW;
                }
                case "access_denied" -> endLink(Status.DENIED);
                case "expired_token" -> endLink(Status.EXPIRED);
                case "revision_conflict" -> endLink(Status.CONFLICT);
                default -> endLink(Status.UNAVAILABLE);
            }
        } else {
            // A successful exchange invalidates the old chain even if its response was lost.
            uncertain = paired();
            endLink(Status.UNAVAILABLE);
        }
        if (link != null) nextRequest = now() + interval * 1000L;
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
