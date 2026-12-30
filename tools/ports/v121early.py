"""Mojang API boundary for Minecraft 1.21.2 through 1.21.5."""
import re

_STATE = "net.minecraft.client.renderer.entity.state.PlayerRenderState"
_FRAME = "CompanionRenderer.Frame"


def _renderer(name, source, patch):
    s = source.replace("PlayerModel<WalkerEntity>", "PlayerModel")
    s = re.sub(r"HumanoidMobRenderer<(\w+), PlayerModel(?:<\w+>)?>", r"CompanionRenderer<\1>", s)
    if name in {"FriendRenderer", "PeeperRenderer", "WalkerRenderer", "BoryaRenderer"}:
        s = re.sub(r"getTextureLocation\(\w+ \w+\) \{", "getTextureLocation("+_STATE+" state) {", s)
    if name == "WalkerRotations":
        s = s.replace("WalkerEntity walker, PoseStack stack, float bob, float bodyRot, float partial, float scale",
                      _STATE+" state, PoseStack stack, float bodyRot, float scale")
        s = s.replace("walker, stack, bob, bodyRot, partial, scale", "state, stack, bodyRot, scale")
        s = s.replace("adjust(walker, stack, partial)", "adjust((WalkerEntity)((Frame)state).entity(), stack, ((Frame)state).partial)")
    elif name == "BoryaRenderer":
        s = s.replace("if (who instanceof net.donila.friend.entity.ImpostorActor)", "if (((Frame)state).entity() instanceof net.donila.friend.entity.ImpostorActor)")
        s = s.replace("context.getModelManager()", "context.getEquipmentRenderer()")
        s = s.replace("if (who instanceof BoryaEntity borya && borya.baseSkin()", "if (((Frame)state).entity() instanceof BoryaEntity borya && borya.baseSkin()")
        s = s.replace("getRenderOffset(WalkerEntity who, float share2Frame)", "getRenderOffset("+_STATE+" state)")
        s = s.replace("who.isCrouching() ?", "state.isCrouching ?").replace("super.getRenderOffset(who, share2Frame)", "super.getRenderOffset(state)")
        s = re.sub(r"public void render\(WalkerEntity who, float turns, float share2Frame, .*?\n.*?crouching = who.isCrouching\(\);",
                   "public void extractRenderState(WalkerEntity who, "+_STATE+" state, float share2Frame) {", s)
        s = s.replace("super.render(who, turns, share2Frame, pose, buffers, lightN);", "super.extractRenderState(who, state, share2Frame);")
        s = s.replace("        if (BubbleHud.aboveHead()) {", """    }

    @Override protected int getModelTint(STATE state) {
        int base = super.getModelTint(state);
        if (((Frame)state).entity() instanceof BoryaEntity borya) {
            var dye = WalkerAppearance.dye(borya.coat());
            if (dye != null) return net.donila.friend.entity.CompanionLooks.tintArgb(base, dye.getTextureDiffuseColor());
        } else if (((Frame)state).entity() instanceof net.donila.friend.entity.ImpostorActor) {
            var dye = WalkerAppearance.dye(net.donila.friend.module.impostor.ImpostorModule.coat());
            if (dye != null) return net.donila.friend.entity.CompanionLooks.tintArgb(base, dye.getTextureDiffuseColor());
        }
        return base;
    }

    @Override public void render(STATE state, PoseStack pose, MultiBufferSource buffers, int lightN) {
        super.render(state, pose, buffers, lightN);
        WalkerEntity who = (WalkerEntity)((Frame)state).entity();
        if (BubbleHud.aboveHead()) {""".replace("STATE", _STATE))
    elif name == "CoatModel":
        s = s[:s.index('    @Override\n    public void renderToBuffer')] + "}\n"
    elif name == "BoryaModel":
        s = s.replace("public void prepareMobModel(WalkerEntity who, float step2, float span, float share2) {", """public void setupAnim(STATE state) {
        WalkerEntity who = (WalkerEntity)((CompanionRenderer.Frame)state).entity();
        float share2 = ((CompanionRenderer.Frame)state).partial;
        float time = state.ageInTicks, step2 = state.walkAnimationPos, span = state.walkAnimationSpeed;""".replace("STATE", _STATE))
        if patch < 4:
            s = re.sub(r"        this.rightArmPose = .*?;\n        this.leftArmPose = .*?;", "", s)
            s = s.replace("    public void setupAnim(", """    @Override protected ArmPose getArmPose(STATE state, net.minecraft.world.entity.HumanoidArm arm) {
        var who = ((CompanionRenderer.Frame)state).entity();
        if (!who.isUsingItem()) return ArmPose.EMPTY;
        if (arm == net.minecraft.world.entity.HumanoidArm.RIGHT) return who.getUseItem().is(Items.BOW) ? ArmPose.BOW_AND_ARROW : ArmPose.EMPTY;
        return who.getUsedItemHand() == InteractionHand.OFF_HAND && who.getUseItem().is(Items.SHIELD) ? ArmPose.BLOCK : ArmPose.EMPTY;
    }

    public void setupAnim(""".replace("STATE", _STATE), 1)
        else:
            s = s.replace("this.rightArmPose", "state.rightArmPose").replace("this.leftArmPose", "state.leftArmPose")
        s = s.replace("super.prepareMobModel(who, step2, span, share2);", "super.setupAnim(state);")
        s = re.sub(r"    }\s+public void setupAnim\(WalkerEntity who, .*?\n        super.setupAnim\(.*?;", "", s)
    elif name in {"FaceLayer", "ScarfLayer"}:
        s = s.replace("<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M>",
                      " extends RenderLayer<"+_STATE+", net.minecraft.client.model.PlayerModel>")
        s = s.replace("RenderLayerParent<T, M>", "RenderLayerParent<"+_STATE+", net.minecraft.client.model.PlayerModel>")
        s = re.sub(r"T who,\s*float (?:swing|limbSwing),[^)]*\) \{", _STATE+""" state, float netHeadYaw, float headPitch) {
        LivingEntity who = ((CompanionRenderer.Frame)state).entity();
        float partialTick = ((CompanionRenderer.Frame)state).partial;""", s)
        s = s.replace("whereTo(T who", "whereTo(LivingEntity who")
    return s


