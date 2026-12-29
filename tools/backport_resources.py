"""Resolve backport pack layers for the Forge 1.16.5 remapper and packaged-JAR checks."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RULES = json.loads((ROOT / "common/legacy/backports.json").read_text(encoding="utf-8"))
BINDINGS = {mc: ROOT / "adapters/bindings" / rule["binding"] for mc, rule in RULES.items()}


def pack_files(mc):
    """Match gradle/backport-resources.gradle, including the old skin lookup paths."""
    rules = RULES[mc]
    common = ROOT / "common/src/main/resources"
    legacy = ROOT / "common/legacy/src/main/resources"
    overlay = BINDINGS[mc] / "src/main/resources"
    result = {}
    for layer in (common, legacy, overlay):
        if not layer.is_dir():
            raise FileNotFoundError(layer)
        for file in layer.rglob("*"):
            if not file.is_file():
                continue
            path = file.relative_to(layer).as_posix()
            if not path.startswith(("assets/", "data/")):
                continue
            if layer == common:
                if path in rules["exclude"]:
                    continue
                for prefix, destination in rules["renamePrefixes"].items():
                    if path.startswith(prefix):
                        path = destination + path[len(prefix):]
                        break
                if path in result:
                    raise ValueError(f"{mc}: two common resources map to {path}")
            if path in result and file.read_bytes() == result[path].read_bytes():
                raise ValueError(f"{mc}: redundant resource override: {file}")
            result[path] = file
    return result
