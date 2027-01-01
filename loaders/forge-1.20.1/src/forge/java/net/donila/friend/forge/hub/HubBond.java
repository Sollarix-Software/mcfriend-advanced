package net.donila.friend.forge.hub;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Companions;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.PlayerRelations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server observations stay local. The client queues only approved action kinds and UTC times. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class HubBond {
    private static final Map<PlayerRelations, Map<UUID, Double>> STORED = new WeakHashMap<>();
    private record Visit(IntegratedServer server, UUID owner, UUID companion, PlayerRelations relations,
                         Double trust, boolean near, boolean nether) {}
    private static volatile Visit observed;
    private static volatile Visit recording;
    private static Visit decision;
    private static boolean fresh, importing, met, nether;
    private static Instant since;
    private static long started;

    private HubBond() {}

    public static synchronized void restored(PlayerRelations record, UUID player, double trust) {
        if (!HubBinding.ENABLED || player == null) return;
        double value = Double.isFinite(trust) && trust >= 0 && trust <= 10 ? trust : Double.NaN;
        STORED.computeIfAbsent(record, ignored -> new HashMap<>()).merge(player, value, (a, b) -> Double.NaN);
    }

    public static synchronized void cleared(PlayerRelations record) { STORED.remove(record); }

    static synchronized Double savedTrust(PlayerRelations record, UUID player) {
        Double trust = STORED.getOrDefault(record, Map.of()).get(player);
        return trust != null && Double.isFinite(trust) ? trust : null;
    }

    @SubscribeEvent
    public static void observe(TickEvent.ServerTickEvent event) {
        if (!HubBinding.ENABLED || event.phase != TickEvent.Phase.END) return;
        observed = event.getServer() instanceof IntegratedServer server ? visit(server) : null;
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        Visit row = observed;
        if (row != null && row.server() == event.getServer()) observed = null;
    }

    private static boolean sameOwner(Visit accepted, Visit row) {
        return row != null && accepted.server() == row.server() && accepted.relations() == row.relations()
                && accepted.owner().equals(row.owner()) && accepted.companion().equals(row.companion());
    }

    private static Visit visit(IntegratedServer server) {
        if (!HubCloud.privateWorld(server) || !Companions.personal(server)) return null;
        var owner = server.getPlayerList().getPlayers().get(0);
        if (!server.isSingleplayerOwner(owner.getGameProfile()) || owner.isSpectator() || !owner.isAlive()) return null;
        BoryaEntity who = Companions.ownedBy(owner);
        if (who == null || who.getType() != ModEntities.BORYA || !who.isOwnedBy(owner)
                || who.sharedCompanion() || !who.isAlive() || who.isRemoved()) return null;
        boolean near = who.level() == owner.level() && !who.inFaint() && owner.distanceToSqr(who) <= 32 * 32;
        return new Visit(server, owner.getUUID(), who.getUUID(), who.relations(),
                savedTrust(who.relations(), owner.getUUID()), near, owner.level().dimension() == Level.NETHER);
    }

    private static Visit current() {
        var game = Minecraft.getInstance();
        Visit row = observed;
        if (row == null || game.getSingleplayerServer() != row.server() || !HubCloud.privateWorld(row.server())
                || game.player == null || !row.owner().equals(game.player.getUUID())) return null;
        return row;
    }

    public static void action(PlayerRelations record, UUID player, String kind) {
        Visit accepted = recording;
        if (accepted == null || record != accepted.relations() || !accepted.owner().equals(player)
                || !accepted.server().isSameThread() || !sameOwner(accepted, visit(accepted.server()))) return;
        Instant when = Instant.now();
        Minecraft.getInstance().execute(() -> {
            if (recording == accepted && sameOwner(accepted, current()) && HubCloud.canRecord()) {
                HubCloud.memory().event(kind, when, null);
            }
        });
    }

    static void reset() {
        recording = decision = null;
        fresh = importing = met = nether = false;
        since = null;
    }

    static Double offer() {
        if (!HubCloud.canRecord() || fresh) return null;
        var summary = HubCloud.memory().relationship();
        if (summary == null || summary.revision() != 0) return null;
        Visit row = current();
        return row == null || !row.equals(decision) ? null : row.trust();
    }

    static boolean decide(boolean useTrust) {
        Double trust = offer();
        if (trust == null || importing) return false;
        if (useTrust) importing = HubCloud.memory().importTrust(rounded(trust));
        else fresh = true;
        return fresh || importing;
    }

    static double rounded(double value) { return Math.round(value * 2) / 2.0; }

    static boolean importing() { return importing; }

    static void tick(HubMemory sync) {
        Visit row = current();
        var summary = sync.relationship();
        if (!HubCloud.canRecord() || summary == null) {
            recording = null;
            since = null;
            return;
        }
        if (row == null || !row.equals(decision)) {
            finish(sync);
            if (decision == null || row == null || decision.relations() != row.relations()) fresh = false;
            if (recording != null && !sameOwner(recording, row)) recording = null;
            decision = row;
        }
        if (row == null) return;
        if (summary.revision() > 0) importing = false;
        if (importing && sync.problem().equals("rejected")) importing = false;
        if (importing || offer() != null || Minecraft.getInstance().isPaused()) {
            finish(sync);
            recording = null;
            return;
        }
        if (recording == null) recording = row;
        if (!row.near()) {
            finish(sync);
            return;
        }
        if (!met && !summary.met()) met = sync.event("met", Instant.now(), null);
        if (row.nether() && !nether && !summary.nether()) nether = sync.event("first_nether", Instant.now(), null);
        if (since == null) {
            since = Instant.now().truncatedTo(ChronoUnit.SECONDS);
            started = System.nanoTime();
        } else if (System.nanoTime() - started >= 60_000_000_000L) {
            finish(sync);
        }
    }

    private static void finish(HubMemory sync) {
        if (since == null) return;
        long seconds = Math.min(60, (System.nanoTime() - started) / 1_000_000_000L);
        if (seconds > 0) sync.event("together", since, since.plusSeconds(seconds));
        since = null;
    }
}