def adapt(path: str, text: str, version: str) -> str | None:
    name = path.rsplit("/", 1)[-1][:-5]
    patch = int(version.rsplit(".", 1)[-1])
    s = _renderer(name, text, patch) if "/client/" in path else text
    for old,new in (("RelativeMovement","Relative"), ("DimensionTransition","TeleportTransition"),
                    ("MobSpawnType","EntitySpawnReason"), ("ShaderInstance","CompiledShaderProgram")):
        s = s.replace(old,new)
    if name == "ModelHeads" or (name == "FabricPortTickets" and patch < 5): return None
    if name in ("ModItems", "Peepers", "ModEntities"):
        key = "net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries."
        s = re.sub(r'\.build\(("(?:friend|borya|walker|impostor|lupoglazych)")\)', ".build("+key+r"ENTITY_TYPE, McFriend.id(\1)))", s)
        s = re.sub(r'(McFriend\.id\(("\w+")\), new [\w.]+\(new Properties\(\))\.stacksTo', r"\1.setId("+key+r"ITEM, McFriend.id(\2))).stacksTo", s)
    if name in {"NeoEvents", "ForgeEvents"}:
        s = s.replace("result.getResult() != InteractionResult.PASS", "result != InteractionResult.PASS")
    if name == "NeoRegistry":
        # Match NeoForge GameData's registration phase and preserve existing tags.
        s = s.replace("mapped.unfreeze();", "mapped.unfreeze(false);")
    if name == "ForgeClient":
        # Forge fixed the recursive overload in 53. Use the same ClientApi path as NeoForge.
        s = re.sub(r"    @Override\s+public void renderParticles\(.*?\n    }\n", "", s, flags=re.S)
    if "/client/" in path or name in {"Client","FabricClient","NeoClient","ForgeClient","RecoveryHud","PointerHud"}:
        s = _gui(s, name, patch)
    if patch >= 5:
        s = _entities5(_spring(s, name), name)
    s = _gameplay(_world(s, name, patch), name, patch)
    if patch >= 4:
        s = _winter(s, name, patch)
    if patch >= 5:
        s = _extra5(s, name)
        if "/client/" in path or "RenderSystem" in s:
            s = _gpu5(s, name)
    return _items(s, name, patch)

BASE_26 = ("platform/FabricPortGear.java", "task/PlanningRecipes.java", "task/FabricPortRecipes.java", "platform/FabricPortFood.java", "platform/FabricPortTickets.java")
_SERVER = "net.minecraft.server.level.ServerLevel"


def _world(s, name, patch):
    s = s.replace("getMinBuildHeight()", "getMinY()").replace("getMinSection()", "getMinSectionY()")
    if ".getMaxBuildHeight(" in s:
        s = re.sub(r"(\b[\w.]+)\.getMaxBuildHeight\(\)", r"(\1.getMaxY() + 1)", s)
    s = s.replace(".getMaxSection()", ".getMaxSectionY() + 1")
    s = s.replace("Direction.getNearest(", "Direction.getApproximateNearest(")
    s = re.sub(r"Direction\.fromDelta\((.*)\);", r"Direction.getNearest(\1, null);", s)
    s = s.replace(".registryOrThrow(", ".lookupOrThrow(").replace(".getHolderOrThrow(", ".getOrThrow(")
    s = s.replace(".getHolder(CHANGE_DUE_KIND)", ".get(CHANGE_DUE_KIND)").replace(".getHolder(TreeFeatures.", ".get(TreeFeatures.")
    s = s.replace("registryRef.get(name)", "registryRef.getValue(name)").replace("BuiltInRegistries.BLOCK.asLookup()", "BuiltInRegistries.BLOCK")
    s = re.sub(r"(BuiltInRegistries\.\w+)\.get\(", r"\1.getValue(", s)
    s = s.replace("EntityType.BOAT.", "EntityType.OAK_BOAT.")
    s = re.sub(r"\.create\(((?:[a-z]+\.)?world3|this.minecraft.level)\)", r".create(\1, net.minecraft.world.entity.EntitySpawnReason.COMMAND)", s)
    s = s.replace("canChangeDimensions(", "canTeleport(").replace("changeDimension(", "teleport(")
    s = s.replace("Set<Relative> flags, float yaw, float pitch)", "Set<Relative> flags, float yaw, float pitch, boolean resetCamera)")
    s = s.replace("destZ, flags, yaw, pitch)", "destZ, flags, yaw, pitch, resetCamera)")
    s = re.sub(r"\.teleportTo\(((?:[\w.]*world3?|edge|\(ServerLevel\)b.level\(\)), (?!destX).+), ([^,\n]+), ([^,\n]+)\);",
               r".teleportTo(\1, java.util.Set.of(), \2, \3, false);", s)
    if ".spawnAtLocation(" in s:
        s = re.sub(r"(who|this|borya)\.spawnAtLocation\((.*)\);", r"if (\1.level() instanceof "+_SERVER+r" dropLevel) \1.spawnAtLocation(dropLevel, \2);", s)
    for action, typ in (("hurt","boolean"), ("hurtCompanion","boolean"), ("actuallyHurt","void"), ("isInvulnerableTo","boolean")):
        new = "hurtServer" if action=="hurt" else action
        s = s.replace(typ+" "+action+"(DamageSource ", typ+" "+new+"("+_SERVER+" serverLevel, DamageSource ")
        s = s.replace("super."+action+"(", "super."+new+"(serverLevel, ")
    s = s.replace("return hurtCompanion(source", "return hurtCompanion(serverLevel, source")
    s = s.replace("enemy.hurt(actor.damageSources()", "enemy.hurtServer(level(), actor.damageSources()")
    s = s.replace("whomDat.hurt(", "whomDat.hurtOrSimulate(")
    s = s.replace("void customServerAiStep()", "void customServerAiStep("+_SERVER+" serverLevel)").replace("super.customServerAiStep()", "super.customServerAiStep(serverLevel)")
    s = s.replace("new Vector3f(0.95F, 0.1F, 0.15F), 1.35F", "0xF21926, 1.35F").replace("new Vector3f(0.6F, 0.3F, 1.0F), 2.0F", "0x994CFF, 2.0F")
    s = s.replace("ChunkSerializer.write(world3, piece3)", "SerializableChunkData.copyOf(world3, piece3).write()").replace("chunk.storage.ChunkSerializer;", "chunk.storage.SerializableChunkData;")
    s = s.replace(".getDataStorage().save();", ".getDataStorage().saveAndJoin();")
    s = s.replace("who.level().getGameRules()", "(("+_SERVER+")who.level()).getGameRules()").replace("mob.level().getNearest", "(("+_SERVER+")mob.level()).getNearest")
    s = s.replace(".coldEnoughToSnow(where)", ".coldEnoughToSnow(where, who2.level().getSeaLevel())")
    s = s.replace(".getPrecipitationAt(where)", ".getPrecipitationAt(where, world3.getSeaLevel())").replace(".getPrecipitationAt(pos)", ".getPrecipitationAt(pos, world.getSeaLevel())")
    s = s.replace(".isSolidRender(world3, where)", ".isSolidRender()")
    s = s.replace("GameType.SURVIVAL, name, null)", "GameType.SURVIVAL, name, "+("true, " if patch >= 4 else "")+"0, null)")
    if name in {"FriendEntity","ChiselTest","Departure"}:
        s = re.sub(r"(player|listener)\.sendSystemMessage\((.*)\);", r"\1.displayClientMessage(\2, false);", s)
    return s


