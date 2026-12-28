package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;

/** Confidence in a fight, including other known opponents within sixteen blocks. */
abstract class CombatRating<M> {
    enum Kind { AVOID, SMALL, LIGHT, ZOMBIE, LARGE, RANGED, TRIDENT, CREEPER, HARD, HEAVY, OTHER }

    abstract String vanillaType(M mob);
    abstract int slimeSize(M mob);
    abstract boolean trident(M mob);
    abstract boolean babyZombie(M mob);

    private Kind kind(M mob) {
        String type = vanillaType(mob);
        switch (type) {
            case "bee": case "warden": case "wither": case "ender_dragon":
            case "elder_guardian": case "phantom": return Kind.AVOID;
        }
        int size = slimeSize(mob);
        if (size >= 0) return size >= 4 ? Kind.LARGE : Kind.SMALL;
        switch (type) {
            case "silverfish": case "endermite": case "goat": return Kind.SMALL;
            case "spider": case "wolf": return Kind.LIGHT;
            case "skeleton": case "stray": case "pillager": case "bogged": return Kind.RANGED;
            case "creeper": return Kind.CREEPER;
            case "zombie": case "husk": case "zombie_villager": case "drowned":
                if (trident(mob)) return Kind.TRIDENT;
                return babyZombie(mob) ? Kind.LARGE : Kind.ZOMBIE;
            case "cave_spider": return Kind.LARGE;
            case "witch": case "polar_bear": case "guardian": case "zombified_piglin": case "vex": return Kind.HARD;
            case "vindicator": case "enderman": case "evoker": return Kind.HEAVY;
            default: return Kind.OTHER;
        }
    }
    final boolean close(M mob) {
        if (arrows(mob) || trident(mob)) return false;
        switch (vanillaType(mob)) {
            case "witch": case "creeper": case "guardian": case "evoker": return false;
            default: return true;
        }
    }
    abstract boolean arrows(M mob);
    abstract boolean targetingPlayer(M mob);
    abstract boolean nearby(BoryaEntity who, M mob);
    abstract boolean sameType(M a, M b);
    abstract boolean dangerous(M mob);
    abstract List<M> enemies(BoryaEntity who);
    abstract Set<String> tags(M mob);
    abstract double bonus(BoryaEntity who, boolean arrows, M goal);
    abstract boolean drowned(M mob);
    abstract boolean wet(M mob);
    abstract boolean village(BoryaEntity who);
    abstract boolean creeper(M mob);
    abstract double distanceHome(M mob, HomeMemory.Home home);
    abstract boolean unarmed(BoryaEntity who);
    abstract boolean disabled(BoryaEntity who);

    final double weight(M mob, boolean netherite) {
        switch (kind(mob)) {
            case AVOID: return 1000;
            case SMALL: return 2;
            case LIGHT: return 4;
            case ZOMBIE: return 6;
            case LARGE: return 8;
            case RANGED: return Gear.skillSkeleton() ? 15 : 1000;
            case TRIDENT: return netherite ? 15 : 1000;
            case CREEPER: return Gear.skillCreeper() ? 12 : 1000;
            case HARD: return 16;
            case HEAVY: return 30;
            default: return 50;
        }
    }

    final double stock(BoryaEntity who) { return stock(who, false, null); }

    final double stock(BoryaEntity who, boolean arrows, M goal) {
        float health = who.getHealth() / who.getMaxHealth();
        return (10.0 + bonus(who, arrows, goal)) * (health > 0.75F ? 1.0F : health);
    }

    final boolean arrowOnAccount(BoryaEntity who, M goal) {
        if (goal != null && arrows(goal)) return true;
        for (M mob : enemies(who)) if (nearby(who, mob) && arrows(mob)) return true;
        return false;
    }

    final double sum(BoryaEntity who, M goal) {
        double primary = goal == null ? 0 : contribution(who, goal);
        double total = 0;
        double strongest = primary;
        for (M mob : enemies(who)) {
            if (mob == goal || !nearby(who, mob)) continue;
            double threat = contribution(who, mob);
            total += threat;
            strongest = Math.max(strongest, threat);
        }
        total += primary;
        return Gear.canSpan(who) ? strongest + (total - strongest) * (2.0 / 3.0) : total;
    }

    private double contribution(BoryaEntity who, M mob) {
        double score = weight(mob, Gear.netheriteAll(who));
        return targetingPlayer(mob) && close(mob) ? score / (score == 50 ? 2 : 5) : score;
    }

    final boolean canManage(BoryaEntity who, M goal) {
        return !dangerous(goal) && sum(who, goal) <= stock(who, arrowOnAccount(who, goal), goal);
    }

    final Set<String> mark2(BoryaEntity who, M goal) {
        Set<String> result = new HashSet<>(tags(goal));
        for (M mob : enemies(who)) {
            if (mob == goal || !nearby(who, mob)) continue;
            result.add("много");
            if (!sameType(mob, goal)) result.add("разные");
        }
        if (drowned(goal)) result.add(wet(goal) ? "в воде" : "на суше");
        if (village(who)) result.add("в деревне");
        HomeMemory.Home home = who.home().home();
        if (creeper(goal) && home != null && distanceHome(goal, home) <= 12) result.add("у дома");
        result.add(tone(strength(who, goal)));
        if (unarmed(who)) result.add("кулаки");
        return result;
    }

    final double strength(BoryaEntity who, M goal) {
        return stock(who, arrowOnAccount(who, goal), goal) - sum(who, goal);
    }

    static String tone(double strength) {
        return strength >= 10 ? "уверенный" : strength >= 5 ? "нейтральный" : "неуверенный";
    }

    final String toneToBrawl(BoryaEntity who, M goal) {
        return (Fight.always || OpenSkills.fight()) && !disabled(who) ? tone(strength(who, goal)) : "неуверенный";
    }
}
