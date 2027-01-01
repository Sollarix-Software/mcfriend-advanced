package net.donila.friend.forge.hub;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static net.donila.friend.forge.hub.PresenceJson.*;

import net.donila.friend.forge.hub.PresenceClient.Look;
import net.donila.friend.forge.hub.PresenceClient.Status;

/** One socket, one world. Reconnecting always creates a fresh protocol with no old match IDs. */
final class PresenceProtocol {
    record Targets(List<UUID> players, boolean publish, boolean watch, boolean showName, boolean showBadge) {}

    static final class Stop extends RuntimeException {
        final Status status;
        final long retryMillis;
        Stop(Status status, long retryMillis) {
            this.status = status;
            this.retryMillis = retryMillis;
        }
    }

    private static final class Stream {
        long sequence;
        long revision;
        Look look;
        void apply(long next, long version, Look replacement) {
            if (next > sequence && version >= revision) {
                sequence = next;
                revision = version;
                look = replacement;
            }
        }
    }

    private static final class Watch {
        final String id;
        final Set<String> retired = new HashSet<>();
        String match;
        Stream stream = new Stream();
        Watch(String id) { this.id = id; }
    }

    private final String endpoint;
    private final UUID self;
    private final Consumer<String> send;
    private final Stream own = new Stream();
    private final Map<UUID, String> offers = new LinkedHashMap<>();
    private final Map<UUID, Watch> watches = new LinkedHashMap<>();
    private final Map<String, Watch> byId = new HashMap<>();
    private final List<JsonElement> removeOffers = new ArrayList<>();
    private final List<JsonElement> removeWatches = new ArrayList<>();
    private final Set<String> awaiting = new HashSet<>();
    private Targets targets;
    private boolean mayPublish, mayWatch, announced, visibilityDirty, clear, dirty;
    private int batch, maxOffers, maxWatches;
    private long epoch = -1;
    private byte[] salt;
    private long serial, heartbeatInterval, timeout, nextHeartbeat, deadline;
    private boolean acknowledged;

    PresenceProtocol(String endpoint, UUID self, Targets targets, Consumer<String> send, long now) {
        this.self = self;
        this.endpoint = endpoint;
        this.send = send;
        this.targets = targets;
        deadline = now + 12_000;
    }

    boolean ready() { return epoch >= 0; }
    boolean acknowledged() { return acknowledged; }

    Look look(UUID player) {
        if (self.equals(player)) return own.look;
        Watch watch = watches.get(player);
        return watch == null ? null : watch.stream.look;
    }

    void update(Targets next) {
        if (targets.equals(next)) return;
        if (targets.publish() && !next.publish()) {
            clear = announced;
            own.look = null;
            offers.clear();
            removeOffers.clear();
        }
        if (targets.showName() != next.showName() || targets.showBadge() != next.showBadge()) {
            visibilityDirty = true;
        }
        targets = next;
        dirty = true;
        if (ready()) prune();
    }

    // Drop the current binding synchronously, including a replacement with an identical UUID.
    void remove(UUID player) {
        removeWatch(player);
        removeOffer(player);
        dirty = true;
    }

    private void removeWatch(UUID player) {
        Watch old = watches.remove(player);
        if (old != null) {
            byId.remove(old.id);
            removeWatches.add(new JsonPrimitive(old.id));
        }
    }

    private void removeOffer(UUID player) {
        String tag = offers.remove(player);
        if (tag != null) removeOffers.add(new JsonPrimitive(tag));
    }

    private List<UUID> first(int limit) {
        return targets.players().subList(0, Math.min(limit, targets.players().size()));
    }

    private void prune() {
        Set<UUID> keepOffers = new HashSet<>(first(targets.publish() && mayPublish ? maxOffers : 0));
        Set<UUID> keepWatches = new HashSet<>(first(targets.watch() && mayWatch ? maxWatches : 0));
        for (UUID player : List.copyOf(offers.keySet())) if (!keepOffers.contains(player)) removeOffer(player);
        for (UUID player : List.copyOf(watches.keySet())) if (!keepWatches.contains(player)) removeWatch(player);
    }

