"""Verify exact-version development JARs without changing release eligibility."""
import hashlib
import json
from pathlib import Path
import shutil
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools/ci'))
from release_assets import REGISTRY, require, verify


def targets():
    return {name: row for name, row in REGISTRY.items()
            if name.split('-', 1)[1].startswith(('1.21.', '26.')) and 'project' in row}


def version():
    return next(line.split('=', 1)[1].strip()
                for line in (ROOT / 'version.properties').read_text(encoding='utf-8').splitlines()
                if line.startswith('mod_version='))


def filename(target, mod_version):
    loader, game = target.split('-', 1)
    return f'mcfriend-{mod_version}-{game}-{loader}.jar'


def output(target, mod_version):
    row = targets()[target]
    directory = ROOT / row['project'] / 'build'
    if row['project'] == 'loaders/ports':
        directory /= target
    name = f'mcfriend-{mod_version}.jar' if target.endswith('-1.21.1') else filename(target, mod_version)
    return directory / 'libs' / name


def check_entrypoints(jar, target, names):
    def check_class(name):
        require(name.replace('.', '/') + '.class' in names, f'{target}: missing entrypoint {name}')

    if 'waila_plugins.json' in names:
        for plugin in json.loads(jar.read('waila_plugins.json')).values():
            for entry in plugin['entrypoints'].values():
                check_class(entry)
    if target.startswith('fabric-'):
        for entries in json.loads(jar.read('fabric.mod.json'))['entrypoints'].values():
            for entry in entries:
                check_class((entry if isinstance(entry, str) else entry['value']).split('::')[0])


def check(path, target, mod_version):
    loader, game = target.split('-', 1)
    verify(path, mod_version, game, loader)
    with zipfile.ZipFile(path) as jar:
        descriptors = {
            'fabric': 'fabric.mod.json',
            'forge': 'META-INF/mods.toml',
            'neoforge': 'META-INF/neoforge.mods.toml',
        }
        names = set(jar.namelist())
        require(names.intersection(descriptors.values()) == {descriptors[loader]},
                f'{target}: mixed loader metadata')
        require('mcfriend.client.mixins.json' in names, f'{target}: missing client mixins')
        platform = ('net/minecraft/', 'net/neoforged/', 'net/minecraftforge/', 'net/fabricmc/')
        require(not any(n.startswith(platform) and n.endswith('.class') for n in names),
                f'{target}: game or loader classes were bundled in the mod')
        for other in descriptors.keys() - {loader}:
            require(not any(n.startswith(f'net/donila/friend/{other}/') for n in names),
                    f'{target}: contains {other} classes')
        check_entrypoints(jar, target, names)


def collect(directory, target, mod_version):
    source = output(target, mod_version)
    check(source, target, mod_version)
    dest = directory / filename(target, mod_version)
    shutil.copyfile(source, dest)
    with dest.open('rb') as stream:
        digest = hashlib.file_digest(stream, 'sha256').hexdigest()
    with (directory / 'SHA256SUMS').open('a', encoding='utf-8') as report:
        report.write(f'{digest}  {dest.name}\n')
    print('CI_PORT_JAR_OK', target, dest.name, flush=True)
