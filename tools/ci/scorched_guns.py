"""Exercise Sulfurhead's player-target selector with Borya nearby on NeoForge."""

import argparse
import os
from pathlib import Path
import shutil
import time

from cached_download import download_file
from serene_seasons import install_loader, install_mod, running


def main():
    parser = argparse.ArgumentParser()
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
    for path in (
        "10268/265/scguns-1.2.1-coldfix.jar",
        "7530/361/framework-neoforge-1.21.1-0.13.11.jar",
    ):
        download_file(f"https://edge.forgecdn.net/files/{path}", mods / Path(path).name)
    install_mod(directory, "geckolib", "4.9.3", "neoforge", "1.21.1")
    install_mod(directory, "curios", "9.5.1+1.21.1", "neoforge", "1.21.1")
    command = install_loader(directory, "neoforge-1.21.1", os.environ.get("JAVA", "java"))

    with running(directory, command, "sulfurhead") as server:
        server.send("forceload add 0 0")
        server.condition("if loaded 5 101 5", "CI_SCGUNS_CHUNK_READY")
        server.send("gamerule doMobSpawning false")
        server.send("gamerule doDaylightCycle false")
        server.send("time set midnight")
        server.send("fill 0 100 0 15 100 15 minecraft:stone")
        server.send('summon mcfriend:borya 5.5 101 5.5 {NoAI:1b,Invulnerable:1b,Tags:["ci_scorched_borya"]}')
        for x in (4.5, 6.5, 8.5):
            server.send(f'summon scguns:sulfurhead {x} 101 8.5 {{PersistenceRequired:1b,Tags:["ci_sulfurhead"]}}')
        server.condition("if entity @e[tag=ci_sulfurhead] if entity @e[tag=ci_scorched_borya]", "CI_SCGUNS_SPAWNED")
        time.sleep(8)
        server.condition("if entity @e[tag=ci_sulfurhead] if entity @e[tag=ci_scorched_borya]", "CI_SCGUNS_TARGETING_OK")
        if "Ticking entity" in server.log.read_text(encoding="utf-8", errors="replace"):
            raise RuntimeError("The server reported an entity tick crash")


if __name__ == "__main__":
    main()
