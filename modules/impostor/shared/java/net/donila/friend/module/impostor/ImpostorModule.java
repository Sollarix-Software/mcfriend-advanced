package net.donila.friend.module.impostor;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;
import static net.donila.friend.module.impostor.ImpostorStory.*;

/** One integrated-server session. A lock survives even when the story cannot be decoded. */
public final class ImpostorModule implements FriendModule {
    private static volatile MinecraftServer locked;
    private static volatile ImpostorModule running;
    private final ImpostorDirector director;
    private volatile View current;
    private boolean suspended;

    private ImpostorModule(ImpostorDirector director) { this.director = director; }
    @Override public String id() { return "impostor"; }

    public static boolean locked(MinecraftServer server) {
        return server != null && locked == server;
    }

    public static void register() {
        Platform.get().events().serverStopping(ImpostorModule::close);
        Platform.get().events().serverStopped(ImpostorModule::close);
        Platform.get().events().serverTickStart(server -> {
            ImpostorModule session = running;
            if (session == null || !locked(server) || !session.check()) return;
            // The second companion keeps its own clock even when Borya is fainted or unloaded.
            if (session.director.story.companion()) session.pulse();
        });
        Platform.get().events().playerJoin((player, server) -> {
            if (!locked(server)) return;
            if (running != null) running.check();
            else ImpostorWorld.damaged(player);
        });
        ImpostorWorld.interactions();
    }

    public static void open(MinecraftServer server, int difficulty, boolean creating) {
        if (locked(server) || !ImpostorWorld.integrated(server)) return;
        locked = server;
        try {
            ImpostorStorage data = ImpostorStorage.open(server);
            if (data.story == null && creating) {
                data.story = new ImpostorStory(difficulty);
                data.changed();
            }
            if (data.story == null || data.story.difficulty != difficulty) {
                throw new IllegalStateException("Missing or incompatible mcfriend_impostor record");
            }
            running = new ImpostorModule(new ImpostorDirector(data, new ImpostorWorld(server)));
            FriendModules.local(running);
        } catch (RuntimeException error) {
            McFriend.LOGGER.error("Impostor story suspended. Keep the world backup and check mcfriend_impostor.dat", error);
        }
    }

    private static void close(MinecraftServer server) {
        if (!locked(server)) return;
        if (running != null) running.pause();
        running = null;
        FriendModules.local(null);
        locked = null;
    }

    private void pause() {
        current = null;
        director.world.release();
        director.storage.changed();
        suspended = true;
    }

    private boolean check() {
        if (!director.world.privateSession()) {
            if (!suspended) pause();
            return false;
        }
        if (current != null && !director.world.available(director.story.companion())) {
            director.world.release();
            current = null;
        }
        suspended = false;
        return true;
    }

    @Override public void tick(BoryaEntity borya) {
        if (suspended || !director.world.bind(borya, director.story.original)) return;
        if (!director.story.companion()) pulse();
    }

    private void pulse() {
        if (!director.world.pulse() || !director.world.available(director.story.companion())) return;
        director.tick();
        publish();
    }

    private void publish() {
        current = director.story.journal() ? new View(director) : null;
    }

    static boolean hit(Object player, Object entity) {
        ImpostorModule session = running;
        return session != null && session.check() && session.director.hit(player, entity);
    }

    public static View view() {
        ImpostorModule session = running;
        return session == null ? null : session.current;
    }

    public static int skin() {
        View view = view();
        return view == null ? -1 : CompanionLooks.skin(view.skin);
    }

    public static int coat() {
        View view = view();
        return view == null ? -1 : view.coat;
    }

    public static boolean trusts(BoryaEntity who) {
        ImpostorModule session = running;
        return session != null && !session.suspended && session.director.world.who == who
                && session.director.story.ending == Ending.FRIEND;
    }

    public static String scarf() {
        View view = view();
        return view == null ? "" : view.scarf;
    }

    /** Dispatch to the integrated server. Reject a stale screen from a previous world or stage. */
    public static void submit(View shown, String action) {
        MinecraftServer server = locked;
        ImpostorModule session = running;
        if (shown == null || session == null || server == null) return;
        server.execute(() -> {
            if (running != session || !locked(server) || !session.check()) return;
            View now = session.current;
            if (now == null || !now.actor.equals(shown.actor) || now.phase != shown.phase) return;
            session.director.action(action);
            session.publish();
        });
    }

    /** Only immutable values cross the single-player thread boundary. */
    public static final class View {
        public final Phase phase;
        public final Scene scene;
        public final Ending ending;
        public final Order order;
        public final boolean companion, decoy, merge, epilogue, heard, found, tracking;
        public final int skin, boryaId, clues, attacks, bond, word, hp, coat, nature;
        public final String scarf, first, left, right, name, memory;
        public final long copy;
        public final double x, y, z;
        private final java.util.UUID actor;

        View(ImpostorDirector d) {
            ImpostorStory s = d.story;
            ImpostorWorld w = d.world;
            phase = s.phase;
            scene = s.playing;
            ending = s.ending;
            order = s.order;
            actor = s.actor;
            companion = s.companion();
            copy = companion ? Long.MAX_VALUE : s.copyAt;
            skin = companion ? (Math.max(0, s.skin) + 1) % CompanionLooks.SKINS : s.skin;
            scarf = companion ? "cyan" : s.scarf;
            boryaId = companion ? -1 : w.boryaId();
            clues = s.clues;
            attacks = s.attacks;
            coat = companion ? -1 : CompanionLooks.coat(s.coat);
            nature = s.nature;
            bond = s.bond;
            name = s.name;
            hp = (int) Math.ceil(s.health);
            word = s.word;
            heard = s.overheard;
            merge = s.canMerge();
            found = s.found;
            epilogue = s.epilogue;
            tracking = s.tracking;
            first = s.originSet ? w.coordinates(s.first) : "";
            left = companion ? "" : w.position(s.real == 0);
            right = companion ? "" : w.position(s.real == 1);
            memory = s.recent;
            decoy = s.shadow() && !tracking && w.present() && (s.clock / 60) % 2 == 0;
            x = w.x();
            y = w.y();
            z = w.z();
        }
    }
}
