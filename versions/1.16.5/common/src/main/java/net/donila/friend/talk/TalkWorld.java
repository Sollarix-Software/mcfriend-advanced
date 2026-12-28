package net.donila.friend.talk;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.shim.ItemOwner;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

abstract class TalkWorld {
    PlayerEntity to;
    ItemEntity fetching;
    Vec3d aimedAt = Vec3d.ZERO;
    final Set<ItemEntity> refused = new HashSet<ItemEntity>();

    int age(BoryaEntity who) { return who.age; }

    Talk.Line begin(BoryaEntity who, String name, String task, List<String> answers, boolean wait, int seconds) {
        if (!(to instanceof ServerPlayerEntity)) return null;
        return Talk.begin(who, (ServerPlayerEntity) to, name, task, answers, wait, seconds,
            who.switched("говорить через ЛЛМ"), who.tasks().current());
    }

    String itemName() { return fetching.getStack().getName().getString(); }

    double movedSquared() { return fetching.getPos().squaredDistanceTo(aimedAt); }

    void walkToGift(BoryaEntity who) {
        who.WalkTo(this.fetching.getBlockPos());
        this.aimedAt = this.fetching.getPos();
    }

    ItemEntity thrown(BoryaEntity who) {
        if (this.to == null) {
            return null;
        }
        ItemEntity best = null;
        double closest = TalkAction.FETCH_FROM * TalkAction.FETCH_FROM;
        for (ItemEntity dropped : who.getEntityWorld().getNonSpectatingEntities(ItemEntity.class, who.getBoundingBox().expand(TalkAction.FETCH_FROM, 8.0, TalkAction.FETCH_FROM))) {
            double away;
            if (!alive(dropped) || this.refused.contains(dropped) || ItemOwner.of(dropped) != this.to || !((away = who.squaredDistanceTo((Entity)dropped)) < closest)) continue;
            closest = away;
            best = dropped;
        }
        return best;
    }

    boolean within(BoryaEntity who, ItemEntity what) {
        double reach = Settings.get().pickupReach();
        return who.getBoundingBox().expand(reach, 0.5, reach).intersects(what.getBoundingBox());
    }

    static boolean alive(ItemEntity what) {
        return what.isAlive() && !what.removed;
    }
}
