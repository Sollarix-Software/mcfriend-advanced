"""Mojang API bindings for 1.21.6–11 from the 26.4 source tree."""

import re


_COMMON = {
    "net.minecraft.commands.suggestions.SuggestionProviders": "net.minecraft.commands.synchronization.SuggestionProviders",
    "net.minecraft.client.renderer.block.BlockAndTintGetter": "net.minecraft.world.level.BlockAndTintGetter",
    "net.minecraft.client.renderer.state.gui.": "net.minecraft.client.gui.render.state.",
    "net.minecraft.client.renderer.state.level.CameraRenderState": "net.minecraft.client.renderer.state.CameraRenderState",
    "net.minecraft.client.resources.model.geometry.BakedQuad": "net.minecraft.client.renderer.block.model.BakedQuad",
    "net.minecraft.world.entity.monster.cubemob.": "net.minecraft.world.entity.monster.",
    "net.minecraft.world.level.block.sounds.BlockSoundSet": "net.minecraft.world.level.block.SoundType",
    "BlockSoundSet": "SoundType",
    "ContainerInput": "ClickType",
    "Enderman": "EnderMan",
    "FarmlandBlock": "FarmBlock",
    "SpeleothemThickness": "DripstoneThickness",
    "GuiGraphicsExtractor": "GuiGraphics",
    "net.minecraft.client.gui.GuiPipeline": "net.minecraft.client.renderer.RenderPipelines",
    "RenderPipelines.TEXTURED": "RenderPipelines.GUI_TEXTURED",
    "GuiPipeline.TEXTURED": "RenderPipelines.GUI_TEXTURED",
    "GuiPipeline.DEFAULT": "RenderPipelines.GUI",
    "net.minecraft.util.LightCoordsUtil": "net.minecraft.client.renderer.LightTexture",
    "LightCoordsUtil": "LightTexture",
    ".centeredText(": ".drawCenteredString(",
    ".extractRenderStateWithTooltip(": ".renderWithTooltip(",
    ".extractBackground(": ".renderBackground(",
    ".extractContents(": ".render(",
    ".extractWidgetRenderState(": ".renderWidget(",
    "net.fabricmc.fabric.api.client.command.v2.ClientCommands": "net.fabricmc.fabric.api.client.command.v2.ClientCommandManager",
    "ClientCommands.": "ClientCommandManager.",
    "net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper": "net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper",
    "KeyMappingHelper.registerKeyMapping": "KeyBindingHelper.registerKeyBinding",
    "ModelLayerRegistry": "EntityModelLayerRegistry",
    "creativetab.v1.CreativeModeTabEvents": "itemgroup.v1.ItemGroupEvents",
    "CreativeModeTabEvents.": "ItemGroupEvents.",
    "ServerLevelEvents": "ServerWorldEvents",
    "ServerEntityLevelChangeEvents": "ServerEntityWorldChangeEvents",
    "ContainerStorage": "InventoryStorage",
    "FabricEntityDataRegistry": "FabricTrackedDataRegistry",
    "END_LEVEL_TICK": "END_WORLD_TICK",
    "AFTER_PLAYER_CHANGE_LEVEL": "AFTER_PLAYER_CHANGE_WORLD",
    ".clientboundPlay()": ".playS2C()",
    ".serverboundPlay()": ".playC2S()",
    "ClientboundPlayChannelEvents": "S2CPlayChannelEvents",
    "ServerboundPlayChannelEvents": "C2SPlayChannelEvents",
}
_BEFORE_11 = {
    "Identifier": "ResourceLocation",
    "net.minecraft.util.Util": "net.minecraft.Util",
    "net.minecraft.client.model.player.PlayerModel": "net.minecraft.client.model.PlayerModel",
    "net.minecraft.client.renderer.rendertype.RenderType": "net.minecraft.client.renderer.RenderType",
    "import net.minecraft.client.renderer.RenderTypes;": "import net.minecraft.client.renderer.RenderType;",
    "net.minecraft.world.entity.animal.equine.": "net.minecraft.world.entity.animal.horse.",
    "net.minecraft.world.level.gamerules.GameRules": "net.minecraft.world.level.GameRules",
}


