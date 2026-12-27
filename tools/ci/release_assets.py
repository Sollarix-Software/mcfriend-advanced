"""Verify the assembled release before touching GitHub. Requires Python 3.11+."""
import json
from pathlib import Path
import sys
import tomllib
import zipfile

HOME = "https://github.com/Sollarix-Software/mcfriend-advanced"
ICON = "assets/mcfriend/icon.png"
DESCRIPTION = "Друг, который живёт рядом, учится у тебя и растёт вместе с тобой. Бета."
TARGETS = {
    "1.21.1": {"fabric": 65, "forge": 65, "neoforge": 65},
    "1.20.1": {"forge": 61, "neoforge": 61},
    "1.16.5": {"fabric": 60, "forge": 52},
}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify(path, version, mc, loader):
    with zipfile.ZipFile(path) as jar:
        require(jar.testzip() is None and len(set(jar.namelist())) == len(jar.namelist()), path)
        require(jar.read(ICON).startswith(b'\x89PNG\r\n\x1a\n'), path)
        json.loads(jar.read("mcfriend.mixins.json"))
        if loader == "fabric":
            mod = json.loads(jar.read("fabric.mod.json"))
            require(mod["depends"]["minecraft"] == "~" + mc and mod["id"] == "mcfriend"
                    and mod["name"] == "Боря" and mod["authors"] == ["DoNila"]
                    and mod["license"] == "All-Rights-Reserved" and mod["icon"] == ICON
                    and mod["contact"]["issues"] == HOME + "/issues"
                    and mod["contact"]["homepage"] == HOME
                    and "net.donila.friend.fabric.McFriendFabric" in mod["entrypoints"]["main"], path)
            entry = "fabric/McFriendFabric"
        else:
            neo = loader == "neoforge" and mc == "1.21.1"
            file = "neoforge.mods.toml" if neo else "mods.toml"
            config = tomllib.loads(jar.read("META-INF/" + file).decode())
            mod, = config["mods"]
            deps = {d["modId"]: d["versionRange"] for d in config["dependencies"]["mcfriend"]}
            require(deps["minecraft"].startswith("[" + mc + ",")
                    and ("neoforge" if neo else "forge") in deps
                    and config["issueTrackerURL"] == HOME + "/issues"
                    and config["license"] == "All-Rights-Reserved"
                    and mod["modId"] == "mcfriend" and mod["displayName"] == "Боря"
                    and mod["authors"] == "DoNila" and mod["logoFile"] == ICON
                    and mod["displayURL"] == HOME
                    and mod["updateJSONURL"] == HOME + f"/releases/latest/download/updates-{loader}.json", path)
            entry = "neoforge/McFriendNeoForge" if neo else "forge/McFriendForge"
        require(mod["version"] == version and mod["description"].strip() == DESCRIPTION, path)
        require("net/donila/friend/" + entry + ".class" in jar.namelist(), path)
        for name in jar.namelist():
            if name.startswith("net/donila/") and name.endswith(".class"):
                header = jar.read(name)[:8]
                require(header[:4] == b"\xca\xfe\xba\xbe" and int.from_bytes(header[6:], "big")
                        == TARGETS[mc][loader], f"{path}: {name}")


def feeds(version):
    if "-" in version:
        return {}
    result = {}
    for loader in ("forge", "neoforge"):
        data = {"homepage": HOME + "/releases", "promos": {}}
        for mc, loaders in TARGETS.items():
            if loader in loaders:
                data[mc] = {version: HOME + "/releases/tag/v" + version}
                for channel in ("latest", "recommended"):
                    data["promos"][f"{mc}-{channel}"] = version
        result[f"updates-{loader}.json"] = data
    return result


def prepare(directory, version):
    expected = {f"mcfriend-{version}-{mc}-{loader}.jar": (mc, loader)
                for mc, loaders in TARGETS.items() for loader in loaders}
    actual = {p.name for p in directory.iterdir()}
    require(actual == expected.keys(), f"Unexpected or missing assets: {actual ^ expected.keys()}")
    for name, (mc, loader) in expected.items():
        verify(directory / name, version, mc, loader)
    for name, data in feeds(version).items():
        (directory / name).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    prepare(Path(sys.argv[1]), sys.argv[2])
