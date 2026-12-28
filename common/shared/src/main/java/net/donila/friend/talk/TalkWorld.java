package net.donila.friend.talk;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

abstract class TalkWorld {
    Player to;
    ItemEntity fetching;
    Vec3 aimedAt = Vec3.ZERO;
    final Set<ItemEntity> refused = new HashSet<>();

    int age(BoryaEntity who) { return who.tickCount; }

    Talk.Line begin(BoryaEntity who, String name, String task, List<String> answers, boolean wait, int seconds) {
        if (!(to instanceof ServerPlayer)) return null;
        return Talk.begin(who, (ServerPlayer) to, name, task, answers, wait, seconds,
            who.switched("говорить через ЛЛМ"), who.tasks().current());
    }

    String itemName() { return fetching.getItem().getHoverName().getString(); }

    double movedSquared() { return fetching.position().distanceToSqr(aimedAt); }

    void walkToGift(BoryaEntity who) {
        who.sendTo(this.fetching.blockPosition());
        this.aimedAt = this.fetching.position();
    }

    ItemEntity thrown(BoryaEntity who) {
        if (this.to == null) {
            return null;
        }

        ItemEntity best = null;
        double closest = TalkAction.FETCH_FROM * TalkAction.FETCH_FROM;

        for (ItemEntity dropped : who.level().getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(TalkAction.FETCH_FROM, 8.0, TalkAction.FETCH_FROM))) {
            if (alive(dropped) && !this.refused.contains(dropped) && dropped.getOwner() == this.to) {
                double away = who.distanceToSqr(dropped);
                if (away < closest) {
                    closest = away;
                    best = dropped;
                }
            }
        }

        return best;
    }

    boolean within(BoryaEntity who, ItemEntity what) {
        double reach = Settings.get().pickupReach();
        return who.getBoundingBox().inflate(reach, 0.5, reach).intersects(what.getBoundingBox());
    }

    static boolean alive(ItemEntity what) {
        return what.isAlive() && !what.isRemoved();
    }
}
