package net.donila.friend.mixin;

import net.donila.friend.entity.CompanionMode;
import net.minecraft.world.level.LevelSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LevelSettings.class)
public abstract class CompanionLevelSettings implements CompanionMode {
    @Unique private int mcfriend$story;
    @Override public int mcfriend$story() { return mcfriend$story; }
    @Override public void mcfriend$story(int difficulty) { mcfriend$story = difficulty; }

    @Unique private Choice mcfriend$mode = Choice.SHARED;

    @Override public Choice mcfriend$choice() { return mcfriend$mode; }
    @Override public void mcfriend$choose(Choice choice) { mcfriend$mode = choice; }
}
