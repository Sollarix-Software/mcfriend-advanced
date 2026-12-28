package net.donila.friend.wheel;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.OwnMine;

public final class Wheel {
    public static String inMineCannot(BoryaEntity who) { return ""; }
    public static void inMineIWillGo(BoryaEntity who, UUID owner, long now, OwnMine.Goal goal) {
        if (!who.owner.equals(owner) || who.ownMine().preparing() || who.departed != null
                || !who.food || who.torches < 4 || goal == OwnMine.Goal.DIAMOND && !who.pick)
            throw new AssertionError("invalid departure");
        who.departed = goal;
    }
}
