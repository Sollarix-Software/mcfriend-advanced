"""Rehearse release assembly with read-only CI credentials."""
from hashlib import file_digest
from pathlib import Path
import shutil
import sys

from release_assets import TARGETS, prepare, require


def digest(path):
    with path.open("rb") as stream:
        return file_digest(stream, "sha256").hexdigest()


def filename(target, version):
    loader, mc = target.split("-", 1)
    require(loader in TARGETS[mc], target)
    return f"mcfriend-{version}-{mc}-{loader}.jar"


def stage(target, version, source):
    directory = Path("candidate")
    directory.mkdir()
    jar = directory / filename(target, version)
    shutil.copyfile(source, jar)
    (directory / "sha256").write_text(digest(jar))


def check(version, revision):
    root = Path("incoming")
    targets = {f"candidate-{loader}-{mc}": f"{loader}-{mc}"
               for mc, loaders in TARGETS.items() for loader in loaders}
    require(set(p.name for p in root.iterdir()) == targets.keys(), "Unexpected or missing candidate builds")
    dist = Path("dist")
    dist.mkdir()
    report = []
    for folder, target in sorted(targets.items()):
        directory = root / folder
        name = filename(target, version)
        require({p.name for p in directory.iterdir()} == {name, "sha256"}, folder)
        jar = directory / name
        sha = digest(jar)
        require(sha == (directory / "sha256").read_text(), f"{name}: transfer checksum mismatch")
        jar.rename(dist / name)
        report.append(f"| `{name}` | `{sha}` |")
    prepare(dist, version, revision)
    print(f"### v{version} @ {revision}\n\n| JAR | SHA-256 |\n|---|---|")
    print(*report, sep="\n")


if __name__ == "__main__":
    {"stage": stage, "check": check}[sys.argv[1]](*sys.argv[2:])