    void tick(long now) {
        if (now >= deadline) throw new Stop(Status.RETRYING, 0);
        if (!ready()) return;
        if (dirty) reconcile();
        if (now >= nextHeartbeat) {
            String request = "h" + ++serial;
            JsonObject frame = scoped("heartbeat");
            frame.addProperty("requestId", request);
            frame.addProperty("selfSequence", own.sequence);
            JsonArray matches = new JsonArray();
            for (Watch watch : watches.values()) {
                if (watch.match == null) continue;
                JsonObject item = new JsonObject();
                item.addProperty("watchId", watch.id);
                item.addProperty("matchId", watch.match);
                item.addProperty("sequence", watch.stream.sequence);
                matches.add(item);
            }
            frame.add("matches", matches);
            if (frame.toString().getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
                maxWatches /= 2;
                prune();
                dirty = true;
                return;
            }
            if (awaiting.size() >= 64) throw new Stop(Status.RETRYING, 0);
            awaiting.add(request);
            send.accept(frame.toString());
            nextHeartbeat = now + heartbeatInterval;
        }
    }

    private void reconcile() {
        if (clear) {
            send.accept(message("offer.clear").toString());
            clear = announced = false;
        }
        batch("offer.remove", "tags", removeOffers);
        batch("watch.remove", "watchIds", removeWatches);
        removeOffers.clear();
        removeWatches.clear();
        if (targets.publish() && mayPublish) {
            if (!announced || visibilityDirty) {
                JsonObject visibility = message("visibility.set");
                visibility.addProperty("showName", targets.showName());
                visibility.addProperty("showBadge", targets.showBadge());
                send.accept(visibility.toString());
                announced = true;
                visibilityDirty = false;
            }
            List<JsonElement> additions = new ArrayList<>();
            for (UUID player : first(maxOffers)) {
                if (offers.containsKey(player)) continue;
                String tag = PresenceTags.tag(epoch, salt, endpoint, self, player);
                offers.put(player, tag);
                additions.add(new JsonPrimitive(tag));
            }
            batch("offer.add", "tags", additions);
        }
        if (targets.watch() && mayWatch) {
            List<JsonElement> additions = new ArrayList<>();
            for (UUID player : first(maxWatches)) {
                if (watches.containsKey(player)) continue;
                Watch watch = new Watch("w" + ++serial);
                watches.put(player, watch);
                byId.put(watch.id, watch);
                JsonObject item = new JsonObject();
                item.addProperty("watchId", watch.id);
                item.addProperty("tag", PresenceTags.tag(epoch, salt, endpoint, player, self));
                additions.add(item);
            }
            batch("watch.add", "watches", additions);
        }
        dirty = false;
    }

    private JsonObject scoped(String type) {
        JsonObject frame = message(type);
        frame.addProperty("epoch", epoch);
        return frame;
    }

    private void batch(String type, String field, List<JsonElement> items) {
        for (int i = 0; i < items.size(); i += batch) {
            JsonObject frame = scoped(type);
            JsonArray list = new JsonArray();
            items.subList(i, Math.min(items.size(), i + batch)).forEach(list::add);
            frame.add(field, list);
            send.accept(frame.toString());
        }
    }

    void receive(String text, long now) {
        JsonObject frame = parse(text);
        String type = id(frame, "type");
        if (type.equals("error")) {
            error(frame);
            return;
        }
        if (type.equals("welcome")) {
            require(!ready());
            welcome(frame, now);
            return;
        }
        require(ready());
        long period = number(frame, "epoch", 0);
        if (type.equals("epoch.changed")) {
            fields(frame, "type", "epoch", "epochSeconds", "salt");
            if (period > epoch) rotate(frame, period, now);
            return;
        }
        if (period != epoch) return;
        switch (type) {
            case "heartbeat.ack" -> {
                fields(frame, "type", "epoch", "requestId");
                if (awaiting.remove(id(frame, "requestId"))) {
                    acknowledged = true;
                    deadline = now + timeout;
                }
            }
            case "offer.refresh" -> {
                fields(frame, "type", "epoch", "tag", "refreshId");
                String tag = id(frame, "tag");
                String refresh = id(frame, "refreshId");
                require(tag.matches("[a-f0-9]{64}"));
                if (offers.containsValue(tag)) {
                    JsonArray tags = new JsonArray();
                    tags.add(tag);
                    JsonObject offer = scoped("offer.add");
                    offer.add("tags", tags);
                    offer.addProperty("refreshId", refresh);
                    send.accept(offer.toString());
                }
            }
            case "appearance.self" -> {
                fields(frame, "type", "epoch", "sequence", "appearanceRevision", "appearance");
                long sequence = number(frame, "sequence", 1);
                long revision = number(frame, "appearanceRevision", 0);
                Look look = appearance(frame);
                own.apply(sequence, revision, mayPublish && targets.publish() ? look : null);
            }
            case "appearance.snapshot", "appearance.update", "appearance.remove" -> incoming(frame, type);
            default -> throw new Stop(Status.INCOMPATIBLE, 0);
        }
    }

