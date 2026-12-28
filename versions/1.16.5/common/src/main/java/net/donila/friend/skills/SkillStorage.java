package net.donila.friend.skills;

import net.minecraft.world.PersistentState;

abstract class SkillStorage extends PersistentState {
    SkillStorage() {
        super(SkillState.NAME);
    }
}
