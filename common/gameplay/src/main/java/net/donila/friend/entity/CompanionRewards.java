package net.donila.friend.entity;
import net.donila.friend.McFriend;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.BranchEvents;
import net.donila.friend.wheel.Wheel;

/** The original action-bar hints and later speech reminders share the reward cycle. */
final class CompanionRewards {
    private static final String[] SKILL_REMINDER = new String[]{
        "Кстати, у меня всё ещё лежит очко навыка…",
        "Если что, я готов чему-нибудь научиться. Очко навыка ещё есть.",
        "Я тут подумал… может, прокачаешь мне навык?",
        "У меня очко навыка пылится, между прочим.",
        "Когда будет время — загляни в мои навыки, ладно?"
    };
    private long remindAfter = -1L;

    void waitAnswer(BoryaEntity who, boolean actionBar) {
        if (who.walkAge() % 40 != 0) return;
        boolean waiting = Wheel.waitAnswer(who);
        if (waiting || actionBar && who.pointsAvailable() && who.walkAge() >= who.levelNShowTo) {
            who.hint(waiting, 32.0);
        }
        if (actionBar) return;
        if (!who.pointsAvailable()) {
            remindAfter = -1L;
            return;
        }
        long now = who.behaviorTime();
        if (remindAfter < 0L) {
            remindAfter = now + 2400L;
            return;
        }
        if (now < remindAfter || !who.isAlive() || who.isSleeping() || who.inFaint() || who.fightHim || who.bubble().say()) return;
        if (who.hintPlayer(16.0) != null) {
            who.bubble().say2(SKILL_REMINDER[who.rewardRandom(SKILL_REMINDER.length)]);
            remindAfter = now + 7200L + who.rewardRandom(4800);
        }
    }

    static void points(BoryaEntity who, boolean reactFirst) {
        if (!who.serverSide()) return;
        who.recordSkillTime();
        if (who.walkAge() % 20 != 0 || !who.rewardPlayers().stream()
                .anyMatch(player -> who.allowsControl(player) && player.distanceTo(who) <= 32.0)) return;
        if (reactFirst) BranchEvents.tickReaction(who);
        int point = BoryaProgress.newPoints();
        if (point > 0) {
            if (!BoryaProgress.existsOnPrepWhatSpend()) {
                McFriend.LOGGER.info("Боря: новое очко ветки Бори, заработано {}, неистрачено {} — потратить не на что, молчу", point, BoryaProgress.points());
            } else {
                McFriend.LOGGER.info("Боря: новое очко ветки Бори, заработано {}, неистрачено {}", point, BoryaProgress.points());
                who.rewardParticles();
                who.showLevelN();
                who.rewardPlayers().forEach(player -> {
                    if (who.allowsControl(player) && player.distanceTo(who) <= 32.0) who.rewardPlayer(player);
                });
            }
        }
        if (!reactFirst) BranchEvents.tickReaction(who);
    }
}