def _items(s, name, patch):
    if name == "FabricPortGear":
        s = s.replace(" ToolMaterial.COPPER,", "").replace(" ArmorMaterials.COPPER,", "")
        if patch < 4:
            s = s.replace("wearable.assetId()", "wearable.model()").replace("material.assetId()", "material.modelId()")
        return s
    if name == "FabricPortRecipes":
        return s.replace("getBurnDuration(level, stack)", "level.fuelValues().burnDuration(stack)").replace("output.stack().create()", "output.stack().copy()")
    if name == "FabricPortFood":
        return s.replace("convertInto().create()", "convertInto().copy()")
    if name == "PlanningRecipes":
        if patch < 4:
            s = s.replace("ingredient.items().map", "ingredient.items().stream().map")
        return s.replace("remainder == null ? null : remainder.create()", "remainder.isEmpty() ? null : remainder.copy()")
    if name == "RecipeInputs":
        s = s.replace("recipe.id().toString()", "recipe.id().location().toString()")
        s = s.replace("recipe.getRemainingItems(input)", "List.of(input.getItem(0).getItem().getCraftingRemainder())")
    if name in {"CraftingOrder", "CraftingOrderScreen"}:
        s = s.replace("getDescription()", "getName()")
    s = s.replace(".getRecipeManager()", ".recipeAccess()")
    s = s.replace("AbstractFurnaceBlockEntity.getFuel().getOrDefault(this.wasFuel2, 0)", "world3.fuelValues().burnDuration(new ItemStack(this.wasFuel2))")
    s = s.replace("AbstractFurnaceBlockEntity.getFuel().getOrDefault(s.getItem(), 0)", "world3.fuelValues().burnDuration(s)")
    s = s.replace("import net.minecraft.world.item.Equipable;", "").replace("Equipable in = Equipable.get(stack)", "var in = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE)").replace("in.getEquipmentSlot()", "in.slot()")
    s = s.replace("net.minecraft.world.item.ArmorMaterials", "net.minecraft.world.item.equipment.ArmorMaterials")
    s = s.replace("ArmorMaterials.CHAIN)", "ArmorMaterials.CHAINMAIL)").replace("ArmorMaterials.TURTLE)", "ArmorMaterials.TURTLE_SCUTE)")
    s = re.sub(r"\bTiers\b", "ToolMaterial", s).replace(".getTier().getAttackDamageBonus()", ".getTier().attackDamageBonus()")
    gear = "net.donila.friend.platform.FabricPortGear"
    s = re.sub(r"net\.minecraft\.world\.item\.(TieredItem|ArmorItem)\b", gear+r".\1", s)
    if "TieredItem" in s or "ArmorItem" in s:
        s = re.sub(r"(\w+)\.getItem\(\) instanceof (TieredItem|ArmorItem)\b", gear+r".classify(\1) instanceof \2", s)
    s = s.replace("InteractionResultHolder<ItemStack>", "InteractionResult").replace("net.minecraft.world.InteractionResultHolder;", "net.minecraft.world.InteractionResult;")
    for result in ("pass", "fail", "success", "consume"):
        s = s.replace("InteractionResultHolder."+result+"(held)", "InteractionResult."+result.upper()+(".heldItemTransformedTo(held)" if result in ("success","consume") else ""))
    s = s.replace("InteractionResultHolder.pass(player.getItemInHand(hand))", "InteractionResult.PASS")
    s = s.replace("InteractionResultHolder.sidedSuccess(user.getItemInHand(hand), world.isClientSide)", "(world.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME).heldItemTransformedTo(user.getItemInHand(hand))")
    return re.sub(r"InteractionResult\.sidedSuccess\((this.level\(\).isClientSide(?:\(\))?)\)", r"(\1 ? InteractionResult.SUCCESS : InteractionResult.CONSUME)", s)

_TEXTURE = "net.minecraft.client.renderer.RenderType::guiTextured"
_CORE = "net.minecraft.client.renderer.CoreShaders."
_FOG = "net.minecraft.client.renderer.FogParameters"