def adapt(path: str, text: str, version: str) -> str | None:
    # Do not rewrite game rules or data classes with no engine dependency.
    if not any(marker in text for marker in ("net.minecraft", "net/minecraft", "net.fabricmc", "com.mojang.")):
        return text
    name = path.rsplit("/", 1)[-1]
    patch = int(version.rsplit(".", 1)[1])
    if name == "PlaySnowball.java":
        text = text.replace("@Mixin(net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableBallProjectile.class)",
                            "@Mixin(Snowball.class)")
    for src, dst in _COMMON.items():
        text = text.replace(src, dst)
    if patch < 11:
        if name == "FaceLayer.java":
            text = text.replace(".setLineWidth(1.0F)", "")
        for src, dst in _BEFORE_11.items():
            text = text.replace(src, dst)
        text = re.sub(r"\bRenderTypes\.", "RenderType.", text)
        text = re.sub(r"(net\.minecraft\.world\.entity\.(?:animal|monster|npc|projectile|vehicle)\.)"
                      r"(?:chicken|cow|golem|pig|illager|skeleton|spider|zombie|villager|wanderingtrader|"
                      r"arrow|throwableitemprojectile|boat|minecart)\.", r"\1", text)
    if patch < 9:
        text = text.replace("net.minecraft.world.entity.player.PlayerSkin", "net.minecraft.client.resources.PlayerSkin")
        text = text.replace("AvatarRenderState", "PlayerRenderState")
    if "net.minecraft.commands.arguments." in text:
        for kind in ("Boolean", "Integer", "Double", "Long", "String"):
            before = kind + "Argument"
            after = ("Bool" if kind == "Boolean" else kind) + "ArgumentType"
            text = text.replace("net.minecraft.commands.arguments." + before + ";", "com.mojang.brigadier.arguments." + after + ";")
            text = text.replace(before + ".", after + ".")
    if "GuiGraphics" in text:
        text = re.sub(r"\b(g|graphics|context|canvas)\.text\((?!\))", r"\1.drawString(", text)
    if path.endswith("FabricPortWorld.java"):
        text = re.sub(r"import net.minecraft.world.clock.*\n", "", text)
        text = re.sub(r"    private static Holder<WorldClock>.*?\n    }\n", "", text, flags=re.S)
        text = text.replace("level.clockManager().getInstance(overworldClock(level)).totalTicks()", "level.getDayTime()")
        text = text.replace("level.clockManager().setTotalTicks(overworldClock(level), ticks)", "level.setDayTime(ticks)")
        if patch < 11:
            text = text.replace("import net.minecraft.world.attribute.EnvironmentAttributes;", "")
            text = text.replace("level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, position) / 360.0F",
                                "level.dimensionType().timeOfDay(level.getDayTime())")
    if path.endswith("FabricPortPlayer.java"):
        text = text.replace("import net.minecraft.world.entity.animal.feline.CatSoundVariants;", "")
        text = re.sub(r"return SoundEvents.CAT_SOUNDS.*?;", "return SoundEvents.CAT_HURT;", text, flags=re.S)
        text = text.replace("player.sendOverlayMessage(message)", "player.displayClientMessage(message, true)")
    if patch < 9 and path.endswith("FabricPortTickets.java"):
        text = re.sub(r"    private static final int FLAGS =.*?;", "", text, flags=re.S)
        text = text.replace(", FLAGS)", ", false, TicketType.TicketUse.LOADING_AND_SIMULATION)")
    text = _game(name, text, patch)
    if patch < 11:
        text = _before_attributes(name, text, patch)
    if path.endswith("CompanionWorldData.java"):
        text = text.replace("LevelSettings;Lnet/minecraft/world/level/storage/PrimaryLevelData", "LevelSettings;Lnet/minecraft/world/level/levelgen/WorldOptions;Lnet/minecraft/world/level/storage/PrimaryLevelData")
        text = text.replace("LevelSettings settings, PrimaryLevelData.SpecialWorldProperty", "LevelSettings settings, WorldOptions options, PrimaryLevelData.SpecialWorldProperty")
    if path.endswith("FabricClient.java"):
        text = _fabric(text, patch)
    if path.endswith("TimeAddLived.java"):
        text = text.replace("net.minecraft.core.Holder<net.minecraft.world.clock.WorldClock> clock, ", "")
        text = text.replace("if (!clock.is(net.minecraft.world.clock.WorldClocks.OVERWORLD)) return; ", "")
    if path.endswith(("WindowSwing.java", "WindowSwingValues.java")):
        return None
    if path.endswith("BoryaCamera.java"):
        text = _camera(text, patch)
    if name in {"Client.java","CraftingTableGhost.java","BedPawRenderer.java","PlacedRenderer.java","RouteDebugRenderer.java"}:
        text = _draw(text, patch)
    if name in {"SkillGpu.java", "SkillArt.java", "SkillsScreen.java", "SkillItem.java", "SkillItemState.java"}:
        text = _skills(text, patch, name)
    if path.endswith("BoryaWindowClient.java"):
        text = text.replace("BoryaCamera.register();", "")
    if path.endswith("SkillItemAtlas.java"):
        text = text.replace("public abstract class SkillItemAtlas {", """public abstract class SkillItemAtlas {
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "<init>", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), argsOnly = true)
    private static java.util.List<net.minecraft.client.gui.render.pip.PictureInPictureRenderer<?>> mcfriend$camera(
            java.util.List<net.minecraft.client.gui.render.pip.PictureInPictureRenderer<?>> vanilla) {
        var all = new java.util.ArrayList<>(vanilla);
        all.add(net.donila.friend.client.okno.BoryaCamera.renderer(
                net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource()));
        return all;
    }
""")
        text = text.replace("import net.minecraft.client.gui.render.GuiItemAtlas;", "")
        text = text.replace("GuiItemAtlas.SlotView slot", "float u, float v, int width, int height")
    if path.endswith("GuiStateAccess.java"):
        text = text.replace("net.minecraft.client.renderer.RenderPipelines pipeline", "com.mojang.blaze3d.pipeline.RenderPipeline pipeline")
    if patch < 9:
        text = text.replace("ToolMaterial.COPPER, ", "").replace("ArmorMaterials.COPPER,", "")
    if "/client/" in path:
        text = _screens(text, patch)
    if "/client/" in path or name in {"RecoveryHud.java", "FabricClient.java"}:
        text = _ui(name, text, patch)
        if patch < 11:
            text = text.replace("camera.yRot()", "camera.getYRot()").replace("getMainCamera().yRot()", "getMainCamera().getYRot()")
            text = text.replace("public void resize(int width, int height)", "public void resize(net.minecraft.client.Minecraft game, int width, int height)")
            text = text.replace("parent.resize(width, height)", "parent.resize(game, width, height)").replace("super.resize(width, height)", "super.resize(game, width, height)")
    if patch < 9 and ("/client/" in path or name == "FabricPortGui.java"):
        text = _immediate(name, text)
    if name == "ClientCheck.java":
        rules = "net.minecraft.world.level." + ("gamerules." if patch == 11 else "") + "GameRules"
        text = text.replace("new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT",
                            "false, Difficulty.NORMAL, true, new " + rules + "(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT")
    text = text.replace(".withinBoxByManhattanDistance(", ".withinManhattan(")
    text = text.replace("top.getWeatherData()", "((net.minecraft.world.level.storage.ServerLevelData)top.getLevelData())")
    return text


def _screens(text: str, patch: int) -> str:
    # Screen owned the mouse and interpolation arguments before GUI extraction.
    text = re.sub(r"public void extract(RenderState|Background)\(((?:net\.minecraft\.client\.gui\.)?GuiGraphics \w+)\) \{",
                  lambda m: "public void render" + ("Background" if m[1]=="Background" else "")
                  + "(" + m[2] + ", int mouseX, int mouseY, float frameDelta) {", text)
    text = re.sub(r"int mouseX = \w+\.mouseX\(\), mouseY = \w+\.mouseY\(\);", "", text)
    text = re.sub(r"float (\w+) = \w+\.partialTicks\(\);", r"float \1 = frameDelta;", text)
    text = re.sub(r"super.extractRenderState\((\w+)\)", r"super.render(\1, mouseX, mouseY, frameDelta)", text)
    text = re.sub(r"super.renderBackground\((\w+)\)", r"super.renderBackground(\1, mouseX, mouseY, frameDelta)", text)
    text = re.sub(r"(\w+)\.extractWithoutMouse\(\(\) -> this.parent.extractRenderState\(\1\)\)",
                  r"this.parent.render(\1, -10000, -10000, partialTick)", text)
    if patch < 9:
        text = text.replace("net.minecraft.client.input.MouseButtonEvent mouseEvent, boolean doubleClick", "double mouseX, double mouseY, int button")
        text = text.replace("net.minecraft.client.input.MouseButtonEvent mouseEvent", "double mouseX, double mouseY, int button")
        text = text.replace("double mouseX = mouseEvent.x(), mouseY = mouseEvent.y();", "")
        text = text.replace("int button = mouseEvent.button();", "")
        text = text.replace("super.mouseClicked(mouseEvent, doubleClick)", "super.mouseClicked(mouseX, mouseY, button)")
        text = text.replace("super.mouseReleased(mouseEvent)", "super.mouseReleased(mouseX, mouseY, button)")
        text = text.replace("super.mouseDragged(mouseEvent,", "super.mouseDragged(mouseX, mouseY, button,")
    return text


