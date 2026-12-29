"""Verify classes that every selected project compiles outside the port filters."""
import json
from pathlib import Path
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[2]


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
    print("CI_SHARED_CLASSES_OK", name)
