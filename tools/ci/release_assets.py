"""Verify the assembled release before touching GitHub. Requires Python 3.11+."""
import hashlib
import json
import re
from pathlib import Path
import sys
import tomllib
import zipfile

HOME = "https://github.com/Sollarix-Software/mcfriend-advanced"
ICON = "assets/mcfriend/icon.png"
DESCRIPTION = "Друг, который живёт рядом, учится у тебя и растёт вместе с тобой. Бета."
REGISTRY = json.loads((Path(__file__).resolve().parents[2] / "targets.json").read_text(encoding="utf-8"))
TARGETS = {}
for target, row in REGISTRY.items():
    if row["status"] == "stable":
        loader_id, minecraft = target.split("-", 1)
        TARGETS.setdefault(minecraft, {})[loader_id] = 44 + row["java"]


def require(condition, message):
    if not condition:
        raise ValueError(message)


def publication_targets(version):
    """Use one inventory for builds, validation, update feeds and both storefronts."""
    match = re.fullmatch(r"([0-9]+)\.([0-9]+)\.([0-9]+)(?:-[0-9A-Za-z.]+)?", version)
    require(match, f"Invalid release version: {version}")
    current = tuple(map(int, match.groups())) >= (1, 1, 1)
    # Storefront retries must match immutable releases, even after new ports land.
    games = {"1.16.5", "1.20.1", "1.21.1"}
    if current or version == "1.1.0-rc.2":
        games.update(f"1.21.{n}" for n in range(2, 12))
        games.update(("26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4", "26.4.1"))
    required = {f"{loader}-{game}" for game in games for loader in ("fabric", "forge", "neoforge")}
    required.difference_update({"neoforge-1.16.5", "forge-1.21.2"})
    if current:
        selected = {name: row for name, row in REGISTRY.items()
                    if row["status"] in {"stable", "adapters", "experimental"}}
        require(required <= selected.keys(), f"Missing release builds: {sorted(required - selected.keys())}")
        for name, row in selected.items():
            require("project" in row, f"Missing project for {name}")
        return selected

    selected = {name: row for name, row in REGISTRY.items() if name in required}
    require(selected.keys() == required, "Incomplete historical inventory")
    if re.fullmatch(r"1\.0\.[0-4](?:-.*)?", version):
        selected.pop("neoforge-1.20.1")
        selected.pop("forge-1.16.5")
    if version.startswith("1.0.") or version == "1.1.0-rc.1":
        selected.pop("fabric-1.20.1")
    return selected


def build_matrix(version):
    selected = publication_targets(version)
    require(selected["forge-1.16.5"].get("pipeline"), "Missing Forge 1.16.5 pipeline")
    result = []
    for name, row in selected.items():
        if name == "forge-1.16.5":
            continue
        loader, mc = name.split("-", 1)
        result.append(dict(target=name, dir=row["project"], asset_suffix=f"{mc}-{loader}",
                           loader=loader, modern=mc.startswith(("1.21.", "26.")),
                           gradle=row.get("gradle", "")))
    return result


def publish_targets(tag):
    require(tag.startswith("v"), "Expected a v-prefixed release tag")
    for name, row in publication_targets(tag[1:]).items():
        loader, mc = name.split("-", 1)
        print(f"{mc}-{loader} {mc} {loader} {row['java']}")


def verify_refmaps(jar, mc, loader):
    """Check remapping data in the packaged JAR, including cache-restored outputs."""
    names = set(jar.namelist())
    required = set()
    if mc == "1.20.1" or (loader == "fabric" and mc in {"1.16.5", "1.21.1"}):
        required.update(("mcfriend.mixins.json",
                         "mcfriend-client.mixins.json" if mc == "1.16.5" else "mcfriend.client.mixins.json"))
    require(required <= names, f"{jar.filename}: missing mixin configuration {required - names}")
    maps = {}
    for resource in sorted(name for name in names if name.endswith("mixins.json")):
        config = json.loads(jar.read(resource))
        if resource not in required and "refmap" not in config:
            continue
        ref = config.get("refmap")
        require(isinstance(ref, str) and ref in names, f"{jar.filename}: {resource} has missing refmap {ref!r}")
        if ref not in maps:
            maps[ref] = json.loads(jar.read(ref))
            mappings = maps[ref].get("mappings")
            require(isinstance(mappings, dict) and mappings, f"{jar.filename}: empty mappings in {ref}")
    return maps


