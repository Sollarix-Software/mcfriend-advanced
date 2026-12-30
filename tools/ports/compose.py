"""Compose one development tree. Native bindings are selected whole, never rewritten."""
from __future__ import annotations

import argparse
import json
from functools import cache, lru_cache
from pathlib import Path
import shutil
import sys

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
from ports import events, v121early, v121late

TARGETS = json.loads((ROOT / 'targets.json').read_text(encoding='utf-8'))
MODERN = ROOT / 'loaders/fabric-26.4.1'
MAIN = Path('src/main/java')
PKG = 'net/donila/friend/'
MODULES = ('api/src/main', 'impostor/modern', 'carryon/modern', 'boats/modern', 'dynamictrees/modern', 'delight', 'exposure',
           'patpat/modern', 'handlight/modern', 'pingwheel', 'recovery', 'adastra/modern', 'emotecraft/modern',
           'create', 'combat/modern', 'simplevoice/modern', 'plasmovoice/modern')
RESOURCE_FORMATS = {
    '1.21.2': 42, '1.21.3': 42, '1.21.4': 46, '1.21.5': 55, '1.21.6': 63,
    '1.21.7': 64, '1.21.8': 64, '1.21.9': [69, 0], '1.21.10': [69, 0], '1.21.11': [75, 0],
    '26.1': [84, 0], '26.1.1': [84, 0], '26.1.2': [84, 0], '26.2': [88, 0],
    '26.3': [97, 1], '26.4': [104, 0], '26.4.1': [104, 0],
}


def patch(version):
    return int(version.split('.')[-1]) if version.startswith('1.21.') else None


def bindings(row):
    return [ROOT / 'adapters' / kind / profile / MAIN for kind, profile in row['adapters'].items()]


@cache
def source_files(folder):
    if not folder.is_dir():
        raise ValueError(f'Missing source folder {folder}')
    return {path.relative_to(folder).as_posix(): path for path in sorted(folder.rglob('*.java'))}


@cache
def source_text(path):
    return path.read_text(encoding='utf-8')


NEUTRAL = (ROOT / 'core' / MAIN, ROOT / 'common/gameplay' / MAIN, ROOT / 'modules/impostor/shared/java')


def inputs(loader, version, base):
    level = patch(version)
    roots = list(NEUTRAL)
    if level is not None and level <= 5:
        roots.extend((ROOT / 'common' / MAIN, ROOT / 'common/shared' / MAIN))
        roots.extend(ROOT / 'modules' / mod / 'java' for mod in MODULES
                     if loader != 'forge' or mod != 'plasmovoice/modern')
    else:
        if not base or not (base / PKG / 'entity/BoryaEntity.java').is_file():
            raise ValueError(f'{version} requires the prepared modern source tree')
        roots.append(base)
    if base is None or loader != 'fabric':
        roots.append(ROOT / f'loaders/{loader}-1.21.1' / MAIN)
    files = {}
    for folder in roots:
        for rel, file in source_files(folder).items():
            if loader == 'forge' and rel == PKG + 'module/voice/McFriendPlasmoVoice.java':
                continue
            if folder == base and loader != 'fabric' and rel.startswith(PKG + 'fabric/'):
                continue
            if rel in files:
                raise ValueError(f'Duplicate source {rel}: {file} and {files[rel]}')
            files[rel] = file
    if level is not None and level <= 5:
        for rel in v121early.BASE_26:
            files[PKG + rel] = MODERN / MAIN / PKG / rel
    return files


def optional(rel, text):
    # These three providers need loader-specific mod API releases.
    if rel in (PKG + 'fabric/LootrPort.java', PKG + 'neoforge/DelightKitchen.java', PKG + 'neoforge/JadeNeoPlugin.java'):
        return None
    if rel == PKG + 'fabric/McFriendFabric.java':
        start = text.find('        if (Platform.get().isModLoaded("lootr")) {')
        if start != -1:
            stop = text.index('        if (Platform.get().isModLoaded("plasmovoice"))', start)
            text = text[:start] + text[stop:]
    if rel == PKG + 'neoforge/McFriendNeoForge.java':
        text = text.replace('        if (platform.isModLoaded("farmersdelight")) DelightKitchen.register();', '')
    return text


@lru_cache(maxsize=2400)
def minecraft_api(rel, text, version):
    # The vanilla API is identical across loaders of the same patch.
    adapter = v121early if patch(version) <= 5 else v121late
    return adapter.adapt(rel, text, version)


def java_sources(loader, version, base):
    level = patch(version)
    java = {}
    for rel, file in inputs(loader, version, base).items():
        if any(file.is_relative_to(folder) for folder in NEUTRAL):
            java[rel] = source_text(file)
            continue
        text = optional(rel, source_text(file))
        if text is not None and level is not None:
            text = minecraft_api(rel, text, version)
        if text is not None and loader != 'fabric':
            text = events.adapt(rel, text, level)
            if text is not None:
                text = events.loader_api(rel, text, version, level)
        if text is not None:
            java[rel] = text
    if level is not None:
        for n in range(2 if level <= 5 else 6, level + 1):
            for root in (ROOT / 'adapters/ports', ROOT / 'loaders/ports' / loader):
                folder = root / f'v121{n}' / MAIN
                for file in folder.rglob('*.java'):
                    if file.name == 'ForgeHud.java' and level not in (6, 7):
                        continue
                    java[file.relative_to(folder).as_posix()] = file.read_text(encoding='utf-8')
    events.install(java, loader, version, level)
    for folder in bindings(TARGETS[f'{loader}-{version}']):
        for file in folder.rglob('*.java'):
            rel = file.relative_to(folder).as_posix()
            if rel in java:
                raise ValueError(f'Native adapter shadowed by port sources: {rel}')
            java[rel] = file.read_text(encoding='utf-8')
    return java


