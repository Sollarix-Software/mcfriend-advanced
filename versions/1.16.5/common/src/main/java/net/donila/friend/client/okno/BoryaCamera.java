/*
 * Decompiled with CFR 0.152.
 * Порт 1.21.1 -> 1.16.5 (yarn), сверено javap:
 * - ShaderProgram (1.17+) -> net.minecraft.client.gl.JsonEffectGlShader (1.16.5):
 *   getUniformOrDefault -> getUniformByNameOrDummy, addSampler -> bindSampler(String, IntSupplier),
 *   bind/unbind -> enable/disable, chunkOffset -> getUniformByName("ChunkOffset"),
 *   initializeUniforms -> ручная установка ModelViewMat/ProjMat/ScreenSize + GL-матрицы.
 *   Регистрация шейдера вынесена в fabric-обёртку (см. ОкноБориКлиент.register и поставитьШейдер).
 * - RenderSystem fixed-function: нет setShader, setProjectionMatrix, getModelViewStack, ShaderFog-методов;
 *   матрицы через matrixMode/pushMatrix/loadIdentity/multMatrix/popMatrix, туман через fogStart/fogEnd/fog.
 * - Tessellator/BufferBuilder 1.16.5: begin(int GLmode, VertexFormat), end() void, sortQuads(f,f,f),
 *   VertexBuffer(VertexFormat).upload(BufferBuilder).draw(Matrix4f, int); нет BuiltBuffer/BufferAllocator/VertexSorter.
 * - org.joml -> net.minecraft.util.math: perspective -> Matrix4f.viewboxMatrix(fovDeg,aspect,near,far),
 *   rotateX/rotateY -> Quaternion(Vec3f, deg, true), rotationYXZ -> hamiltonProduct.
 * - DiffuseLighting.disableForLevel(Matrix4f); ParticleManager.renderParticles(MatrixStack, Immediate, Lightmap, Camera, float).
 * - BlockPos.ofFloored -> new BlockPos(...); toCenterPos -> Vec3d.ofCenter; Random.create -> new Random.
 * - Biome.getPrecipitation() без аргумента (1.16.5); hasPrecipitation -> getPrecipitation() != NONE.
 * - FogShape.SPHERE (1.18+) -> линейный GL-туман + setupNvFogDistance (радиальный, если драйвер поддерживает).
 * - вДымке: покадровый fog-альфа-бленд шейдера не выражается в fixed-function — приближение линейным
 *   туманом fogEnd = 30*(1-доля) цветом фона (помечено как отклонение в отчёте).
 */
package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.okno.BoryaWindowState;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.GlUniform;
import net.minecraft.client.gl.JsonEffectGlShader;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.BlockModelRenderer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import java.util.Random;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Quaternion;
import net.minecraft.util.math.Vec3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

@ClientOnly
public final class BoryaCamera extends CameraOrbit {
    private static final Motion motion = new Motion();
    static JsonEffectGlShader shader;
    private static final Identifier RAIN;
    private static final Identifier SNOW;
    private static final Long2ObjectOpenHashMap<Grid> GRID;
    private static Framebuffer picture2;
    private static Framebuffer mask;
    private static final CameraClimate climate = new CameraClimate();
    private static final ParticleCamera CAMERA_PARTICLE;

    private BoryaCamera() {
    }

    /*
     * Точка входа для fabric-обёртки: в 1.16.5 нет CoreShaderRegistrationCallback/SPI-хука шейдеров.
     * Обёртка создаёт new JsonEffectGlShader(resourceManager, "okno_mir") и зовёт этот сеттер.
     */
    public static void setDown2Shader(JsonEffectGlShader program) {
        shader = program;
    }

    static boolean may() {
        return shader != null;
    }

    static void take2() {
        motion.dragging(true);
    }

    static void pulls2(double alongWidth, double alongHeight) {
        motion.drag(alongWidth, alongHeight);
    }

    static void release2() {
        motion.dragging(false);
    }

    static void closes2() {
        for (Grid with : GRID.values()) {
            BoryaCamera.freed(with);
        }
        GRID.clear();
        WorldCopy.HE.cleared.clear();
        if (picture2 != null) {
            picture2.delete();
            picture2 = null;
        }
        if (mask != null) {
            mask.delete();
            mask = null;
        }
        climate.clear();
        motion.clear();
    }

