"""Cross-check a packaged mod against the matching vanilla client and sound index."""
import hashlib
import io
import json
from pathlib import Path
import re
import sys
import zipfile

# Client and asset index hashes from Mojang's version manifests. No sound downloads.
VANILLA = {
    "26.4.1": ("c51ee711a01fe08367403248f57ab6be85b372ac", "0ce67b61b37acccf33b9851b92095c2b8343f9a9", "36"),
    "1.21.1": ("30c73b1c5da787909b2f73340419fdf13b9def88", "c1feca4b523888876f22164a64feb377e463085f", "17"),
    "1.20.1": ("0c3ec587af28e5a785c0b4a7b8a30f9a8f78f838", "ef481936bccc3dc35f79e95357c2e5d8ea968935", "5"),
    "1.16.5": ("37fd3c903861eeff3bc24b71eed48f828b5269c8", "f3c4aa96e12951cd2781b3e1c0e8ab82bf719cf2", "1.16"),
}
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
from backport_resources import BINDINGS, pack_files

PORTS = {mc: BINDINGS.get(mc, ROOT / "common") / "src/main" for mc in VANILLA}


def java_roots(main):
    roots = [main / "java/net/donila/friend", ROOT / "common/gameplay/src/main/java/net/donila/friend", ROOT / "core/src/main/java/net/donila/friend"]
    if main != PORTS["1.16.5"]:
        roots.append(ROOT / "common/shared/src/main/java/net/donila/friend")
    return roots


def skill_source(main, name):
    for root in java_roots(main):
        path = root / "client/skills" / name
        if path.is_file():
            return path
    raise FileNotFoundError(f"{main}: missing skill source {name}")


def ui_literals(main):
    """Literal translation calls and static branch names/descriptions in this port."""
    calls = re.compile(r'\b(?:tr|Language\.translate)\((?:\w+,\s*)?"([^"\n]*[а-яА-ЯёЁ][^"\n]*)"\s*\)')
    keys = {key for java in java_roots(main) for source in java.rglob("*.java") for key in calls.findall(source.read_text(encoding="utf-8"))}
    # Includes row labels and TextRow tooltips. The single letter и is an ID prefix.
    for name in ("Branches.java", "BranchScreen.java"):
        source = skill_source(main, name).read_text(encoding="utf-8")
        # matches() takes a regex for the skill id, not a translated label.
        source = re.sub(r'\.matches\("[^"\n]*"\)', '', source)
        keys.update(key for key in re.findall(r'"([^"\n]*[а-яА-ЯёЁ][^"\n]*)"', source) if key != "и")
    return keys


def vanilla(mc):
    from cached_download import download_bytes

    client, index, name = VANILLA[mc]
    jar = download_bytes(f"https://piston-data.mojang.com/v1/objects/{client}/client.jar")
    assets = download_bytes(f"https://piston-meta.mojang.com/v1/packages/{index}/{name}.json")
    if hashlib.sha1(jar).hexdigest() != client or hashlib.sha1(assets).hexdigest() != index:
        raise ValueError(f"{mc}: unexpected vanilla download")
    with zipfile.ZipFile(io.BytesIO(jar)) as archive:
        return set(archive.namelist()) | {"assets/" + key for key in json.loads(assets)["objects"]}