def _fabric(text: str, patch: int) -> str:
    text = text.replace("import net.minecraft.client.core.registries.BuiltInClientRegistries;", "")
    text = text.replace("KeyMappingHelper.getBoundKeyOf", "KeyBindingHelper.getBoundKeyOf")
    text = text.replace("gui -> callback.accept(gui, gui.deltaTracker())", "callback::accept")
    text = re.sub(r"net.minecraft.core.Registry.register\(BuiltInClientRegistries.MENU_SCREEN, .*?;", "MenuScreens.register(type, screen);", text)
    text = re.sub(r"net.minecraft.core.Registry.register\(BuiltInClientRegistries.ENTITY_RENDERER, .*?;",
                  "net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(type, provider);", text)
    if patch < 9:
        text = text.replace("(active, key) -> callback.press(active, key.key(), key.keycode(), key.modifiers())", "callback::press")
    return text


def _camera(text: str, patch: int) -> str:
    # Picture-in-picture exists on every late 1.21 patch, but registration and
    # draw submission are different. Keep the orbit, culling and chunk cache.
    for name in ("QuadInstance", "PictureInPictureRendererRegistry", "Projection", "FluidRenderer",
                 "SubmitNodeCollector", "FeatureRenderDispatcher", "BakedQuad", "ModelBlockRenderer"):
        text = re.sub(r"import [\w.]+\." + name + r";\n", "", text)
    text = text.replace("renderer.ProjectionMatrixBuffer", "renderer.PerspectiveProjectionMatrixBuffer").replace("ProjectionMatrixBuffer buffer = new ProjectionMatrixBuffer", "PerspectiveProjectionMatrixBuffer buffer = new PerspectiveProjectionMatrixBuffer")
    text = text.replace("public static void register() {\n        PictureInPictureRendererRegistry.register(ctx -> new Renderer(ctx.minecraft()));",
                        "public static PictureInPictureRenderer<?> renderer(net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers) {\n"
                        "        return new Renderer(Minecraft.getInstance(), buffers);")
    text = text.replace("BakedQuad quad, QuadInstance lighting", "CameraMesh mesh")
    text = text.replace("brush.putBakedQuad(moved, face.quad, face.lighting);", "face.mesh.draw(moved, brush);")
    text = text.replace("game.getModelManager().getBlockStateModelSet()", "game.getBlockRenderer().getBlockModelShaper()")
    text = re.sub(r"var blocks = new ModelBlockRenderer.*?var liquids = .*?;", "var blocks = game.getBlockRenderer();", text, flags=re.S)
    text = re.sub(r"liquids.tesselate\(.*?\}, state, fluid\);", """var mesh = CameraMesh.liquid(blocks, world, pos, state);
                (CameraMesh.translucent(state, true) ? translucent : opaque).add(new Face(x, y, z, mesh));""", text, flags=re.S)
    text = re.sub(r"var model = .*?state.getSeed\(pos\)\);", """var mesh = CameraMesh.block(blocks, world, pos, state);
                (CameraMesh.translucent(state, false) ? translucent : opaque).add(new Face(x, y, z, mesh));""", text, flags=re.S)
    if patch < 11:
        text = text.replace("Sheets.translucentBlockItemSheet()", "Sheets.translucentItemSheet()")
    text = text.replace("addPicturesInPictureState", "submitPicturesInPictureState")
    text = text.replace("private final Projection projection = new Projection();",
                        "private final net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers;")
    text = text.replace("Renderer(Minecraft game) {", """Renderer(Minecraft game, net.minecraft.client.renderer.MultiBufferSource.BufferSource source) {
            super(source);
            buffers = source;""")
    text = text.replace("FeatureRenderDispatcher dispatcher, ", "").replace("scene, gui, dispatcher, guiScale", "scene, gui, guiScale")
    text = text.replace(", SubmitNodeCollector output", "")
    text = text.replace("projection.setupPerspective(0.05F, 128, 50, scene.x1 - scene.x0, scene.y1 - scene.y0);",
                        """var projection = new org.joml.Matrix4f().perspective((float)Math.toRadians(50),
                (float)(scene.x1 - scene.x0) / (scene.y1 - scene.y0), 0.05F, 128);""")
    text = text.replace("stack.rotate(", "stack.mulPose(")
    text = text.replace("tryExtractRenderState(block, partial, null, false)", "tryExtractRenderState(block, partial, null)")
    text = text.replace("Sheets.cutoutBlockItemSheet()", "Sheets.cutoutBlockSheet()")
    text = re.sub(r"output.submitCustomGeometry\(stack, (Sheets.\w+\(\)),\s*\(pose, brush\) -> draw\(scene, origin, (grid.\w+), pose, brush\)\);",
                  r"draw(scene, origin, \2, stack.last(), buffers.getBuffer(\1));", text)
    text = re.sub(r"        camera\.(?:xRot|yRot|cameraEntityPartialTicks) = .*?;\n", "", text)
    if patch >= 9:
        text = text.replace("for (var fixture : scene.fixtures)", "var output = game.gameRenderer.getSubmitNodeStorage();\n            for (var fixture : scene.fixtures)")
        text = text.replace("stack, output);\n            }", """stack, output);
            }
            game.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
            buffers.endBatch();""")
    else:
        text = text.replace("import net.minecraft.client.renderer.state.CameraRenderState;", "")
        text = text.replace("import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;", "")
        text = text.replace("record Scene(", """private static final class CameraRenderState {
        Vec3 pos;
        BlockPos blockPos;
        Quaternionf orientation;
        float partial;
    }
    private record Actor(Entity entity, int light) {}
    record Scene(""")
        text = text.replace("camera.initialized = true;", "camera.partial = partial;")
        text = text.replace("List<BlockEntityRenderState>", "List<BlockEntity>")
        text = text.replace("List<EntityRenderState>", "List<Actor>")
        text = re.sub(r"var state = game.getBlockEntityRenderDispatcher\(\).tryExtract.*?fixtures.add\(state\);\s*}", "fixtures.add(block);", text, flags=re.S)
        text = re.sub(r"private static EntityRenderState extract\((.*?)\) \{.*?return state;", r"""private static Actor extract(\1) {
        return new Actor(actor, lightN(world, BlockPos.containing(actor.getEyePosition(partial)), min));""", text, flags=re.S)
        text = text.replace("fixture.blockPos", "fixture.getBlockPos()")
        text = text.replace("submit(fixture, stack, output, camera)", "render(fixture, camera.partial, stack, buffers)")
        text = text.replace("game.getEntityRenderDispatcher().submit(actor, camera, actor.x - eye.x, actor.y - eye.y, actor.z - eye.z, stack, output);\n            }",
                            """var at = actor.entity.getPosition(camera.partial).subtract(eye);
                game.getEntityRenderDispatcher().render(actor.entity, at.x, at.y, at.z, camera.partial, stack, buffers, actor.light);
            }
            buffers.endBatch();""")
    return text


