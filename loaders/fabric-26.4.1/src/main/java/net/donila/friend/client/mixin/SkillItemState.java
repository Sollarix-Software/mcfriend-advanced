package net.donila.friend.client.mixin;

import net.donila.friend.client.skills.SkillItem;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiItemRenderState.class)
public abstract class SkillItemState implements SkillItem {
    @Unique private final int mcfriend$tint = SkillItem.TINT.orElse(-1);

    @Override public int mcfriend$itemTint() {
        return mcfriend$tint;
    }
}
