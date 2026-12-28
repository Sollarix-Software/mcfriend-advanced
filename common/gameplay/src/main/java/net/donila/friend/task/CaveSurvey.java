package net.donila.friend.task;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;

/** Survey pacing, remembered ore and interruptions by underground encounters. */
public abstract class CaveSurvey<W,P> {
    abstract W world(BoryaEntity who);
    abstract double distance(P pos, P other);
    abstract boolean far(BoryaEntity who, P pos);
    final Map<Underground.Ore, Long> namedIn = new EnumMap<>(Underground.Ore.class);
    final Set<Underground.Ore> named3 = EnumSet.noneOf(Underground.Ore.class);
    final Set<P> named2 = new HashSet<>();
    final Set<P> youBreaks2 = new HashSet<>();
    Underground.Display wait2;
    Underground.Meeting met;
    abstract void searchDroppedItem(W world3, BoryaEntity who);
    abstract void trackUp(W world3, BoryaEntity who);
    abstract void trackBehindByYou(BoryaEntity who);
    abstract void alive(W world3, BoryaEntity who);
    abstract void darkNearest(BoryaEntity who);
    abstract void landmark2(W world3, BoryaEntity who);
    abstract void inspects(W world3, BoryaEntity who);

    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            W world3 = world(who);
            if (ErrandWorld.age(who) % 10 == 0) {
                this.searchDroppedItem(world3, who);
                this.trackUp(world3, who);
                this.trackBehindByYou(who);
            }

            if (ErrandWorld.age(who) % 20 == 0) {
                this.alive(world3, who);
                this.darkNearest(who);
            }

            if (ErrandWorld.age(who) % 40 == 0) {
                this.landmark2(world3, who);
                if (this.wait2 != null && MinePort.now(who) - this.wait2.whenName() > 600L) {
                    this.wait2 = null;
                }

                this.named2.removeIf(toward -> far(who, toward));
                this.youBreaks2.removeIf(toward -> far(who, toward));
                if (this.wait2 == null && this.met == null && !who.building22().existsMet() && Underground.free(who) && Cramped.underGround(MinePort.server(who), ErrandWorld.block(who))) {
                    if (who.nearbyOwner(16.0) != null) {
                        this.inspects(world3, who);
                    }
                }
            }
        }
    }

    final boolean mayNamed(long now2, Underground.Ore which, P where) {
        if (this.named2.stream().anyMatch(n2 -> distance(n2, where) <= 9.0)) {
            return false;
        }

        if (which.always()) {
            return true;
        }

        Long was = this.namedIn.get(which);
        return was == null || now2 - was >= (which == Underground.Ore.COAL ? 3600L : 2400L);
    }

    final void named(long now2, Underground.Ore which, P where) {
        this.namedIn.put(which, now2);
        this.named3.add(which);
        this.named2.add(where);
    }
}