def _gui(s, name, patch):
    if name == "Heads":
        s = re.sub(r"import .*\.(ModelHeads|AgeableListModel|HierarchicalModel);\n", "", s)
        s = s.replace("LivingEntityRenderer<?, ?>", "LivingEntityRenderer<?, ?, ?>")
        s = re.sub(r"setDown2\(model, .*?;", "model.setupAnim((net.minecraft.client.renderer.entity.state.LivingEntityRenderState)((LivingEntityRenderer)aliveDraws).createRenderState(alive, share2));", s)
        s = re.sub(r"else if \(model instanceof HierarchicalModel.*?\n            }\n\n            return best2", "else {\n                goAround(model.root(), stack, best2, true);\n            }\n\n            return best2", s, flags=re.S)
        s = re.sub(r"    private static void setDown2\(.*?\n    }\n", "", s, flags=re.S)
    if name in {"FabricClient","Client","ForgeClient","NeoClient"}:
        # ShaderManager compiles programs lazily and invalidates them on reload.
        s = re.sub(r"import .*\.(CoreShaderRegistrationCallback|RegisterShadersEvent|CompiledShaderProgram);\n", "", s)
        s = re.sub(r"    (?:@Override\s+)?public void coreShader\(.*?\n    }\n", "", s, flags=re.S)
        s = re.sub(r"    private record ShaderRegistration\(.*?\n    }\n", "", s, flags=re.S)
        s = re.sub(r"(?m)^.*(?:SHADERS|void coreShader\().*\n", "", s)
    if name == "BoryaWindowClient":
        s = re.sub(r"        Platform.get\(\).client\(\).coreShader\(.*?\n        \);", "", s, flags=re.S)
    if name == "BoryaCamera":
        s = s.replace("static CompiledShaderProgram shader;", """private static final net.minecraft.client.renderer.ShaderProgram PROGRAM =
            new net.minecraft.client.renderer.ShaderProgram(net.donila.friend.McFriend.id("core/okno_mir"),
                    com.mojang.blaze3d.vertex.DefaultVertexFormat.BLOCK, net.minecraft.client.renderer.ShaderDefines.EMPTY);
    private static CompiledShaderProgram shader() {
        return Minecraft.getInstance().getShaderManager().getProgram(PROGRAM);
    }""").replace("shader != null", "shader() != null").replace(" = shader;", " = shader();")
        s = s.replace("sh.CHUNK_OFFSET", 'sh.getUniform("ChunkOffset")').replace("sh.setSampler(", "sh.bindSampler(")
        s = s.replace("VertexBuffer.Usage.STATIC", "com.mojang.blaze3d.buffers.BufferUsage.STATIC_WRITE")
        s = re.sub(r"float fogStart = .*?FogShape fogShape = [^;]+;", "var oldFog = RenderSystem.getShaderFog();", s, flags=re.S)
        s = re.sub(r"RenderSystem.setShaderFogStart\(climate.*?setShaderFogShape\(FogShape.SPHERE\);", "RenderSystem.setShaderFog(new "+_FOG+"(climate.particleStart(), climate.particleEnd(), FogShape.SPHERE, background[0], background[1], background[2], 1.0F));", s, flags=re.S)
        s = re.sub(r"RenderSystem.setShaderFogStart\(fogStart\).*?setShaderFogShape\(fogShape\);", "RenderSystem.setShaderFog(oldFog);", s, flags=re.S)
        s = re.sub(r"float previousStart = .*?setShaderFogColor\(previousColor.*?;", """var oldFog = RenderSystem.getShaderFog();
            RenderSystem.setShaderFog(new """+_FOG+"""(-1.0F, 0.0F, oldFog.shape(), background[0], background[1], background[2], share2));
            try {
                what.run();
                buffer.endBatch();
            } finally {
                RenderSystem.setShaderFog(oldFog);
            }""", s, flags=re.S)
        s = re.sub(r"RenderSystem.runAsFancy\(\s*\(\) -> (drawsEntity.render\(.*?)\s*\);", r"\1;", s, flags=re.S)
        s = re.sub(r"Mth\.(?:rotL|l)erp\(share2, \w+.yRotO, \w+.getYRot\(\)\),\s*", "", s)
        s = s.replace(".isSolidRender(world3, feetWho)", ".isSolidRender()").replace("getPrecipitationAt(p)", "getPrecipitationAt(p, game.level.getSeaLevel())")
    if name == "BoryaWindowScreen":
        s = re.sub(r"g.blit\(\s*(x \+ \d),\s*(y \+ \d),\s*0,\s*(\d+),\s*(\d+),\s*(\(TextureAtlasSprite\).*?)\s*\);", r"g.blitSprite(\5, \1, \2, \3, \4);", s)
    if name == "BoryaBagScreen":
        s = re.sub(r"context.blit\((CHEST.*)\);", r"context.blit(\1, 256, 256);", s)
    s = s.replace("tex, u, v, size, size, 0.0F, 0.0F,", "tex, u, v, 0.0F, 0.0F, size, size,")
    s = s.replace("BAR, x + 5, y, 172, 5, 5.0F, 0.0F,", "BAR, x + 5, y, 5.0F, 0.0F, 172, 5,")
    if name == "PointerHud":
        s = re.sub(r" *graphics.setColor\(.*?;\n", "", s).replace("9, 9, 9, 9);", "9, 9, 9, 9, 0xff000000 | marker);")
        s = s.replace("fov().get().doubleValue()", "fov().get().floatValue()")
    if name == "WheelScreen":
        s = re.sub(r" *g.setColor\(.*?;\n", "", s)
        s = s.replace("VertexConsumer brush = g.bufferSource().getBuffer", "g.drawSpecial(buffers -> {\n        VertexConsumer brush = buffers.getBuffer")
        s = s.replace("x, y, color));\n        g.flush();", "x, y, color));\n        });")
    if name == "WheelDrawing":
        s = s.replace("g.blitSprite(sprite, x, y, w, h);", "g.blitSprite(sprite, x, y, w, h, WheelLines.argbColor(o, 0xffffff));")
    s = re.sub(r"\b(g|context|graphics)\.(blit|blitSprite)\(", r"\1.\2("+_TEXTURE+", ", s)
    s = s.replace("g.drawManaged(() ->", "g.drawSpecial(batch ->").replace("renderTooltipBackground(g, x, y, w, h, 0)", "renderTooltipBackground(g, x, y, w, h, 0, null)")
    s = s.replace("processBlurEffect(partialTick)", "processBlurEffect()").replace(".getTimer()", ".getDeltaTracker()")
    s = s.replace("SoundEvents.GENERIC_EAT;", "SoundEvents.GENERIC_EAT.value();").replace("z2.getLocation()", "z2.location()")
    s = s.replace("int c = im.getPixelRGBA(x, y);", "int c = net.minecraft.util.ARGB.toABGR(im.getPixel(x, y));")
    s = s.replace("im::setPixelRGBA", "(x, y, pixel) -> im.setPixel(x, y, net.minecraft.util.ARGB.fromABGR(pixel))")
    s = s.replace(", Minecraft.ON_OSX)", ")").replace(".clear(Minecraft.ON_OSX)", ".clear()")
    s = s.replace("RenderSystem.applyModelViewMatrix();", "")
    s = re.sub(r"VertexSorting (\w+) = RenderSystem.getVertexSorting\(\);", r"var \1 = RenderSystem.getProjectionType();", s)
    s = s.replace("VertexSorting.DISTANCE_TO_ORIGIN", "com.mojang.blaze3d.ProjectionType.PERSPECTIVE").replace("VertexSorting.ORTHOGRAPHIC_Z", "com.mojang.blaze3d.ProjectionType.ORTHOGRAPHIC")
    for getter, program in (("PositionTex","POSITION_TEX"),("PositionTexColor","POSITION_TEX_COLOR"),("RendertypeLines","RENDERTYPE_LINES"),("Particle","PARTICLE")):
        s = s.replace("GameRenderer::get"+getter+"Shader", _CORE+program)
    return s


