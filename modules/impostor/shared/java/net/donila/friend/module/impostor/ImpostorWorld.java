package net.donila.friend.module.impostor;

import java.util.Random;
import net.donila.friend.home.HomeMemory;
import net.minecraft.server.MinecraftServer;
import static net.donila.friend.module.impostor.ImpostorStory.Scene;

/** Shared decisions for the six encounters, staging and companion navigation. */
final class ImpostorWorld extends ImpostorAccess {
    private final Random random = new Random();
    private long window = NONE, pillow = NONE;
    private boolean retreating;

    ImpostorWorld(MinecraftServer server) { super(server); }

    boolean available(boolean companion) {
        if (player == null || !inOverworld() || !player.isAlive() || player.isSpectator()) return false;
        return companion || (who != null && together() && who.isAlive() && !who.perished() && !who.inFaint());
    }

    boolean home() { return who != null && who.home().primaryHome() != null; }
    boolean sleptAtHome() { return home() && who.byHome() && who.isSleeping(); }
    int skin() { return who.baseSkin(); }
    String scarf() { return who.scarf(); }
    boolean dark() { long time = Math.floorMod(day(), 24000L); return time >= 13000 && time < 23000; }
    double x() { return present() ? actor.getX() : 0; }
    double y() { return present() ? actor.getY() : 0; }
    double z() { return present() ? actor.getZ() : 0; }
    int target(Object entity) { return entity == who ? 1 : entity == actor ? 2 : 0; }
    String coordinates(long cell) { return bx(cell) + ", " + by(cell) + ", " + bz(cell); }
    String position(boolean original) {
        return original ? coordinates(boryaPos()) : present() ? coordinates(actorPos()) : "…";
    }
    boolean near(long cell, int distance) {
        return Math.abs(by(cell) - dy()) < distance && Math.hypot(bx(cell) - dx(), bz(cell) - dz()) < distance;
    }
    boolean reunion() { return distance() <= 8; }
    boolean bothNear() { return present() && near(actorPos(), 14) && distance() <= 14; }
    boolean close() { return present() && near(actorPos(), 6); }
    boolean listening() { return present() && near(actorPos(), 12) && visible(); }
    boolean tooClose() { return present() && near(actorPos(), 14); }
    boolean watched() { return gaze() > 0.88 && visible(); }
    void observe() { if (present()) look(); }
    void halt() { if (present()) actor.stop(); }

    long spot(int min, int max) {
        long center = here();
        for (int i = 0; i < 32; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = min + random.nextInt(max - min + 1);
            int x = bx(center) + (int)Math.round(Math.cos(angle) * distance);
            int z = bz(center) + (int)Math.round(Math.sin(angle) * distance);
            for (int dy = 0; dy <= 10; dy++) {
                long pos = pack(x, by(center) + (dy % 2 == 0 ? dy / 2 : -(dy + 1) / 2), z);
                if (safe(pos)) return pos;
            }
        }
        return NONE;
    }

    void show(ImpostorStory s, long location) {
        if (location == NONE || !safe(location)) return;
        clear();
        spawn(s, location);
        observe();
    }

    int feasible() {
        window = pillow = NONE;
        int mask = (1 << Scene.GIFT.ordinal()) | (1 << Scene.PAGE.ordinal());
        mask |= 1 << (underground() ? Scene.TUNNEL : Scene.WOODS).ordinal();
        if (!dark()) return mask;
        long at = here();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = -2; y <= 3; y++) {
            long cell = pack(bx(at) + x, by(at) + y, bz(at) + z);
            if (pillow == NONE && bed(cell)) {
                long above = pack(bx(cell), by(cell) + 1, bz(cell));
                if (safeAboveBed(above)) pillow = above;
            }
            if (window == NONE && glass(cell)) {
                int offsetX = Math.abs(x) >= Math.abs(z) ? Integer.signum(x) : 0;
                int offsetZ = offsetX == 0 ? Integer.signum(z) : 0;
                for (int offset = 0; offset <= 2; offset++) {
                    long outside = pack(bx(cell) + offsetX, by(cell) - offset, bz(cell) + offsetZ);
                    if (safe(outside)) { window = outside; break; }
                }
            }
        }
        if (window != NONE) mask |= 1 << Scene.WINDOW.ordinal();
        if (pillow != NONE) mask |= 1 << Scene.BED.ordinal();
        return mask;
    }

    boolean play(ImpostorStory s, Scene scene) {
        clear();
        if (scene == Scene.PAGE) return true;
        if (scene == Scene.BED || scene == Scene.WINDOW) feasible();
        if (scene == Scene.BED) {
            if (pillow == NONE) return false;
            spawn(s, pillow);
            if (present()) lie();
        } else {
            long at = scene == Scene.WINDOW ? window : scene == Scene.GIFT ? spot(2, 4) : spot(7, 16);
            show(s, at);
            if (scene == Scene.WOODS) noise();
        }
        return present();
    }

    void act(Scene scene) {
        if (!present() || scene == Scene.BED) return;
        look();
        if (scene == Scene.GIFT || scene == Scene.TUNNEL) swing();
        if (scene == Scene.TUNNEL && !close()) move(here());
    }

    void follow(boolean low, long clock) {
        if (!present()) return;
        crouch(low);
        look();
        if (!near(actorPos(), 5) && clock % 60 == 0) move(here());
        if (clock % 160 == 0) swing();
    }

    void retreat(long clock) {
        if (who.ordered() || who.isSleeping() || distance() > 10 || clock % 100 != 0) return;
        long spot = spot(14, 22);
        if (spot != NONE) {
            sendOriginal(spot);
            retreating = true;
        }
    }

    void gather() {
        if (!who.ordered() && !who.isSleeping() && distance() > 5) sendOriginal(here());
        retreating = false;
    }

    void release() {
        if (retreating && who != null && !who.ordered()) who.stop();
        retreating = false;
        clear();
    }

    void note() { who.diary().write(day(), translation("title").getString(), translation("page.5").getString(), "", "impostor"); }
    void sense(long clock) {
        if (clock % 200 == 0 && threat(24) != null) message("sense");
    }

    float vitality(boolean recover) {
        if (recover && close() && actor.getHealth() < 20) actor.heal(1.0F);
        return actor.getHealth();
    }

    void stay(long cell) {
        if (Math.hypot(x() - bx(cell), z() - bz(cell)) > 2 && safe(cell)) move(cell);
    }

    void goHome() {
        HomeMemory.Home h = who == null ? null : who.home().primaryHome();
        if (h == null) return;
        for (int y = h.lower(); y <= Math.min(h.top(), h.lower() + 16); y++) {
            long cell = pack((int)Math.floor(h.x()), y, (int)Math.floor(h.z()));
            if (safe(cell)) { stay(cell); return; }
        }
    }

    void defend(int bond, long clock) {
        if (threat(12) == null) follow(false, clock);
        else fight(2 + bond / 3);
    }
}
