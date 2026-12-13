"""Launch the packaged Forge client with WebDisplays and wait for its title screen."""

import hashlib
import json
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path
from urllib.parse import urlencode
from urllib.request import Request, urlopen

from minecraft_launcher_lib import command, forge, install


MINECRAFT = "1.20.1"
FORGE = "47.4.29"
MODRINTH = "https://api.modrinth.com/v2"


def download(url):
    request = Request(url, headers={"User-Agent": "Sollarix-Software/mcfriend-advanced (GitHub Actions)"})
    with urlopen(request, timeout=60) as response:
        return response.read()


def install_mod(version, mods):
    jar = next(file for file in version["files"] if file["primary"])
    data = download(jar["url"])
    if hashlib.sha512(data).hexdigest() != jar["hashes"]["sha512"]:
        raise RuntimeError(f"Hash mismatch for {jar['filename']}")
    (mods / jar["filename"]).write_bytes(data)
    print(f"Installed {jar['filename']}")


def install_webdisplays(mods):
    webdisplays = json.loads(download(f"{MODRINTH}/version/DHWqG6SF"))
    filters = urlencode({"loaders": '["forge"]', "game_versions": '["1.20.1"]'})
    mcef_versions = json.loads(download(f"{MODRINTH}/project/mcef/version?{filters}"))
    [mcef] = [version for version in mcef_versions if version["version_number"] == "2.1.6-1.20.1"]
    install_mod(mcef, mods)
    install_mod(webdisplays, mods)


def wait_for_menu(client, instance):
    latest = instance / "logs/latest.log"
    screen = instance / "screen.png"
    deadline = time.monotonic() + 300
    while time.monotonic() < deadline:
        if client.poll() is not None:
            raise RuntimeError(f"Minecraft exited during startup with status {client.returncode}")
        log = latest.read_text(errors="replace") if latest.exists() else ""
        if "Registry is already frozen" in log or "Caught exception during event RegisterEvent dispatch" in log:
            raise RuntimeError("Forge failed to dispatch RegisterEvent; see latest.log")
        if "MinecraftForge v47.4.29 Initialized" in log and re.search(r"mcfriend .* ready on Forge \(CLIENT\)", log):
            subprocess.run(["import", "-window", "root", str(screen)], check=True, timeout=15)
            ocr = subprocess.run(
                ["tesseract", str(screen), "stdout", "--psm", "11"],
                check=True, capture_output=True, text=True, timeout=15,
            ).stdout
            labels = re.sub(r"[^a-z]", "", ocr.lower())
            if all(label in labels for label in ("singleplayer", "multiplayer", "quitgame")):
                print("Forge 47.4.29 reached the Minecraft main menu with MCFriend and WebDisplays.")
                return
        time.sleep(3)
    raise RuntimeError("Minecraft did not reach the main menu within 5 minutes")


def main():
    mod_jar = Path(sys.argv[1]).resolve()
    instance = Path(sys.argv[2]).resolve()
    mods = instance / "mods"
    mods.mkdir(parents=True)
    shutil.copy2(mod_jar, mods)
    install_webdisplays(mods)

    forge_version = f"{MINECRAFT}-{FORGE}"
    install.install_minecraft_version(MINECRAFT, instance)
    forge.install_forge_version(forge_version, instance)
    (instance / "options.txt").write_text("lang:en_us\nguiScale:3\nforceUnicodeFont:true\n", encoding="utf-8")
    options = {
        "username": "ForgeCI",
        "uuid": "f84c6a790a4e45e095bc03a2f6e1dbae",
        "token": "",
        "executablePath": shutil.which("java"),
        "jvmArguments": ["-Xmx3G"],
        "customResolution": True,
        "resolutionWidth": "960",
        "resolutionHeight": "640",
    }
    installed_version = forge.forge_to_installed_version(forge_version)
    launch = command.get_minecraft_command(installed_version, instance, options)
    client_log = instance / "client.log"
    with client_log.open("wb") as output:
        client = subprocess.Popen(launch, cwd=instance, stdout=output, stderr=subprocess.STDOUT)
        try:
            wait_for_menu(client, instance)
        finally:
            if client.poll() is None:
                client.terminate()
                try:
                    client.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    client.kill()
                    client.wait()
            print("\n".join(client_log.read_text(errors="replace").splitlines()[-75:]))


if __name__ == "__main__":
    main()
