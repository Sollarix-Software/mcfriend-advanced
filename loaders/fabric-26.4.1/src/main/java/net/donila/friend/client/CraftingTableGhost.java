package net.donila.friend.client;

import net.donila.friend.platform.Client;


import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public final class CraftingTableGhost {
    private static final int ALPHA = 120;
    private static boolean wait2;
    private static boolean furnace;

    private CraftingTableGhost() {
    }

    public static void show(boolean on, boolean furnace2) {
        wait2 = on;
        furnace = furnace2;
    }

    public static void forget() {
        wait2 = false;
    }

    public static void render(Client.WorldRender context) {
        if (wait2) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel world3 = context.world();
            if (world3 != null && mc.player != null && mc.hitResult instanceof BlockHitResult sight2 && sight2.getType() == Type.BLOCK) {
                BlockPos cell = world3.getBlockState(sight2.getBlockPos()).canBeReplaced()
                    ? sight2.getBlockPos()
                    : sight2.getBlockPos().relative(sight2.getDirection());
                BlockState craftingTable = (furnace ? Blocks.FURNACE : Blocks.CRAFTING_TABLE).defaultBlockState();
                var model = mc.getModelManager().getBlockStateModelSet().get(craftingTable);
                var parts = new java.util.ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();
                model.collectParts(net.minecraft.util.RandomSource.create(craftingTable.getSeed(cell)), parts);
                var quads = new java.util.ArrayList<net.minecraft.client.resources.model.geometry.BakedQuad>();
                for (var part : parts) {
                    for (Direction side : Direction.values()) quads.addAll(part.getQuads(side));
                    quads.addAll(part.getQuads(null));
                }
                Vec3 camera = context.camera().position();
                int light = net.minecraft.util.LightCoordsUtil.getLightCoords(world3, cell);
                int color = ALPHA << 24 | (may(world3, cell) ? 0xFFFFFF : 0xFF6666);
                context.submit(frame -> {
                    PoseStack stack = frame.poseStack();
                    stack.pushPose();
                    stack.translate(cell.getX() - camera.x, cell.getY() - camera.y, cell.getZ() - camera.z);
                    stack.translate(0.5F, 0.5F, 0.5F);
                    stack.scale(0.996F, 0.996F, 0.996F);
                    stack.translate(-0.5F, -0.5F, -0.5F);
                    frame.submitNodeCollector().submitCustomGeometry(stack, Sheets.translucentBlockItemSheet(), (pose, brush) -> {
                        var instance = new com.mojang.blaze3d.vertex.QuadInstance();
                        instance.setColor(color);
                        instance.setLightCoords(light);
                        instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                        for (var quad : quads) brush.putBakedQuad(pose, quad, instance);
                    });
                    stack.popPose();
                });
            }
        }
    }

    private static boolean may(ClientLevel world3, BlockPos p) {
        BlockState there2 = world3.getBlockState(p);
        return there2.canBeReplaced() && there2.getFluidState().isEmpty() && world3.getBlockState(p.below()).isFaceSturdy(world3, p.below(), Direction.UP)
            ? world3.getEntitiesOfClass(LivingEntity.class, new AABB(p), e -> e instanceof Player || e instanceof BoryaEntity).isEmpty()
            : false;
    }
}
