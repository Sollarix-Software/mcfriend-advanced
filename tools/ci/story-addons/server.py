"""Load the three release JARs on dedicated Forge servers in GitHub Actions."""

from concurrent.futures import ThreadPoolExecutor
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import tomllib
import zipfile

CI = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(CI))
from serene_seasons import FORGE, install_loader, running
from shared_classes import verify_story_boundary


TARGET = "forge-1.20.1"
BASE = "mcfriend"
USER = "mcfriend_userkit"
DEV = "mcfriend_devkit"
VERSION = next(line.partition("=")[2].strip()
               for line in (CI.parents[1] / "version.properties").read_text(encoding="utf-8").splitlines()
               if line.startswith("mod_version="))
BASE_RANGE = "[1.1.1,1.2)"
ADDON_VERSION = "0.1.0"
PACKAGE = "net/donila/friend/"
ENTRYPOINT = {
    BASE: PACKAGE + "forge/McFriendForge",
    USER: PACKAGE + "userkit/UserKit",
    DEV: PACKAGE + "devkit/DevKit",
}
METADATA = "META-INF/mods.toml"
BUILD = Path("build").resolve()


def packages():
    # CI source sets include probes without an Acceptance suffix (e.g. PresenceRendering).
    probes = {"/".join(source.with_suffix("").parts[source.parts.index("net"):])
              for source in CI.rglob("*.java") if "net" in source.parts}
    jars = {}
    classes = set()
    for folder, expected in (("libs", {BASE}), ("story-addons", {USER, DEV})):
        for path in sorted((BUILD / folder).glob("*.jar")):
            with zipfile.ZipFile(path) as jar:
                names = jar.namelist()
                if len(names) != len(set(names)) or any(n.endswith(".jar") for n in names):
                    raise ValueError(f"{path}: duplicate entries or embedded JAR")
                if any("lua-ci-worker" in n.lower() or "lua-probe/" in n.lower() for n in names):
                    raise ValueError(f"{path}: CI interpreter in a packaged JAR")
                meta = tomllib.loads(jar.read(METADATA).decode("utf-8"))
                if folder == "libs":
                    verify_story_boundary(jar)
                    print("CI_STORY_BOUNDARY_OK")
                else:
                    labels = "assets/mcfriend_kit/lang/"
                    ru, en = (json.loads(jar.read(f"{labels}{locale}.json")) for locale in ("ru_ru", "en_us"))
                    if not ru or ru.keys() != en.keys() or not all(ru.values()) or not all(en.values()):
                        raise ValueError(f"{path}: missing kit translations")
            mod, = meta["mods"]
            key = mod["modId"]
            if key not in expected or key in jars or meta["modLoader"] != "javafml":
                raise ValueError(f"{path}: unexpected or duplicate mod {key}")
            version = VERSION if key == BASE else ADDON_VERSION
            if mod["version"] != version:
                raise ValueError(f"{path}: expected {key} {version}")
            required = ({"forge": "[47,)", "minecraft": "[1.20.1,1.21)"} if key == BASE else
                        {"forge": "[47,48)", "minecraft": "[1.20.1]", BASE: BASE_RANGE})
            deps = [dep for dep in meta["dependencies"][key] if dep["mandatory"]]
            if (meta["loaderVersion"] != required["forge"] or len(deps) != len(required)
                    or {d["modId"]: d["versionRange"] for d in deps} != required
                    or any(d["side"] != "BOTH" for d in deps)
                    or any(d["modId"] == BASE and d["ordering"] != "AFTER" for d in deps)):
                raise ValueError(f"{path}: invalid mandatory dependencies: {deps}")

            own = {name.removesuffix(".class") for name in names if name.endswith(".class")}
            if ENTRYPOINT[key] not in own:
                raise ValueError(f"{path}: missing {ENTRYPOINT[key]}")
            addon_packages = (PACKAGE + "userkit/", PACKAGE + "devkit/")
            if key == BASE:
                foreign = {name for name in own if name.startswith(addon_packages)}
            else:
                prefix = ENTRYPOINT[key].rsplit("/", 1)[0] + "/"
                foreign = {name for name in own if not name.startswith(prefix)}
                for part in ("WorldPicker", "StoryCatalog", "KitInfo", "Creation"):
                    if prefix + part not in own:
                        raise ValueError(f"{path}: missing kit component {part}")
            leaked = {name for name in own if name.split("$")[0] in probes or "/ci/" in name
                      or name.split("$")[0].endswith("Acceptance")}
            unexpected = foreign | leaked | (classes & own)
            if unexpected:
                raise ValueError(f"{path}: foreign, CI or shared classes: {sorted(unexpected)}")
            classes.update(own)
            jars[key] = path
            print(f"{key} {mod['version']}: {path.name}, {len(own)} classes")
    if jars.keys() != {BASE, USER, DEV}:
        raise ValueError(f"Expected base, UserKit and DevKit, found {list(jars)}")
    print("CI_STORY_PACKAGES_OK")
    return jars


