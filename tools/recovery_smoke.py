"""Boot the built mod with each optional recovery backend on a CI server."""

import argparse
import hashlib
import json
import shutil
import subprocess
import time
import urllib.parse
import urllib.request
from pathlib import Path


MODS = {
    "neoforge": {"playerrevive": "2.1.3", "gravestone-mod": "neoforge-1.21.1-1.0.40", "corpse": "neoforge-1.21.1-1.1.22"},
    "forge": {"playerrevive": "2.0.31", "gravestone-mod": "forge-1.20.1-1.0.35", "corpse": "forge-1.20.1-1.0.23"},
}


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "Sollarix-Software/mcfriend-advanced CI"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return response.read()


def install(loader, game, version, root):
    if loader == "neoforge":
        maven = "https://maven.neoforged.net/releases"
        artifact = f"net/neoforged/neoforge/{version}/neoforge-{version}"
    else:
        maven = "https://maven.minecraftforge.net"
        artifact = f"net/minecraftforge/forge/{game}-{version}/forge-{game}-{version}"
    installer = root / "installer.jar"
    installer.write_bytes(fetch(f"{maven}/{artifact}-installer.jar"))
    subprocess.run(["java", "-jar", installer.name, "--installServer"], cwd=root, check=True, timeout=300)


def download_mod(slug, wanted, loader, game, cache):
    filters = urllib.parse.urlencode({"loaders": json.dumps([loader]), "game_versions": json.dumps([game])})
    versions = json.loads(fetch(f"https://api.modrinth.com/v2/project/{slug}/version?{filters}"))
    version = next((entry for entry in versions if entry["version_number"] == wanted), None) if wanted else next(
        (entry for entry in versions if entry["version_type"] == "release"), None
    )
    if version is None:
        raise RuntimeError(f"No {slug} {wanted or 'release'} for {loader} {game}")
    primary = next(file for file in version["files"] if file["primary"])
    data = fetch(primary["url"])
    if hashlib.sha512(data).hexdigest() != primary["hashes"]["sha512"]:
        raise RuntimeError(f"Incorrect SHA-512 for {slug} {version['id']}")
    path = cache / f"{slug}.jar"
    path.write_bytes(data)
    print(f"{slug} {version['version_number']} ({version['id']})", flush=True)
    return path


def boot(root, jar, addons, preference, expected, scenario):
    mods = root / "mods"
    config = root / "config"
    config.mkdir(exist_ok=True)
    mods.mkdir(exist_ok=True)
    for previous in mods.glob("*.jar"):
        previous.unlink()
    for source in [jar, *addons]:
        shutil.copy2(source, mods / source.name)
    (config / "mcfriend-server.properties").write_text(f"recovery.provider={preference}\n")
    (root / "eula.txt").write_text("eula=true\n")
    (root / "user_jvm_args.txt").write_text("-Xmx2G\n")
    (root / "server.properties").write_text(
        "online-mode=false\nserver-ip=127.0.0.1\nserver-port=0\n"
        f"level-name=smoke-{scenario}\nlevel-type=minecraft:flat\nview-distance=3\nsimulation-distance=3\n"
    )
    log = root / "smoke.log"
    with log.open("wb") as output:
        server = subprocess.Popen(
            ["bash", "run.sh", "nogui"], cwd=root, stdin=subprocess.PIPE, stdout=output, stderr=subprocess.STDOUT
        )
        try:
            deadline = time.monotonic() + 150
            while time.monotonic() < deadline and server.poll() is None:
                status = log.read_text(encoding="utf-8", errors="replace")
                if 'For help, type "help"' in status and expected in status:
                    server.communicate(b"stop\n", timeout=35)
                    if server.returncode == 0:
                        print(expected, flush=True)
                        return
                    break
                time.sleep(2)
            raise RuntimeError(f"Server did not complete startup and shutdown with {expected}")
        except Exception:
            print(log.read_text(encoding="utf-8", errors="replace"), flush=True)
            raise
        finally:
            if server.poll() is None:
                server.kill()
                server.wait(timeout=10)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--loader", choices=MODS, required=True)
    parser.add_argument("--game", required=True)
    parser.add_argument("--loader-version", required=True)
    parser.add_argument("--jar", type=Path, required=True)
    parser.add_argument("--directory", type=Path, required=True)
    args = parser.parse_args()
    root = args.directory.resolve()
    root.mkdir()
    cache = root / "jars"
    cache.mkdir()
    install(args.loader, args.game, args.loader_version, root)
    addons = {
        name: download_mod(name, version, args.loader, args.game, cache)
        for name, version in MODS[args.loader].items()
    }
    addons["creativecore"] = download_mod("creativecore", None, args.loader, args.game, cache)

    scenarios = [
        ([], "auto", False, False, False, "none"),
        (["playerrevive", "creativecore"], "auto", True, False, False, "none"),
        (["gravestone-mod"], "auto", False, True, False, "gravestone"),
        (["corpse"], "auto", False, False, True, "corpse"),
        (["gravestone-mod"], "corpse", False, True, False, "none"),
        (list(addons), "auto", True, True, True, "gravestone"),
        (list(addons), "corpse", True, True, True, "corpse"),
    ]
    for index, (names, preference, revive, grave, corpse, provider) in enumerate(scenarios):
        flags = f"playerrevive={str(revive).lower()}, gravestone={str(grave).lower()}, corpse={str(corpse).lower()}"
        boot(root, args.jar.resolve(), [addons[name] for name in names], preference,
             f"Borya recovery: {flags}, provider={provider}", index)


if __name__ == "__main__":
    main()
