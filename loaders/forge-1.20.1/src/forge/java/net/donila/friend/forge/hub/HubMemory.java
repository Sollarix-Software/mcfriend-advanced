package net.donila.friend.forge.hub;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One instance per client. No file or network operations on the Minecraft thread. */
public final class HubMemory implements AutoCloseable {
    public record Settings(String speech, String glowColor, String markerColor, Integer hearingRange,
                           Boolean explain, Boolean showPaths, Boolean lay, Boolean reactToHits) {
        private Map<String, Object> fields() {
            var values = new java.util.LinkedHashMap<String, Object>();
            values.put("speech.position", speech);
            values.put("locator.glowColor", glowColor);
            values.put("locator.markerColor", markerColor);
            values.put("behavior.hearingRange", hearingRange);
            values.put("behavior.explain", explain);
            values.put("behavior.showPaths", showPaths);
            values.put("behavior.lay", lay);
            values.put("behavior.reactToHits", reactToHits);
            values.values().removeIf(Objects::isNull);
            return values;
        }
    }
    public record Relationship(int friendship, double trust, long togetherSeconds, long revision,
                               String attitude, boolean met, boolean nether) {}

    @FunctionalInterface
    interface Transport {
        JsonObject call(HubClient.Access access, String method, String path, JsonObject body) throws IOException;
    }
    private static final Set<String> EVENTS = Set.of("met", "fed", "gift", "hit", "rescued", "apologized",
            "first_nether", "together");
    private static final Map<String, String> FEATURES = Map.of("speech", "speech.position.v1",
            "locator", "locator.colors.v1", "behavior", "behavior.singleplayer.v1");

    private final Path directory;
    private final String version;
    private final Transport wire;
    private final ExecutorService disk = worker("MCFriend cloud files");
    private final ExecutorService network = worker("MCFriend cloud HTTP");
    private boolean closed;
    private Session session;

    public HubMemory(Path directory) { this(directory, "ci"); }
    public HubMemory(Path directory, String version) { this(directory, version, HubMemoryWire::call); }
    HubMemory(Path directory, String version, Transport wire) {
        this.directory = directory;
        this.version = version;
        this.wire = wire;
    }

    private static ExecutorService worker(String name) {
        return Executors.newSingleThreadExecutor(job -> {
            Thread thread = new Thread(job, name);
            thread.setDaemon(true);
            return thread;
        });
    }

    private static final class Session {
        final String installation;
        HubClient.Access access;
        HubMemoryJournal journal;
        boolean busy, loading, storageFailure, offline;
        long submitted, persisted, next, nextDisk;
        int failures;
        int batch = 50;
        Settings settings;
        Relationship relationship;
        Set<String> groups = Set.of();
        String context;
        long revision = -1;
        JsonObject ack;
        Session(HubClient.Access access) {
            installation = access.installationId();
            this.access = access;
        }
        boolean has(String scope) { return access.scopes().contains(scope); }
        boolean writesEvents() { return has("relationship:read") && has("relationship:write"); }
        boolean syncs() { return has("settings:read") || has("settings:write"); }
    }

    private static long now() { return System.nanoTime() / 1_000_000; }

    public synchronized void tick(HubClient.Access access) {
        if (closed) return;
        if (access == null || access.scopes().stream().noneMatch(k -> k.startsWith("settings:") || k.startsWith("relationship:"))) {
            session = null;
            return;
        }
        if (session == null || !session.installation.equals(access.installationId())
                || !session.access.scopes().equals(access.scopes())) session = new Session(access);
        var s = session;
        s.access = access;
        if (s.loading || now() < s.nextDisk) return;
        if (s.journal == null) {
            s.loading = true;
            disk.execute(() -> {
                HubMemoryJournal loaded;
                try {
                    loaded = HubMemoryJournal.read(directory, s.installation);
                } catch (IOException | RuntimeException error) {
                    synchronized (this) { diskFailed(s); s.loading = false; }
                    return;
                }
                synchronized (this) { s.journal = loaded; s.storageFailure = false; s.loading = false; }
            });
            return;
        }
        if (s.storageFailure) { persist(s); return; }
        if (s.busy || now() < s.next || s.persisted != s.submitted) return;
        s.busy = true;
        var pending = s.journal.snapshot();
        var report = s.ack;
        int limit = s.batch;
        network.execute(() -> exchange(s, access, pending, report, limit));
    }

    private void diskFailed(Session s) {
        s.storageFailure = true;
        s.nextDisk = now() + 5000;
    }

