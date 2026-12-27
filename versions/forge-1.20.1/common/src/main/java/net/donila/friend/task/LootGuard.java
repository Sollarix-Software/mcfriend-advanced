package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

/** Идёт к месту смерти владельца и сторожит вещи, пока FriendshipMind держит таймер. */
final class LootGuard implements Task {
    @Override
    public String name() {
        return "Охрана лута";
    }

    @Override
    public int rank() {
        return 54;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Player owner = FriendshipOwner.owner(who);
        return owner != null
            && FriendshipProgress.active(FriendshipRules.LOOT_GUARD, who, owner)
            && FriendshipRules.lootGuardAllowed(FriendshipMind.graveModsActive())
            && who.friendshipState().lootDeath != null
            && !who.inFaint();
    }

    @Override
    public void begin(BoryaEntity who) {
    }

    @Override
    public void tick(BoryaEntity who) {
        BlockPos death = who.friendshipState().lootDeath;
        if (death == null) {
            return;
        }
        if (who.blockPosition().distSqr(death) > 9.0) {
            who.getNavigation().moveTo(death.getX() + 0.5, death.getY(), death.getZ() + 0.5, 1.15);
        }
    }

    @Override
    public void end(BoryaEntity who) {
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.friendshipState().lootDeath == null;
    }
}
