package net.donila.friend.client.okno;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.client.mixin.GuiStateAccess;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Orbit the remote companion without replacing the main camera or accessing live chunks on the render thread. */
public final class BoryaCamera {
    private static final Long2ObjectOpenHashMap<Grid> GRID = new Long2ObjectOpenHashMap<>();
    private static boolean pulls;
    private static float pullsAside, pullsUp, base = Float.NaN, sky = Float.NaN;
    private static long was;
    private static Object models;

    private BoryaCamera() {}

    public static void register() {
        PictureInPictureRendererRegistry.register(ctx -> new Renderer(ctx.minecraft()));
    }

    static boolean may() {
        return Minecraft.getInstance().level != null;
    }

    static void take2() {
        pulls = true;
    }

    static void pulls2(double alongWidth, double alongHeight) {
        pullsAside += (float)(alongWidth * 240.0);
        pullsUp = Math.clamp(pullsUp + (float)(alongHeight * 120.0), -25.0F, 65.0F);
    }

    static void release2() {
        pulls = false;
    }

    static void closes2() {
        GRID.clear();
        models = null;
        pulls = false;
        pullsAside = pullsUp = 0;
        sky = base = Float.NaN;
        was = 0;
    }

    record Scene(int x0, int y0, int x1, int y1, ScreenRectangle bounds, CameraRenderState camera,
                 Vec3 center, double floor, List<Grid> terrain, List<EntityRenderState> actors,
                 List<BlockEntityRenderState> fixtures, float visibility) implements PictureInPictureRenderState {
        public float scale() { return 1; }
        public ScreenRectangle scissorArea() { return bounds; }
    }

    record Grid(BlockPos origin, List<Face> solid, List<Face> transparent, List<BlockEntity> fixtures) {}
    record Face(float x, float y, float z, BakedQuad quad, QuadInstance lighting) {}

    static void drawPic(GuiGraphicsExtractor gui, LivingEntity actor, int left, int top, int right, int bottom, float partial) {
        Minecraft game = Minecraft.getInstance();
        if (right <= left || bottom <= top || game.level == null) return;
        long now = Util.getMillis();
        float dt = was == 0 ? 0 : Math.min(0.1F, (now - was) / 1000F);
        was = now;
        Vec3 feet = actor.getPosition(partial);
        float goal = Mth.rotLerp(partial, actor.yBodyRotO, actor.yBodyRot) + 140;
        base = Float.isNaN(base) ? goal : base + Mth.wrapDegrees(goal - base) * (1 - (float)Math.exp(-dt / 0.5));
        if (!pulls) {
            float decay = (float)Math.exp(-dt / 0.25);
            pullsAside *= decay;
            pullsUp *= decay;
        }
        Vec3 center = feet.add(0, actor.getBbHeight() * 0.55, 0);
        CameraRenderState camera = orbit(center, base + pullsAside, Math.clamp(15 + pullsUp, -10F, 80F), partial);
        WorldCopy world = WorldCopy.HE;
        refresh(game, world, camera.pos);
        List<Grid> terrain = new ArrayList<>();
        List<BlockEntityRenderState> fixtures = new ArrayList<>();
        for (Grid grid : GRID.values()) {
            if (grid.origin.offset(8, 8, 8).distToCenterSqr(center) > 46 * 46) continue;
            terrain.add(grid);
            for (BlockEntity block : grid.fixtures) {
                var pos = block.getBlockPos();
                if (cutout(Vec3.atCenterOf(pos).subtract(camera.pos), center.subtract(camera.pos), (float)(feet.y - camera.pos.y))) continue;
                var state = game.getBlockEntityRenderDispatcher().tryExtractRenderState(block, partial, null, false);
                if (state != null) {
                    state.lightCoords = lightN(world, pos, 9);
                    fixtures.add(state);
                }
            }
        }
        List<EntityRenderState> actors = new ArrayList<>();
        for (Entity other : BeingsInWindow.whomGen()) {
            Vec3 pos = other.getPosition(partial);
            if (pos.distanceToSqr(center) > 900 || cutout(pos.add(0, other.getBbHeight() * 0.5, 0).subtract(camera.pos),
                    center.subtract(camera.pos), (float)(feet.y - camera.pos.y))) continue;
            if (world.getBlockState(BlockPos.containing(pos.add(0, 0.1, 0))).isSolidRender()) continue;
            actors.add(extract(game, world, other, partial, 9));
        }
        actors.add(extract(game, world, actor, partial, 11));
        int light = world.getBrightness(LightLayer.SKY, BlockPos.containing(feet.add(0, actor.getEyeHeight(), 0)));
        sky = Float.isNaN(sky) ? light : sky + (light - sky) * (1 - (float)Math.exp(-dt / 0.6));
        var weather = BoryaWindowScreen.state;
        boolean submerged = world.getFluidState(camera.blockPos).is(FluidTags.WATER);
        int color = submerged ? 0xff04334e : background(world, feet, weather == null ? 0 : weather.sun(),
            weather == null ? 0 : weather.rain(), weather == null ? 0 : weather.storm(), sky / 15F);
        double scale = game.getWindow().getGuiScale();
        int x0 = (int)Math.round(left / scale), y0 = (int)Math.round(top / scale);
        int x1 = (int)Math.round(right / scale), y1 = (int)Math.round(bottom / scale);
        if (x1 <= x0 || y1 <= y0) return;
        // The shared layout supplies framebuffer coordinates, already transformed.
        gui.pose().pushMatrix();
        gui.pose().identity();
        gui.fill(x0, y0, x1, y1, color);
        gui.pose().popMatrix();
        gui.nextStratum();
        var bounds = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
        ((GuiStateAccess)(Object)gui).mcfriend$guiState().addPicturesInPictureState(new Scene(x0, y0, x1, y1,
            bounds, camera, center, feet.y, List.copyOf(terrain), List.copyOf(actors), List.copyOf(fixtures), submerged ? 12 : 30));
        gui.nextStratum();
    }