def _draw(text: str, patch: int) -> str:
    text = text.replace("net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext",
                        "net.donila.friend.client.LevelSubmits")
    text = text.replace("net.minecraft.gizmos.Gizmos.line(", "WorldMarks.line(")
    text = text.replace("var line = WorldMarks.line(", "WorldMarks.line(")
    text = text.replace("if (alpha < 1) line.setAlwaysOnTop();", "").replace(".setAlwaysOnTop()", "")
    text = text.replace("net.minecraft.client.renderer.LightTexture.getLightCoords(", "net.minecraft.client.renderer.LevelRenderer.getLightColor(")
    text = text.replace("mc.getModelManager().getBlockStateModelSet().get(craftingTable)", "mc.getBlockRenderer().getBlockModel(craftingTable)")
    text = text.replace("net.minecraft.client.renderer.block.dispatch.BlockStateModelPart", "net.minecraft.client.renderer.block.model.BlockModelPart")
    text = re.sub(r"frame.submitNodeCollector\(\).submitCustomGeometry\(stack,\s*(.*?), \(pose, brush\) -> \{",
                  r"{ var pose = stack.last(); var brush = frame.buffers().getBuffer(\1);", text)
    text = text.replace("});\n                    stack.popPose();", "}\n                    stack.popPose();")
    text = text.replace("});\n                stack.popPose();", "}\n                stack.popPose();")
    text = re.sub(r"var instance = new com.mojang.blaze3d.vertex.QuadInstance.*?brush.putBakedQuad.*?;",
                  """for (var quad : quads) brush.putBulkData(pose, quad, ARGB.red(color) / 255F,
                                ARGB.green(color) / 255F, ARGB.blue(color) / 255F, ARGB.alpha(color) / 255F,
                                light, OverlayTexture.NO_OVERLAY);""".replace("ARGB.", "net.minecraft.util.ARGB."), text, flags=re.S)
    if patch < 11:
        text = text.replace("Sheets.translucentBlockItemSheet()", "Sheets.translucentItemSheet()")
    return text


def _skills(text: str, patch: int, name: str) -> str:
    if name == "SkillGpu.java":
        text = re.sub(r"import (?:com.mojang.renderpearl|static com.mojang.renderpearl|net.minecraft.client.renderer.pipeline|net.minecraft.client.renderer.texture|net.minecraft.client.resources.metadata).*?;\n", "", text)
        text = text.replace("import net.minecraft.client.renderer.RenderPipelines;", """import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.platform.DestFactor;
import net.donila.friend.client.mixin.GuiPipelineAccess;
import net.minecraft.client.renderer.texture.DynamicTexture;""")
        text = re.sub(r"static final GuiPipeline ADD = .*?static void upload", """static final RenderPipeline ADD = blend("add", new BlendFunction(SourceFactor.ONE, DestFactor.ONE));
    static final RenderPipeline MULTIPLY = blend("multiply", new BlendFunction(SourceFactor.DST_COLOR,
            DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE));

    private static RenderPipeline blend(String name, BlendFunction blend) {
        return RenderPipeline.builder(GuiPipelineAccess.textured()).withLocation("mcfriend:gui/" + name).withBlend(blend).build();
    }

    static void upload""", text, flags=re.S)
        texture = """var gpu = new DynamicTexture(texture::toString, image);
        gpu.setClamp(true);
        gpu.setFilter(smooth, false);"""
        if patch == 11:
            texture = """var gpu = new DynamicTexture(texture::toString, image) {
            {
                sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(
                    smooth ? com.mojang.blaze3d.textures.FilterMode.LINEAR : com.mojang.blaze3d.textures.FilterMode.NEAREST);
            }
        };"""
        text = re.sub(r"int levels = .*?\n        \}\);", """NativeImage image = new NativeImage(width, height, true);
        fill.accept(image);
        """ + texture + """
        Minecraft.getInstance().getTextureManager().register(texture, gpu);""", text, flags=re.S)
    text = text.replace("GuiPipeline pipeline", "com.mojang.blaze3d.pipeline.RenderPipeline pipeline")
    text = text.replace("ScopedValue<", "ThreadLocal<").replace("ScopedValue.newInstance()", "new ThreadLocal<>()")
    text = text.replace("SkillItem.TINT.orElse(-1)", "java.util.Objects.requireNonNullElse(SkillItem.TINT.get(), -1)")
    text = re.sub(r"ScopedValue.where\(([\w.]+), (\w+)\).run\(\(\) -> (.*?)\);", r"""var previousFrame = \1.get();
        \1.set(\2);
        try {
            \3;
        } finally {
            if (previousFrame == null) \1.remove();
            else \1.set(previousFrame);
        }""", text)
    return text


