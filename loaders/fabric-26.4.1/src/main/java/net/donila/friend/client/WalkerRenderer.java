package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.tags.BlockTags;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

@ClientOnly
public class WalkerRenderer extends HumanoidMobRenderer<WalkerEntity, AvatarRenderState, PlayerModel> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/player/slim/alex.png");
    private final Identifier skin;

    public WalkerRenderer(Context context) {
        this(context, TEXTURE);
    }

    protected WalkerRenderer(Context context, Identifier skin) {
        this(context, skin, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), WalkerAppearance.SLIM));
    }

    protected WalkerRenderer(Context context, Identifier skin, PlayerModel model) {
        super(context, model, WalkerAppearance.SHADOW_RADIUS);
        this.skin = skin;
    }

    public Identifier getTextureLocation(AvatarRenderState state) {
        return this.skin;
    }

    @Override
    public AvatarRenderState createRenderState() {
        return new FaceLayer.State();
    }

    @Override
    protected ArmPose getArmPose(WalkerEntity who, HumanoidArm arm) {
        if (who.isUsingItem()) {
            if (arm == HumanoidArm.RIGHT && who.getUseItem().is(Items.BOW)) return ArmPose.BOW_AND_ARROW;
            if (arm == HumanoidArm.LEFT && who.getUsedItemHand() == InteractionHand.OFF_HAND
                    && who.getUseItem().is(Items.SHIELD)) return ArmPose.BLOCK;
        }
        return super.getArmPose(who, arm);
    }

    @Override
    public void extractRenderState(WalkerEntity who, AvatarRenderState state, float partial) {
        super.extractRenderState(who, state, partial);
        FaceLayer.State frame = (FaceLayer.State)state;
        frame.scarf = who instanceof net.donila.friend.entity.BoryaEntity borya ? borya.scarf() : "";
        if (who instanceof net.donila.friend.entity.ImpostorActor) frame.scarf = net.donila.friend.module.impostor.ImpostorModule.scarf();
        frame.face = FaceLayer.extract(who, partial, state.xRot);
        float raw = who.tailTuckAmount(partial);
        frame.tailBlend = WalkerAppearance.tailBlend(raw);
        var item = who.getOffhandItem();
        boolean flower = item.getItem() instanceof BlockItem block && block.getBlock().defaultBlockState().is(BlockTags.FLOWERS);
        frame.showOffhand = WalkerAppearance.showOffhand(item, flower, who instanceof BoryaEntity companion && companion.show3());
        if (who instanceof BoryaEntity borya) {
            frame.gesture = borya.currentGesture();
            frame.gestureStart = borya.gestureStartedAt();
            frame.coat = borya.coat();
            frame.baseSkin = borya.baseSkin();
            frame.spin = borya.dyeSpin(partial);
        } else {
            frame.gesture = null;
            frame.gestureStart = frame.spin = 0;
            frame.coat = who instanceof net.donila.friend.entity.ImpostorActor ? net.donila.friend.module.impostor.ImpostorModule.coat() : WalkerAppearance.NO_COAT;
            frame.baseSkin = who instanceof net.donila.friend.entity.ImpostorActor ? net.donila.friend.module.impostor.ImpostorModule.skin() : -1;
        }
    }

    @Override
    protected void setupRotations(AvatarRenderState state, PoseStack stack, float bodyRot, float scale) {
        super.setupRotations(state, stack, bodyRot, scale);
        if (state.swimAmount > 0) {
            float lie = state.isInWater ? -90.0F - state.xRot : -90.0F;
            stack.rotate(Axis.XP.rotationDegrees(Mth.lerp(state.swimAmount, 0.0F, lie)));
            if (state.isVisuallySwimming) stack.translate(0.0F, -1.0F, 0.3F);
        }
    }
}
