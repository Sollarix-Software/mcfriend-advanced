package net.donila.friend.skills;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Awards and recipients are chosen once regardless of the sound and text APIs. */
public abstract class BranchReactions {
    public static void earned2(BoryaEntity who, String branch, int amount) {
        if (who == null || !BranchEvents.server(who)) return;
        if (!BranchPoints.award(branch, amount, BranchEvents.time(who))) return;
        McFriend.LOGGER.info("Боря: новое очко ветки {}, заработано {}, свободно {}",
            branch, BranchPoints.earned(branch), BranchPoints.points(branch));
        BranchEvents.particles(who, 40, 0.5, 0.9, 0.05);
        who.showLevelN();
        String key = OpenSkills.GARDEN.equals(branch) ? "mcfriend.garden.point" : "mcfriend.herd.point";
        BranchEvents.players(who).forEach(player -> {
            if (who.allowsControl(player) && player.distanceTo(who) <= 32.0) BranchEvents.announce(player, key, key + "_chat");
        });
    }

    public static void tickReaction(BoryaEntity who) {
        if (who == null || !BranchEvents.server(who) || !who.isAlive() || who.isSleeping() || who.inFaint()) return;
        BranchPoints.Reaction reaction = BranchPoints.nextReaction();
        if (reaction == BranchPoints.Reaction.NONE) return;
        BranchEvents.particles(who, 24, 0.45, 0.8, 0.04);
        who.showLevelN();
        switch (reaction) {
            case GARDEN_OPENS: Remark.say2(who, Lines.GARDEN_OPENS, null); break;
            case HERD_OPENS: Remark.say2(who, Lines.HERD_OPENS, null); break;
            case GARDEN_TIER: Remark.say2(who, Lines.GARDEN_TIER, null); break;
            case HERD_TIER: Remark.say2(who, Lines.HERD_TIER, null); break;
            case NONE: break;
        }
    }
}