def _game(name: str, text: str, patch: int) -> str:
    for old, new in {
        "net.minecraft.world.entity.EntityTypes.": "net.minecraft.world.entity.EntityType.",
        ".entityTags()": ".getTags()",
        ".getServer().setWeatherParameters(": ".setWeatherParameters(",
        ".setPermanentlyInvulnerable(": ".setInvulnerable(",
        ".is(net.minecraft.tags.BlockTags.BLOCKS_MOTION)": ".blocksMotion()",
        ".updateFluidInteraction()": ".updateInWaterStateAndDoFluidPushing()",
        "boolean updateFluidInteraction()": "boolean updateInWaterStateAndDoFluidPushing()",
        ", net.minecraft.util.Prediction.SERVER_ONLY": "",
        ", net.minecraft.world.item.component.SwingAnimation.DEFAULT, false)": ", false)",
        "InstantaneousEffect": "InstantenousEffect",
        ".isInstantaneous()": ".isInstantenous()",
        ".isSwinging()": ".swinging",
        ".typeHolder().tags()": ".getTags()",
        ".getSwingAnimation(": ".getAttackAnim(",
        ".getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT)": ".getFrontText()",
        ".getText(net.minecraft.world.level.block.entity.SignTextSlot.BACK)": ".getBackText()",
        "getFrontText().asMutable()": "getFrontText()",
        ".asImmutable(),\n                net.minecraft.world.level.block.entity.SignTextSlot.FRONT": ",\n                true",
        "Fluids.WATER.getSource()": "Fluids.WATER.getSource(false)",
        "ChunkPos.pack(x, z)": "new ChunkPos(x, z).toLong()",
        "net.minecraft.world.level.new ChunkPos": "new net.minecraft.world.level.ChunkPos",
        "ChunkPos.pack(m.blockPosition())": "new ChunkPos(m.blockPosition()).toLong()",
        "ChunkPos.unpack(packed)": "new ChunkPos(packed)",
        "getChunkPos().pack()": "getChunkPos().toLong()",
        "here.pack()": "here.toLong()",
        "toward.pack()": "toward.toLong()",
        "s.has(net.minecraft.core.component.DataComponents.COOKING_FUEL)": "who.level().fuelValues().isFuel(s)",
        "getBurnDuration(level, stack)": "getBurnDuration(level.fuelValues(), stack)",
        "return output.stack().create();": "return output.stack().copy();",
        "remainder.create()": "remainder.copy()",
        "result.convertInto().create()": "result.convertInto().copy()",
        "recipe.assemble(input)": "recipe.assemble(input, level.registryAccess())",
        "SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds().purrSound().orElseThrow().value()": "SoundEvents.CAT_PURR",
        "SoundEvents.SHIELD_BREAK,": "SoundEvents.SHIELD_BREAK.value(),",
        "SoundEvents.SHIELD_BLOCK,": "SoundEvents.SHIELD_BLOCK.value(),",
        "sound.pitch()": "sound.getPitch()",
        "sound.volume()": "sound.getVolume()",
        "SoundEvents.HOE_TILL.value()": "SoundEvents.HOE_TILL",
        'ItemArgument.getItem(context, "item").item().value()': 'ItemArgument.getItem(context, "item").getItem()',
        "ItemArgument.item()": "ItemArgument.item(buildContext)",
        "ResourceArgument.resource(Registries.ENTITY_TYPE)": "ResourceArgument.resource(registry, Registries.ENTITY_TYPE)",
        "ItemGroupEvents.modifyOutputEvent": "ItemGroupEvents.modifyEntriesEvent",
    }.items():
        text = text.replace(old, new)
    text = re.sub(r", Slot.Section.[A-Z_]+\)", ")", text)
    text = re.sub(r"\b(\w+)\.getCurrentSwing\(\) == null \|\| \1\.getCurrentSwing\(\).hand\(\)", r"\1.swingingArm", text)
    text = re.sub(r"(Blocks|Items)\.(BED|WOOL|STAINED_GLASS|CARPET|CONCRETE|BANNER)\.([a-z_]+)\(\)",
                  lambda m: f"{m[1]}.{m[3].upper()}_{m[2]}", text)
    text = re.sub(r"(chunkPosition\(\)|getChunkPos\(\)|piece3|middle|ts)\.([xz])\(\)", r"\1.\2", text)
    text = text.replace("getChunkNow(p.x(), p.z())", "getChunkNow(p.x, p.z)").replace("getChunkNow(ch.x(), ch.z())", "getChunkNow(ch.x, ch.z)")
    if ".getSounds(" in text or "SoundType sound" in text:
        text = re.sub(r"if \([\w.()]+\.(?:place|hit|step)Sound\(\).isPresent\(\)\) *", "", text)
        text = re.sub(r"\.getSounds\([\w.]+(?:\(\))?\)", ".getSoundType()", text)
        text = re.sub(r"\.(hit|place|step)Sound\(\)\.orElseThrow\(\).value\(\)", lambda m: ".get" + m[1].title() + "Sound()", text)
        text = text.replace(".hitSound().map(sound -> sound.value()).orElse(SoundEvents.ITEM_FRAME_ADD_ITEM)", ".getHitSound()")
    if name == "FabricPortSavedData.java":
        # 1.21 still uses the original unnamespaced file key (including Unicode).
        text = re.sub(r'new SavedDataType<>\(\w+\.fromNamespaceAndPath\("mcfriend", path\)', 'new SavedDataType<>(key', text)
        text = text.replace('type.id().withSuffix(".dat").resolveAgainst(folder.resolve("data"))',
                            'folder.resolve("data").resolve(key + ".dat")')
        text = re.sub(r'            String path = key.equals\(.*?;\n', '', text)
    if name == "CompanionBindings.java":
        text = text.replace("super(spawn);", """super(spawn);
        this.interpolation = new net.minecraft.world.entity.InterpolationHandler(this, this::onInterpolationStart);""")
        text = text.replace("@Override\n    public void onInterpolationStart", "private void onInterpolationStart")
        text = text.replace("handler.target().position()", "handler.position()").replace("super.onInterpolationStart(handler);", "")
        text = text.replace("onEquippedItemBroken(ItemStack item,", "onEquippedItemBroken(Item item,").replace("brokenSlot(item.getItem(),", "brokenSlot(item,")
    if name == "BoryaEntity.java":
        text = text.replace("java.util.Optional<Float> applyItemBlocking", "float applyItemBlocking")
        text = text.replace("result.isPresent() && amount > 0.0F", "result > 0.0F")
        text = text.replace("double z, DamageSource source, float amount, boolean blocked)", "double z)")
        text = text.replace("LivingEntity attacker, DamageSource source, float amount, boolean blocked)", "LivingEntity attacker)")
        text = text.replace(", source, amount, blocked)", ")")
        text = text.replace("boolean startSleeping(BlockPos pos)", "void startSleeping(BlockPos pos)").replace("return super.startSleeping(pos);", "super.startSleeping(pos);")
        text = text.replace("whomDat.getZ(), this.changeDueHit(), 1.0F)", "whomDat.getZ())").replace(".syncVelocity =", ".hurtMarked =")
        text = text.replace("held.has(net.minecraft.core.component.DataComponents.DYE) ? held.get(net.minecraft.core.component.DataComponents.DYE).getId()",
                            "held.getItem() instanceof net.minecraft.world.item.DyeItem dye ? dye.getDyeColor().getId()")
    if name == "Fight.java":
        text = text.replace("m.getZ(), who.damageSources().mobAttack(who), damage)", "m.getZ())")
    if name == "HostilesAroundBorya.java":
        text = text.replace("(type, level, place3, ch) ->", "(type, place3, ch) ->")
    if name == "CreateTerrain.java":
        text = text.replace("state.getValues().anyMatch", "state.getValues().entrySet().stream().anyMatch")
        text = text.replace("property.property()", "property.getKey()").replace("property.value()", "property.getValue()")
    if name in {"FriendEntity.java", "ChiselTest.java", "Departure.java", "FabricPortPlayer.java"}:
        text = re.sub(r"(\w+)\.sendSystemMessage\((.*)\);", r"\1.displayClientMessage(\2, false);", text)
    if name in {"GroveCheck.java", "MineCheck.java", "Check.java"}:
        text = text.replace("import net.minecraft.world.level.levelgen.feature.Feature;", "import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;")
        text = text.replace("<Feature>", "<ConfiguredFeature<?, ?>>").replace("((Feature)", "((ConfiguredFeature<?, ?>)")
        text = text.replace("Registries.FEATURE", "Registries.CONFIGURED_FEATURE")
        text = re.sub(r"(lookupOrThrow\(Registries.CONFIGURED_FEATURE\).getOrThrow\([\w.]+\))", r"\1.value()", text)
    if name == "FriendshipChests.java":
        text = text.replace("getMessages(false).get(i)", "getMessages(false)[i]")
    if name == "Structures.java":
        text = text.replace("world3.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED), ", "")
        text = text.replace("getStructureTemplateManager()", "getStructureManager()")
        text = text.replace("ChunkPos.containing(where),", "new ChunkPos(where), 0,")
        text = text.replace("getStructureWithPieceAt(where.getX(), where.getY(), where.getZ(),", "getStructureWithPieceAt(where,")
        text = text.replace("startsForStructure(cx + dx, cz + dz,", "startsForStructure(new ChunkPos(cx + dx, cz + dz),")
        text = text.replace("if (began == null)", "if (began == null || !began.isValid())").replace("if (began != null)", "if (began != null && began.isValid())")
    if name == "HomePlots.java":
        text = re.sub(r"\.suggests\(net.minecraft.commands.synchronization.SuggestionProviders.serverOnly.*?\}\)\)",
                      ".suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Structures.name(), b))", text)
        text = text.replace(".setLine(", ".setMessage(")
    if "Permission" in text or "permissions()" in text:
        text = re.sub(r"net.fabricmc.fabric.api.permission.v1.PermissionPredicates.custom\(ctx -> .*?&& (\w+)\(stack\); \}, false\)",
                      r"BoryaCommand::\1", text)
        text = text.replace("FOR_KIDS ? net.minecraft.server.permissions.PermissionProviderCheck.ALWAYS_PASS.cast() : ", "FOR_KIDS ? source -> true : ")
        if patch < 11:
            perm = "net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER"
            text = text.replace(f"Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require({perm}))", "source -> source.hasPermission(2)")
            text = text.replace(f".permissions().hasPermission({perm})", ".hasPermission(2)")
    if patch < 9:
        text = text.replace("net.minecraft.server.players.NameAndId", "com.mojang.authlib.GameProfile")
        text = text.replace("owners.iterator().next().id()", "owners.iterator().next().getId()").replace(".nameAndId()", ".getGameProfile()")
    return text


