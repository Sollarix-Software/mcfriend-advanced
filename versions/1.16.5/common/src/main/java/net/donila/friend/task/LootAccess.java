package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;

abstract class LootAccess {
    BlockPos target;
    boolean allowed(BoryaEntity who) { return true; }
    BlockPos death(BoryaEntity who) { return who.friendshipState().loot.target(who); }
    void guard(BoryaEntity who) { who.friendshipState().loot.guard(who); }
}
