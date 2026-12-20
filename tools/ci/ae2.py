"""Check that packaged AE2 adapters load and register commands on a dedicated server."""

import argparse
import os
from pathlib import Path
import shutil

from serene_seasons import install_loader, install_mod, running


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("target", choices=("forge-1.20.1", "neoforge-1.21.1"))
    parser.add_argument("jar", type=Path)
    parser.add_argument("directory", type=Path)
    args = parser.parse_args()
    directory = args.directory.resolve()
    mods = directory / "mods"
    mods.mkdir(parents=True, exist_ok=True)
    (directory / "eula.txt").write_text("eula=true\n", encoding="ascii")
    (directory / "server.properties").write_text(
        "online-mode=false\nserver-ip=127.0.0.1\nlevel-type=flat\nview-distance=4\n",
        encoding="ascii",
    )
    shutil.copyfile(args.jar, mods / "mcfriend.jar")
    if args.target == "forge-1.20.1":
        install_mod(directory, "guideme", "20.1.7", "forge", "1.20.1")
        install_mod(directory, "ae2", "15.4.12", "forge", "1.20.1")
    else:
        install_mod(directory, "guideme", "21.1.22", "neoforge", "1.21.1")
        install_mod(directory, "ae2", "19.2.20", "neoforge", "1.21.1")
    command = install_loader(directory, args.target, os.environ.get("JAVA", "java"))
    with running(directory, command, "ae2-active") as server:
        server.await_log("AE2 storage API ready", 20)
        server.send("help mcfriend_ae2")
        server.await_log("/mcfriend_ae2 take", 20)

    settings = directory / "config" / "mcfriend-server.properties"
    settings.write_text("ae2=false\n", encoding="ascii")
    with running(directory, command, "ae2-disabled") as server:
        server.send("say CI_AE2_DISABLED_SERVER_READY")
        server.await_log("CI_AE2_DISABLED_SERVER_READY", 20)
        if "AE2 storage API ready" in server.log.read_text(encoding="utf-8", errors="replace"):
            raise RuntimeError("The disabled AE2 adapter was initialized")


if __name__ == "__main__":
    main()