def _ui(name: str, text: str, patch: int) -> str:
    outline = "submitOutline" if patch in (9, 10) else "renderOutline"
    for old, new in {
        ".gui.screen()": ".screen",
        ".gui.setScreen(": ".setScreen(",
        ".gui.hud.isHidden()": ".options.hideGui",
        ".gui.hud": ".gui",
        ".getChat().addClientSystemMessage(": ".getChat().addMessage(",
        "net.minecraft.client.gui.Hud.class": "net.minecraft.client.gui.Gui.class",
        "Type.KEYBOARD": "Type.KEYSYM",
        ".gameRenderer.mainCamera()": ".gameRenderer.getMainCamera()",
        "g.outline(": f"g.{outline}(",
        "LightTexture.getLightCoords(WorldCopy.HE, where)": "LevelRenderer.getLightColor(WorldCopy.HE, where)",
        'method = "getLightCoords"': 'method = "getLightColor"',
        "SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds().purreowSound().orElseThrow().value()": "SoundEvents.CAT_PURREOW",
        "SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.CatSoundVariants.SoundSet.CLASSIC).adultSounds().purreowSound().orElseThrow().value()": "SoundEvents.CAT_PURREOW",
        "SoundEvents.CHICKEN_SOUNDS.get(net.minecraft.world.entity.animal.ChickenSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().orElseThrow().value()": "SoundEvents.CHICKEN_AMBIENT",
        ".getLightCoords(world, pos)": ".getLightColor(world, pos)",
        "net.minecraft.client.renderer.LightTexture.getLightColor": "net.minecraft.client.renderer.LevelRenderer.getLightColor",
        "InputConstants.isKeyDown(": "InputConstants.isKeyDown(net.minecraft.client.Minecraft.getInstance().getWindow(), ",
        "key.keycode()": "key.scancode()",
        "KeyEvent(code, scan, mods, false)": "KeyEvent(code, scan, mods)",
        "mouseEvent.buttonInfo().isLeftMouse()": "(mouseEvent.button() == 0)",
        "mouseEvent.buttonInfo().isRightMouse()": "(mouseEvent.button() == 1)",
        "GuiPipeline pipeline()": "com.mojang.blaze3d.pipeline.RenderPipeline pipeline()",
        ".addGuiElement(": ".submitGuiElement(",
        "TooltipRenderUtil.extractTooltipBackground(g, x, y, w, h, null)": "TooltipRenderUtil.renderTooltipBackground(g, x, y, w, h, null)",
        "g.entity(state,": "g.submitEntityRenderState(state,",
        "SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(z2),": "SimpleSoundInstance.forUI(z2,",
        "SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK)": "SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)",
        "SoundEvents.CHICKEN_SOUNDS.get(net.minecraft.world.entity.animal.chicken.ChickenSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().orElseThrow().value()": "SoundEvents.CHICKEN_AMBIENT",
        "import net.minecraft.client.gui.screens.social.EntityPortraitWidget;": "import net.minecraft.client.gui.screens.inventory.InventoryScreen;",
        "EntityPortraitWidget.extractEntityInInventoryFollowsMouse": "InventoryScreen.renderEntityInInventoryFollowsMouse",
        "scale, 0.0625F, entity);": "scale, 0.0625F, mouseX, mouseY, entity);",
        ".getBiome((x & 15)": ".getNoiseBiome((x & 15)",
        "camera.getViewRotationProjectionMatrix(new Matrix4f())": "minecraft.gameRenderer.getProjectionMatrix(minecraft.options.fov().get()).rotate(new org.joml.Quaternionf(camera.rotation()).conjugate())",
        "extractTree(context)": "extractTree(context, mouseX, mouseY, frameDelta)",
        "void extractTree(net.minecraft.client.gui.GuiGraphics context)": "void extractTree(net.minecraft.client.gui.GuiGraphics context, int mouseX, int mouseY, float frameDelta)",
    }.items():
        text = text.replace(old, new)
    text = re.sub(r"(\b(?:stack|pose|poseStack|matrices))\.rotate\((?=Axis\.|camera\.orientation|new Quaternionf)", r"\1.mulPose(", text)
    if "GuiGraphics" in text:
        text = re.sub(r"\b(gui|g|graphics|context|canvas)\.item\(", r"\1.renderItem(", text)
    text = text.replace(".itemDecorations(", ".renderItemDecorations(").replace("context.outline(", f"context.{outline}(")
    text = re.sub(r"    public net.minecraft.world.level.CardinalLighting cardinalLighting\(\).*?\n    }", "", text, flags=re.S)
    section = "net.minecraft.world.level.chunk.PalettedContainerFactory.create(place2)"
    text = text.replace(section, "net.minecraft.world.level.chunk.PalettedContainerFactory.create(Minecraft.getInstance().level.registryAccess())" if patch >= 9 else "place2")
    if name == "BoryaBagScreen.java":
        text = text.replace("super(menu, your, title, 176, 204);", "super(menu, your, title); imageWidth = 176; imageHeight = 204;")
        text = text.replace("public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float frameDelta) { super.renderBackground(context, mouseX, mouseY, frameDelta);",
                            "protected void renderBg(GuiGraphics context, float delta, int mouseX, int mouseY) {")
        text = text.replace("protected void extractLabels(GuiGraphics context)", "protected void renderLabels(GuiGraphics context, int mouseX, int mouseY)")
        text = text.replace("super.extractLabels(context)", "super.renderLabels(context, mouseX, mouseY)")
        tail = ", int left, int top" + (", int button" if patch < 9 else "")
        text = text.replace("hasClickedOutside(double mouseX, double mouseY) { int left = leftPos, top = topPos;",
                            "hasClickedOutside(double mouseX, double mouseY" + tail + ") {")
        text = text.replace("super.hasClickedOutside(mouseX, mouseY)", "super.hasClickedOutside(mouseX, mouseY" + tail.replace("int ", "") + ")")
        text = text.replace("super.render(context, mouseX, mouseY, frameDelta);", "super.render(context, mouseX, mouseY, frameDelta);\n        this.renderTooltip(context, mouseX, mouseY);")
    if patch < 9:
        if name == "WardrobePreview.java":
            text = text.replace("        state.lightCoords = 0xF000F0;", "")
        if name == "BoryaOptions.java":
            text = text.replace('new net.minecraft.network.chat.FontDescription.Resource(McFriend.id("wardrobe"))', 'McFriend.id("wardrobe")')
        text = text.replace("mouseEvent.button()", "button")
        text = text.replace("key.matches(new net.minecraft.client.input.KeyEvent(code, scan, mods))", "key.matches(code, scan)")
        text = text.replace("getWindow(), button.getValue()", "getWindow().getWindow(), button.getValue()")
        text = text.replace("getWindow(), toward.getValue()", "getWindow().getWindow(), toward.getValue()")
    return text


