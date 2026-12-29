"""Compile each Minecraft adapter against that release's own client and run its save contract."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools/ci'))
from cached_download import CURL

MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'
MAPPER = 'https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.11.1/tiny-remapper-0.11.1-fat.jar'
MAPPER_HASH = '428ef53500d45ba6656930ca851cb6b9a3cc91a66aa904946d6a51ac2bdc7a98'
LIBRARIES = {'gson', 'guava', 'failureaccess', 'authlib', 'brigadier', 'datafixerupper', 'logging',
             'netty-buffer', 'netty-codec', 'netty-codec-base', 'netty-common', 'netty-transport', 'fastutil', 'commons-lang3', 'joml', 'jspecify', 'slf4j-api'}
CACHE = Path(os.environ.get('MCFRIEND_PORT_CACHE', ROOT / 'build/ports/cache')).resolve()
TARGETS = json.loads((ROOT / 'targets.json').read_text(encoding='utf-8'))
VERSIONS = {name[7:]: row for name, row in TARGETS.items() if name.startswith(('fabric-1.21.', 'fabric-26.'))}


def download(url, digest, suffix, *, destination=None):
    """Use a content-addressed cache. Never trust a partial or stale download."""
    path = destination if destination is not None else CACHE / (digest + suffix)
    algorithm = 'sha256' if len(digest) == 64 else 'sha1'

    def valid(file):
        with file.open('rb') as stream:
            return hashlib.file_digest(stream, algorithm).hexdigest() == digest

    if path.is_file() and valid(path):
        return path
    path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=path.parent) as temporary:
        part = Path(temporary) / 'download'
        subprocess.run(CURL + [url, '-o', part], check=True)
        if not valid(part):
            raise ValueError(f'Checksum mismatch for {url}')
        part.replace(path)
    return path


def fetch(artifact, suffix='.jar'):
    return download(artifact['url'], artifact['sha1'], suffix)


def releases():
    index = json.loads(subprocess.check_output(CURL + [MANIFEST]))
    return {item['id']: item for item in index['versions'] if item['type'] == 'release'}


def release_info(version, entry):
    info = json.loads(fetch(entry, '.json').read_bytes())
    if info['id'] != version or info['javaVersion']['majorVersion'] != VERSIONS[version]['java']:
        raise ValueError(f'Wrong Minecraft or Java version for {version}')
    return info


def prefetch_loom(version):
    """Avoid Loom 1.20.2's concurrent client/server download failure on a cold runner."""
    info = release_info(version, releases()[version])
    home = Path(os.environ.get('GRADLE_USER_HOME') or Path.home() / '.gradle')
    directory = home / 'caches' / 'fabric-loom' / version
    for side in ('client', 'server'):
        artifact = info['downloads'][side]
        download(artifact['url'], artifact['sha1'], '.jar',
                 destination=directory / f'minecraft-{side}.jar')


def java_tool(level, name):
    home = os.environ.get(f'JAVA_HOME_{level}_X64') or os.environ.get('JAVA_HOME')
    return str(Path(home) / 'bin' / name) if home else name


def mapped_client(info, java, directory):
    files = info['downloads']
    client = fetch(files['client'])
    if 'client_mappings' not in files:
        return client
    mapping = fetch(files['client_mappings'], '.txt')
    mapper = download(MAPPER, MAPPER_HASH, '.jar')
    named = directory / 'named.jar'
    subprocess.run([java, '-Xmx1G', '-cp', mapper, ROOT / 'tools/ports/NamedClient.java',
                    client, mapping, named], check=True)
    return named


def verify(version, info, named=None):
    row = VERSIONS[version]
    level = row['java']
    java, javac = (java_tool(level, name) for name in ('java', 'javac'))
    native = [ROOT / 'adapters' / kind / profile / 'src/main/java' for kind, profile in row['adapters'].items()]
    sources = [file for path in native for file in sorted(path.rglob('*.java'))]
    sources += [ROOT / 'core/src/main/java/net/donila/friend/skills/SkillTag.java',
                ROOT / 'tests/nbt/NbtAcceptance.java', *sorted((ROOT / 'tests/ports').glob('*.java'))]
    with tempfile.TemporaryDirectory() as tmp:
        directory = Path(tmp)
        client = named or mapped_client(info, java, directory)
        jars = [a['downloads']['artifact'] for a in info['libraries']
                if a['name'].split(':')[1] in LIBRARIES and 'artifact' in a['downloads']]
        with ThreadPoolExecutor(max_workers=4) as pool:
            cp = os.pathsep.join(map(str, [client, *pool.map(fetch, jars)]))
        subprocess.run([javac, '--release', str(level), '-encoding', 'UTF-8', '-proc:none', '-classpath', cp,
                        '-d', directory, *sources], check=True)
        bag = 'values' if row['adapters']['bag'] == 'v26' else 'tag'
        subprocess.run([java, '-cp', str(directory) + os.pathsep + cp, 'AdapterAcceptance', bag, version],
                       cwd=directory, check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('versions', nargs='*', metavar='MC')
    parser.add_argument('--named-client', type=Path, help='Use an already mapped game JAR for one version')
    args = parser.parse_args()
    if args.named_client and len(args.versions) != 1:
        parser.error('--named-client needs exactly one version')
    missing = set(args.versions) - VERSIONS.keys()
    if missing:
        parser.error(f'No modern adapter profiles for {sorted(missing)}')
    available = releases()
    for version in args.versions or VERSIONS:
        print(f'Checking Minecraft {version}', flush=True)
        info = release_info(version, available[version])
        verify(version, info, args.named_client.resolve() if args.named_client else None)


if __name__ == '__main__':
    main()