def _gameplay(s, name, patch):
    if name == "WeatherPanel":
        s = s.replace("net.minecraft.world.entity.EntitySpawnReason.COMMAND", "EntitySpawnReason.COMMAND")
        if "import net.minecraft.world.entity.EntitySpawnReason;" not in s:
            s = s.replace("import net.minecraft.world.entity.EntityType;", "import net.minecraft.world.entity.EntityType;\nimport net.minecraft.world.entity.EntitySpawnReason;")
    if name == "BiomeForced":
        s = s.replace("mcfriend$whichPrecipitation(BlockPos pos,", "mcfriend$whichPrecipitation(BlockPos pos, int seaLevel,")
    if name == "BoatModule":
        # Chest boats and rafts are no longer subclasses/variants of Boat.
        s = s.replace("|| boat instanceof ChestBoat || boat.getVariant() == Boat.Type.BAMBOO", "")
    if name == "RepairExplosion":
        s = s.replace("level.Explosion;", "level.ServerExplosion;").replace("Mixin(Explosion.class)", "Mixin(ServerExplosion.class)")
        s = s.replace("private Level level;", "private ServerLevel level;").replace("finalizeExplosion", "interactWithBlocks")
        s = s.replace("boolean particles, CallbackInfo info", "java.util.List<BlockPos> affected, CallbackInfo info")
        s = s.replace("if (!(level instanceof ServerLevel)) return;", "").replace("((Explosion) (Object) this).getToBlow()", "affected")
    if name == "FireworkGameEvent":
        # Projectile's constructor is package-private. Entity implements gameEvent.
        s = s.replace("extends Projectile {", "extends Entity {")
    if name in {"SplashPotionReaction", "CloudPotionReaction"}:
        s = s.replace('method = "tick"', 'method = "serverTick"')
        s = s.replace("applyInstantenousEffect(Lnet/", "applyInstantenousEffect(Lnet/minecraft/server/level/ServerLevel;Lnet/")
        s = s.replace("instant(MobEffect effect, Entity source", "instant(MobEffect effect, "+_SERVER+" level, Entity source")
        s = s.replace("effect.applyInstantenousEffect(source,", "effect.applyInstantenousEffect(level, source,")
        if patch >= 5:
            s = s.replace("ThrownPotion", "ThrownSplashPotion").replace('method = "applySplash"', 'method = "onHitAsPotion"')
    if name == "MealProperties":
        s = s.replace("Math.round(food.eatSeconds() * 20.0F)", "java.util.Optional.ofNullable(stack.get(DataComponents.CONSUMABLE)).map(net.minecraft.world.item.component.Consumable::consumeTicks).orElse(1)")
    if name == "Meal":
        s = s.replace("var properties = portion.get(DataComponents.FOOD);", "")
        s = s.replace("properties == null ? ItemStack.EMPTY : properties.usingConvertsTo().orElse(ItemStack.EMPTY)", "net.donila.friend.platform.FabricPortFood.remainder(portion)")
        s = s.replace("who.eat(world3, s, (FoodProperties)s.get(DataComponents.FOOD));", "s.finishUsingItem(world3, who);")
    if name == "FoodEffects":
        s = s.replace("food.effects()", "net.donila.friend.platform.FabricPortFood.effects(s)").replace(".effect().getEffect()", ".getEffect()")
    s = s.replace("AbstractFurnaceBlockEntity.isFuel(s)", "who.level().fuelValues().isFuel(s)")
    s = s.replace("new GameRules()", "new GameRules(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS)")
    s = s.replace("Function<RegistryAccess, WorldDimensions>", "Function<net.minecraft.core.HolderLookup.Provider, WorldDimensions>")
    s = s.replace("Sheets.translucentCullBlockSheet()", "Sheets.translucentItemSheet()")
    s = s.replace("getDirection().getNormal()", "getDirection().getUnitVec3i()")
    s = s.replace("getTag(StructureTags.VILLAGE)", "get(StructureTags.VILLAGE)")
    s = re.sub(r"(lookupOrThrow\(Registries.CONFIGURED_FEATURE\)\.getOrThrow\([^)]+\))", r"\1.value()", s)
    s = s.replace("-3100.5, 90.0F, 0.0F))", "-3100.5, java.util.Set.of(), 90.0F, 0.0F, false))")
    s = s.replace("sheep.shear(SoundSource.NEUTRAL)", "sheep.shear(world3, SoundSource.NEUTRAL, HouseholdChests.firstInSack(who, THIS_SHEARS))")
    s = s.replace("SoundEvents.GENERIC_EAT, SoundSource", "SoundEvents.GENERIC_EAT.value(), SoundSource")
    s = s.replace("m.doHurtTarget(who)", "m.level() instanceof "+_SERVER+" level && m.doHurtTarget(level, who)")
    s = s.replace(".hurt(who.damageSources().mobAttack(who),", ".hurtOrSimulate(who.damageSources().mobAttack(who),")
    s = s.replace("neutral.isAngryAtAllPlayers(mob.level())", "mob.level() instanceof "+_SERVER+" level && neutral.isAngryAtAllPlayers(level)")
    return s


def _spring(s, name):
    s = s.replace("entity.animal.Sheep", "entity.animal.sheep.Sheep")
    s = s.replace(".getCompound(", ".getCompoundOrEmpty(")
    s = re.sub(r'\b(list|said|mark2|timeN|list2)\.getString\(([ik])\)',r'\1.getStringOr(\2, "")',s)
    if "net.minecraft.nbt." not in s: return s
    key = r'(?:"[^"\n]*"|key|name|lang|kind)'
    defaults = {"Byte":"(byte)0", "Short":"(short)0", "Int":"0", "Long":"0L", "Float":"0F", "Double":"0D", "String":'""', "Boolean":"false"}
    s = re.sub(r'(?<!Boolean)(?<!Integer)(?<!Long)\.get('+'|'.join(defaults)+r')\(('+key+r')\)',lambda m:f'.get{m[1]}Or({m[2]}, {defaults[m[1]]})',s)
    s = s.replace('.contains("name", 8)', '.getString("name").isPresent()')
    s = re.sub(r'\.get(Byte|Int|Long)Array\(('+key+r')\)', lambda m:m[0]+'.orElseGet(() -> new '+m[1].lower()+'[0])',s)
    s = re.sub(r'\.(has|get)UUID\(([^)]+)\)',lambda m:'.read('+m[2]+', net.minecraft.core.UUIDUtil.CODEC).'+('isPresent()' if m[1]=="has" else "orElseThrow()"),s)
    s = re.sub(r'\.putUUID\(([^,\n]+),',r'.store(\1, net.minecraft.core.UUIDUtil.CODEC,',s)
    return s


