package net.donila.friend.forge.hub;

import com.google.gson.JsonObject;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Deterministic protocol fixtures, also callable by the Forge client acceptance job. */
public final class PresenceChecks {
    private static final UUID OWNER = UUID.fromString("00112233-4455-3677-8899-aabbccddeeff");
    private static final UUID VIEWER = UUID.fromString("ffeeddcc-bbaa-4988-9766-554433221100");
    private static final String SERVER = "game.local:25565";
    private static final String WELCOME = """
            {"type":"welcome","connectionId":"c","epoch":128,"salt":"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
            "epochSeconds":900,"heartbeatSeconds":15,"timeoutSeconds":45,"batchSize":2,"maxOffers":3,
            "maxWatches":3,"grants":["presence:read","presence:publish"]}
            """;
    private static final PresenceProtocol.Targets BOTH =
            new PresenceProtocol.Targets(List.of(OWNER), true, true, true, true);

    private PresenceChecks() {}

    public static void main(String[] args) { run(); }

    public static void run() {
        tags();
        streams();
        limitsAndPermissions();
        malformed();
        System.out.println("Presence: directed tags, TAB lifetimes, snapshots, heartbeat, limits and grants OK");
    }

    private static void tags() {
        check(PresenceTags.endpoint("Game.LOCAL.", 25565).equals(SERVER), "domain");
        check(PresenceTags.endpoint("game.local", -1).equals(SERVER), "default Minecraft port");
        check(PresenceTags.endpoint("127.0.00.1", 25565).equals("127.0.0.1:25565"), "IPv4");
        check(PresenceTags.endpoint("[2001:0DB8:0:0:0:0:0:1]", 23).equals("[2001:db8::1]:23"), "IPv6");
        check(PresenceTags.endpoint("::1", 25565).equals("[::1]:25565"), "loopback");
        check(PresenceTags.endpoint("bücher.example", 25565).equals("xn--bcher-kva.example:25565"), "IDN");
        String tag = PresenceTags.tag(128, new byte[32], SERVER, OWNER, VIEWER);
        // Independent, literal wire vector with a v3 UUID. No UUID version filtering.
        byte[] fields = HexFormat.of().parseHex("00000011" + "626f7279612e70726573656e63652e7631"
                + "00000003" + "313238" + "00000020" + "00".repeat(32)
                + "00000010" + "67616d652e6c6f63616c3a3235353635"
                + "00000010" + "00112233445536778899aabbccddeeff"
                + "00000010" + "ffeeddccbbaa49889766554433221100");
        try {
            check(tag.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(fields))), "vector");
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
        check(!tag.equals(PresenceTags.tag(128, new byte[32], SERVER, VIEWER, OWNER)), "direction");
        check(!tag.equals(PresenceTags.tag(129, new byte[32], SERVER, OWNER, VIEWER)), "period");
        check(!tag.equals(PresenceTags.tag(128, new byte[32], "game.local:42", OWNER, VIEWER)), "endpoint");
    }

    private static void streams() {
        List<JsonObject> out = new ArrayList<>();
        PresenceProtocol wire = new PresenceProtocol(SERVER, VIEWER, BOTH, s -> out.add(PresenceJson.parse(s)), 0);
        wire.tick(0);
        check(out.isEmpty(), "wait for welcome");
        wire.receive(WELCOME, 0);
        check(types(out).equals(List.of("visibility.set", "offer.add", "watch.add")), "first exchange");
        String watch = watch(out.get(2));
        String tag = out.get(1).getAsJsonArray("tags").get(0).getAsString();
        check(tag.equals(PresenceTags.tag(128, new byte[32], SERVER, VIEWER, OWNER)), "publish direction");
        check(out.get(2).getAsJsonArray("watches").get(0).getAsJsonObject().get("tag").getAsString()
                .equals(PresenceTags.tag(128, new byte[32], SERVER, OWNER, VIEWER)), "read direction");
        check(!out.toString().contains(SERVER) && !out.toString().contains(OWNER.toString())
                && !out.toString().contains(VIEWER.toString()), "no raw discovery inputs");
        out.clear();
        wire.update(BOTH);
        wire.tick(250);
        check(out.isEmpty(), "unchanged TAB");
        wire.receive("""
                {"type":"offer.refresh","epoch":128,"tag":"%s","refreshId":"r"}
                """.formatted(tag), 300);
        check(types(out).equals(List.of("offer.add")) && out.get(0).get("refreshId").getAsString().equals("r"),
                "owner confirms refreshed offer");
        wire.receive("""
                {"type":"appearance.self","epoch":128,"sequence":5,"appearanceRevision":1,"appearance":{"skin":"black"}}
                """, 310);
        String snapshot = frame("snapshot", watch, "one", 1, 4, true);
        String update = frame("update", watch, "one", 2, 4, false);
        wire.receive(update, 320);
        check(wire.look(OWNER) == null, "update cannot establish match");
        wire.receive(snapshot, 330);
        check(wire.look(OWNER).name().equals("Mica"), "first snapshot");
        wire.receive(update, 340);
        wire.receive(snapshot, 350);
        wire.receive(frame("update", watch, "one", 3, 3, true), 360);
        check(wire.look(OWNER).name().isEmpty(), "full update, old sequence and old revision");
        out.clear();
        wire.tick(1000);
        JsonObject beat = out.get(0);
        check(beat.get("selfSequence").getAsLong() == 5 && beat.getAsJsonArray("matches").size() == 1
                && beat.getAsJsonArray("matches").get(0).getAsJsonObject().get("sequence").getAsLong() == 2,
                "heartbeat contains latest accepted sequences");
        wire.receive("""
                {"type":"heartbeat.ack","epoch":128,"requestId":"%s"}
                """.formatted(beat.get("requestId").getAsString()), 1001);
        check(wire.acknowledged(), "ack");
        wire.receive("""
                {"type":"appearance.remove","epoch":128,"watchId":"%s","matchId":"one","sequence":3,"reason":"hidden"}
                """.formatted(watch), 1100);
        wire.receive(snapshot, 1200);
        wire.receive(frame("update", watch, "one", 4, 5, true), 1250);
        check(wire.look(OWNER) == null, "removed matches never return");
        String second = frame("snapshot", watch, "two", 1, 5, false);
        wire.receive(second, 1300);
        check(wire.look(OWNER) != null, "new match on old watch");
        out.clear();
        wire.update(new PresenceProtocol.Targets(List.of(), true, true, true, true));
        check(wire.look(OWNER) == null, "TAB removal before next tick");
        wire.update(BOTH);
        wire.tick(1500);
        check(types(out).equals(List.of("offer.remove", "watch.remove", "offer.add", "watch.add"))
                && !watch(out.get(3)).equals(watch), "replace TAB row");
        wire.receive(second, 1510);
        check(wire.look(OWNER) == null, "old watch");
        out.clear();
        wire.receive("""
                {"type":"epoch.changed","epoch":129,"salt":"BAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA","epochSeconds":900}
                """, 1600);
        check(types(out).equals(List.of("visibility.set", "offer.add", "watch.add"))
                && !tag.equals(out.get(1).getAsJsonArray("tags").get(0).getAsString()), "rebuild on new period");
        wire.receive(frame("snapshot", watch(out.get(2)), "old", 1, 5, false), 1650);
        check(wire.look(OWNER) == null, "old epoch");
        wire.tick(2600);
        check(out.get(3).get("selfSequence").getAsLong() == 5, "owner sequence survives rotation");
        try {
            wire.tick(46_002);
            throw new AssertionError("Missing heartbeat timeout");
        } catch (PresenceProtocol.Stop timeout) {
            check(timeout.status == PresenceClient.Status.RETRYING, "timeout must request fresh connection");
        }
        out.clear();
        PresenceProtocol fresh = new PresenceProtocol(SERVER, VIEWER, BOTH, s -> out.add(PresenceJson.parse(s)), 50_000);
        check(fresh.look(VIEWER) == null && fresh.look(OWNER) == null, "no cache on reconnect");
        fresh.receive(WELCOME, 50_100);
        check(types(out).equals(List.of("visibility.set", "offer.add", "watch.add")), "rebuild after loss");
    }

    private static void limitsAndPermissions() {
        List<JsonObject> out = new ArrayList<>();
        var players = List.of(OWNER, new UUID(0, 2), new UUID(0, 3), new UUID(0, 4));
        var both = new PresenceProtocol.Targets(players, true, true, true, false);
        var wire = new PresenceProtocol(SERVER, VIEWER, both, s -> out.add(PresenceJson.parse(s)), 0);
        wire.receive(WELCOME, 0);
        check(types(out).equals(List.of("visibility.set", "offer.add", "offer.add", "watch.add", "watch.add")),
                "batches");
        check(out.get(1).getAsJsonArray("tags").size() == 2 && out.get(2).getAsJsonArray("tags").size() == 1
                && out.get(4).getAsJsonArray("watches").size() == 1, "caps");
        out.clear();
        wire.update(new PresenceProtocol.Targets(players, false, true, true, false));
        wire.tick(100);
        check(types(out).equals(List.of("offer.clear")), "publish off, keep watches");
        out.clear();
        wire.update(new PresenceProtocol.Targets(players, true, false, false, false));
        wire.tick(200);
        check(types(out).equals(List.of("watch.remove", "watch.remove", "visibility.set", "offer.add", "offer.add"))
                && !out.get(2).get("showName").getAsBoolean(), "restore publisher and stop watching");
        out.clear();
        var reader = new PresenceProtocol(SERVER, VIEWER, BOTH, s -> out.add(PresenceJson.parse(s)), 0);
        reader.receive(WELCOME.replace(",\"presence:publish\"", ""), 0);
        check(types(out).equals(List.of("watch.add")), "negotiated grants");
        check(!reader.permits(new PresenceProtocol.Targets(players, true, false, false, false)),
                "disabled last negotiated direction");
        try (var client = new PresenceClient()) {
            var access = new HubClient.Access("access", "refresh", 60, "device", List.of("appearance:read"));
            client.update(access, "game.local", 25565, VIEWER, Set.of(OWNER), true, true);
            check(client.status() == PresenceClient.Status.DENIED, "no presence grants");
            client.update(access, "game.local", 25565, VIEWER, Set.of(OWNER), false, false);
            check(client.status() == PresenceClient.Status.OFF, "disabled");
        }
    }

    private static void malformed() {
        List<JsonObject> out = new ArrayList<>();
        var wire = new PresenceProtocol(SERVER, VIEWER, BOTH, s -> out.add(PresenceJson.parse(s)), 0);
        wire.receive(WELCOME, 0);
        String snapshot = frame("snapshot", watch(out.get(2)), "one", 1, 4, true);
        for (String invalid : List.of(
                snapshot.replace("\"skin\":", "\"skin\":\"ginger\",\"skin\":"),
                snapshot.replace("\"skin\":", "\"extra\":true,\"skin\":"),
                snapshot.replace("Mica", "x".repeat(25)), snapshot + snapshot, " ".repeat(65_537) + snapshot)) {
            try {
                wire.receive(invalid, 100);
                throw new AssertionError("Invalid snapshot accepted");
            } catch (IllegalArgumentException expected) {
                check(wire.look(OWNER) == null, "malformed frame did not mutate state");
            }
        }
        try {
            wire.receive("{\"type\":\"error\",\"code\":\"expired_access\",\"fatal\":true}", 200);
            throw new AssertionError("Expired credential accepted");
        } catch (PresenceProtocol.Stop expired) {
            check(expired.status == PresenceClient.Status.EXPIRED, "request token rotation");
        }
    }

    private static String frame(String type, String watch, String match, int sequence, int revision, boolean named) {
        return """
                {"type":"appearance.%s","epoch":128,"watchId":"%s","matchId":"%s","sequence":%d,
                 "appearanceRevision":%d,"appearance":{"skin":"silver"%s}}
                """.formatted(type, watch, match, sequence, revision, named ? ",\"name\":\"Mica\"" : "");
    }

    private static String watch(JsonObject frame) {
        return frame.getAsJsonArray("watches").get(0).getAsJsonObject().get("watchId").getAsString();
    }

    private static List<String> types(List<JsonObject> out) {
        return out.stream().map(message -> message.get("type").getAsString()).toList();
    }

    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