    private void persist(Session s) {
        long ticket = ++s.submitted;
        var copy = s.journal.snapshot();
        s.storageFailure = false;
        disk.execute(() -> {
            try {
                HubMemoryJournal.write(directory, s.installation, copy);
                synchronized (this) { s.persisted = ticket; }
            } catch (IOException | RuntimeException error) {
                synchronized (this) { if (ticket == s.submitted) diskFailed(s); }
            }
        });
    }

    public synchronized boolean ready() { return session != null && session.journal != null && !session.storageFailure; }
    public synchronized Settings settings() { return session == null ? null : session.settings; }
    public synchronized Relationship relationship() { return session == null ? null : session.relationship; }
    public synchronized boolean allows(String group) { return ready() && session.groups.contains(group); }
    public synchronized boolean canRecord() { return ready() && session.writesEvents() && session.relationship != null; }

    public synchronized int pending() {
        if (session == null || session.journal == null) return 0;
        var j = session.journal;
        return j.events.size() + (j.legacy == null ? 0 : 1) + (j.patch == null ? 0 : 1);
    }

    public synchronized String problem() {
        if (session == null) return "";
        if (session.storageFailure) return "storage";
        if (session.journal != null && session.journal.conflict) return "conflict";
        if (session.offline) return "offline";
        if (session.journal != null && !session.journal.rejected.isEmpty()) return "rejected";
        return "";
    }

    private void changed(Session s) {
        persist(s);
        if (!s.offline) s.next = 0;
    }

    public synchronized boolean event(String kind, Instant occurredAt, Instant endedAt) {
        if (!canRecord() || !EVENTS.contains(kind) || occurredAt == null || session.journal.full()) return false;
        if (kind.equals("together") != (endedAt != null)) return false;
        var event = new JsonObject();
        event.addProperty("type", kind);
        event.addProperty("eventId", UUID.randomUUID().toString());
        event.addProperty("occurredAt", occurredAt.truncatedTo(ChronoUnit.SECONDS).toString());
        if (endedAt != null) {
            long length = endedAt.getEpochSecond() - occurredAt.getEpochSecond();
            if (length < 1 || length > 60) return false;
            event.addProperty("endedAt", endedAt.truncatedTo(ChronoUnit.SECONDS).toString());
        }
        session.journal.events.add(event);
        changed(session);
        return true;
    }

    public synchronized boolean importTrust(double trust) {
        if (!canRecord() || session.relationship.revision() != 0 || !Double.isFinite(trust)
                || trust < 0 || trust > 10 || trust * 2 != Math.rint(trust * 2)
                || !session.journal.events.isEmpty() || session.journal.legacy != null) return false;
        var request = new JsonObject();
        request.addProperty("operationId", UUID.randomUUID().toString());
        request.addProperty("baseRevision", 0);
        request.addProperty("trust", trust);
        session.journal.legacy = request;
        changed(session);
        return true;
    }

    public synchronized boolean save(Settings patch) {
        if (!ready() || patch == null || !session.has("settings:write") || session.journal.patch != null
                || session.context == null || session.revision < 0) return false;
        var edits = new JsonArray();
        var before = session.settings == null ? Map.of() : session.settings.fields();
        patch.fields().forEach((key, value) -> {
            if (!allows(key.substring(0, key.indexOf('.'))) || value.equals(before.get(key))) return;
            var edit = new JsonObject();
            edit.addProperty("op", "set");
            edit.addProperty("field", key);
            if (value instanceof Boolean b) edit.addProperty("value", b);
            else if (value instanceof Number n) edit.addProperty("value", n);
            else edit.addProperty("value", (String) value);
            edits.add(edit);
        });
        if (edits.isEmpty()) return false;
        var request = new JsonObject();
        request.addProperty("schemaVersion", 1);
        request.addProperty("operationId", UUID.randomUUID().toString());
        request.addProperty("baseRevision", session.revision);
        request.addProperty("syncContext", session.context);
        request.add("changes", edits);
        session.journal.patch = request;
        changed(session);
        return true;
    }

    public synchronized void discardSettings() {
        if (!ready() || !session.journal.conflict) return;
        session.journal.patch = null;
        session.journal.conflict = false;
        session.settings = null;
        changed(session);
    }

    public synchronized void applied(Settings snapshot, boolean saved, boolean singlePlayer) {
        if (!ready() || snapshot == null || snapshot != session.settings || !session.has("settings:read")) return;
        var done = new JsonArray();
        var deferred = new JsonArray();
        for (String group : session.groups) {
            if (snapshot.fields().keySet().stream().noneMatch(k -> k.startsWith(group + "."))) continue;
            if (saved && (!group.equals("behavior") || singlePlayer)) done.add(group);
            else {
                var entry = new JsonObject();
                entry.addProperty("group", group);
                entry.addProperty("reason", saved ? "singleplayer_only" : "local_write_failed");
                deferred.add(entry);
            }
        }
        if (done.isEmpty() && deferred.isEmpty()) return;
        var ack = new JsonObject();
        ack.addProperty("revision", session.revision);
        ack.addProperty("syncContext", session.context);
        ack.add("saved", done);
        ack.add("deferred", deferred);
        if (!ack.equals(session.ack)) {
            session.ack = ack;
            if (!session.offline) session.next = 0;
        }
    }

