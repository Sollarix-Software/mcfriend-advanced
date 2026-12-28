package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** Threats capable of reaching a companion on a temporary logging pillar. */
abstract class PillarWatch<M> {
    abstract M hissing(BoryaEntity who);
    abstract M arrow(BoryaEntity who);
    abstract M target(BoryaEntity who);
    abstract boolean spider(M mob);
    abstract double height(M mob);
    abstract double horizontal(BoryaEntity who, M mob);
    abstract double vertical(BoryaEntity who, M mob);

    final M threat(BoryaEntity who) {
        M enemy = hissing(who);
        if (enemy != null) return enemy;
        enemy = arrow(who);
        if (enemy != null) return enemy;
        enemy = target(who);
        if (enemy == null) return null;
        return reaches(spider(enemy), height(enemy), horizontal(who, enemy), vertical(who, enemy)) ? enemy : null;
    }

    static boolean reaches(boolean spider, double height, double horizontal, double vertical) {
        return spider && horizontal <= 4.0 || horizontal <= 3.0 && vertical < (height > 0.0 ? height : 2.0);
    }
}
