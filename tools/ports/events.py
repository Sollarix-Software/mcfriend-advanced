"""Bindings for the Forge-family loaders that share a vanilla rendering hook."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2] / 'loaders/ports'
MAIN = 'src/main/java'


def mixins(loader, patch):
    if loader == 'fabric':
        return ['WorldDrawing'] if patch == 9 else []
    if loader == 'forge' and patch in (6, 7):
        return ['WorldDrawing', 'ForgeHud']
    if patch is None:
        return ['WorldDrawing', 'WorldBatch', 'WorldExtraction', 'CameraRegistration']
    return ['WorldDrawing']


def install(java, loader, version, patch):
    if loader == 'fabric' and patch != 9:
        return
    if patch is None:
        layers = ['v26']
        if loader == 'neoforge' and version in ('26.4', '26.4.1'):
            folder = ROOT / loader / 'v264' / MAIN
            for file in folder.rglob('*.java'):
                java[file.relative_to(folder).as_posix()] = file.read_text(encoding='utf-8')
    elif patch < 9:
        layers = ['v1212', 'v1216'] if patch >= 6 else ['v1212']
    else:
        layers = ['v1219']
    for layer in layers:
        folder = ROOT / 'events' / layer / MAIN
        for file in folder.rglob('*.java'):
            text = file.read_text(encoding='utf-8')
            if file.name == 'WorldExtraction.java' and version.startswith('26.1'):
                text = text.replace('.mainCamera()', '.getMainCamera()').replace('.gameRenderState()', '.getGameRenderState()')
            if file.name == 'EntityDraw.java' and patch == 11:
                # Width became per-vertex and there is no global render state to restore.
                text = re.sub(r'        float previous = .*?\n        } finally \{.*?\n        }',
                              '        for (var listener : listeners) listener.accept(frame);', text, flags=re.S)
            if file.name == 'WorldDraw.java' and patch == 11:
                text = text.replace('import net.minecraft.client.renderer.RenderType;',
                                    'import net.minecraft.client.renderer.rendertype.RenderTypes;')
                text = text.replace('RenderType.', 'RenderTypes.').replace(
                    'com.mojang.blaze3d.systems.RenderSystem.lineWidth(width);', 'vertex.setLineWidth(width);')
            java[file.relative_to(folder).as_posix()] = text


def _client(text, patch):
    # The event was removed by Forge and split into individual events by NeoForge.
    # Register once against the same vanilla render stage on both loaders.
    text = re.sub(r'(?m)^import .*\.RenderLevelStageEvent;\n', '', text)
    text = re.sub(r'(?m)^    private static final .* AFTER_ENTITIES = .*\n', '', text)
    text = re.sub(r'        (?:MinecraftForge|NeoForge)\.EVENT_BUS\.addListener\(\(RenderLevelStageEvent event\).*?\n        }\);\n',
                  '', text, flags=re.S)
    text = re.sub(r'    private record Frame\(RenderLevelStageEvent event\).*?\n    }\n', '', text, flags=re.S)
    event = 'WorldDraw' if patch is not None and patch < 6 else 'LevelSubmits'
    text = text.replace('AFTER_ENTITIES.add(callback);', f'net.donila.friend.client.{event}.register(callback);')
    if patch is not None and patch <= 5:
        return text
    text = re.sub(r'    @Override\s+public void (?:coreShader|renderParticles)\(.*?\n    }\n', '', text, flags=re.S)
    text = re.sub(r'    private record ShaderRegistration\(.*?\n    }\n', '', text, flags=re.S)
    text = re.sub(r'(?m)^.*(?:SHADERS|import .*\.(?:ShaderInstance|RegisterShadersEvent);).*\n', '', text)
    return text


def adapt(rel, text, patch):
    name = rel.rsplit('/', 1)[-1]
    if name in ('NeoClient.java', 'ForgeClient.java'):
        text = _client(text, patch)
    if patch is not None and patch <= 5:
        return text
    if name == 'BoryaModel.java':
        # The layer is registered from EntityRenderersEvent.RegisterLayerDefinitions.
        text = re.sub(r'    public static void registerLayer\(\) \{.*?\n    }\n', '', text, flags=re.S)
    if patch is not None and patch < 9:
        if name == 'FabricPortEntityData.java':
            return None
        text = text.replace('net.donila.friend.platform.FabricPortEntityData.COMPOUND',
                            'net.minecraft.network.syncher.EntityDataSerializers.COMPOUND_TAG')
    elif name == 'FabricPortEntityData.java':
        text = re.sub(r'(?m)^import net\.fabricmc\..*;\n', '', text)
        text = re.sub(r'Fabric(?:Entity|Tracked)DataRegistry\.register\(.*?;',
                      'net.minecraft.network.syncher.EntityDataSerializers.registerSerializer(COMPOUND);', text)
    if name in ('McFriendForge.java', 'McFriendNeoForge.java'):
        init = 'net.donila.friend.platform.Platform.install(platform);'
        calls = ['FabricPortTickets']
        if patch is None or patch >= 9:
            calls.append('FabricPortEntityData')
        text = text.replace(init, init + ''.join(f'\n        net.donila.friend.platform.{kind}.initialize();' for kind in calls))
    if patch is None:
        if name == 'BoryaCommand.java':
            text = re.sub(r'net\.fabricmc\.fabric\.api\.permission\.v1\.PermissionPredicates\.custom\(ctx -> \{[^}]*?'
                          r'(canUseRoot|canManageAi)\(stack\); }, false\)', r'BoryaCommand::\1', text)
        if name == 'WorldMarks.java':
            text = re.sub(r'(?m)^import net\.fabricmc\..*;\n', '', text)
            text = text.replace('LevelRenderEvents.END_EXTRACTION.register(', 'LevelSubmits.register(')
        if name == 'Client.java':
            text = re.sub(r'net\.fabricmc\.fabric\.api\.client\.rendering\.v1\.level\.Level(?:Submit|Render)Context',
                          'net.donila.friend.client.LevelSubmits.Draw', text)
        if name == 'BoryaCamera.java':
            text = re.sub(r'(?m)^import net\.fabricmc\..*;\n', '', text)
            text = re.sub(r'    public static void register\(\) \{.*?\n    }', '''    public static PictureInPictureRenderer<?> renderer() {
        return new Renderer(Minecraft.getInstance());
    }''', text, flags=re.S)
        if name == 'BoryaWindowClient.java':
            text = text.replace('BoryaCamera.register();', '')
    return text


def _forge_bus(text, patch):
    """Forge 56 introduced BusGroup. Later versions moved some mod events onto static buses."""
    text = text.replace('net.minecraftforge.eventbus.api.IEventBus', 'net.minecraftforge.eventbus.api.bus.BusGroup')
    text = text.replace('IEventBus modBus', 'BusGroup modBus').replace('context.getModEventBus()', 'context.getModBusGroup()')
    text = text.replace('net.minecraftforge.eventbus.api.EventPriority', 'net.minecraftforge.eventbus.api.listener.Priority')
    text = text.replace('EventPriority.LOWEST', 'Priority.LOWEST')
    text = re.sub(r'MinecraftForge\.EVENT_BUS\.addListener\(((?:Priority\.LOWEST, )?)\(([\w.]+) event\)',
                  r'\2.BUS.addListener(\1(\2 event)', text)
    if 'MinecraftForge.' not in text:
        text = text.replace('import net.minecraftforge.common.MinecraftForge;', '')
    # EventBus 7 cancellation is the predicate's return value. Keep notifying
    # subsequent handlers even if an earlier callback consumed the interaction.
    def cancellable(match):
        body = match[2]
        if 'event.setCanceled(true);' not in body:
            return match[0]
        body = body.replace('event.setCanceled(true);', 'cancel = true;')
        return match[1] + '\n            boolean cancel = false;' + body + '\n            return cancel;\n        });'

    text = re.sub(r'(        [\w.]+\.BUS\.addListener\([^\n]*event\) -> \{)(.*?)\n        }\);',
                  cancellable, text, flags=re.S)
    if patch is None or patch >= 9:
        text = text.replace('callback.accept(event.getServer());', 'callback.accept(event.server());')
        text = text.replace('event.level instanceof ServerLevel', 'event.level() instanceof ServerLevel')
    if patch in (6, 7) and 'AddGuiOverlayLayersEvent' in text:
        text = text.replace('import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;', '')
        # Keep the loader's actual HUD handler. Only its entry point changes to
        # the Gui.render mixin in the two Forge releases without this event.
        layer = re.search(r'        modBus\.addListener\(\(AddGuiOverlayLayersEvent event\).*?'
                          r'\(graphics, tracker\) -> \{\n(.*?)\n        }\)\);', text, flags=re.S)
        if not layer:
            raise ValueError('ForgeClient HUD callback not found')
        body = re.sub(r'(?m)^    ', '', layer[1])
        text = text.replace(layer[0], '')
        declaration = 'public final class ForgeClient implements Client {'
        text = text.replace(declaration, declaration +
                            '\n    public static void renderHud(GuiGraphics graphics, DeltaTracker tracker) {\n'
                            + body + '\n    }\n')

    def listener(match):
        event = match[1]
        grouped = event == 'RegisterEvent' or (patch is not None and patch < 9)
        bus = '.getBus(modBus)' if grouped else '.BUS'
        return f'{event}{bus}.addListener(({event} event)'

    return re.sub(r'modBus\.addListener\(\(([\w.]+) event\)', listener, text)


def loader_api(rel, text, version, patch):
    """The loader entrypoints come from the 1.21.1 project, even with a newer vanilla baseline."""
    if patch is not None and patch < 6:
        return text
    forge = rel.startswith('net/donila/friend/forge/')
    neo = rel.startswith('net/donila/friend/neoforge/')
    if not (forge or neo):
        return text
    name = rel.rsplit('/', 1)[-1]
    text = re.sub(r'\b(player|sender)\.server\b', r'\1.level().getServer()', text)
    if name in ('NeoClient.java', 'ForgeClient.java'):
        text = text.replace('import net.minecraft.client.renderer.MultiBufferSource;', '')
        text = text.replace('import com.mojang.blaze3d.vertex.VertexFormat;', '')
    if neo and (patch is None or patch >= 7):
        text = text.replace('PacketDistributor.sendToServer(',
                            'net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(')
    if neo and (patch is None or patch >= 9):
        text = text.replace('FMLEnvironment.dist', 'FMLEnvironment.getDist()')
        text = text.replace('FMLEnvironment.production', 'FMLEnvironment.isProduction()')
        # Capabilities.ItemHandler was removed. Never enable the optional
        # magazine bridge when there is no corresponding capability provider.
        if name == 'TaczBoryaAmmoSlots.java':
            return None
        text = text.replace('net.donila.friend.task.TaczCombat.enableMagazineAccess();', '')
        text = text.replace('modBus.addListener(TaczBoryaAmmoSlots::register);', '')
    if name == 'NeoRegistry.java':
        call = ('((net.donila.friend.mixin.RegistryUnfreeze) (Object) mapped).mcfriend$unfreeze(false);'
                if version in ('26.4', '26.4.1') else 'mapped.unfreeze(false);')
        text = text.replace('mapped.unfreeze();', call)
        if version in ('26.4', '26.4.1'):
            text = text.replace('Tags.Blocks.ORES', 'Tags.BlockItems.ORES.block()')
    if name in ('NeoEvents.java', 'ForgeEvents.java'):
        text = text.replace('import net.minecraft.world.InteractionResultHolder;', '')
        text = text.replace('InteractionResultHolder<ItemStack> result', 'InteractionResult result')
        text = text.replace('result.getResult()', 'result')
    if patch is None or patch == 11:
        text = text.replace('ResourceLocation', 'Identifier').replace('.location()', '.identifier()')
    if forge:
        text = _forge_bus(text, patch)
    if patch is not None:
        return text
    minor = int(version.split('.')[1])
    text = re.sub(r'\bGuiGraphics\b', 'GuiGraphicsExtractor', text)
    if forge:
        text = text.replace('ModList.get()', 'ModList')
        text = re.sub(r'\bPlayerInteractEvent\.EntityInteract\b', 'PlayerInteractEvent.EntityInteractSpecific', text)
    elif name == 'NeoEvents.java' and (version == '26.1.2' or minor >= 2):
        # NeoForge 26.1.2.130 already has the split break event and Post#getHealthDamage.
        text = text.replace('BlockEvent.BreakEvent', 'net.neoforged.neoforge.event.level.block.BreakBlockEvent')
        text = text.replace('event.getNewDamage()', 'event.getHealthDamage()')
    if minor >= 3:
        if forge:
            text = text.replace('event.getScanCode()', 'event.getInfo().keycode()')
        else:
            text = text.replace('event.getKeyCode()', 'event.getKeyEvent().key()')
            text = text.replace('event.getScanCode()', 'event.getKeyEvent().keycode()')
            text = text.replace('event.getModifiers()', 'event.getKeyEvent().modifiers()')
    if minor >= 4 and name in ('NeoClient.java', 'ForgeClient.java'):
        # Renderer factories joined the vanilla client registries alongside menus.
        text = re.sub(r'    private record RendererRegistration<.*?\n    }\n', '', text, flags=re.S)
        text = re.sub(r'(?m)^.*(?:RegisterRenderers|RENDERERS =).*\n', '', text)
        renderer = ('net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, '
                    'net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);')
        text = text.replace('RENDERERS.add(new RendererRegistration<>(type, provider));', renderer)
        text = text.replace('RENDERERS.add(event -> event.registerEntityRenderer(type, provider));', renderer)
        text = text.replace('RegisterGuiLayersEvent', 'RegisterHudLayersEvent')
        if neo:
            text = text.replace('event.registerAboveAll(HUD_LAYER, (graphics, tracker) -> {',
                                'event.registerAboveAll(HUD_LAYER, graphics -> {\n            var tracker = graphics.deltaTracker();')
            text = re.sub(r'(?m)^.*(?:RegisterMenuScreensEvent|MENU_SCREENS =).*\n', '', text)
        registration = ('net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, '
                        'net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type), screen);')
        text = text.replace('MENU_SCREENS.add(event -> event.register(type, screen));', registration)
        text = text.replace('MenuScreens.register(type, screen);', registration)
    return text
