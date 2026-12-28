package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipEvents;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

abstract class LootAccess {
    BlockPos target;
    boolean allowed(BoryaEntity who) {
        Player owner = FriendshipOwner.owner(who);
        return owner != null && FriendshipEvents.active(FriendshipRules.LOOT_GUARD, who, owner)
            && FriendshipRules.lootGuardAllowed(FriendshipMind.graveModsActive());
    }
    BlockPos death(BoryaEntity who) { return who.friendshipState().lootDeath; }
    void guard(BoryaEntity who) {}
}