    private void incoming(JsonObject frame, String type) {
        String watchId = id(frame, "watchId");
        String matchId = id(frame, "matchId");
        long sequence = number(frame, "sequence", 1);
        Watch watch = byId.get(watchId);
        if (type.equals("appearance.remove")) {
            fields(frame, "type", "epoch", "sequence", "watchId", "matchId", "reason");
            option(frame, "reason", "hidden", "expired", "changed", "ambiguous", "revoked", "left");
            if (watch == null || watch.retired.contains(matchId)) return;
            if (matchId.equals(watch.match)) {
                if (sequence <= watch.stream.sequence) return;
                watch.match = null;
                watch.stream = new Stream();
            }
            // Also remember removals whose first snapshot was lost.
            if (watch.retired.size() >= 128) throw new Stop(Status.RETRYING, 0);
            watch.retired.add(matchId);
            return;
        }
        fields(frame, "type", "epoch", "sequence", "watchId", "matchId", "appearanceRevision", "appearance");
        long revision = number(frame, "appearanceRevision", 0);
        Look look = appearance(frame);
        if (watch == null || watch.retired.contains(matchId)) return;
        if (watch.match == null && type.equals("appearance.snapshot")) watch.match = matchId;
        if (matchId.equals(watch.match)) watch.stream.apply(sequence, revision, look);
    }

    private void welcome(JsonObject frame, long now) {
        fields(frame, "type", "connectionId", "epoch", "salt", "epochSeconds", "heartbeatSeconds",
                "timeoutSeconds", "batchSize", "maxOffers", "maxWatches", "grants");
        id(frame, "connectionId");
        require(frame.has("grants") && frame.get("grants").isJsonArray());
        Set<String> grants = new HashSet<>();
        for (JsonElement value : frame.getAsJsonArray("grants")) {
            String grant = string(value);
            require((grant.equals("presence:read") || grant.equals("presence:publish")) && grants.add(grant));
        }
        require(!grants.isEmpty());
        mayPublish = grants.contains("presence:publish");
        mayWatch = grants.contains("presence:read");
        if (!(mayPublish && targets.publish() || mayWatch && targets.watch())) throw new Stop(Status.DENIED, 0);
        long batchSize = number(frame, "batchSize", 1);
        require(batchSize <= 64);
        batch = (int) batchSize;
        maxOffers = (int) Math.min(256, number(frame, "maxOffers", 1));
        maxWatches = (int) Math.min(256, number(frame, "maxWatches", 1));
        heartbeatInterval = number(frame, "heartbeatSeconds", 1) * 1000;
        timeout = number(frame, "timeoutSeconds", 1) * 1000;
        require(timeout > heartbeatInterval);
        deadline = now + timeout;
        rotate(frame, number(frame, "epoch", 0), now);
    }

    private void rotate(JsonObject frame, long period, long now) {
        number(frame, "epochSeconds", 1);
        String encoded = id(frame, "salt");
        require(encoded.matches("[A-Za-z0-9_-]{43}"));
        byte[] replacement = Base64.getUrlDecoder().decode(encoded);
        require(replacement.length == 32 && Base64.getUrlEncoder().withoutPadding().encodeToString(replacement).equals(encoded));
        salt = replacement;
        epoch = period;
        watches.clear();
        offers.clear();
        byId.clear();
        awaiting.clear();
        removeOffers.clear();
        removeWatches.clear();
        clear = announced = false;
        dirty = true;
        nextHeartbeat = now + Math.min(1000, heartbeatInterval);
        tick(now);
    }

    private void error(JsonObject frame) {
        fields(frame, "type", "code", "fatal", "requestId", "retryAfterSeconds");
        boolean fatal = flag(frame, "fatal");
        if (frame.has("requestId")) id(frame, "requestId");
        long delay = frame.has("retryAfterSeconds") ? number(frame, "retryAfterSeconds", 1) * 1000 : 0;
        switch (id(frame, "code")) {
            case "expired_access" -> throw new Stop(Status.EXPIRED, 0);
            case "forbidden" -> throw new Stop(Status.DENIED, 0);
            case "wrong_epoch" -> {
                if (fatal || !ready()) throw new Stop(Status.RETRYING, delay);
            }
            case "limit_exceeded", "rate_limited", "temporarily_unavailable" ->
                    throw new Stop(Status.RETRYING, delay);
            default -> throw new Stop(Status.INCOMPATIBLE, 0);
        }
    }
}