    private static void freed(Grid with) {
        for (VertexBuffer vb : with.layer()) {
            if (vb == null) continue;
            vb.close();
        }
    }

    static void drawPic(MatrixStack g, LivingEntity whomGen, int x1, int y1, int x2, int y2, float share2) {
        float[] background;
        MinecraftClient game = MinecraftClient.getInstance();
        int w = x2 - x1;
        int h = y2 - y1;
        if (w <= 0 || h <= 0 || shader == null) {
            return;
        }
        long now2 = Util.getMeasuringTimeMs();
        Vec3d he = new Vec3d(MathHelper.lerp(share2, whomGen.prevX, whomGen.getX()), MathHelper.lerp(share2, whomGen.prevY, whomGen.getY()), MathHelper.lerp(share2, whomGen.prevZ, whomGen.getZ()));
        float dt = motion.frame(now2, MathHelper.lerpAngleDegrees(share2, whomGen.prevBodyYaw, whomGen.bodyYaw));
        float turns = motion.turns(), tilt = motion.tilt();
        Vec3d middle = he.add(0.0, (double)(whomGen.getHeight() * 0.55f), 0.0);
        Vec3d camera = middle.subtract(Vec3d.fromPolar(tilt, turns).multiply(4.2f));
        BoryaCamera.building3(camera);
        BoryaWindowState with = BoryaWindowScreen.state;
        float sun = with == null ? 0.0f : with.sun();
        float rain = with == null ? 0.0f : with.rain();
        float storm = with == null ? 0.0f : with.storm();
        WorldCopy world3 = WorldCopy.HE;
        int aboveHead = world3.getLightLevel(LightType.SKY, new BlockPos(he.x, he.y + (double)whomGen.getStandingEyeHeight(), he.z));
        float ambient = motion.brightness(aboveHead, dt);
        float[] water = BoryaCamera.water(world3, camera, dt);
        float[] fArray = background = water != null ? water : BoryaCamera.background(world3, he, sun, rain, storm, ambient);
        if (picture2 == null) {
            picture2 = new Framebuffer(w, h, true, MinecraftClient.IS_SYSTEM_MAC);
            mask = new Framebuffer(w, h, false, MinecraftClient.IS_SYSTEM_MAC);
        } else if (BoryaCamera.picture2.textureWidth != w || BoryaCamera.picture2.textureHeight != h) {
            picture2.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
            mask.resize(w, h, MinecraftClient.IS_SYSTEM_MAC);
        }
        picture2.setClearColor(background[0], background[1], background[2], 1.0f);
        picture2.clear(MinecraftClient.IS_SYSTEM_MAC);
        picture2.beginWrite(true);
        Matrix4f projection = Matrix4f.viewboxMatrix(OVERVIEW, (float)w / (float)h, 0.05f, 128.0f);
        Matrix4f kind = new Matrix4f();
        kind.multiply(new Quaternion(Vec3f.POSITIVE_X, tilt, true));
        kind.multiply(new Quaternion(Vec3f.POSITIVE_Y, turns + 180.0f, true));
        BoryaCamera.world3(game, projection, kind, camera, middle, he, background, sun, rain, storm, w, h);
        BoryaCamera.thingAndBorya(game, whomGen, projection, kind, camera, middle, he, share2, turns, tilt, background);
        BoryaCamera.opacity(game, projection, kind, camera);
        BoryaCamera.particle(game, projection, kind, camera, turns, tilt, share2, background);
        game.getFramebuffer().beginWrite(true);
        BoryaCamera.insert(g, game, x1, y1, x2, y2);
    }

    private static float[] background(WorldCopy world3, Vec3d he, float sun, float rain, float storm, float opens) {
        Biome place3 = world3.place3(MathHelper.floor(he.x), MathHelper.floor(he.y), MathHelper.floor(he.z));
        int color2 = place3 != null ? place3.getSkyColor() : 7907327;
        return CameraClimate.sky(color2, MathHelper.cos(sun * (float)(Math.PI * 2)), rain, storm, opens);
    }

    private static float[] water(WorldCopy world3, Vec3d camera, float dt) {
        BlockPos where = new BlockPos(camera);
        FluidState in = world3.getFluidState(where);
        boolean inWater = in.isIn(FluidTags.WATER) && camera.y < (double)((float)where.getY() + in.getHeight((BlockView)world3, where));
        Biome biome = inWater ? world3.place3(where.getX(), where.getY(), where.getZ()) : null;
        return climate.water(inWater, dt, biome == null ? 329011 : biome.getWaterFogColor());
    }

