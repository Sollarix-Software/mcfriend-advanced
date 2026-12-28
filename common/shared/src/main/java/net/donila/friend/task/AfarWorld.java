package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

abstract class AfarWorld implements Task {
    Entity who2;

    static Entity whomGen(BoryaEntity who) {
        long now2 = who.level().getGameTime();
        List<Mob> nearby = who.level()
            .getEntitiesOfClass(
                Mob.class,
                who.getBoundingBox().inflate(32.0),
                actorValue -> actorValue.isAlive()
                    && Lines.fromAfar(actorValue)
                    && !Threat.threat(actorValue)
                    && actorValue.distanceTo(who) <= Lines.fromAfarFar(actorValue)
                    && who.said().may(Lines.name(actorValue), now2)
            );
        Entity nearest2 = null;
        double nearest = 1024.0;

        for (Mob who2 : nearby) {
            double far = who2.distanceToSqr(who);
            if (far <= nearest && Sights.saw22(who, who2)) {
                nearest = far;
                nearest2 = who2;
            }
        }

        return nearest2;
    }
}
