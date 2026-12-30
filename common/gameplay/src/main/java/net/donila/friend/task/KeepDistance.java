package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;

/** A short walk away from unwelcome company, using ordinary navigation only. */
final class KeepDistance implements Task {
    private static final double TOO_CLOSE = 5.0;
    private static final double COMFORTABLE = 7.0;
    private final ErrandWorld.Recipient site = new ErrandWorld.Recipient();
    private int nextCheck;
    private int deadline;

    @Override public String name() { return "Держится на расстоянии"; }
    @Override public int rank() { return 11; }

    private boolean free(BoryaEntity who) {
        return !who.isSleeping() && !who.inFaint() && !who.perished() && !who.inPathHome()
            && !ErrandWorld.riding(who) && !ErrandWorld.wet(who) && !who.enemy().alert();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        int now = ErrandWorld.age(who);
        if (now < nextCheck || !who.tasks().withoutDoes() || !ErrandWorld.server(who)) return false;
        nextCheck = now + 10;
        if (!free(who)) return false;
        site.player = null;
        List<ErrandWorld.Recipient> nearby = new ArrayList<>();
        CampWorld.guests(who).forEach(player -> {
            double distance = who.distanceTo(player);
            if (distance > COMFORTABLE + 6 || !ErrandWorld.activePlayer(who, player)
                    || !who.keepsDistance(ErrandWorld.id(player)) || !ErrandWorld.visible(who, player)) return;
            ErrandWorld.Recipient other = new ErrandWorld.Recipient();
            other.player = player;
            nearby.add(other);
            if (distance <= TOO_CLOSE && (site.player == null || distance < who.distanceTo(site.player))) {
                site.player = player;
            }
        });
        if (site.player == null) return false;
        site.current = ErrandWorld.block(who);
        site.target = Spots.near(ErrandWorld.level(who), Spots.of(ErrandWorld.level(who)),
            site.current, 3, 6, 1, 1, site.current, ErrandWorld.height(who), point -> {
                double x = point.getX() + 0.5, z = point.getZ() + 0.5;
                if (!away(who.getX(), who.getZ(), site.player.getX(), site.player.getZ(), x, z)) return false;
                for (ErrandWorld.Recipient other : nearby) {
                    if (other.player == site.player) continue;
                    double before = Math.hypot(who.getX() - other.player.getX(), who.getZ() - other.player.getZ());
                    if (Math.hypot(x - other.player.getX(), z - other.player.getZ()) < Math.min(before, COMFORTABLE)) return false;
                }
                return !Terrain.byThorns(ErrandWorld.level(who), point);
            });
        if (site.target != null) return true;
        nextCheck = now + 40;
        site.player = null;
        return false;
    }

    static boolean headingAway(double x, double z, double playerX, double playerZ, double toX, double toZ) {
        return (x - playerX) * (toX - x) + (z - playerZ) * (toZ - z) >= 0;
    }

    static boolean away(double x, double z, double playerX, double playerZ, double toX, double toZ) {
        double goal = Math.min(COMFORTABLE, Math.max(TOO_CLOSE, Math.hypot(x - playerX, z - playerZ) + 3));
        return headingAway(x, z, playerX, playerZ, toX, toZ) && Math.hypot(toX - playerX, toZ - playerZ) >= goal;
    }

    @Override
    public void begin(BoryaEntity who) {
        deadline = ErrandWorld.age(who) + 60;
        if (!HelpMovement.move(who, site.target.getX() + 0.5, site.target.getY(), site.target.getZ() + 0.5, 1.1)) {
            deadline = ErrandWorld.age(who);
        }
    }

    @Override public void tick(BoryaEntity who) {}

    @Override
    public boolean done(BoryaEntity who) {
        return ErrandWorld.age(who) >= deadline || !free(who) || !ErrandWorld.activePlayer(who, site.player)
            || !who.keepsDistance(ErrandWorld.id(site.player)) || who.distanceTo(site.player) >= COMFORTABLE
            || !ErrandWorld.visible(who, site.player) || site.target.equals(ErrandWorld.block(who))
            || !headingAway(who.getX(), who.getZ(), site.player.getX(), site.player.getZ(),
                site.target.getX() + 0.5, site.target.getZ() + 0.5);
    }

    @Override
    public void end(BoryaEntity who) {
        who.getNavigation().stop();
        nextCheck = ErrandWorld.age(who) + 20;
        site.player = null;
        site.target = null;
    }
}
