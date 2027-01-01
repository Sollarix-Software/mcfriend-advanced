"""Verify classes that every selected project compiles outside the port filters."""
import json
from pathlib import Path
import re
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[2]


def verify_story_boundary(jar):
    """Keep story delivery out of the base mod, including its packaged resources."""
    host = ("net/donila/friend/story/", "net/donila/friend/forge/hub/MyBoryaScreen",
            "net/donila/friend/forge/hub/StoriesScreen")
    # Other systems have their own network clients. Only story registration and
    # presentation are entirely local. Never give these classes an installer.
    external = (b"java/net/", b"java/nio/file/", b"java/io/File", b"java/lang/ProcessBuilder",
                b"java/lang/Runtime;", b"java/lang/ClassLoader", b"org/apache/http/", b"okhttp3/",
                b"java/util/jar/", b"java/util/zip/", b"net/minecraft/Util", b"openUri",
                b"http://", b"https://")
    forbidden = (b"net/donila/friend/userkit/", b"net/donila/friend/devkit/", b"org/luaj/",
                 b"org.luaj.", b"luajava", b"javax/script/scriptengine", b"java/net/urlclassloader",
                 b"mcfriend-userkit-", b"mcfriend-devkit-", b"mcfriend_userkit", b"mcfriend_devkit",
                 b"/workshop/", b"/stories/", b"downloadaddon", b"downloadscript", b".luac")
    # Match the route segment, not a type such as Plasmo Voice's AddonsLoader.
    catalog = re.compile(rb"/addons(?![a-z0-9_])")
    for entry in jar.infolist():
        name = entry.filename
        lower = name.lower()
        path = lower.encode()
        if lower.endswith((".lua", ".luac")) or any(token in path for token in forbidden):
            raise ValueError(f"{name}: story payload in base JAR")
        if not lower.endswith((".class", ".json", ".toml", ".properties", ".txt", ".lang", ".mf", ".xml")):
            continue
        data = jar.read(entry)
        folded = data.lower()
        if catalog.search(folded) or any(token in folded for token in forbidden) or (b".lua" in folded and b"http" in folded):
            raise ValueError(f"{name}: story delivery or scripting reference in base JAR")
        if name.startswith(host) and any(token in data for token in external):
            raise ValueError(f"{name}: story host must stay local")


def verify_classes(names, target):
    # An incremental compiler can retain the former inner classes even if all
    # replacement classes are present. Check the packaged JAR, including dev output.
    obsolete = {
        "net/donila/friend/" + path + ".class" for path in (
            "move/Router$Step", "client/ModSettingsScreen$View",
            "move/Snapshot$Column", "perception/Weather$Summary", "perception/Weather$Where",
            "perception/Weather$Precipitation", "perception/Weather$Roof",
            "talk/Bubble$Awaits", "talk/Bubble$Place", "talk/Bubble$Sounded", "client/Tracer$Leg",
            "client/skills/FightScreen$Node", "client/skills/MineScreen$Node",
            "client/skills/FightScreen$Bond", "client/skills/MineScreen$Bond",
            "client/skills/MineScreen$ChainLink", "client/skills/MineScreen$Lantern",
            "client/skills/MineScreen$Place", "move/Flood$Flow", "task/Mines$Standing", "task/Route$Node",
            "task/NothingToDo$Phase", "task/NothingToDo$Walk", "task/NothingToDo$Visit",
            "move/Heat$Flow", "task/GoesOut$Path", "task/Passage$Node", "task/Teleport$WasThere", "task/Teleport$Place", "task/Shelter$Step",
            "task/BedShelter$Step", "task/Eat$Pen", "task/Eat$Step", "task/Eat$Plan", "task/Foe$Step",
            "task/OrderPlanner$State", "client/skills/SkillHover$Deferred",
            "client/wheel/WheelScreen$Button", "client/wheel/WheelScreen$Body",
        )
    }
    if target["project"].endswith("-1.16.5"):
        obsolete.update("net/donila/friend/" + path + ".class" for path in (
            "entity/WalkerEntity$LeapFailure", "move/Escape$Node", "task/LootWatch",
            "home/BoryaBed$Place", "home/Presence$PiggyBank", "place/Book$Note",
            "debug/ActionLog$WasBefore", "debug/HomeRepairCommand$Action",
            "debug/JumpTest$Leg", "debug/JumpTest$Phase", "debug/SpeedTest$Leg", "debug/SpeedTest$Phase",
            "item/ModItems$Wand$Found", "item/ModItems$Wand$Plan", "module/emotecraft/EmotecraftModule$Reaction",
            "nodes/ChestWords$Near", "nodes/ChestWords$Put", "nodes/ChestWords$Put$Phase",
            "nodes/ChestWords$Walk", "nodes/Words$PlayerWalk", "okno/WorldAroundBorya$Snapshot",
            "skills/HomeSkillNetwork$Notice",
        ))
    else:
        obsolete.update("net/donila/friend/" + path + ".class" for path in (
            "debug/CommandPlatform", "wheel/WheelIntegrations", "platform/GameIds", "module/recovery/RecoveryChannel",
            "skills/SkillPackets$Snapshot", "skills/SkillPackets$Buy", "skills/SkillPackets$ShowTier",
            "skills/SkillPackets$ShowTree", "skills/SkillPackets$Notice", "skills/SkillPackets$MineView",
            "skills/SkillPackets$Purchase",
            "task/OrderFactories", "client/okno/WindowMenu", "platform/Network$Payload", "platform/Network$Reader",
            "platform/Network$Type",
        ))
    stale = obsolete.intersection(names)
    if stale:
        raise ValueError(f"Stale classes in {target['project']}: {sorted(stale)}")
    roots = [ROOT / "core", ROOT / "common/gameplay"]
    # These projects consume the complete tree. The experimental port uses
    # source overlays and filters some mapped classes before compilation.
    if target["project"].endswith(("-1.20.1", "-1.21.1")):
        roots.append(ROOT / "common/shared")
    if target["project"].endswith("-1.20.1"):
        roots.append(ROOT / "adapters/bindings/v120")
    for kind, variant in target.get("adapters", {}).items():
        roots.append(ROOT / "adapters" / kind / variant)
    required = set()
    for root in roots:
        source = root / "src/main/java"
        classes = {file.relative_to(source).with_suffix(".class").as_posix()
                   for file in source.rglob("*.java") if file.name != "package-info.java"}
        if not classes:
            raise ValueError(f"No Java sources under {source}")
        required.update(classes)
    missing = required.difference(names)
    if missing:
        raise ValueError(f"Missing shared classes in {target['project']}: {sorted(missing)}")


if __name__ == "__main__":
    _, name, path = sys.argv
    targets = json.loads((ROOT / "targets.json").read_text(encoding="utf-8"))
    with zipfile.ZipFile(path) as jar:
        verify_classes(jar.namelist(), targets[name])
        verify_story_boundary(jar)
    print("CI_SHARED_CLASSES_OK", name)