def pack(version):
    fmt = RESOURCE_FORMATS[version]
    data = {'description': 'mcfriend resources'}
    if isinstance(fmt, int):
        data['pack_format'] = fmt
    else:
        data.update(min_format=fmt, max_format=fmt)
    return {'pack': data}


def metadata(loader, version):
    source = ROOT / f'loaders/{loader}-1.21.1/src/main/resources'
    row = TARGETS[f'{loader}-{version}']
    dependency = row['loaderVersion']
    if loader == 'fabric':
        config = json.loads((source / 'fabric.mod.json').read_text(encoding='utf-8'))
        config['entrypoints'].pop('jade', None)
        config['depends'].update(minecraft=version, java='>=' + str(row['java']), fabricloader='>=' + dependency)
        return 'fabric.mod.json', json.dumps(config, indent=2, ensure_ascii=False)
    filename = 'META-INF/' + ('neoforge.mods.toml' if loader == 'neoforge' else 'mods.toml')
    text = (source / filename).read_text(encoding='utf-8')
    text = text.replace('[1.21.1]', f'[{version}]')
    if loader == 'forge':
        major = dependency.split('.')[0]
        text = text.replace('loaderVersion = "[52,)"', f'loaderVersion = "[{major},)"')
        text = text.replace('[52,)', f'[{dependency},)')
    else:
        text = text.replace('[21.1.0,)', f'[{dependency},)')
    return filename, text


def resources(loader, version):
    folder = ROOT / f'loaders/{loader}-1.21.1/src/main/resources'
    level = patch(version)
    filename, text = metadata(loader, version)
    yield filename, text
    if loader != 'fabric':
        yield 'pack.mcmeta', json.dumps(pack(version), indent=2)
    for filename in ['mcfriend.mixins.json', 'mcfriend.client.mixins.json']:
        data = json.loads((folder / filename).read_text(encoding='utf-8'))
        if 'mixins' in data and loader == 'neoforge' and version in ('26.4', '26.4.1'):
            data['mixins'].append('RegistryUnfreeze')
        if 'client' in data:
            data['client'].remove('ModelHeads')
            if level is None or level >= 6:
                data['client'].extend(['GuiStateAccess', 'SkillItemState', 'SkillItemAtlas', 'CompanionRenderer'])
            if level == 5:
                data['client'].append('PreviewTarget')
            if (level and level >= 6) or version.startswith(('26.1', '26.2', '26.3')):
                data['client'].append('GuiPipelineAccess')
            data['client'].extend(events.mixins(loader, level))
            if level is None and int(version.split('.')[1]) <= 2:
                data['client'].append('WindowInterpolation')
            if level is None and int(version.split('.')[1]) >= 3:
                data['client'].extend(['WindowSwing', 'WindowSwingValues'])
        yield filename, json.dumps(data, indent=2)


def validate(loader, java, configs):
    # Check the final tree, after all overlays. A clean input directory alone
    # does not rule out a dependency introduced by a generator.
    packages = {'fabric': 'net.fabricmc.', 'forge': 'net.minecraftforge.', 'neoforge': 'net.neoforged.'}
    forbidden = tuple(prefix for key, package in packages.items() if key != loader
                      for prefix in (package, 'net.donila.friend.' + key + '.'))
    for path, source in java.items():
        for prefix in forbidden:
            if prefix in source:
                raise ValueError(f'{path} imports another loader: {prefix}')
    for path, source in configs.items():
        if path.endswith('.mixins.json'):
            config = json.loads(source)
            for name in config.get('client', []) + config.get('mixins', []):
                rel = (config['package'] + '.' + name).replace('.', '/') + '.java'
                if rel not in java:
                    raise ValueError(f'{path} references missing mixin {rel}')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('target', choices=[t for t, row in TARGETS.items() if row.get('project') == 'loaders/ports'])
    parser.add_argument('--base', type=Path)
    parser.add_argument('--direct-shared', action='store_true',
                        help='Gradle compiles the neutral sources directly')
    args = parser.parse_args()
    loader, version = args.target.split('-', 1)
    output = ROOT / 'loaders/ports/build' / args.target / 'generated/port'
    java = java_sources(loader, version, args.base)
    configs = dict(resources(loader, version))
    validate(loader, java, configs)
    if args.direct_shared:
        for folder in NEUTRAL:
            for path in source_files(folder):
                if java.pop(path) != source_text(source_files(folder)[path]):
                    raise ValueError(f'Port overrides shared gameplay: {path}')
    if output.exists():
        shutil.rmtree(output)
    for kind, tree in [('java', java), ('resources', configs)]:
        for path, text in tree.items():
            dest = output / kind / path
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_text(text, encoding='utf-8')
    print(f'{args.target}: prepared {len(java)} Java files in {output}')


if __name__ == '__main__':
    main()
