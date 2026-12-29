package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import java.lang.ref.WeakReference;

/** The player model now consumes a render state. Don't retain a closed world in the renderer's cached state. */
@ClientOnly
abstract class CompanionRenderer<T extends Mob> extends HumanoidMobRenderer<T, PlayerRenderState, PlayerModel> {
    static final class Frame extends PlayerRenderState {
        private WeakReference<LivingEntity> actor;
        float partial;
        LivingEntity entity() { return actor.get(); }
    }

    CompanionRenderer(Context context, PlayerModel model, float radius) {
        super(context, model, radius);
    }

    @Override public PlayerRenderState createRenderState() { return new Frame(); }

    @Override public void extractRenderState(T actor, PlayerRenderState state, float partial) {
        super.extractRenderState(actor, state, partial);
        Frame frame = (Frame) state;
        frame.partial = partial;
        if (frame.actor == null || frame.entity() != actor) frame.actor = new WeakReference<>(actor);
        state.showHat = state.showJacket = state.showLeftSleeve = state.showRightSleeve = true;
        state.showLeftPants = state.showRightPants = true;
    }
}