    private JsonObject capabilities() {
        var request = new JsonObject();
        request.addProperty("minecraft", "1.20.1");
        request.addProperty("loader", "forge");
        request.addProperty("modVersion", version);
        var schemas = new JsonArray();
        schemas.add(1);
        request.add("schemaVersions", schemas);
        var features = new JsonArray();
        FEATURES.values().forEach(features::add);
        request.add("features", features);
        return request;
    }

    private void exchange(Session s, HubClient.Access access, HubMemoryJournal.Copy copy, JsonObject ack, int batch) {
        long delay = 15_000;
        boolean failed = false;
        try {
            synchronized (this) { if (session != s) return; }
            if (s.writesEvents()) {
                if (copy.legacy() != null) sendImport(s, access, copy.legacy());
                if (!copy.events().isEmpty()) {
                    int count = Math.min(batch, copy.events().size());
                    boolean confirmed = sendEvents(s, access, copy.events().subList(0, count));
                    if (!confirmed || count < copy.events().size()) delay = 1000;
                }
            }
            if (s.has("relationship:read")) {
                var response = wire.call(access, "GET", "relationship", null);
                boolean nether = false;
                for (var item : response.getAsJsonArray("memories")) {
                    if ("first_nether".equals(item.getAsJsonObject().get("type").getAsString())) nether = true;
                }
                var result = new Relationship(response.get("friendship").getAsInt(), response.get("trust").getAsDouble(),
                        response.get("togetherSeconds").getAsLong(), response.get("revision").getAsLong(),
                        response.get("attitude").getAsString(), !response.get("metAt").isJsonNull(), nether);
                synchronized (this) { s.relationship = result; }
            }
            if (s.syncs()) sync(s, access, copy, ack);
        } catch (IOException | RuntimeException error) {
            failed = true;
            synchronized (this) {
                delay = Math.min(30_000L, 1000L << Math.min(5, s.failures++));
                if (error instanceof HubMemoryWire.Refusal refusal) {
                    delay = Math.max(delay, refusal.retry * 1000L);
                    if (refusal.status == 401 || refusal.status == 403) {
                        s.settings = null;
                        s.relationship = null;
                        s.groups = Set.of();
                        s.context = null;
                    }
                }
            }
        } finally {
            synchronized (this) {
                s.offline = failed;
                if (!failed) s.failures = 0;
                if (!failed && (s.writesEvents() && (s.journal.legacy != null || !s.journal.events.isEmpty())
                        || s.has("settings:write") && s.journal.patch != null && !s.journal.conflict
                        || s.ack != null)) delay = 1000;
                s.next = now() + delay;
                s.busy = false;
            }
        }
    }

    private void sendImport(Session s, HubClient.Access access, JsonObject legacy) throws IOException {
        boolean refused = false;
        try {
            var result = wire.call(access, "POST", "relationship/import", legacy);
            if (result.get("revision").getAsLong() <= 0) throw new IOException("missing_import_receipt");
        } catch (HubMemoryWire.Refusal error) {
            if (error.status != 409 && error.status != 422) throw error;
            refused = true;
        }
        synchronized (this) {
            if (session != s || s.journal.legacy != legacy) return;
            if (refused) s.journal.rejected.add(legacy);
            s.journal.legacy = null;
            persist(s);
        }
    }

    private boolean sendEvents(Session s, HubClient.Access access, List<JsonObject> events) throws IOException {
        var command = new JsonObject();
        command.addProperty("schemaVersion", 1);
        var items = new JsonArray();
        events.forEach(items::add);
        command.add("events", items);
        try {
            var response = wire.call(access, "POST", "relationship/events", command);
            var ids = new HashSet<String>();
            for (var id : response.getAsJsonArray("accepted")) ids.add(id.getAsString());
            if (ids.size() != events.size() || events.stream().anyMatch(e -> !ids.contains(e.get("eventId").getAsString())))
                throw new IOException("incomplete_event_receipt");
        } catch (HubMemoryWire.Refusal invalid) {
            if (invalid.status != 409 && invalid.status != 422) throw invalid;
            synchronized (this) {
                if (session != s) return false;
                if (events.size() > 1) s.batch = 1;
                else {
                    s.journal.rejected.add(events.get(0));
                    s.journal.events.remove(0);
                    persist(s);
                }
            }
            return false;
        }
        synchronized (this) {
            if (session != s) return false;
            s.journal.events.subList(0, events.size()).clear();
            if (s.journal.events.isEmpty()) s.batch = 50;
            persist(s);
        }
        return true;
    }