    static CameraRenderState orbit(Vec3 center, float turns, float tilt, float partial) {
        CameraRenderState camera = new CameraRenderState();
        camera.xRot = tilt;
        camera.yRot = turns;
        camera.pos = center.subtract(Vec3.directionFromRotation(tilt, turns).scale(4.2));
        camera.blockPos = BlockPos.containing(camera.pos);
        camera.orientation = new Quaternionf().rotationYXZ((float)Math.toRadians(180 - turns), (float)Math.toRadians(-tilt), 0);
        camera.cameraEntityPartialTicks = partial;
        camera.initialized = true;
        return camera;
    }

    private static EntityRenderState extract(Minecraft game, WorldCopy world, Entity actor, float partial, int min) {
        var state = game.getEntityRenderDispatcher().getRenderer(actor).createRenderState(actor, partial);
        state.lightCoords = lightN(world, BlockPos.containing(actor.getEyePosition(partial)), min);
        state.shadowPieces.clear();
        return state;
    }

    private static int background(WorldCopy world3, Vec3 he, float sun, float rain, float storm, float opens) {
        int color2 = 7907327;
        float yar = 0.18F + 0.82F * Math.clamp(Mth.cos(sun * (float) (Math.PI * 2)) * 2.0F + 0.5F, 0.0F, 1.0F);
        float r = (color2 >> 16 & 0xFF) / 255.0F * yar;
        float g = (color2 >> 8 & 0xFF) / 255.0F * yar;
        float b = (color2 & 0xFF) / 255.0F * yar;
        if (rain > 0.0F) {
            float grey = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.6F;
            float k = 1.0F - rain * 0.75F;
            r = r * k + grey * (1.0F - k);
            g = g * k + grey * (1.0F - k);
            b = b * k + grey * (1.0F - k);
        }

        if (storm > 0.0F) {
            float grey = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.2F;
            float k = 1.0F - storm * 0.75F;
            r = r * k + grey * (1.0F - k);
            g = g * k + grey * (1.0F - k);
            b = b * k + grey * (1.0F - k);
        }

        float cave = 0.035F;
        return ARGB.colorFromFloat(1, Mth.lerp(opens, cave, r), Mth.lerp(opens, cave, g), Mth.lerp(opens, cave * 1.25F, b));
    }
    private static long nearest2(LongOpenHashSet which, Vec3 camera) {
        long best2 = 0L;
        double nearest = Double.MAX_VALUE;
        LongIterator it = which.iterator();

        while (it.hasNext()) {
            long where = it.nextLong();
            double dx = SectionPos.sectionToBlockCoord(SectionPos.x(where)) + 8 - camera.x;
            double dy = SectionPos.sectionToBlockCoord(SectionPos.y(where)) + 8 - camera.y;
            double dz = SectionPos.sectionToBlockCoord(SectionPos.z(where)) + 8 - camera.z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < nearest) {
                nearest = d;
                best2 = where;
            }
        }