def _entities5(s, name):
    s = re.sub(r"(?<!Teleport)(?<!getNavigation\(\))\.moveTo\(", ".snapTo(", s)
    s = s.replace(".isDay()", ".isBrightOutside()").replace(".isNight()", ".isDarkOutside()")
    s = s.replace(".getAllKeys()", ".keySet()").replace(".getForcedChunks()", ".getForceLoadedChunks()")
    s = s.replace("player.getRespawnPosition()", "(player.getRespawnConfig() == null ? null : player.getRespawnConfig().pos())")
    s = s.replace("player.getRespawnDimension()", "(player.getRespawnConfig() == null ? null : player.getRespawnConfig().dimension())")
    s = s.replace("import net.minecraft.world.item.component.Unbreakable;", "").replace("new Unbreakable(false)", "net.minecraft.util.Unit.INSTANCE")
    s = re.sub(r"import net.minecraft.world.item.(SwordItem|PickaxeItem);\n", "", s)
    s = s.replace(" || stack.getItem() instanceof SwordItem", "")
    s = s.replace(".getItem() instanceof SwordItem", ".is(net.minecraft.tags.ItemTags.SWORDS)")
    s = s.replace(".getItem() instanceof PickaxeItem", ".is(net.minecraft.tags.ItemTags.PICKAXES)")
    s = s.replace("what instanceof PickaxeItem", "what.builtInRegistryHolder().is(net.minecraft.tags.ItemTags.PICKAXES)")
    if name == "SavedRecord":
        s = s[:s.index("        Factory<T> factory")] + """        var type = new net.minecraft.world.level.saveddata.SavedDataType<T>(
            key, create, CompoundTag.CODEC.xmap(read, value -> value.save(new CompoundTag())),
            mapFixer ? DataFixTypes.SAVED_DATA_MAP_DATA : DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        return level.getDataStorage().computeIfAbsent(type);
    }
}
"""
    if name == "CompanionBindings":
        s = s.replace("java.util.Optional<UUID>> OWNER", "java.util.Optional<net.minecraft.world.entity.EntityReference<net.minecraft.world.entity.LivingEntity>>> OWNER")
        s = s.replace("EntityDataSerializers.OPTIONAL_UUID", "EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE")
        s = s.replace("lerpTo(double x, double y, double z, float yaw, float pitch, int interpolationSteps)", "moveOrInterpolateTo(Vec3 pos, float yaw, float pitch)")
        s = s.replace("snapIfDistant(x, y, z);", "snapIfDistant(pos.x, pos.y, pos.z);").replace("super.lerpTo(x, y, z, yaw, pitch, interpolationSteps);", "super.moveOrInterpolateTo(pos, yaw, pitch);")
        s = re.sub(r"    @Override\s+public void moveOrInterpolateTo.*?\n    }", "", s, flags=re.S)
    if name == "BoryaEntity":
        s = s.replace("public void tick() {", """public void tick() {
        if (level().isClientSide && getInterpolation().hasActiveInterpolation()) {
            Vec3 goal = getInterpolation().position();
            snapIfDistant(goal.x, goal.y, goal.z);
        }""")
        s = s.replace("playSound(SoundEvents.SHIELD_BLOCK,", "playSound(SoundEvents.SHIELD_BLOCK.value(),")
        s = s.replace("ThrownPotion", "AbstractThrownPotion").replace("this.dropLeash(true, true)", "this.dropLeash()")
        s = s.replace("this.entityData.get(OWNER);", "this.entityData.get(OWNER).map(net.minecraft.world.entity.EntityReference::getUUID);")
        s = s.replace("OWNER, java.util.Optional.of(owner)", "OWNER, java.util.Optional.of(new net.minecraft.world.entity.EntityReference<>(owner))")
        s = re.sub(r"    @Override\s+public Iterable<ItemStack> getHandSlots\(\).*?\n    }", "", s, flags=re.S)
        s = re.sub(r"    public void hurtCurrentlyUsedShield\(float amount\) \{.*?\n    }", """    @Override public float applyItemBlocking(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) {
        float blocked = super.applyItemBlocking(level, source, amount);
        this.inShieldNow = blocked > 0;
        return blocked;
    }""", s, flags=re.S)
        s = s.replace("blockUsingShield(LivingEntity attacker)", "blockUsingItem(net.minecraft.server.level.ServerLevel level, LivingEntity attacker)")
        s = s.replace("super.blockUsingShield(attacker)", "super.blockUsingItem(level, attacker)").replace("attacker.canDisableShield()", "attacker.getSecondsToDisableBlocking() > 0")
        s = s.replace("boolean inShield = !this.level().isClientSide && this.isDamageSourceBlocked(source);", "boolean inShield;")
        s = s.replace("this.inShieldNow = inShield && amount > 0.0F;", "this.inShieldNow = false;")
        s = s.replace("painful = super.hurt(source, amount);", "painful = super.hurt(source, amount);\n            inShield = this.inShieldNow;")
    return s


def _winter(s, name, patch):
    s = s.replace("this.dropLeash(true, true)", "this.dropLeash()")
    s = s.replace("game.particleEngine.render(game.gameRenderer.lightTexture(), camera, partialTick);", """var buffers = game.renderBuffers().bufferSource();
        game.particleEngine.render(camera, partialTick, buffers);
        buffers.endBatch();""")
    s = s.replace("sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false,", "sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false, false,")
    s = s.replace("new DustParticleOptions(0x994CFF, 2.0F),", "new DustParticleOptions(0x994CFF, 2.0F), false,")
    s = s.replace("ClientboundLevelParticlesPacket(what, true,", "ClientboundLevelParticlesPacket(what, true, false,")
    s = s.replace("state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.TALL_FLOWERS)", "state.is(BlockTags.FLOWERS)")
    s = re.sub(r"(item|who.getOffhandItem\(\))\.is\(ItemTags.FLOWERS\)", r"net.minecraft.world.level.block.Block.byItem(\1.getItem()).defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS)", s)
    s = s.replace("building2.generate(", "building2.generate(registryRef.wrapAsHolder(building2), world3.dimension(),")
    s = s.replace("Pair<ResourceLocation, ResourceLocation> getNoItemIcon()", "ResourceLocation getNoItemIcon()")
    s = s.replace("this.outline == null ? null : Pair.of(InventoryMenu.BLOCK_ATLAS, this.outline)", "this.outline")
    s = s.replace("(TextureAtlasSprite)minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(STRENGTH[i])", "STRENGTH[i]")
    s = s.replace("(TextureAtlasSprite)minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(BoryaSack.outline(BoryaSack.IN_WINDOW[i]))", "BoryaSack.outline(BoryaSack.IN_WINDOW[i])")
    s = s.replace('"item/empty_slot_", "item/empty_armor_slot_"', '"container/slot/", "container/slot/"')
    s = s.replace("else if (form == RenderShape.ENTITYBLOCK_ANIMATED && block.getBlock() instanceof EntityBlock", "if (block.getBlock() instanceof EntityBlock")
    if patch == 4:
        s = s.replace("im.upload(0, 0, 0, 0, 0, w, h, smooth, true, smooth, false);", """im.upload(0, 0, 0, false);
            org.lwjgl.opengl.GL11.glTexParameteri(3553, 10240, smooth ? 9729 : 9728);
            org.lwjgl.opengl.GL11.glTexParameteri(3553, 10241, smooth ? 9987 : 9728);""")
    return s


