"""Offline checks for the release matrix. Compile the native API with tools/ports/verify.py."""
from collections import Counter
import io
import json
from pathlib import Path
import sys
import tempfile
import tomllib
import unittest
import zipfile

from changes import ALL, TARGETS, affected, experimental_targets

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
from build import command, gradle_java
from ports import artifacts, check_sources, compose

EARLY = [f'1.21.{n}' for n in range(1, 12)]
MODERN = ['26.1', '26.1.1', '26.1.2', '26.2', '26.3', '26.4', '26.4.1']
LOADERS = ('fabric', 'forge', 'neoforge')


class PortMatrix(unittest.TestCase):
    def test_release_coverage(self):
        actual = set()
        for version in EARLY + MODERN:
            baseline = TARGETS['fabric-' + version]
            for loader in LOADERS:
                target = loader + '-' + version
                row = TARGETS[target]
                if target == 'forge-1.21.2':
                    self.assertEqual(row['status'], 'unavailable')
                    self.assertNotIn('project', row)
                    continue
                actual.add(target)
                self.assertEqual(row['java'], 21 if version in EARLY else 25, target)
                self.assertEqual(row['adapters'], baseline['adapters'], target)
                self.assertTrue(row['exactMinecraft'], target)
                if version == '1.21.1':
                    self.assertIn(target, ALL)
                    continue
                self.assertRegex(row['loaderVersion'], r'^\d+(?:\.\d+){2,3}(-beta)?$', target)
                if loader == 'fabric':
                    self.assertEqual(row['fabricApi'].split('+')[1], version, target)
                if row['project'] == 'loaders/ports':
                    self.assertEqual(row['args'], ['-Pport=' + target], target)
                    self.assertTrue((ROOT / row['project'] / (loader + '.gradle')).is_file())
                elif version != '26.4.1':
                    self.assertEqual(row['args'], ['-Pminecraft_version=' + version])
                if row['status'] == 'adapters':
                    self.assertNotIn(target, experimental_targets(None))
                    self.assertNotIn(target, ALL)
        self.assertEqual(len(actual), 53)
        self.assertEqual(Counter(t.split('-')[0] for t in actual), {'fabric': 18, 'forge': 17, 'neoforge': 18})

    def test_native_profiles(self):
        for version in EARLY + MODERN:
            row = TARGETS['fabric-' + version]
            classes = [p.name for root in compose.bindings(row) for p in root.rglob('*.java')]
            self.assertEqual(len(classes), len(set(classes)), version)
            self.assertTrue({'BagStorage.java', 'EntityCompat.java', 'FurnaceData.java',
                             'GameCompat.java', 'ResourceIds.java'} <= set(classes), version)
            level = compose.patch(version) or 26
            self.assertEqual(row['adapters']['bag'], 'v121' if level <= 5 else 'v26')
            self.assertEqual(row['adapters']['nbt'], 'v120' if level <= 4 else 'v26')
            self.assertEqual(row['adapters']['ids'], 'v121' if level <= 10 else 'v26')
            self.assertEqual(row['adapters']['furnace'], 'v121' if level < 4 else 'v1214' if level == 4 else 'v26')

    def test_build_matrix(self):
        names = {loader + '-' + game for game in EARLY + MODERN for loader in LOADERS}
        names.remove('forge-1.21.2')
        self.assertEqual(set(artifacts.targets()), names)
        outputs = {artifacts.output(name, 'test') for name in names}
        self.assertEqual(len(outputs), 53)
        self.assertEqual(len({artifacts.filename(name, 'test') for name in names}), 53)
        self.assertIn(ROOT / 'loaders/fabric-1.21.1/build/libs/mcfriend-test.jar', outputs)
        self.assertIn(ROOT / 'loaders/ports/build/forge-1.21.5/libs/mcfriend-test-1.21.5-forge.jar', outputs)
        self.assertIn(ROOT / 'loaders/fabric-26.4.1/build/libs/mcfriend-test-26.3-fabric.jar', outputs)
        for name, row in artifacts.targets().items():
            with self.subTest(target=name):
                self.assertEqual(gradle_java(row), 21 if name.endswith('-1.21.1') else 25)
                self.assertEqual(row['java'], 21 if '-1.21.' in name else 25)
                self.assertEqual('savedDataAcceptance' in command(name, row, True),
                                 name.startswith('fabric-26.'))
                self.assertEqual('-PforgeBinary' in command(name, row, True),
                                 name.startswith('forge-') and name != 'forge-1.21.1')
                ci = command(name, row, True, retry=True)
                self.assertEqual(ci[:3], ['bash', str(ROOT / 'tools/ci/gradle-retry.sh'),
                                           'gradle' if 'gradle' in row else './gradlew'])
                normal = command(name, row, True)
                self.assertEqual(ci[3:], normal[normal.index('build'):])

    def test_fabric_networking_api(self):
        source = ("import net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents;\n"
                  "import net.fabricmc.fabric.api.client.networking.v1.ServerboundPlayChannelEvents;\n"
                  "ClientboundPlayChannelEvents.REGISTER; ServerboundPlayChannelEvents.REGISTER;")
        for game in EARLY[5:]:
            with self.subTest(game=game):
                mapped = compose.minecraft_api('McFriendFabric.java', source, game)
                self.assertEqual(mapped.count('C2SPlayChannelEvents'), 2)
                self.assertEqual(mapped.count('S2CPlayChannelEvents'), 2)

    def test_resources(self):
        for target, row in TARGETS.items():
            if row.get('project') != 'loaders/ports':
                continue
            loader, version = target.split('-', 1)
            with self.subTest(target=target):
                files = dict(compose.resources(loader, version))
                config = json.loads(files['mcfriend.client.mixins.json'])['client']
                mixins = json.loads(files['mcfriend.mixins.json'])['mixins']
                self.assertEqual('RegistryUnfreeze' in mixins, target in ('neoforge-26.4', 'neoforge-26.4.1'))
                self.assertEqual('ForgeHud' in config, target in ('forge-1.21.6', 'forge-1.21.7'))
                self.assertEqual(len(config), len(set(config)))
                self.assertNotIn('ModelHeads', config)
                self.assertEqual('WorldDrawing' in config, loader != 'fabric' or version == '1.21.9')
                self.assertEqual('PreviewTarget' in config, version == '1.21.5')
                if loader == 'fabric':
                    mod = json.loads(files['fabric.mod.json'])
                    self.assertEqual(mod['depends']['minecraft'], version)
                    self.assertEqual(mod['depends']['fabricloader'], '>=' + row['loaderVersion'])
                    self.assertEqual(mod['depends']['java'], '>=' + str(row['java']))
                    self.assertNotIn('jade', mod['entrypoints'])
                else:
                    path = 'META-INF/' + ('neoforge.mods.toml' if loader == 'neoforge' else 'mods.toml')
                    mod = tomllib.loads(files[path])
                    deps = {d['modId']: d['versionRange'] for d in mod['dependencies']['mcfriend']}
                    self.assertEqual(deps['minecraft'], '[' + version + ']')
                    self.assertEqual(deps[loader], '[' + row['loaderVersion'] + ',)')
                    pack = json.loads(files['pack.mcmeta'])['pack']
                    self.assertTrue('pack_format' in pack or 'min_format' in pack and 'max_format' in pack)

    def test_neoforge_magazine_registration_matches_provider(self):
        prefix = 'net/donila/friend/neoforge/'
        folder = ROOT / 'loaders/neoforge-1.21.1' / compose.MAIN / prefix
        for version in EARLY[1:] + MODERN:
            with self.subTest(version=version):
                def source(name):
                    return compose.events.loader_api(prefix + name, (folder / name).read_text(encoding='utf-8'),
                                                     version, compose.patch(version))
                entry = source('McFriendNeoForge.java')
                supported = version in EARLY[1:8]
                self.assertEqual(source('TaczBoryaAmmoSlots.java') is not None, supported)
                self.assertEqual('TaczBoryaAmmoSlots::register' in entry, supported)
                self.assertEqual('TaczCombat.enableMagazineAccess()' in entry, supported)

    def test_neoforge_event_api_changed_within_26_1(self):
        path = compose.PKG + 'neoforge/NeoEvents.java'
        original = (ROOT / 'loaders/neoforge-1.21.1' / compose.MAIN / path).read_text(encoding='utf-8')
        for game in MODERN:
            with self.subTest(game=game):
                source = compose.events.loader_api(path, original, game, None)
                split = game not in ('26.1', '26.1.1')
                self.assertEqual('BreakBlockEvent event' in source, split)
                self.assertEqual('BlockEvent.BreakEvent event' in source, not split)
                self.assertEqual('event.getHealthDamage()' in source, split)
                self.assertEqual('event.getNewDamage()' in source, not split)

    def test_wheel_mouse_buttons_follow_minecraft(self):
        # All loaders start with the 26.4 wheel. The 26.3 SDL buttons are 1/3,
        # while 26.1 and 26.2 use 0/1 and inherit the same adapter rules.
        source = 'mouseEvent.buttonInfo().isLeftMouse(), mouseEvent.buttonInfo().isRightMouse()'
        for layer in ('v263', 'v262', 'v261'):
            rules = ROOT / 'adapters/ports' / layer / 'api.json'
            for name, old, new in json.loads(rules.read_text(encoding='utf-8')):
                if not name or name == 'WheelScreen.java':
                    source = source.replace(old, new)
            with self.subTest(layer=layer):
                buttons = [''.join(arg.split()).strip('()') for arg in source.split(',')]
                self.assertEqual(buttons, [
                    'mouseEvent.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_' + side
                    for side in ('LEFT', 'RIGHT')])

    def test_snowball_hit_owner_and_bed_rules(self):
        # Snowball inherits its hit handler only from 26.4 onward. Earlier ports must
        # target the class declaring the method or Mixin fails when the game starts.
        package = 'net.minecraft.world.entity.projectile.throwableitemprojectile.'
        target = '@Mixin(' + package + 'ThrowableBallProjectile.class)'
        source = 'import ' + package + 'Snowball;\n' + target
        rules = json.loads((ROOT / 'adapters/ports/v263/api.json').read_text(encoding='utf-8'))
        for name, old, new in rules:
            if name == 'PlaySnowball.java':
                source = source.replace(old, new)
        self.assertIn('@Mixin(Snowball.class)', source)

        rule = ('world.level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.'
                'BED_RULE, world.who.blockPosition()).canSleep(world.level)')
        for version in EARLY[5:]:
            with self.subTest(version=version):
                snowball = compose.minecraft_api('PlaySnowball.java', 'import ' + package + 'Snowball;\n' + target, version)
                self.assertIn('@Mixin(Snowball.class)', snowball)
                self.assertEqual('throwableitemprojectile.' in snowball, version == '1.21.11')
                bed = compose.minecraft_api('VisitWorld.java', rule, version)
                self.assertEqual(bed, rule if version == '1.21.11' else 'world.level.dimensionType().bedWorks()')

    def test_no_loader_in_neutral_rules(self):
        for path in (ROOT / 'adapters/ports').glob('*/api.json'):
            for rule in json.loads(path.read_text(encoding='utf-8')):
                self.assertEqual(len(rule), 3, path)
                for token in rule:
                    self.assertNotRegex(token, r'net\.(?:fabricmc|minecraftforge|neoforged)\.', path)

    def test_one_copy_of_gameplay(self):
        shared = check_sources.shared_sources(compose.NEUTRAL, check_sources.adapter_roots())
        self.assertIn(compose.PKG + 'task/FurnaceLedger.java', shared)
        with tempfile.TemporaryDirectory() as tmp:
            original, adapter = (Path(tmp) / name for name in ('original', 'adapter'))
            for root in (original, adapter):
                root.mkdir()
                (root / 'Rule.java').write_text('class Rule {}', encoding='utf-8')
            with self.assertRaisesRegex(ValueError, 'shadows shared source'):
                check_sources.shared_sources([original], [adapter])
            with self.assertRaisesRegex(ValueError, 'Duplicate shared source'):
                check_sources.shared_sources([original, adapter], [])

    def test_optional_entrypoints_must_be_packaged(self):
        descriptor = ROOT / 'common/src/main/resources/waila_plugins.json'
        with zipfile.ZipFile(io.BytesIO(), 'w') as jar:
            jar.write(descriptor, 'waila_plugins.json')
            with self.assertRaisesRegex(ValueError, 'missing entrypoint.*Wthit'):
                artifacts.check_entrypoints(jar, 'neoforge-26.1', set(jar.namelist()))
            for name in ('WthitCommon', 'WthitClient'):
                jar.writestr(compose.PKG + 'module/wthit/' + name + '.class', b'')
            artifacts.check_entrypoints(jar, 'neoforge-1.21.1', set(jar.namelist()))
            jar.writestr('fabric.mod.json', json.dumps({'entrypoints': {'voicechat': ['foo.Voice']}}))
            with self.assertRaisesRegex(ValueError, 'missing entrypoint foo.Voice'):
                artifacts.check_entrypoints(jar, 'fabric-26.1', set(jar.namelist()))

    def test_composed_boundaries(self):
        for current, other in [('forge', 'fabricmc'), ('neoforge', 'minecraftforge'), ('fabric', 'neoforged')]:
            with self.subTest(current=current):
                with self.assertRaisesRegex(ValueError, 'another loader'):
                    compose.validate(current, {'Layer.java': f'import net.{other}.api.Client;'}, {})
        with self.assertRaisesRegex(ValueError, 'missing mixin'):
            compose.validate('fabric', {}, {'client.mixins.json': json.dumps({
                'package': 'net.donila.friend.client.mixin', 'client': ['Absent']})})

    def test_routing(self):
        for path in ('tools/ports/compose.py', 'loaders/ports/build.gradle', 'tests/ports/AdapterAcceptance.java'):
            self.assertEqual(affected(path), set(), path)
        self.assertEqual(affected('adapters/bag/v121/Storage.java'),
                         {f'{loader}-1.21.1' for loader in LOADERS})


if __name__ == '__main__':
    unittest.main()