    private void sync(Session s, HubClient.Access access, HubMemoryJournal.Copy copy, JsonObject ack) throws IOException {
        var negotiated = wire.call(access, "POST", "sync/capabilities", capabilities());
        var section = negotiated.getAsJsonObject("settings");
        var allowed = new HashSet<String>();
        if (section != null) {
            for (var name : section.getAsJsonArray("features")) {
                FEATURES.forEach((key, feature) -> { if (feature.equals(name.getAsString())) allowed.add(key); });
            }
        }
        if (allowed.isEmpty()) {
            synchronized (this) {
                s.settings = null;
                s.groups = Set.of();
                s.context = null;
                s.ack = null;
                if (s.journal.patch != null && !s.journal.conflict) {
                    s.journal.conflict = true;
                    if (session == s) persist(s);
                }
            }
            return;
        }
        String context = section.get("syncContext").getAsString();
        long revision = negotiated.get("writeRevision").getAsLong();
        if (copy.patch() != null && !copy.conflict() && s.has("settings:write")) {
            try {
                var receipt = wire.call(access, "PATCH", "settings", copy.patch());
                if (!context.equals(receipt.get("syncContext").getAsString())) throw new IOException("stale_receipt");
                revision = receipt.get("revision").getAsLong();
                synchronized (this) {
                    if (session != s) return;
                    s.journal.patch = null;
                    persist(s);
                }
            } catch (HubMemoryWire.Refusal stale) {
                if (stale.status != 409 && stale.status != 422 && stale.status != 403) throw stale;
                synchronized (this) {
                    if (session != s) return;
                    s.journal.conflict = true;
                    persist(s);
                }
            }
        }
        Settings received = null;
        if (s.has("settings:read")) {
            var result = wire.call(access, "GET", "settings", null);
            if (!context.equals(result.get("syncContext").getAsString())) throw new IOException("settings_changed");
            revision = result.get("revision").getAsLong();
            received = parse(result, allowed);
        }
        if (ack != null && context.equals(ack.get("syncContext").getAsString())
                && revision == ack.get("revision").getAsLong()) {
            try {
                wire.call(access, "POST", "sync/ack", ack);
            } catch (HubMemoryWire.Refusal stale) {
                if (stale.status != 409) throw stale;
            }
        }
        synchronized (this) {
            if (s.ack == ack) s.ack = null;
            if (s.revision != revision || !context.equals(s.context) || !Objects.equals(s.settings, received)) {
                s.settings = received;
            }
            s.groups = Set.copyOf(allowed);
            s.context = context;
            s.revision = revision;
        }
    }

    private static Settings parse(JsonObject result, Set<String> allowed) throws IOException {
        var speech = allowed.contains("speech") ? result.getAsJsonObject("speech") : null;
        var locator = allowed.contains("locator") ? result.getAsJsonObject("locator") : null;
        var behavior = allowed.contains("behavior") ? result.getAsJsonObject("behavior") : null;
        String position = text(speech, "position");
        String glow = text(locator, "glowColor"), marker = text(locator, "markerColor");
        Integer range = behavior != null && behavior.has("hearingRange")
                ? behavior.get("hearingRange").getAsBigDecimal().intValueExact() : null;
        if (position != null && !Set.of("head", "inventory", "both", "chat").contains(position)
                || glow != null && !glow.matches("#[a-fA-F0-9]{6}") || marker != null && !marker.matches("#[a-fA-F0-9]{6}")
                || range != null && !Set.of(4, 8, 16, 32, 64).contains(range)) throw new IOException("unknown_setting");
        return new Settings(position, glow, marker, range, flag(behavior, "explain"), flag(behavior, "showPaths"),
                flag(behavior, "lay"), flag(behavior, "reactToHits"));
    }

    private static String text(JsonObject data, String field) {
        return data != null && data.has(field) ? data.get(field).getAsString() : null;
    }
    private static Boolean flag(JsonObject data, String field) throws IOException {
        if (data == null || !data.has(field)) return null;
        if (!data.getAsJsonPrimitive(field).isBoolean()) throw new IOException("invalid_switch");
        return data.get(field).getAsBoolean();
    }

    @Override public synchronized void close() {
        closed = true;
        session = null;
        network.shutdownNow();
        disk.shutdown();
    }
}
