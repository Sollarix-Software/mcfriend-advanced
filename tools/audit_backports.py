"""Compare Java paths, not features. Optionally check packaged backports for one or both versions."""
import argparse
import csv
from io import BytesIO
import json
from pathlib import Path
from zipfile import ZipFile

from ci.shared_classes import verify_classes

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = "net/donila/friend/"
VERSIONS = {
    "1.21.1": "common",
    "1.20.1": "versions/forge-1.20.1/common",
    "1.16.5": "versions/1.16.5/common",
}


def sources(folder):
    base = ROOT / folder / "src/main/java" / PACKAGE
    result = {p.relative_to(base).as_posix(): p for p in base.rglob("*.java")}
    if not result:
        raise ValueError(f"No sources in {base}")
    return result


def compare(reference, port, key):
    if key not in port:
        return "—"
    if key not in reference:
        return "Только в порте"
    if reference[key] == port[key]:
        return "Общий файл"
    if reference[key].read_bytes() == port[key].read_bytes():
        return "Точная копия"
    return "Отдельная реализация"


def packages(archive, versions=("1.16.5", "1.20.1")):
    targets = json.loads((ROOT / "targets.json").read_text(encoding="utf-8"))
    rows = {}
    with ZipFile(archive) as bundle:
        for name, target in targets.items():
            loader, version = name.split("-", 1)
            if version not in versions or "project" not in target:
                continue
            matches = [p for p in bundle.namelist() if p.endswith(f"-{version}-{loader}.jar")]
            if len(matches) != 1:
                raise ValueError(f"Expected one JAR for {name}, found {matches}")
            with ZipFile(BytesIO(bundle.read(matches[0]))) as jar:
                verify_classes(jar.namelist(), target)
                rows[name] = {p[len(PACKAGE):-6] + ".java" for p in jar.namelist()
                              if p.startswith(PACKAGE) and p.endswith(".class") and "$" not in p}
    return rows


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", type=Path, help="ZIP with *-VERSION-LOADER.jar entries")
    parser.add_argument("--out", type=Path, default=ROOT / "build/backport-audit.csv")
    parser.add_argument("--archive-version", choices=["1.16.5", "1.20.1"],
                        help="Check all loaders of one version only. By default verify both backports.")
    args = parser.parse_args()
    if args.archive_version and not args.archive:
        parser.error("--archive-version requires --archive")
    base = sources("core") | sources("common/gameplay")
    modern = sources("common/shared")
    trees = {}
    for version, root in VERSIONS.items():
        local = sources(root)
        trees[version] = base | ({} if version == "1.16.5" else modern) | local
        print(version, "local", len(local), "total", len(trees[version]))
    reference = trees.pop("1.21.1")
    jars = {}
    if args.archive:
        jars = packages(args.archive, [args.archive_version]) if args.archive_version else packages(args.archive)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    with args.out.open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["Путь в пакете", "Исходник 1.21.1", *trees, *jars])
        for key in sorted(set(reference).union(*trees.values())):
            path = reference[key].relative_to(ROOT).as_posix() if key in reference else "—"
            writer.writerow([key, path, *(compare(reference, port, key) for port in trees.values()),
                             *("Есть" if key in jar else "—" for jar in jars.values())])
    print(args.out)


if __name__ == "__main__":
    main()
