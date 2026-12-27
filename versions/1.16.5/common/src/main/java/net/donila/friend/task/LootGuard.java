package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;

final class LootGuard implements Task {
    private final HelpApproach approach = new HelpApproach();
    private BlockPos target;

    public String name() { return "Сторожу вещи"; }
    public int rank() { return 11; }
    public boolean claims(BoryaEntity who) {
        return !who.inFaint() && !who.perished() && !who.isSleeping() && approach.ready(who)
            && (target = who.friendshipState().loot.target(who)) != null;
    }
    public void begin(BoryaEntity who) { approach.begin(who); }
    public boolean done(BoryaEntity who) { return target == null; }
    public void end(BoryaEntity who) { target = null; }
    public void tick(BoryaEntity who) {
        if (who.inFaint() || who.perished() || target != who.friendshipState().loot.target(who)) {
            end(who);
            return;
        }
        double x = target.getX() + 0.5, y = target.getY(), z = target.getZ() + 0.5;
        if (who.squaredDistanceTo(x, y, z) > 9.0) {
            if (!approach.advance(who, x, y, z, 1.15)) end(who);
        } else who.friendshipState().loot.guard(who);
    }
}