def _tickets5(s, name):
    tickets = "net.donila.friend.platform.FabricPortTickets"
    if name == "FabricPortTickets":
        s = s.replace("Identifier", "ResourceLocation")
        s = re.sub(r"    private static final int FLAGS = .*?;", "", s, flags=re.S)
        s = s.replace(", FLAGS);", ", false, TicketType.TicketUse.LOADING_AND_SIMULATION);")
        return s.replace("Registry.register(", "Platform.get().registry().register(")
    if name == "OwnLoading":
        s = re.sub(r"public static final TicketType<UUID> TICKET = .*?;", "private final "+tickets+" tickets = new "+tickets+"();", s)
        s = re.sub(r"    public static final TicketType<ChunkPos> ALARM = .*?;\n", "", s)
        s = s.replace("Platform.get().events().serverStarted", tickets+".initialize();\n        Platform.get().events().serverStarted")
        s = s.replace("addRegionTicket(ALARM, piece3, radius, piece3)", "addTicketWithRadius("+tickets+".WAKE, piece3, radius)")
        s = s.replace("piece2.addRegionTicket(TICKET, here, radius, borya.getUUID());", "if (of(level).tickets.acquire(here, radius, borya.getUUID())) piece2.addTicketWithRadius("+tickets+".HELD, here, radius);")
        s = s.replace("level.getChunkSource().removeRegionTicket(TICKET, borya.ticketWhere, borya.ticketRadius, borya.getUUID());",
                      "if (of(level).tickets.release(borya.ticketWhere, borya.ticketRadius, borya.getUUID())) level.getChunkSource().removeTicketWithRadius("+tickets+".HELD, borya.ticketWhere, borya.ticketRadius);")
    return s.replace("addRegionTicket(OwnLoading.ALARM, piece3, Settings.get().ownLoading(), piece3)", "addTicketWithRadius("+tickets+".WAKE, piece3, Settings.get().ownLoading())")


def _extra5(s, name):
    s = _tickets5(s, name)
    if name == "ChunkBlockChange":
        s = s.replace("BlockState state, boolean moved,", "BlockState state, int flags,")
    if name == "PlayerDeathDrops":
        s = s.replace("@Mixin(Player.class)", "@Mixin(net.minecraft.world.entity.LivingEntity.class)").replace('method = "drop(', 'method = "createItemStackToDrop(')
    if name == "ServerLevelToWindow":
        s = s.replace("@Nullable Player who2", "@Nullable net.minecraft.world.entity.Entity who2")
    if name == "OrbAccess":
        s = s.replace('@Accessor("value")', '@org.spongepowered.asm.mixin.gen.Invoker("setValue")').replace('@Mutable', '')
    s = s.replace("whenName.getLong(r2.name)", "whenName.getLongOr(r2.name, 0L)").replace("series.getLong(who2)", "series.getLongOr(who2, 0L)")
    s = s.replace("translations.getString(Language.lang())", 'translations.getStringOr(Language.lang(), "")')
    s = s.replace("tr.getAsString()", 'tr.asString().orElse("")')
    s = s.replace("NbtUtils.loadUUID(entry)", "net.minecraft.core.UUIDUtil.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, entry).getOrThrow()")
    s = s.replace("NbtUtils.createUUID(id)", "net.minecraft.core.UUIDUtil.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, id).getOrThrow()")
    s = s.replace("getInventory().selected", "getInventory().getSelectedSlot()").replace("inventoryRef.selected", "inventoryRef.getSelectedSlot()")
    s = s.replace("getInventory().items", "getInventory().getNonEquipmentItems()")
    s = s.replace("isNaturalSpawningAllowed(toward)", "canSpawnEntitiesInChunk(toward)")
    s = s.replace("Clearable.tryClear(world3.getBlockEntity(p));", "if (world3.getBlockEntity(p) instanceof Clearable clear) clear.clearContent();")
    s = s.replace("MobEffects.MOVEMENT_SLOWDOWN", "MobEffects.SLOWNESS").replace("MobEffects.DAMAGE_RESISTANCE", "MobEffects.RESISTANCE").replace("MobEffects.HARM", "MobEffects.INSTANT_DAMAGE")
    s = s.replace("SoundEvents.ITEM_BREAK", "SoundEvents.ITEM_BREAK.value()")
    s = s.replace("setRespawnPosition(Level.OVERWORLD, new BlockPos(4366, y, -2888), 90.0F, true, false)", "setRespawnPosition(new net.minecraft.server.level.ServerPlayer.RespawnConfig(Level.OVERWORLD, new BlockPos(4366, y, -2888), 90.0F, true), false)")
    s = s.replace("setRespawnPosition(Level.OVERWORLD, null, 0.0F, false, false)", "setRespawnPosition(null, false)")
    s = s.replace("new ClickEvent(Action.RUN_COMMAND, command)", "new ClickEvent.RunCommand(command)")
    return s.replace("new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, ", "new HoverEvent.ShowText(")


_PASS = "net.donila.friend.client.PreviewPass"
_GPU = "com.mojang.blaze3d.textures.GpuTexture"