def _immediate(name: str, text: str) -> str:
    """1.21.6–8 render the same extracted models into a MultiBufferSource."""
    text = re.sub(r"import net.minecraft.client.renderer.(?:entity.ArmorModelSet|state.CameraRenderState|RenderTypes);\n", "", text)
    text = text.replace("import net.minecraft.client.renderer.SubmitNodeCollector;", "import net.minecraft.client.renderer.MultiBufferSource;")
    text = text.replace("SubmitNodeCollector output", "MultiBufferSource output")
    if name in {"BoryaRenderer.java", "Bubbles.java"}:
        text = text.replace("CameraRenderState camera", "int light")
    text = text.replace("output, camera);", "output, light);")
    text = text.replace("super.submit(state,", "super.render(state,")
    text = text.replace("public void submit(", "public void render(")
    text = text.replace("pose.mulPose(camera.orientation);", "pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());")
    text = text.replace("ArmorModelSet.bake(ModelLayers.PLAYER_SLIM_ARMOR, context.getModelSet(),\n                        HumanoidModel<PlayerRenderState>::new)",
                        "new HumanoidModel<PlayerRenderState>(context.bakeLayer(ModelLayers.PLAYER_SLIM_INNER_ARMOR)),\n                new HumanoidModel<PlayerRenderState>(context.bakeLayer(ModelLayers.PLAYER_SLIM_OUTER_ARMOR))")
    text = text.replace("output.submitModelPart(scarf, pose, RenderType.entityCutout(texture), light, OverlayTexture.NO_OVERLAY, null);",
                        "scarf.render(pose, output.getBuffer(RenderType.entityCutout(texture)), light, OverlayTexture.NO_OVERLAY);")
    if name == "FaceLayer.java":
        text = re.sub(r"output.submitCustomGeometry\(pose, (.*?), \(spot, (\w+)\) -> \{",
                      r"{ var spot = pose.last(); var \2 = output.getBuffer(\1);", text)
        text = text.replace("});\n        if (lasers)", "}\n        if (lasers)").replace("});\n        if (frame.vein", "}\n        if (frame.vein")
        text = re.sub(r"output.submitCustomGeometry\(pose, RenderType.entityCutout\(VEIN\),\s*\(spot, buffer\) -> vein\(spot, buffer, frame.vein\)\);",
                      "vein(pose.last(), output.getBuffer(RenderType.entityCutout(VEIN)), frame.vein);", text)
    if name == "Bubbles.java":
        text = re.sub(r"output.submitText\(pose, (.*?), line, true, DisplayMode.NORMAL,\s*BRIGHT, WHITE, BACKGROUND, EMPTY\);",
                      r"font.drawInBatch(line, \1, WHITE, true, pose.last().pose(), output, DisplayMode.NORMAL, BACKGROUND, BRIGHT);", text)
    text = text.replace("net.minecraft.client.input.KeyEvent keyEvent", "int keyCode, int scanCode, int modifiers")
    text = text.replace("int keyCode = keyEvent.key(), modifiers = keyEvent.modifiers();", "")
    text = text.replace("keyEvent.hasShiftDown()", "hasShiftDown()")
    text = text.replace("matches(keyEvent)", "matches(keyCode, scanCode)")
    text = text.replace("Pressed(keyEvent)", "Pressed(keyCode, scanCode, modifiers)").replace("Released(keyEvent)", "Released(keyCode, scanCode, modifiers)")
    text = text.replace("game.hasControlDown()", "net.minecraft.client.gui.screens.Screen.hasControlDown()")
    text = text.replace("game.hasShiftDown()", "net.minecraft.client.gui.screens.Screen.hasShiftDown()")
    if name == "FabricPortGui.java":
        text = re.sub(r"public static final KeyMapping.Category KEYS = .*?;", 'public static final String KEYS = "category.mcfriend";', text, flags=re.S)
    return text