def verify_backport(jar, mc, loader):
    """Check all pack files, not just paths referenced by the client code."""
    expected = pack_files(mc)
    if (loader, mc) == ("forge", "1.20.1"):
        # This source set is not part of the shared 1.20.1 resource overlay.
        source = ROOT / "loaders/forge-1.20.1/src/forge/resources"
        hub = [f"assets/mcfriend_hub/lang/{lang}.json" for lang in ("en_us", "ru_ru")]
        en, ru = (json.loads((source / path).read_bytes()) for path in hub)
        if not en or en.keys() != ru.keys() or not all(k.startswith("mcfriend.hub.") for k in en):
            raise ValueError(f"{mc}: inconsistent Forge Hub translations")
        # Apply the same exact path, duplicate and byte checks as for every other asset.
        expected.update({path: source / path for path in hub})
        tab = "assets/mcfriend_hub/font/tab.json"
        expected[tab] = source / tab
    actual = [name for name in jar.namelist() if name.startswith(("assets/", "data/"))
              and not name.endswith("/") and name != "assets/mcfriend/beta.txt"]
    if len(actual) != len(set(actual)):
        raise ValueError(f"{mc}: duplicate pack entries in JAR")
    mismatch = set(actual) ^ expected.keys()
    if mismatch:
        raise ValueError(f"{mc}: unexpected or missing pack entries: {sorted(mismatch)[:10]}")
    for path, source in expected.items():
        data = jar.read(path)
        # Fabric and Forge serialize the same merged translations with different indentation.
        if path.startswith("assets/mcfriend/lang/"):
            extra = BINDINGS[mc] / "lang-extra" / source.name
            if extra.is_file():
                values = json.loads(source.read_bytes())
                values.update(json.loads(extra.read_bytes()))
                if json.loads(data) != values:
                    raise ValueError(f"{mc}: incorrect merged translations in {path}")
                continue
        if data != source.read_bytes():
            raise ValueError(f"{mc}: packaged {path} differs from {source}")


def verify_client(jar, mc, resources, loader):
    if mc in BINDINGS:
        verify_backport(jar, mc, loader)
    base = "assets/mcfriend/"
    names = set(jar.namelist())
    ui = json.loads(jar.read(base + "lang/ui_en.json"))
    for key in sorted(ui_literals(PORTS[mc])):
        if not ui.get(key, "").strip() or ui[key] == key:
            raise ValueError(f"{mc}: missing English UI text for {key}")
    languages = [json.loads(jar.read(base + f"lang/{lang}.json")) for lang in ("en_us", "ru_ru")]
    if languages[0].keys() != languages[1].keys():
        raise ValueError(f"{mc}: different en_us and ru_ru keys")

    def check(origin, ref, folder, extension):
        namespace, _, path = ref.rpartition(":")
        resource = f"assets/{namespace or 'minecraft'}/{folder}/{path}.{extension}"
        if resource not in names and resource not in resources:
            raise ValueError(f"{mc}: {origin} references missing {resource}")

    for sprite in ("bar", "arrow_up", "arrow_down", "dot_0", "dot_1", "dot_2", "dot_3"):
        check("PointerHud", f"mcfriend:gui/glow/{sprite}", "textures", "png")
    for model in sorted(names):
        if not model.startswith(base + "models/") or not model.endswith(".json"):
            continue
        data = json.loads(jar.read(model))
        if "parent" in data:
            check(model, data["parent"], "models", "json")
        for texture in data.get("textures", {}).values():
            if not texture.startswith("#"):
                check(model, texture, "textures", "png")
    events = json.loads(jar.read(base + "sounds.json"))
    sounds = skill_source(PORTS[mc], "SkillSounds.java")
    for event in re.findall(r'McFriend\.id\("(skills\.[a-z_]+)"\)', sounds.read_text(encoding="utf-8")):
        if not events.get(event, {}).get("sounds"):
            raise ValueError(f"{mc}: missing skill sound event {event}")
    for folder in ("lines", "lines_en"):
        lines = jar.read(base + folder + "/friendship_purr.md").decode("utf-8").splitlines()
        phrases = [line for line in lines if re.match(r"^\d+\.", line)]
        if not phrases or any("[мурчит]" not in line for line in phrases):
            raise ValueError(f"{mc}: missing purr tag in {folder}")
    for event, definition in events.items():
        subtitle = definition.get("subtitle")
        if subtitle and any(not lang.get(subtitle) for lang in languages):
            raise ValueError(f"{mc}: missing subtitle {subtitle}")
        for sound in definition["sounds"]:
            if isinstance(sound, dict):
                if sound.get("type") == "event":
                    if sound["name"].startswith("mcfriend:") and sound["name"].split(":")[1] not in events:
                        raise ValueError(f"{mc}: missing event {sound['name']}")
                    continue
                sound = sound["name"]
            check(event, sound, "sounds", "ogg")