def _orbit5(s):
    s = re.sub(r"    private static final net.minecraft.client.renderer.ShaderProgram PROGRAM.*?\n    }", "    private static final OrbitTerrain terrain = new OrbitTerrain();", s, flags=re.S)
    s = s.replace("shader() != null", "Minecraft.getInstance().level != null").replace("CompiledShaderProgram sh = shader()", "OrbitTerrain sh = terrain")
    s = s.replace("CompiledShaderProgram sh,", "OrbitTerrain sh,").replace("float mode2, int inMask", "float mode2, "+_GPU+" inMask")
    s = s.replace("building2(build, i), true, caseName", "building2(build, i), true, block2.getBlockModel(block).collectParts(RandomSource.create(block.getSeed(p)))")
    s = s.replace("lightN(world3, p, 9), OverlayTexture.NO_OVERLAY);", "lightN(world3, p, 9), OverlayTexture.NO_OVERLAY, camera);")
    s = re.sub(r"picture2.setClearColor\(.*?picture2.bindWrite\(true\);", _PASS+""".clear(picture2, net.minecraft.util.ARGB.colorFromFloat(1, background[0], background[1], background[2]));
            try (var orbitPass = new """+_PASS+"""(picture2)) {""", s, flags=re.S)
    s = s.replace("game.getMainRenderTarget().bindWrite(true);", "}")
    s = re.sub(r"mask.setClearColor\(.*?mask.bindWrite\(true\);", _PASS+".clear(mask, 0);", s, flags=re.S)
    s = s.replace("picture2.bindWrite(true);", "").replace("mask.getColorTextureId()", "mask.getColorTexture()")
    s = s.replace("int atlas = game.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getId();", "var atlas = "+_PASS+".texture(TextureAtlas.LOCATION_BLOCKS);")
    s = s.replace("RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);", "")
    s = s.replace("GL11.glCullFace(1028);", "").replace("GL11.glCullFace(1029);", "")
    s = s.replace("CameraBuffers.defaults(game, sh, kind, projection);", "")
    s = re.sub(r'sh.safeGetUniform\((".*?")\)\s*\.set\(', r"sh.set(\1, ", s)
    s = re.sub(r"            sh.bindSampler\(.*?\n            sh.clear\(\);", """            int largest = 0;
            for (var section : GRID.values()) {
                var mesh = section.layer()[i];
                if (mesh != null) largest = Math.max(largest, mesh.count());
            }
            if (largest == 0) return;
            var order = RenderSystem.getSequentialBuffer(Mode.QUADS);
            var indices = order.getBuffer(largest);
            var atlas = """+_PASS+""".texture(TextureAtlas.LOCATION_BLOCKS);
            try (var pass = sh.begin(mode2 == 1F ? mask : picture2, atlas, inMask, kind, projection, mode2, through(layer2))) {
                for (var entry : GRID.long2ObjectEntrySet()) {
                    var mesh = entry.getValue().layer()[i];
                    if (mesh == null) continue;
                    long where = entry.getLongKey();
                    mesh.draw(pass, indices, order.type(),
                            (float)(SectionPos.sectionToBlockCoord(SectionPos.x(where)) - camera.x),
                            (float)(SectionPos.sectionToBlockCoord(SectionPos.y(where)) - camera.y),
                            (float)(SectionPos.sectionToBlockCoord(SectionPos.z(where)) - camera.z));
                }
            }""", s, flags=re.S)
    s = re.sub(r"                try \{\n                    for \(int i = 0; i < layer.size\(\); i\+\+\) \{(.*?)                        try \{\n                            grid.layer.*?VertexBuffer.unbind\(\);\n                }",
               r"                for (int i = 0; i < layer.size(); i++) {\1                        grid.layer()[i] = new OrbitTerrain.Layer(mesh);\n                }", s, flags=re.S)
    s = s.replace("VertexBuffer.unbind();", "").replace("VertexBuffer", "OrbitTerrain.Layer")
    return s


def _gpu5(s, name):
    s = re.sub(r"(?m)^import .*\.(GlStateManager|CompiledShaderProgram|VertexBuffer|Uniform|BufferUploader);\n", "", s)
    s = s.replace("platform.GlStateManager.", "platform.")
    s = s.replace("new TextureTarget(", 'new TextureTarget("McFriend preview", ').replace(".getColorTextureId()", ".getColorTexture()")
    s = s.replace("BufferUploader.drawWithShader(", "PreviewPass.draw(")
    if name == "BoryaCamera":
        s = _orbit5(s)
    if name == "CameraBuffers":
        s = re.sub(r"    static void defaults\(.*?\n    }", "", s, flags=re.S)
    if name == "CraftingTableGhost":
        s = s.replace("net.minecraft.client.resources.model.BakedModel", "net.minecraft.client.renderer.block.model.BlockStateModel").replace("BakedModel model", "BlockStateModel model").replace("stack.last(), brush, craftingTable, model,", "stack.last(), brush, model,")
    if name == "SkillArt":
        s = s.replace("List<Integer> my", "List<"+_GPU+"> my")
        s = s.replace("int id = TextureUtil.generateTextureId();", "").replace("this.my.add(id);", "")
        s = s.replace("TextureUtil.prepareImage(id, smooth ? levelN(Math.min(w, h)) : 0, w, h);", """var id = RenderSystem.getDevice().createTexture("Skill art", com.mojang.blaze3d.textures.TextureFormat.RGBA8, w, h, 1);
        this.my.add(id);
        id.setTextureFilter(smooth ? com.mojang.blaze3d.textures.FilterMode.LINEAR : com.mojang.blaze3d.textures.FilterMode.NEAREST, false);
        id.setAddressMode(com.mojang.blaze3d.textures.AddressMode.CLAMP_TO_EDGE);""")
        s = s.replace("GlStateManager._bindTexture(tr.id());", "").replace("int id,", _GPU+" id,").replace("int id :", _GPU+" id :")
        s = s.replace("im.upload(0, 0, 0, 0, 0, w, h, smooth, true, smooth, false);", "RenderSystem.getDevice().createCommandEncoder().writeToTexture(id, im);")
        s = re.sub(r"        if \(smooth\) \{\s*GL30.glGenerateMipmap\(3553\);\s*}", "", s)
        s = s.replace("TextureUtil.releaseTextureId(id);", "id.close();")
        s = re.sub(r"        if \(mix == 1\).*?\n        }\n\n        GuiQuads", "        "+_PASS+".mix(mix == 0 ? 3 : mix);\n        GuiQuads", s, flags=re.S)
    if name == "SkillsScreen":
        s = re.sub(r"this.layer2.setClearColor.*?this.layer2.bindWrite\(true\);", _PASS+".clear(this.layer2, 0);", s, flags=re.S)
        s = s.replace("try {\n                g.pose().pushPose();\n                g.pose().scale((float)this.f", "try (var pass = new "+_PASS+"(this.layer2)) {\n                g.pose().pushPose();\n                g.pose().scale((float)this.f")
        s = s.replace("this.minecraft.getMainRenderTarget().bindWrite(true);", "")
        s = re.sub(r"RenderSystem.bindTexture\(this.layer2.*?GL11.glTexParameteri\(3553, 10240, 9729\);", "this.layer2.getColorTexture().setTextureFilter(com.mojang.blaze3d.textures.FilterMode.LINEAR, false);\n            "+_PASS+".mix(3);", s, flags=re.S)
    if name == "ScreenCapture":
        s = re.sub(r"        try \{\s*GlStateManager._glBindFramebuffer.*?source.bindWrite\(false\);\n        }",
                   """        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
            source.getColorTexture(), sharp.getColorTexture(), 0, 0, 0, 0, 0, source.width, source.height);""", s, flags=re.S)
    if name == "SkillBackdrop":
        s = s.replace("client.getMainRenderTarget().bindWrite(false);", "")
        s = s.replace("RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT);", "RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(Minecraft.getInstance().getMainRenderTarget().getDepthTexture(), 1);")
    s = s.replace("RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);", _PASS+".mix(4);")
    s = re.sub(r"RenderSystem.setShaderTexture\(0, (tex|snow \? SNOW : RAIN)\);", r"RenderSystem.setShaderTexture(0, "+_PASS+r".texture(\1));", s)
    return re.sub(r"(?m)^ *(?:RenderSystem\.(?:(?:enable|disable)(?:Blend|DepthTest|Cull)|depthFunc|depthMask|setShader|defaultBlendFunc|blendFunc(?:Separate)?))\(.*?\);\n", "", s)
