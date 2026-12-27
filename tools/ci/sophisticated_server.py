"""Run the packaged adapter on a real Fabric dedicated server, with and without its mods."""
import hashlib
from pathlib import Path
import shutil
import subprocess
import sys

from serene_seasons import API, download, install_loader, install_mod

root = Path(sys.argv[1]).resolve()
jar, = Path("loaders/fabric-1.21.1/build/ci-mods").glob("*.jar")
versions = {"core":"ZLVrtF0Q","storage":"kjNlOByJ","backpacks":"nHhuPdda","config":"NqVx7ywO"}
for mode in ("absent", "installed"):
    directory = root / mode
    mods = directory / "mods"
    mods.mkdir(parents=True, exist_ok=True)
    (directory / "eula.txt").write_text("eula=true\n", encoding="ascii")
    (directory / "server.properties").write_text(
        "server-ip=127.0.0.1\nonline-mode=false\nspawn-protection=0\nlevel-type=minecraft:flat\nview-distance=3\n",
        encoding="ascii")
    shutil.copyfile(jar, mods / "mcfriend.jar")
    install_mod(directory, "fabric-api", "0.116.15+1.21.1", "fabric", "1.21.1")
    if mode == "installed":
        for name, version in versions.items():
            release = download(f"{API}/version/{version}")
            primary = next(f for f in release["files"] if f["primary"])
            path = mods / f"{name}.jar"
            download(primary["url"], path)
            if hashlib.sha512(path.read_bytes()).hexdigest() != primary["hashes"]["sha512"]:
                raise RuntimeError(name)
            print(name, release["version_number"], flush=True)
    cmd = install_loader(directory, "fabric-1.21.1", "java")
    cmd.insert(1, f"-Dmcfriend.fixture={mode}")
    output = subprocess.run(cmd, cwd=directory, timeout=300, stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT, text=True, errors="replace")
    print(output.stdout, flush=True)
    output.check_returncode()
    if "CI_SOPHISTICATED_OK " + mode not in output.stdout:
        raise RuntimeError(mode)