def _before_attributes(name: str, text: str, patch: int) -> str:
    """Pre-1.21.11 registry names, game rules, dimension and time APIs."""
    text = text.replace("targetRef == null ? null : targetRef.getUUID()", "targetRef")
    text = text.replace(".identifier()", ".location()").replace("ResourceKey::identifier", "ResourceKey::location")
    text = text.replace(".getGameRules().get(GameRules.SPAWN_MOBS)", ".getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)")
    text = text.replace(".getGameRules().get(GameRules.MOB_GRIEFING)", ".getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)")
    text = text.replace(".environmentAttributes().getDimensionValue(net.minecraft.world.attribute.EnvironmentAttributes.WATER_EVAPORATES)", ".dimensionType().ultraWarm()")
    text = text.replace(".environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.BED_RULE, world.who.blockPosition()).canSleep(world.level)",
                        ".dimensionType().bedWorks()")
    text = text.replace(".environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.MOON_PHASE, who2.blockPosition()) == net.minecraft.world.level.MoonPhase.FULL_MOON", ".getMoonPhase() == 0")
    text = text.replace(".environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.MOON_PHASE, who.blockPosition()) != net.minecraft.world.level.MoonPhase.NEW_MOON", ".getMoonPhase() != 4")
    text = re.sub(r"Math.toRadians\((who2?\.level\(\))\.environmentAttributes\(\).getValue\(net.minecraft.world.attribute.EnvironmentAttributes.SUN_ANGLE, who2?\.blockPosition\(\)\)\)", r"\1.getSunAngle(1.0F)", text)
    text = text.replace("net.minecraft.world.entity.EntityReference.of(wasThereOnPrep.getUUID())", "wasThereOnPrep.getUUID()")
    text = text.replace("this.needsSync = true", "this.hasImpulse = true")
    if name == "Boom.java":
        text = text.replace("who.needsSync = true", "who.hasImpulse = true")
    if name == "CombatIntegrations.java":
        text = text.replace("who.needsSync = true", "who.hurtMarked = true")
    if patch < 9:
        text = text.replace("net.minecraft.world.level.storage.LevelData.RespawnData.of(Level.OVERWORLD, new BlockPos(4366, y, -2888), 90.0F, 0.0F)", "Level.OVERWORLD, new BlockPos(4366, y, -2888), 90.0F")
        if name == "BoryaTab.java":
            text = text.replace("server.services().nameToIdCache()", "server.getProfileCache()")
            text = text.replace("ownerProfile.name()", "ownerProfile.getName()")
            text = re.sub(r"new GameProfile\(id, PROFILE_NAME,\s*new com.mojang.authlib.properties.PropertyMap.*?;",
                          'new GameProfile(id, PROFILE_NAME);\n        profile.getProperties().put(ICON_MARK, new Property(ICON_MARK, "1"));', text)
        text = text.replace("world3.isSpawningMonsters()", "world3.getServer().isSpawningMonsters()")
        text = text.replace(".getChunkSource().sendToTrackingPlayers(", ".getChunkSource().broadcast(")
        text = text.replace("info.getProfile().properties()", "info.getProfile().getProperties()")
        text = text.replace("addFormatter((text, offset)", "setFormatter((text, offset)")
        if name == "TabTexture.java":
            text = re.sub(r"PlayerSkin skin = new PlayerSkin\(.*?;", "PlayerSkin skin = new PlayerSkin(TEXTURE, null, null, null, PlayerSkin.Model.WIDE, true);", text)
        if name == "WheelGeometry.java":
            text = text.replace("void buildVertices(VertexConsumer output)", "void buildVertices(VertexConsumer output, float depth)")
            text = text.replace("xy[2 * i + 1], 0)", "xy[2 * i + 1], depth)")
        text = text.replace(".getGameProfile().name()", ".getGameProfile().getName()")
        text = text.replace(".respawnData().", ".").replace(".getRespawnData().pos()", ".getSharedSpawnPos()")
        text = text.replace("net.minecraft.world.entity.EntityReference.of(owner)", "new net.minecraft.world.entity.EntityReference<>(owner)")
        text = text.replace("(t.getTier() == ToolMaterial.STONE || t.getTier() == ToolMaterial.COPPER)", "t.getTier() == ToolMaterial.STONE")
        text = text.replace("!material.equals(ArmorMaterials.COPPER) && ", "")
        text = text.replace('material.equals(ArmorMaterials.COPPER) ? "медная" : ', "")
        text = text.replace('t.getTier() == ToolMaterial.COPPER ? "медный" : ', "")
        text = text.replace('t.getTier() == ToolMaterial.COPPER ? (he ? "медный" : "медная") : ', "")
    return text