def verify(path, version, mc, loader, *, check_client=False):
    target = REGISTRY[f"{loader}-{mc}"]
    require("project" in target, f"Unimplemented target: {loader}-{mc}")
    with zipfile.ZipFile(path) as jar:
        if check_client:
            from client_assets import vanilla, verify_client
            verify_client(jar, mc, vanilla(mc), loader)
        from shared_classes import verify_classes, verify_story_boundary
        names = set(jar.namelist())
        verify_classes(names, target)
        verify_story_boundary(jar)
        require(jar.testzip() is None and len(names) == len(jar.namelist()), path)
        require(jar.read(ICON).startswith(b'\x89PNG\r\n\x1a\n'), path)
        # BedPawRenderer draws directly. A block sprite here disables atlas mipmaps.
        require("assets/mcfriend/textures/block/borya_paw.png" not in names, path)
        require(jar.read("assets/mcfriend/textures/entity/borya_paw.png").startswith(b"\x89PNG\r\n\x1a\n"), path)
        require("mcfriend.mixins.json" in names, f"{path}: missing common mixin configuration")
        refmaps = verify_refmaps(jar, mc, loader)
        if mc == "1.20.1":
            client = json.loads(jar.read("mcfriend.client.mixins.json"))
            require("PlayerInfoTextures" in client["client"], f"{path}: tab skin accessor is not registered")
            refmap = refmaps[client["refmap"]]
            accessor = "net/donila/friend/client/mixin/PlayerInfoTextures"
            fields = refmap["mappings"].get(accessor, {})
            for field, descriptor in (("pendingTextures", ":Z"), ("textureLocations", ":Ljava/util/Map;")):
                require(fields.get(field, "").endswith(descriptor), f"{path}: missing mapping for {accessor}.{field}")
            if loader in ("forge", "neoforge"):
                entrypoint = "net/donila/friend/forge/McFriendEntrypoint.class"
                require(entrypoint in names, f"{path}: missing {entrypoint}")
                forge = b"(Lnet/minecraftforge/fml/javafmlmod/FMLJavaModLoadingContext;)V" in jar.read(entrypoint)
                require(forge == (loader == "forge"), f"{path}: wrong 1.20.1 loader entrypoint")
                for item in ("mcfriend.tacz-forge.mixins.json", "net/donila/friend/forge/TaczBoryaAmmoSlots.class",
                             "net/donila/friend/forge/mixin/TaczAmmoCapability.class"):
                    require((item in names) == forge, f"{path}: unexpected loader contents for {item}")
        for resource in sorted(name for name in names if name.endswith("mixins.json")):
            config = json.loads(jar.read(resource))
            classes = [config["package"] + "." + mixin for side in ("mixins", "client", "server")
                       for mixin in config.get(side, [])]
            if "plugin" in config:
                classes.append(config["plugin"])
            for name in classes:
                require(name.replace(".", "/") + ".class" in names, f"{path}: {resource} references missing {name}")
        # Check each assembled port independently. Source-set overlays can replace
        # a complete dictionary or point a vanilla model at a missing resource.
        ui = json.loads(jar.read("assets/mcfriend/lang/ui_en.json"))
        for key in ("Мешок II", "Мешок III", "Строительство I", "Строительство II"):
            require(ui.get(key, "").strip() and ui[key] != key, f"{path}: missing English label for {key}")
        model = json.loads(jar.read("assets/mcfriend/models/item/gauge.json"))
        require(model["textures"]["layer0"] == "minecraft:item/clock_00", f"{path}: invalid gauge texture")
        sounds = json.loads(jar.read("assets/mcfriend/sounds.json"))
        if mc == "1.16.5":
            require("net/donila/friend/shim/SectionCopy.class" in names, f"{path}: missing server section copy")
            # OptionalMixins adds these dynamically when the corresponding mod is present.
            for name in ("module/FriendModules", "module/carryon/CarryOnModule", "module/patpat/PatPatModule",
                         "mixin/CarryOnPickup", "mixin/CarryOnCapture", "mixin/PatPatReaction"):
                require(f"net/donila/friend/{name}.class" in names, f"{path}: missing legacy class {name}")
            require(sounds["skills.amethyst"]["sounds"] == ["minecraft:random/glass1", "minecraft:random/glass2"],
                    f"{path}: expected legacy skill sounds")
        for event, definition in sounds.items():
            for sound in definition["sounds"]:
                if isinstance(sound, dict):
                    if sound.get("type") == "event":
                        continue
                    sound = sound["name"]
                if sound.startswith("mcfriend:"):
                    resource = "assets/mcfriend/sounds/" + sound.split(":", 1)[1] + ".ogg"
                    require(resource in names, f"{path}: {event} references missing {resource}")
        if loader == "fabric":
            mod = json.loads(jar.read("fabric.mod.json"))
            constraint = mc if target.get("exactMinecraft") or target["status"] == "experimental" else "~" + mc
            require(mod["depends"]["minecraft"] == constraint and mod["id"] == "mcfriend"
                    and mod["name"] == "Боря" and mod["authors"] == ["DoNila"]
                    and mod["license"] == "All-Rights-Reserved" and mod["icon"] == ICON
                    and mod["contact"]["issues"] == HOME + "/issues"
                    and mod["contact"]["homepage"] == HOME
                    and "net.donila.friend.fabric.McFriendFabric" in mod["entrypoints"]["main"], path)
            entry = "fabric/McFriendFabric"
        else:
            neo = loader == "neoforge" and mc != "1.20.1"
            file = "neoforge.mods.toml" if neo else "mods.toml"
            config = tomllib.loads(jar.read("META-INF/" + file).decode())
            mod, = config["mods"]
            deps = {d["modId"]: d["versionRange"] for d in config["dependencies"]["mcfriend"]}
            minecraft = deps["minecraft"]
            require((minecraft == f"[{mc}]" if target.get("exactMinecraft") else minecraft.startswith("[" + mc + ","))
                    and ("neoforge" if neo else "forge") in deps
                    and config["issueTrackerURL"] == HOME + "/issues"
                    and config["license"] == "All-Rights-Reserved"
                    and mod["modId"] == "mcfriend" and mod["displayName"] == "Боря"
                    and mod["authors"] == "DoNila" and mod["logoFile"] == ICON
                    and mod["displayURL"] == HOME
                    and mod["updateJSONURL"] == HOME + f"/releases/latest/download/updates-{loader}.json", path)
            entry = "neoforge/McFriendNeoForge" if neo else "forge/McFriendForge"
        require(mod["version"] == version and mod["description"].strip() == DESCRIPTION, path)
        require("net/donila/friend/" + entry + ".class" in names, path)
        for name in names:
            if name.startswith("net/donila/") and name.endswith(".class"):
                header = jar.read(name)[:8]
                require(header[:4] == b"\xca\xfe\xba\xbe" and int.from_bytes(header[6:], "big")
                        == 44 + target["java"], f"{path}: {name}")