    private static float waterShare(double distance) {
        return climate.share(distance);
    }

    private static void building3(Vec3d camera) {
        WorldCopy world = WorldCopy.HE;
        world.rebuild(GRID, camera.x, camera.y, camera.z, BoryaCamera::freed, key -> building(world, key, camera));
    }

    /*
     * 1.16.5: BufferBuilder сам владеет памятью (нет BufferAllocator); begin(int, VertexFormat);
     * sortQuads(f,f,f) до end(); end() void; VertexBuffer(VertexFormat).upload(BufferBuilder).
     * Пустой слой даёт VertexBuffer с 0 вершин (draw — no-op), в 1.21 endNullable возвращал null.
     */
    private static Grid building(WorldCopy world3, long where, Vec3d camera) {
        ChunkSection section = world3.section(where);
        if (section == null || section.isEmpty()) {
            return null;
        }
        MinecraftClient game = MinecraftClient.getInstance();
        BlockRenderManager block2 = game.getBlockRenderManager();
        List<RenderLayer> layer = RenderLayer.getBlockLayers();
        BufferBuilder[] build = new BufferBuilder[layer.size()];
        MatrixStack pose = new MatrixStack();
        Random caseName = new Random();
        int ox = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackX(where));
        int oy = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackY(where));
        int oz = ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackZ(where));
        BlockPos.Mutable p = new BlockPos.Mutable();
        ArrayList<BlockEntity> thing = new ArrayList<BlockEntity>();
        BlockModelRenderer.enableBrightnessCache();
        try {
            cells((x, y, z) -> {
                BlockEntity thing2;
                BlockRenderType form;
                BlockState block = section.getBlockState(x, y, z);
                if (block.isAir()) return;
                p.set(ox + x, oy + y, oz + z);
                FluidState water = block.getFluidState();
                if (!water.isEmpty()) {
                    int i2 = BoryaCamera.layer2(layer, RenderLayers.getFluidLayer(water));
                    block2.renderFluid(p, (BlockRenderView)world3, (VertexConsumer)BoryaCamera.building2(build, i2, layer), water);
                }
                if ((form = block.getRenderType()) == BlockRenderType.MODEL) {
                    int layerBlock = BoryaCamera.layer2(layer, RenderLayers.getBlockLayer(block));
                    pose.push();
                    pose.translate((float)x, (float)y, (float)z);
                    block2.renderBlock(block, p, (BlockRenderView)world3, pose, (VertexConsumer)BoryaCamera.building2(build, layerBlock, layer), true, caseName);
                    pose.pop();
                    return;
                }
                if (form != BlockRenderType.ENTITYBLOCK_ANIMATED || !(block.getBlock() instanceof BlockEntityProvider) || (thing2 = ((BlockEntityProvider)block.getBlock()).createBlockEntity((BlockView)world3)) == null) return;
                thing2.setLocation((World)game.world, p.toImmutable());
                thing.add(thing2);
            });
        }
        finally {
            BlockModelRenderer.disableBrightnessCache();
        }
        VertexBuffer[] ready = new VertexBuffer[layer.size()];
        for (int i = 0; i < layer.size(); ++i) {
            if (build[i] == null) continue;
            if (layer.get(i) == RenderLayer.getTranslucent()) {
                build[i].sortQuads((float)(camera.x - (double)ox), (float)(camera.y - (double)oy), (float)(camera.z - (double)oz));
            }
            build[i].end();
            VertexBuffer vb = new VertexBuffer(VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL);
            vb.bind();
            vb.upload(build[i]);
            ready[i] = vb;
        }
        VertexBuffer.unbind();
        return new Grid(ready, thing);
    }

    private static BufferBuilder building2(BufferBuilder[] build, int i, List<RenderLayer> layer) {
        if (build[i] == null) {
            build[i] = new BufferBuilder(layer.get(i).getExpectedBufferSize());
            build[i].begin(GL11.GL_QUADS, VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL);
        }
        return build[i];
    }

    private static int layer2(List<RenderLayer> layer, RenderLayer which2) {
        int i = layer.indexOf(which2);
        return layerIndex(i);
    }

    /*
     * 1.16.5 fixed-function: проекция/вид ставятся в GL-матрицы (шейдер может читать
     * gl_ModelViewProjectionMatrix) и дублируются в uniform ModelViewMat/ProjMat (стиль 1.21).
     * ChunkOffset остаётся uniform-ом (контракт шейдера okno_mir), vb.draw получает чистый вид.
     */
    private static void world3(MinecraftClient game, Matrix4f projection, Matrix4f kind, Vec3d camera, Vec3d middle, Vec3d he, float[] background, float sun, float rain, float storm, int w, int h) {
        JsonEffectGlShader sh = shader;
        List<RenderLayer> layer = RenderLayer.getBlockLayers();
        float darkness = daylight(MathHelper.cos(sun * (float)(Math.PI * 2)), rain, storm);
        float shade = tint(darkness);
        Vec3d toward = middle.subtract(camera);
        sh.getUniformByNameOrDummy("SkyFactor").set(skyFactor(darkness));
        sh.getUniformByNameOrDummy("SkyTint").set(shade, shade, 1.0f);
        sh.getUniformByNameOrDummy("Gamma").set(1.0f);
        sh.getUniformByNameOrDummy("Lift").set(0.25f);
        sh.getUniformByNameOrDummy("CutTo").set((float)toward.x, (float)toward.y, (float)toward.z);
        sh.getUniformByNameOrDummy("CutRadius").set(1.25f);
        sh.getUniformByNameOrDummy("CutEnd").set(1.0f - 0.45f / (float)toward.length());
        sh.getUniformByNameOrDummy("CutFeet").set((float)(he.y - camera.y) + 1.05f);
        sh.getUniformByNameOrDummy("CapTint").set(GROUND[0], GROUND[1], GROUND[2], 1.0f);
        sh.getUniformByNameOrDummy("MaskSize").set((float)w, (float)h);
        sh.getUniformByNameOrDummy("FogCenter").set((float)(he.x - camera.x), (float)(middle.y - camera.y), (float)(he.z - camera.z));
        sh.getUniformByNameOrDummy("FogFrom").set(22.0f);
        sh.getUniformByNameOrDummy("FogTo").set(30.0f);
        sh.getUniformByNameOrDummy("FogTint").set(background[0], background[1], background[2], 1.0f);
        sh.getUniformByNameOrDummy("WaterFrom").set(climate.waterOffFrom);
        sh.getUniformByNameOrDummy("WaterTo").set(climate.waterTo);
        RenderSystem.enableTexture();
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        int atlas = game.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).getGlId();
        RenderSystem.bindTexture(atlas);
        sh.bindSampler("DiffuseSampler", () -> atlas);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        mask.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        mask.clear(MinecraftClient.IS_SYSTEM_MAC);
        mask.beginWrite(true);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(projection);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(kind);
        layers(layer, false, BoryaCamera::through,
                i -> sketch(game, sh, layer, i, 1.0f, atlas, projection, kind, camera));
        picture2.beginWrite(true);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        GL11.glCullFace(1028);
        BoryaCamera.sketch(game, sh, layer, layer.indexOf(RenderLayer.getSolid()), 2.0f, mask.getColorAttachment(), projection, kind, camera);
        GL11.glCullFace(1029);
        RenderSystem.disableBlend();
        layers(layer, false, BoryaCamera::through,
                i -> sketch(game, sh, layer, i, 0.0f, atlas, projection, kind, camera));
        VertexBuffer.unbind();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.popMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.popMatrix();
    }

    private static void particle(MinecraftClient game, Matrix4f projection, Matrix4f kind, Vec3d camera, float turns, float tilt, float share2, float[] background) {
        if (game.world == null) {
            return;
        }
        picture2.beginWrite(true);
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(projection);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(kind);
        RenderSystem.setupNvFogDistance();
        RenderSystem.enableFog();
        RenderSystem.fogMode(GL11.GL_LINEAR);
        RenderSystem.fogStart(climate.particleStart());
        RenderSystem.fogEnd(climate.particleEnd());
        RenderSystem.fog(GL11.GL_FOG_COLOR, background[0], background[1], background[2], 1.0f);
        RenderSystem.enableDepthTest();
        CAMERA_PARTICLE.setDown2(camera, turns, tilt);
        try {
            MatrixStack pose = new MatrixStack();
            pose.multiply(CAMERA_PARTICLE.getRotation());
            VertexConsumerProvider.Immediate buffer = game.getBufferBuilders().getEntityVertexConsumers();
            game.particleManager.renderParticles(pose, buffer, game.gameRenderer.getLightmapTextureManager(), CAMERA_PARTICLE, share2);
            buffer.draw();
        }
        finally {
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.popMatrix();
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.popMatrix();
            RenderSystem.disableFog();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
        }
    }

    private static void opacity(MinecraftClient game, Matrix4f projection, Matrix4f kind, Vec3d camera) {
        JsonEffectGlShader sh = shader;
        List<RenderLayer> layer = RenderLayer.getBlockLayers();
        picture2.beginWrite(true);
        RenderSystem.enableTexture();
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        int atlas = game.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).getGlId();
        RenderSystem.bindTexture(atlas);
        sh.bindSampler("DiffuseSampler", () -> atlas);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(770, 771, 1, 771);
        sh.getUniformByNameOrDummy("CutRadius").set(0.0f);
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(projection);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(kind);
        layers(layer, true, BoryaCamera::through,
                i -> sketch(game, sh, layer, i, 0.0f, atlas, projection, kind, camera));
        sh.getUniformByNameOrDummy("CutRadius").set(1.25f);
        VertexBuffer.unbind();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.popMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.popMatrix();
    }

    private static boolean through(RenderLayer layer2) {
        return transparent(layer2 == RenderLayer.getTranslucent(), layer2 == RenderLayer.getTripwire());
    }

    private static void sketch(MinecraftClient game, JsonEffectGlShader sh, List<RenderLayer> layer, int i, float mode2, int inMask, Matrix4f projection, Matrix4f kind, Vec3d camera) {
        if (i < 0) {
            return;
        }
        RenderLayer layer2 = layer.get(i);
        game.getTextureManager().getTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).setFilter(false, layer2 != RenderLayer.getCutout());
        sh.getUniformByNameOrDummy("ModelViewMat").set(kind);
        sh.getUniformByNameOrDummy("ProjMat").set(projection);
        sh.getUniformByNameOrDummy("ScreenSize").set((float)game.getWindow().getFramebufferWidth(), (float)game.getWindow().getFramebufferHeight());
        sh.getUniformByNameOrDummy("ColorModulator").set(1.0f, 1.0f, 1.0f, 1.0f);
        sh.getUniformByNameOrDummy("AlphaCut").set(alphaCut(layer2 == RenderLayer.getCutoutMipped(), layer2 == RenderLayer.getCutout(), layer2 == RenderLayer.getTripwire()));
        sh.getUniformByNameOrDummy("Mode").set(mode2);
        sh.bindSampler("MaskSampler", () -> inMask);
        sh.enable();
        GlUniform shift = sh.getUniformByName("ChunkOffset");
        for (Long2ObjectMap.Entry<Grid> e : GRID.long2ObjectEntrySet()) {
            VertexBuffer vb = e.getValue().layer()[i];
            if (vb == null) continue;
            long where = e.getLongKey();
            if (shift != null) {
                shift.set((float)((double)ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackX(where)) - camera.x), (float)((double)ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackY(where)) - camera.y), (float)((double)ChunkSectionPos.getBlockCoord(ChunkSectionPos.unpackZ(where)) - camera.z));
                shift.upload();
            }
            vb.bind();
            VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL.startDrawing(0L);
            vb.draw(kind, GL11.GL_QUADS);
            VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL.endDrawing();
        }
        if (shift != null) {
            shift.set(0.0f, 0.0f, 0.0f);
        }
        sh.disable();
    }

    private static float haze(Vec3d tr, Vec3d camera, Vec3d he, Vec3d middle) {
        return climate.haze(tr.x - (he.x - camera.x), tr.y - (middle.y - camera.y),
                tr.z - (he.z - camera.z), tr.length());
    }

    /*
     * Отклонение (fixed-function): шейдер 1.21 смешивал цвет сущности с туманом по alpha=доля.
     * GL-туман не умеет постоянный фактор; приближение: fogEnd = 30*(1-доля), цвет фона — чем дальше
     * и больше доля, тем сильнее сущность уходит в фон.
     */
    private static void inHaze(VertexConsumerProvider.Immediate buffer, float share2, float[] background, Runnable what) {
        if (CameraClimate.clear(share2)) {
            what.run();
            buffer.draw();
            return;
        }
        RenderSystem.enableFog();
        RenderSystem.fogMode(GL11.GL_LINEAR);
        RenderSystem.fogStart(0.0f);
        RenderSystem.fogEnd(CameraClimate.fixedFogEnd(share2));
        RenderSystem.fog(GL11.GL_FOG_COLOR, background[0], background[1], background[2], 1.0f);
        what.run();
        buffer.draw();
        RenderSystem.disableFog();
    }

    private static void thingAndBorya(MinecraftClient game, LivingEntity whomGen, Matrix4f projection, Matrix4f kind, Vec3d camera, Vec3d middle, Vec3d he, float share2, float turns, float tilt, float[] background) {
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(projection);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.multMatrix(kind);
        DiffuseLighting.disableForLevel(kind);
        VertexConsumerProvider.Immediate buffer = game.getBufferBuilders().getEntityVertexConsumers();
        MatrixStack pose = new MatrixStack();
        WorldCopy world3 = WorldCopy.HE;
        Vec3d toward = middle.subtract(camera);
        float feet = (float)(he.y - camera.y);
        BlockEntityRenderDispatcher drawsThing = BlockEntityRenderDispatcher.INSTANCE;
        for (Grid with : GRID.values()) {
            for (BlockEntity thing2 : with.thing()) {
                BlockEntityRenderer<BlockEntity> r2 = drawsThing.get(thing2);
                BlockPos p = thing2.getPos();
                float fog = BoryaCamera.haze(Vec3d.ofCenter(p).subtract(camera), camera, he, middle);
                if (r2 == null || !visible(fog, () -> cutout(Vec3d.ofCenter(p).subtract(camera), toward, feet), () -> false)) continue;
                pose.push();
                pose.translate((double)p.getX() - camera.x, (double)p.getY() - camera.y, (double)p.getZ() - camera.z);
                BoryaCamera.inHaze(buffer, fog, background, () -> {
                    try {
                        r2.render(thing2, share2, pose, (VertexConsumerProvider)buffer, BoryaCamera.lightN(world3, p, 9), OverlayTexture.DEFAULT_UV);
                    }
                    catch (RuntimeException runtimeException) {
                        // empty catch block
                    }
                });
                pose.pop();
            }
        }
        EntityRenderDispatcher drawsBeings = game.getEntityRenderDispatcher();
        Quaternion turnsCamera = new Quaternion(Vec3f.POSITIVE_Y, 180.0f - turns, true);
        turnsCamera.hamiltonProduct(new Quaternion(Vec3f.POSITIVE_X, -tilt, true));
        drawsBeings.setRotation(turnsCamera);
        drawsBeings.setRenderShadows(false);
        for (Entity who2 : BeingsInWindow.whomGen()) {
            Vec3d where = new Vec3d(MathHelper.lerp(share2, who2.prevX, who2.getX()), MathHelper.lerp(share2, who2.prevY, who2.getY()), MathHelper.lerp(share2, who2.prevZ, who2.getZ()));
            Vec3d middleWho = where.add(0.0, (double)who2.getHeight() * 0.5, 0.0).subtract(camera);
            float fog = BoryaCamera.haze(middleWho, camera, he, middle);
            BlockPos feetWho = new BlockPos(where.x, where.y + 0.1, where.z);
            if (!visible(fog, () -> cutout(middleWho, toward, feet), () -> world3.exists(feetWho) && world3.getBlockState(feetWho).isOpaqueFullCube((BlockView)world3, feetWho))) continue;
            int lightNWho = BoryaCamera.lightN(world3, new BlockPos(where.x, where.y + (double)who2.getStandingEyeHeight(), where.z), 9);
            BoryaCamera.inHaze(buffer, fog, background, () -> {
                try {
                    RenderSystem.runAsFancy(() -> drawsBeings.render(who2, where.x - camera.x, where.y - camera.y, where.z - camera.z, MathHelper.lerp(share2, who2.prevYaw, who2.yaw), share2, pose, (VertexConsumerProvider)buffer, lightNWho));
                }
                catch (RuntimeException runtimeException) {
                    // empty catch block
                }
            });
        }
        int lightN = BoryaCamera.lightN(world3, new BlockPos(he.x, he.y + (double)whomGen.getStandingEyeHeight(), he.z), 11);
        RenderSystem.runAsFancy(() -> drawsBeings.render((Entity)whomGen, he.x - camera.x, he.y - camera.y, he.z - camera.z, MathHelper.lerp(share2, whomGen.prevYaw, whomGen.yaw), share2, pose, (VertexConsumerProvider)buffer, lightN));
        buffer.draw();
        drawsBeings.setRenderShadows(true);
        BoryaCamera.precipitation(game, world3, camera, share2);
        DiffuseLighting.enableGuiDepthLighting();
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.popMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.popMatrix();
    }

    private static void precipitation(MinecraftClient game, WorldCopy world3, Vec3d camera, float share2) {
        BoryaWindowState state = BoryaWindowScreen.state;
        if (state == null || state.rain() <= 0) return;
        game.gameRenderer.getLightmapTextureManager().enable();
        Tessellator tr = Tessellator.getInstance();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableTexture();
        new WeatherMesh() {
            private final BlockPos.Mutable p = new BlockPos.Mutable();
            private BufferBuilder buffer;

            Kind kind(int x, int y, int z, int bottom) {
                Biome biome = world3.place3(x, y, z);
                if (biome == null) return Kind.NONE;
                Biome.Precipitation type = biome.getPrecipitation();
                return type == Biome.Precipitation.RAIN ? Kind.RAIN : type == Biome.Precipitation.SNOW ? Kind.SNOW : Kind.NONE;
            }

            int light(int x, int y, int z) {
                p.set(x, y, z);
                return WorldRenderer.getLightmapCoordinates(world3, p);
            }

            void begin(boolean snow) {
                game.getTextureManager().bindTexture(snow ? SNOW : RAIN);
                buffer = tr.getBuffer();
                buffer.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT);
            }

            void vertex(float x, float y, float z, float u, float v, float alpha, int light) {
                buffer.vertex(x, y, z).texture(u, v).color(1F, 1F, 1F, alpha).light(light).next();
            }

            void end() {
                tr.draw();
            }
        }.draw(world3, camera.x, camera.y, camera.z, state.rain(), Util.getMeasuringTimeMs() / 50L, share2, true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        game.gameRenderer.getLightmapTextureManager().disable();
    }

    private static int lightN(WorldCopy world3, BlockPos p, int notDarker) {
        return LightmapTextureManager.pack(brightness(world3.getLightLevel(LightType.BLOCK, p), notDarker), world3.getLightLevel(LightType.SKY, p));
    }

    private static boolean cutout(Vec3d tr, Vec3d toward, float feet) {
        return CameraOrbit.cutout(tr.x, tr.y, tr.z, toward.x, toward.y, toward.z, feet);
    }

    private static void insert(MatrixStack g, MinecraftClient game, int x1, int y1, int x2, int y2) {
        float gs = (float)game.getWindow().getScaleFactor();
        float ax = (float)x1 / gs;
        float ay = (float)y1 / gs;
        float bx = (float)x2 / gs;
        float by = (float)y2 / gs;
        Matrix4f m = g.peek().getModel();
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.enableTexture();
        RenderSystem.activeTexture(GL13.GL_TEXTURE0);
        RenderSystem.bindTexture(picture2.getColorAttachment());
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE);
        b.vertex(m, ax, ay, 0.0f).texture(0.0f, 1.0f);
        b.vertex(m, ax, by, 0.0f).texture(0.0f, 0.0f);
        b.vertex(m, bx, by, 0.0f).texture(1.0f, 0.0f);
        b.vertex(m, bx, ay, 0.0f).texture(1.0f, 1.0f);
        b.end();
        BufferRenderer.draw(b);
        RenderSystem.enableDepthTest();
    }

    static {
        RAIN = new Identifier("textures/environment/rain.png");
        SNOW = new Identifier("textures/environment/snow.png");
        GRID = new Long2ObjectOpenHashMap();
        CAMERA_PARTICLE = new ParticleCamera();
    }

    @ClientOnly
    private record Grid(VertexBuffer[] layer, List<BlockEntity> thing) {
    }

    @ClientOnly
    private static final class ParticleCamera
    extends Camera {
        private ParticleCamera() {
        }

        void setDown2(Vec3d where, float turns, float tilt) {
            this.setPos(where);
            this.setRotation(turns, tilt);
        }
    }
}
