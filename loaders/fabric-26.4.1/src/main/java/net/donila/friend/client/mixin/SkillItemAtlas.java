package net.donila.friend.client.mixin;

import net.donila.friend.client.skills.SkillItem;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(GuiRenderer.class)
public abstract class SkillItemAtlas {
    @ModifyConstant(method = "submitBlitFromItemAtlas", constant = @Constant(intValue = -1))
    private int mcfriend$skillColor(int original, GuiItemRenderState item, GuiItemAtlas.SlotView slot) {
        return ((SkillItem) (Object) item).mcfriend$itemTint();
    }
}