def version_fixture(source, version, destination):
    # Keep the originals intact. Simulate an older API-less build with the same version
    # or change only the version that Forge reads from mods.toml.
    with zipfile.ZipFile(source) as jar, zipfile.ZipFile(destination, "w") as fixture:
        for entry in jar.infolist():
            if version is None and entry.filename.startswith(PACKAGE + "story/"):
                continue
            data = jar.read(entry)
            if version is not None and entry.filename == METADATA:
                data = data.replace(f'"{VERSION}"'.encode(), f'"{version}"'.encode(), 1)
                if tomllib.loads(data.decode("utf-8"))["mods"][0]["version"] != version:
                    raise ValueError("Could not set the incompatible mod version")
            fixture.writestr(entry, data)
    return destination


def rejection(directory, command, expected):
    # Forge can catch a loading failure and exit normally. Require the exact
    # diagnostic as well as absence of both application and server readiness.
    log = directory / "server.log"
    with log.open("wb") as output:
        result = subprocess.run(command, cwd=directory, input=b"stop\n", timeout=150,
                                stdout=output, stderr=subprocess.STDOUT)
    text = log.read_text(encoding="utf-8", errors="replace")
    if result.returncode < 0 or 'For help, type "help"' in text or "STORY_HOST_READY" in text:
        raise RuntimeError(f"{directory.name}: not a clean rejection ({result.returncode})")
    if expected in ("UserKit", "DevKit"):
        if f"host_incompatible: {expected} {ADDON_VERSION} requires MCFriend Advanced with StoryHost 1.0" not in text:
            raise RuntimeError(f"Missing host API diagnostic for {expected}")
    elif expected == "conflict":
        if f"addon_conflict: DevKit {ADDON_VERSION}, UserKit {ADDON_VERSION}" not in text:
            raise RuntimeError("Missing conflict diagnostic for the two story add-ons")
    else:
        addon, actual = expected
        message = (f"Mod ID: '{BASE}', Requested by: '{addon}', "
                   f"Expected range: '{BASE_RANGE}', Actual version: '{actual}'")
        if message not in text:
            raise RuntimeError(f"Expected Forge diagnostic: {message}")


def scenario(root, name, artifacts, expected):
    directory = root / name
    mods = directory / "mods"
    mods.mkdir(parents=True)
    (directory / "libraries").symlink_to(root / "libraries", target_is_directory=True)
    for artifact in artifacts:
        shutil.copyfile(artifact, mods / artifact.name)
    (directory / "eula.txt").write_text("eula=true\n", encoding="ascii")
    (directory / "server.properties").write_text(
        "online-mode=false\nserver-ip=127.0.0.1\nserver-port=0\nlevel-type=minecraft:flat\n"
        "view-distance=3\nsimulation-distance=3\n", encoding="ascii")
    # Launch the JVM directly so a timeout cannot leave a child of run.sh alive.
    args = f"@libraries/net/minecraftforge/forge/{FORGE[TARGET]}/unix_args.txt"
    command = ["java", "-Xmx2G", "-XX:ActiveProcessorCount=2", args, "nogui"]
    log = directory / "server.log"
    try:
        if expected in ("base", "userkit", "devkit"):
            with running(directory, command, "server") as server:
                server.send("say CI_STORY_SERVER_LIVE")
                server.await_log("CI_STORY_SERVER_LIVE", 15, announcement=True)
            text = log.read_text(encoding="utf-8", errors="replace")
            if (f"mcfriend {VERSION} ready on Forge (DEDICATED_SERVER)" not in text
                    or re.findall(r"STORY_HOST_READY (\w+)", text) != [expected]):
                raise RuntimeError(f"{name}: wrong host or base mod did not load")
        else:
            rejection(directory, command, expected)
        print(f"CI_STORY_SERVER_OK {name}")
    except Exception:
        if log.exists():
            print(name, *log.read_text(encoding="utf-8", errors="replace").splitlines()[-100:], sep="\n")
        raise
    finally:
        if log.exists():
            target = BUILD / "story-server" / name
            target.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(log, target / "server.log")


def main():
    jars = packages()
    base, user, dev = jars[BASE], jars[USER], jars[DEV]
    with tempfile.TemporaryDirectory() as temp:
        root = Path(temp)
        install_loader(root, TARGET, "java")
        older = version_fixture(base, "1.1.0", root / "mcfriend-older.jar")
        newer = version_fixture(base, "1.2.0", root / "mcfriend-newer.jar")
        previous = version_fixture(base, None, root / "mcfriend-before-storyhost.jar")
        cases = [
            ("base", [base], "base"),
            ("userkit", [base, user], "userkit"),
            ("devkit", [base, dev], "devkit"),
            ("conflict", [base, user, dev], "conflict"),
            ("userkit-alone", [user], (USER, "[MISSING]")),
            ("devkit-alone", [dev], (DEV, "[MISSING]")),
            ("userkit-too-old", [older, user], (USER, "1.1.0")),
            ("devkit-too-new", [newer, dev], (DEV, "1.2.0")),
            ("userkit-no-api", [previous, user], "UserKit"),
            ("devkit-no-api", [previous, dev], "DevKit"),
        ]
        with ThreadPoolExecutor(max_workers=2) as pool:
            jobs = [pool.submit(scenario, root, *case) for case in cases]
            for job in jobs:
                job.result()
    print("CI_STORY_SERVERS_OK")


if __name__ == "__main__":
    main()
