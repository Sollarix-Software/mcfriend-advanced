package net.donila.friend.entity;
import net.donila.friend.McFriend;

/** The original immediate interaction and the timed revival share the same saved state. */
final class CompanionRecovery {
    private CompanionRecovery() {}

    static void collapse(BoryaEntity who, String reason) {
        who.restoreDeath(true);
        who.bubble().fallSilent();
        if (who.firewood != null && !who.firewood.question.isEmpty() && who.firewood.answer.isEmpty()) {
            who.firewood.question = "";
            who.firewood.waitTo = -1L;
        }
        who.tasks().interrupted(who, "здоровье кончилось");
        who.stop();
        who.diary().write(who.behaviorTime(), BoryaEntity.PERISHED, "упал без сознания", "", 1,
            BoryaEntity.PERISHED, reason);
    }

    static boolean immediate(boolean server, boolean permitted, boolean fallen, boolean alive, boolean sameWorld,
                             boolean spectator, double squaredDistance, boolean creative, float health) {
        return server && permitted && fallen && alive && sameWorld && !spectator && squaredDistance <= 16.0
                && (creative || health > 2.0F);
    }

    static void revive(BoryaEntity who) {
        who.restoreDeath(false);
        who.setHealth(4.0F);
        who.meters().set("сытость", 2.0);
        who.sufferedIn = who.behaviorTime();
    }

    static void wake(BoryaEntity who) {
        who.restoreDeath(false);
        who.setHealth(who.getMaxHealth());
        who.sufferedIn = -4611686018427387904L;
        McFriend.LOGGER.info("Боря: очнулся (/borya wakeup)");
    }

    static boolean immediate(BoryaEntity who, boolean permitted, boolean alive, boolean sameWorld,
            boolean spectator, double squaredDistance, boolean creative, float health,
            java.util.function.Consumer<Float> update) {
        if (!immediate(!who.clientWorld(), permitted, who.perished(), alive, sameWorld, spectator,
                squaredDistance, creative, health)) return false;
        if (!creative) update.accept(health - 2.0F);
        revive(who);
        return true;
    }

    static boolean beginTimed(boolean permitted, boolean fallen, int tick) {
        return permitted && fallen && tick < 0;
    }

    static boolean continuing(boolean alive, double distance, java.util.function.BooleanSupplier blocked) {
        return alive && !(distance > 6.0) && !blocked.getAsBoolean();
    }

    static float rescueCost(float health) {
        return Math.max(1.0F, health - 2.0F);
    }

    static void wake(BoryaEntity who, Runnable cancel, Runnable stand) {
        if (who.perished()) {
            cancel.run();
            wake(who);
        } else if (who.isSleeping()) {
            stand.run();
        }
    }
}