        return best2;
    }
    private static int lightN(WorldCopy world3, BlockPos p, int notDarker) {
        return LightCoordsUtil.pack(Math.max(world3.getBrightness(LightLayer.BLOCK, p), notDarker), world3.getBrightness(LightLayer.SKY, p));
    }

    private static boolean cutout(Vec3 tr, Vec3 toward, float feet) {
        double l2 = toward.lengthSqr();
        if (!(l2 < 1.0E-4) && !(tr.y <= feet + 1.05F)) {
            double t = tr.dot(toward) / l2;
            return t > 0.0 && t < 1.0 - 0.45F / Math.sqrt(l2) && tr.distanceTo(toward.scale(t)) < 1.25;
        } else {
            return false;
        }
    }

    private static void refresh(Minecraft game, WorldCopy world, Vec3 eye) {
        var current = game.getModelManager().getBlockStateModelSet();
        if (models != current) {
            world.dirty.addAll(GRID.keySet());
            GRID.clear();
            models = current;
        }
        for (long key : world.cleared.toLongArray()) GRID.remove(key);
        world.cleared.clear();
        long start = System.nanoTime();
        while (!world.dirty.isEmpty() && System.nanoTime() - start < 5_000_000L) {
            long key = nearest2(world.dirty, eye);
            world.dirty.remove(key);
            GRID.remove(key);
            Grid next = build(game, world, key);
            if (next != null) GRID.put(key, next);
        }
    }

    private static Grid build(Minecraft game, WorldCopy world, long key) {
        var section = world.section(key);
        if (section == null || section.hasOnlyAir()) return null;
        var origin = new BlockPos(SectionPos.sectionToBlockCoord(SectionPos.x(key)),
            SectionPos.sectionToBlockCoord(SectionPos.y(key)), SectionPos.sectionToBlockCoord(SectionPos.z(key)));
        var blocks = new ModelBlockRenderer(true, true, game.getBlockColors());
        var liquids = new FluidRenderer(game.getModelManager().getFluidStateModelSet());
        var opaque = new ArrayList<Face>();
        var translucent = new ArrayList<Face>();
        var fixtures = new ArrayList<BlockEntity>();
        var pos = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            var state = section.getBlockState(x, y, z);
            if (state.isAir()) continue;
            pos.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
            var fluid = state.getFluidState();
            if (!fluid.isEmpty()) {
                liquids.tesselate(world, pos, (layer, dx, dy, dz, quad, color, brightness, light) -> {
                    var data = new QuadInstance();
                    data.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                    data.setColor(color);
                    data.setLightCoords(light);
                    data.setBrightness((short)brightness);
                    (layer == ChunkSectionLayer.TRANSLUCENT ? translucent : opaque).add(new Face(dx, dy, dz, quad, data));
                }, state, fluid);
            }
            if (state.getRenderShape() == RenderShape.MODEL) {
                var model = game.getModelManager().getBlockStateModelSet().get(state);
                blocks.tesselateBlock((dx, dy, dz, quad, lighting) -> {
                    // The tessellator reuses its QuadInstance. The frame must own all four corners.
                    var data = new QuadInstance();
                    data.setColor(lighting.getColor());
                    data.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                    for (int i = 0; i < 4; i++) {
                        data.setLightCoords(i, lighting.getLightCoords(i));
                        data.setBrightness(i, lighting.getBrightness(i));
                    }
                    var output = quad.materialInfo().layer() == ChunkSectionLayer.TRANSLUCENT ? translucent : opaque;
                    output.add(new Face(dx, dy, dz, quad, data));
                }, x, y, z, world, pos, state, model, state.getSeed(pos));
            } else if (state.getBlock() instanceof EntityBlock block) {
                var fixture = block.newBlockEntity(pos.immutable(), state);
                if (fixture != null) {
                    fixture.setLevel(game.level);
                    fixtures.add(fixture);
                }
            }
        }
        return new Grid(origin, List.copyOf(opaque), List.copyOf(translucent), List.copyOf(fixtures));
    }

    private static final class Renderer extends PictureInPictureRenderer<Scene> {
        private final Minecraft game;
        private final Projection projection = new Projection();
        private final ProjectionMatrixBuffer buffer = new ProjectionMatrixBuffer("McFriend companion camera");

        Renderer(Minecraft game) {
            this.game = game;
        }

        public Class<Scene> getRenderStateClass() { return Scene.class; }
        protected String getTextureLabel() { return "McFriend companion camera"; }

        @Override public void prepare(Scene scene, GuiRenderState gui, FeatureRenderDispatcher dispatcher, int guiScale) {
            var previous = RenderSystem.getProjectionMatrixBuffer();
            var type = RenderSystem.getProjectionType();
            try {
                super.prepare(scene, gui, dispatcher, guiScale);
            } finally {
                RenderSystem.setProjectionMatrix(previous, type);
            }
        }

        @Override protected void renderToTexture(Scene scene, PoseStack ignored, SubmitNodeCollector output) {
            projection.setupPerspective(0.05F, 128, 50, scene.x1 - scene.x0, scene.y1 - scene.y0);
            RenderSystem.setProjectionMatrix(buffer.getBuffer(projection), ProjectionType.PERSPECTIVE);
            CameraRenderState camera = scene.camera;
            Vec3 eye = camera.pos;
            PoseStack stack = new PoseStack();
            stack.rotate(new Quaternionf(camera.orientation).conjugate());
            for (Grid grid : scene.terrain) {
                Vec3 origin = Vec3.atLowerCornerOf(grid.origin).subtract(eye);
                stack.pushPose();
                stack.translate(origin.x, origin.y, origin.z);
                if (!grid.solid.isEmpty()) output.submitCustomGeometry(stack, Sheets.cutoutBlockItemSheet(),
                    (pose, brush) -> draw(scene, origin, grid.solid, pose, brush));
                if (!grid.transparent.isEmpty()) output.submitCustomGeometry(stack, Sheets.translucentBlockItemSheet(),
                    (pose, brush) -> draw(scene, origin, grid.transparent, pose, brush));
                stack.popPose();
            }
            for (var fixture : scene.fixtures) {
                Vec3 origin = Vec3.atLowerCornerOf(fixture.blockPos).subtract(eye);
                stack.pushPose();
                stack.translate(origin.x, origin.y, origin.z);
                game.getBlockEntityRenderDispatcher().submit(fixture, stack, output, camera);
                stack.popPose();
            }
            for (var actor : scene.actors) {
                game.getEntityRenderDispatcher().submit(actor, camera, actor.x - eye.x, actor.y - eye.y, actor.z - eye.z, stack, output);
            }
        }

        private static void draw(Scene scene, Vec3 origin, List<Face> faces, PoseStack.Pose pose, VertexConsumer brush) {
            var toward = scene.center.subtract(scene.camera.pos);
            float floor = (float)(scene.floor - scene.camera.pos.y);
            PoseStack.Pose moved = pose.copy();
            for (Face face : faces) {
                Vec3 relative = origin.add(face.x + 0.5, face.y + 0.5, face.z + 0.5);
                if (relative.distanceToSqr(toward) > scene.visibility * scene.visibility || cutout(relative, toward, floor)) continue;
                moved.pose().set(pose.pose()).translate(face.x, face.y, face.z);
                brush.putBakedQuad(moved, face.quad, face.lighting);
            }
        }

        @Override public void close() {
            buffer.close();
            super.close();
        }
    }
}
