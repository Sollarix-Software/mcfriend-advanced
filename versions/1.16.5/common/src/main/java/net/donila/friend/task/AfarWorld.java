package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;

abstract class AfarWorld implements Task {
    Entity who2;

    static Entity whomGen(BoryaEntity who) {
        long now2 = who.getEntityWorld().getTime();
        List<MobEntity> nearby = who.getEntityWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(32.0), who2 -> who2.isAlive() && Lines.fromAfar((Entity)who2) && !Threat.threat((Entity)who2) && (double)who2.distanceTo((Entity)who) <= Lines.fromAfarFar((Entity)who2) && who.said().may(Lines.name((Entity)who2), now2));
        MobEntity nearest2 = null;
        double nearest = 1024.0;
        for (MobEntity who2 : nearby) {
            double far = who2.squaredDistanceTo((Entity)who);
            if (!(far <= nearest) || !Sights.saw22((Entity)who, (Entity)who2)) continue;
            nearest = far;
            nearest2 = who2;
        }
        return nearest2;
    }
}