def feeds(version, targets=None):
    if "-" in version:
        return {}
    if targets is None:
        targets = publication_targets(version)
    result = {}
    for loader in ("forge", "neoforge"):
        data = {"homepage": HOME + "/releases", "promos": {}}
        for target in targets:
            target_loader, mc = target.split("-", 1)
            if loader == target_loader:
                data[mc] = {version: HOME + "/releases/tag/v" + version}
                for channel in ("latest", "recommended"):
                    data["promos"][f"{mc}-{channel}"] = version
        result[f"updates-{loader}.json"] = data
    return result


def verify_revision(directory, names, expected=None):
    revisions = set()
    for name in names:
        with zipfile.ZipFile(directory / name) as jar:
            revision = jar.read("assets/mcfriend/beta.txt").decode("utf-8").strip()
        require(re.fullmatch(r"[a-f0-9]{40}", revision), f"{name}: invalid build revision")
        revisions.add(revision)
    require(len(revisions) == 1, f"Mixed build revisions: {sorted(revisions)}")
    if expected is not None:
        require(revisions == {expected}, f"Expected {expected}, got {sorted(revisions)}")


def prepare(directory, version, revision=None, *, publication=False):
    # The regular CI candidate job still exercises the stable projects only.
    targets = (publication_targets(version) if publication else
               {name for name, row in REGISTRY.items() if row["status"] == "stable"})
    expected = {}
    for target in targets:
        loader, mc = target.split("-", 1)
        expected[f"mcfriend-{version}-{mc}-{loader}.jar"] = (mc, loader)
    actual = {p.name for p in directory.iterdir()}
    if publication:
        signatures = {f"{mc}-{loader}.sha256": name for name, (mc, loader) in expected.items()}
        require(actual == expected.keys() | signatures.keys(),
                f"Unexpected or missing release files: {actual ^ (expected.keys() | signatures.keys())}")
        for signature, name in signatures.items():
            with (directory / name).open("rb") as stream:
                digest = hashlib.file_digest(stream, "sha256").hexdigest()
            require((directory / signature).read_text().splitlines() == [f"{digest}  {name}"],
                    f"{name}: transfer checksum mismatch")
        for signature in signatures:
            (directory / signature).unlink()
        actual = {p.name for p in directory.iterdir()}
    require(actual == expected.keys(), f"Unexpected or missing assets: {actual ^ expected.keys()}")
    verify_revision(directory, expected, revision)
    for name, (mc, loader) in expected.items():
        verify(directory / name, version, mc, loader)
    for name, data in feeds(version, targets).items():
        (directory / name).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    if sys.argv[1] == "--publish-targets":
        publish_targets(sys.argv[2])
    elif sys.argv[1] == "--matrix":
        print(json.dumps(build_matrix(sys.argv[2]), separators=(",", ":")))
    elif sys.argv[1] == "--verify-dist":
        prepare(Path(sys.argv[2]), sys.argv[3], sys.argv[4], publication=True)
    else:
        prepare(Path(sys.argv[1]), sys.argv[2], *sys.argv[3:])
