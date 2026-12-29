"""Exercise the actual Java composition and mixin selection for each development target."""
import argparse
from contextlib import nullcontext
import hashlib
from pathlib import Path
import subprocess
import sys
import tempfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from ports import compose


def adapter_roots():
    root = compose.ROOT
    yield root / 'common' / compose.MAIN
    yield root / 'common/shared' / compose.MAIN
    yield from (root / 'modules' / mod / 'java' for mod in compose.MODULES)
    yield from root.glob('loaders/*-1.21.1/src/main/java')
    yield compose.MODERN / compose.MAIN
    yield from root.glob('adapters/ports/*/src/main/java')
    yield from root.glob('loaders/ports/*/*/src/main/java')
    for name, row in compose.TARGETS.items():
        if name.split('-', 1)[1].startswith(('1.21.', '26.')) and 'project' in row:
            yield from compose.bindings(row)


def shared_sources(roots, overlays):
    """Do not allow even identical copies of the direct Gradle inputs."""
    shared = {}
    for root in roots:
        for rel, path in compose.source_files(root).items():
            if rel in shared:
                raise ValueError(f'Duplicate shared source: {path} and {shared[rel]}')
            shared[rel] = path
    for root in set(overlays):
        for rel, path in compose.source_files(root).items():
            if rel in shared:
                raise ValueError(f'Adapter shadows shared source: {path} and {shared[rel]}')
    return {rel: compose.source_text(path) for rel, path in shared.items()}


def check(directory, names, syntax=None):
    parsed = set()
    neutral = shared_sources(compose.NEUTRAL, adapter_roots())
    errors = []
    for name in names:
        loader, version = name.split('-', 1)
        level = compose.patch(version)
        if level and level <= 5:
            base = None
        elif not level and int(version.split('.')[1]) <= 3:
            base = directory / ('release-' + '.'.join(version.split('.')[:2]))
        else:
            base = directory / 'fabric-port'
        try:
            java = compose.java_sources(loader, version, base)
            config = dict(compose.resources(loader, version))
            compose.validate(loader, java, config)
            for path, text in neutral.items():
                if java.get(path) != text:
                    raise ValueError(f'Port must not change shared gameplay in {path}')
            if syntax:
                for rel, text in java.items():
                    data = text.encode('utf-8')
                    digest = hashlib.sha256(data).digest()
                    if digest in parsed:
                        continue
                    parsed.add(digest)
                    dest = Path(syntax) / name / rel
                    dest.parent.mkdir(parents=True, exist_ok=True)
                    dest.write_bytes(data)
            print(f'CI_PORT_SOURCES_OK {name} ({len(java)} files)', flush=True)
        except (ValueError, KeyError, OSError) as exc:
            print(f'{name}: {exc}', file=sys.stderr, flush=True)
            errors.append(name)
    if errors:
        return 1
    if syntax:
        return subprocess.call(['java', '-Xmx1G', Path(__file__).with_name('SourceSyntax.java'), syntax])
    return 0


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--syntax', action='store_true', help='Parse each distinct Java source once with JDK 25')
    parser.add_argument('--dir', type=Path, default=compose.ROOT / 'loaders/ports/build/modern/generated/sources')
    parser.add_argument('targets', metavar='TARGET', nargs='*')
    args = parser.parse_args()
    targets = [name for name, row in compose.TARGETS.items() if row.get('project') == 'loaders/ports']
    unknown = set(args.targets) - set(targets)
    if unknown:
        parser.error(f'Not a development target: {sorted(unknown)}')
    with (tempfile.TemporaryDirectory() if args.syntax else nullcontext()) as tmp:
        sys.exit(check(args.dir, args.targets or targets, tmp))
