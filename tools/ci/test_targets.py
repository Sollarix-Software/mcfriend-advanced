"""Offline checks for source roots, build routing and release coverage."""
from io import BytesIO
from pathlib import Path
import re
import unittest
from zipfile import ZipFile

from changes import ALL, BACKPORT, CURRENT, TARGETS, affected, experimental_targets
from release_assets import TARGETS as RELEASE
from shared_classes import verify_classes, verify_story_boundary

ROOT = Path(__file__).resolve().parents[2]


class TargetTests(unittest.TestCase):
    def test_story_delivery_stays_out_of_base_mod(self):
        host = "net/donila/friend/story/StoryHost.class"
        def verify(path, content):
            with ZipFile(BytesIO(), "w") as jar:
                jar.writestr(path, content)
                verify_story_boundary(jar)

        verify(host, b"stories.menu")
        verify("HubClient.class", b"java/net/HttpURLConnection /device-links")
        verify("Voice.class", b"()Lsu/plo/voice/api/addon/AddonsLoader;")
        for path, content in (
                (host, b"java/net/URL"), (host, b"java/nio/file/Files"),
                ("assets/mcfriend/lang/en_us.json", b"https://example.test/addons"),
                ("Catalog.class", b"/addons?target=forge"),
                ("other.class", b"/v1/stories/test/versions/1/download"),
                ("other.class", b"https://example.test/task.lua"),
                ("other.class", b"org/luaj/vm2/Globals"), ("data/story.lua", b""),
                ("mods/mcfriend-devkit-0.1.0.jar", b""), ("org/luaj/vm2/Globals.class", b"")):
            with self.subTest(path=path, content=content), self.assertRaises(ValueError):
                verify(path, content)

    def test_release(self):
        stable = {loader + "-" + mc: bytecode - 44 for mc, loaders in RELEASE.items()
                  for loader, bytecode in loaders.items()}
        self.assertEqual(len(stable), 8)
        self.assertEqual(stable["fabric-1.20.1"], 17)
        self.assertEqual(stable, {name: TARGETS[name]["java"] for name in ALL})
        for name, row in TARGETS.items():
            self.assertIn(row["status"], {"planned", "unavailable", "adapters", "experimental", "testing", "stable"})
            if row["status"] in {"planned", "unavailable"}:
                self.assertNotIn("project", row)
            else:
                self.assertTrue((ROOT / row["project"] / "build.gradle").is_file(), name)
                if "pipeline" in row:
                    self.assertTrue((ROOT / row["pipeline"]).is_file(), name)

    def test_routing(self):
        self.assertEqual(affected("core/src/main/java/Rules.java"), ALL)
        self.assertEqual(affected("common/gameplay/Skills.java"), ALL)
        self.assertEqual(affected("targets.json"), ALL)
        self.assertEqual(affected("tools/ci/shared_classes.py"), ALL)
        self.assertEqual(affected("common/shared/src/main/java/Rules.java"), CURRENT | BACKPORT)

    def test_companion_probe(self):
        path = "tests/companions/CompanionAcceptance.java"
        self.assertEqual(affected(path), {"fabric-1.16.5", "fabric-1.20.1"})
        self.assertEqual(experimental_targets([path]), set())

    def test_ports(self):
        ports = {name for name, row in TARGETS.items() if row["status"] in {"experimental", "testing"}}
        self.assertIn("fabric-26.4.1", ports)
        modern = {name for name in ports if "-26." in name}
        self.assertEqual(experimental_targets(["core/Rules.java"]), ports)
        self.assertEqual(experimental_targets(["common/gameplay/Tree.java"]), ports)
        self.assertEqual(affected("adapters/game/v121/GameCompat.java"), CURRENT)
        self.assertEqual(affected("adapters/minecraft/v120/EntityCompat.java"), BACKPORT)
        self.assertEqual(experimental_targets(["adapters/game/v121/GameCompat.java"]), ports)
        self.assertEqual(experimental_targets(["adapters/furnace/v26/FurnaceData.java"]), modern)
        self.assertEqual(experimental_targets(["common/shared/Skills.java"]), ports)
        self.assertEqual(experimental_targets(["common/src/main/java/Skills.java"]), ports)
        self.assertEqual(experimental_targets(["adapters/nbt/v120/Tag.java"]), set())
        self.assertEqual(affected("adapters/nbt/v120/Tag.java"), CURRENT | BACKPORT)
        self.assertEqual(affected("loaders/fabric-1.20.1/build.gradle"), {"fabric-1.20.1"})
        self.assertEqual(affected("tests/nbt/NbtAcceptance.java"), {"fabric-1.21.1", "fabric-1.20.1"})
        self.assertEqual(experimental_targets(["tests/nbt/NbtAcceptance.java"]), ports)
        for row in TARGETS.values():
            for kind, variant in row.get("adapters", {}).items():
                directory = ROOT / "adapters" / kind / variant / "src/main/java"
                self.assertTrue(any(directory.rglob("*.java")), directory)

    def test_legacy_server_avoids_client_only_helpers(self):
        # The merged Yarn jar exposes these methods on both sides at compile time.
        # A dedicated 1.16.5 server omits them, even on basic types such as Vec3i.
        client_only = re.compile(
            r"\.toShortString\s*\(|::toShortString\b|\bVec3d\.fromPolar\s*\(|"
            r"\.(getItemAge|getHitSound|getClientFuseTime|getMatchingStacksClient|readString)\(\)"
        )
        for root in ("common/gameplay", "adapters/bindings/v116"):
            sources = ROOT / root / "src/main/java/net/donila/friend"
            for path in sources.rglob("*.java"):
                if "client" not in path.relative_to(sources).parts:
                    self.assertNotRegex(path.read_text(encoding="utf-8"), client_only, str(path))

    def test_task_cycles_are_shared(self):
        task_dir = Path("src/main/java/net/donila/friend/task")

        def cycles(root):
            names = set()
            for path in (ROOT / root / task_dir).glob("*.java"):
                source = path.read_text(encoding="utf-8")
                if (re.search(r"\bboolean\s+claims\s*\(\s*BoryaEntity\b", source)
                        and re.search(r"\bvoid\s+tick\s*\(\s*BoryaEntity\b", source)):
                    names.add(path.stem)
            return names

        legacy = cycles("adapters/bindings/v116")
        for root in ("common/shared", "common", "adapters/bindings/v120"):
            self.assertEqual(legacy & cycles(root), set(), root)

    def test_stale_nested_classes(self):
        for name in ("move/Router$Step", "client/ModSettingsScreen$View",
                     "talk/Bubble$Awaits", "talk/Bubble$Place", "talk/Bubble$Sounded", "client/Tracer$Leg",
                     "client/skills/FightScreen$Node", "client/skills/MineScreen$Node",
                     "client/skills/FightScreen$Bond", "client/skills/MineScreen$Bond",
                     "client/skills/MineScreen$ChainLink", "client/skills/MineScreen$Lantern",
                     "client/skills/MineScreen$Place", "move/Flood$Flow", "task/Mines$Standing", "task/Route$Node",
                     "task/NothingToDo$Phase", "task/NothingToDo$Walk", "task/NothingToDo$Visit",
                     "move/Heat$Flow", "task/GoesOut$Path", "task/Passage$Node", "task/Teleport$WasThere", "task/Teleport$Place", "task/Shelter$Step",
                     "task/BedShelter$Step", "task/Eat$Pen", "task/Eat$Step", "task/Eat$Plan", "task/Foe$Step",
                     "task/OrderPlanner$State", "client/skills/SkillHover$Deferred",
                     "client/wheel/WheelScreen$Button", "client/wheel/WheelScreen$Body"):
            with self.subTest(name=name), self.assertRaisesRegex(ValueError, "Stale classes"):
                verify_classes(["net/donila/friend/" + name + ".class"], TARGETS["fabric-1.20.1"])

    def test_legacy_moved_classes(self):
        for loader in ("fabric", "forge"):
            target = TARGETS[loader + "-1.16.5"]
            for name in ("entity/WalkerEntity$LeapFailure", "task/LootWatch", "okno/WorldAroundBorya$Snapshot"):
                with self.subTest(loader=loader, name=name), self.assertRaisesRegex(ValueError, "Stale classes"):
                    verify_classes(["net/donila/friend/" + name + ".class"], target)

    def test_missing_gameplay(self):
        with self.assertRaisesRegex(ValueError, "skills/BoryaSkills.class"):
            verify_classes([], TARGETS["fabric-1.16.5"])

    def test_modern_jars(self):
        for name in sorted(BACKPORT):
            with self.subTest(target=name), self.assertRaisesRegex(ValueError, "platform/PacketTransport.class"):
                verify_classes([], TARGETS[name])
        for name in sorted(BACKPORT | CURRENT):
            with self.subTest(target=name):
                with self.assertRaisesRegex(ValueError, "skills/SkillSnapshot.class"):
                    verify_classes([], TARGETS[name])
                for obsolete in ("task/OrderFactories", "client/okno/WindowMenu", "platform/Network$Payload", "platform/Network$Type",
                                 "platform/Network$Reader", "debug/CommandPlatform", "wheel/WheelIntegrations", "skills/SkillPackets$Snapshot",
                                 "platform/GameIds", "module/recovery/RecoveryChannel", "skills/SkillPackets$Purchase",
                                 "skills/SkillPackets$Buy", "skills/SkillPackets$Notice", "skills/SkillPackets$ShowTier",
                                 "skills/SkillPackets$ShowTree", "skills/SkillPackets$MineView"):
                    with self.assertRaisesRegex(ValueError, "Stale classes"):
                        verify_classes(["net/donila/friend/" + obsolete + ".class"], TARGETS[name])

    def test_sources(self):
        def files(root):
            base = ROOT / root / "src/main/java"
            result = {p.relative_to(base) for p in base.rglob("*.java")}
            self.assertTrue(result, root)
            return result
        core = files("core")
        gameplay = files("common/gameplay")
        self.assertFalse(core & gameplay)
        core |= gameplay
        shared = files("common/shared")
        self.assertFalse(core & shared)
        by_version = {"1.16.5": "adapters/bindings/v116", "1.20.1": "adapters/bindings/v120"}
        variants = {}
        for name, row in TARGETS.items():
            if "project" not in row:
                continue
            version = name.split("-", 1)[1]
            sources = core.copy()
            if version != "1.16.5":
                sources.update(shared)
            local = files(by_version.get(version, "common"))
            self.assertFalse(sources & local, name)
            sources.update(local)
            for kind, variant in row.get("adapters", {}).items():
                adapter = files(f"adapters/{kind}/{variant}")
                self.assertFalse(sources & adapter, name)
                # The 1.20 binding has IDs and furnace data in the same source set.
                group = (kind, version == "1.20.1" and kind == "minecraft")
                self.assertEqual(variants.setdefault(group, adapter), adapter, name)
                sources.update(adapter)


if __name__ == "__main__":
    unittest.main()
