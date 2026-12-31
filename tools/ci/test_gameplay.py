"""Compile each saved skill layout with the same gameplay code, without a game install."""
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
PACKAGE = Path("src/main/java/net/donila/friend")


def verify(profile, source):
    skills = ROOT / "common/gameplay" / PACKAGE / "skills"
    sources = [
        ROOT / "core" / PACKAGE / "skills/FriendshipRules.java",
        ROOT / "modules/api" / PACKAGE / "module/CompanionOwnership.java",
        ROOT / source / PACKAGE / "skills/HomeSkillLayout.java",
        ROOT / "core" / PACKAGE / "skills/SkillProgression.java",
        ROOT / "core" / PACKAGE / "skills/SkillTag.java",
        # These depend on live entities and are compiled with the game acceptance suite.
        *(f for f in sorted(skills.glob("*.java"))
          if f.name not in {"FriendshipCare.java", "BranchReactions.java", "LootRecovery.java"}),
        Path(__file__).with_name("GameplayAcceptance.java"),
    ]
    with tempfile.TemporaryDirectory() as output:
        subprocess.run(["javac", "--release", "16", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.skills.GameplayAcceptance", profile], check=True)


if __name__ == "__main__":
    with tempfile.TemporaryDirectory() as output:
        sources = [
            ROOT / "core" / PACKAGE / "move/PathSearch.java",
            ROOT / "core" / PACKAGE / "task/PastimeRules.java",
            Path(__file__).with_name("PastimeAcceptance.java"),
            ROOT / "core" / PACKAGE / "task/CombatTargets.java",
            Path(__file__).with_name("CombatNavigationAcceptance.java"),
            ROOT / "common/gameplay" / PACKAGE / "task/Task.java",
            ROOT / "common/gameplay" / PACKAGE / "task/CombatPlan.java",
            ROOT / "common/gameplay" / PACKAGE / "task/CombatTactics.java",
            *sorted(Path(__file__).with_name("combat").glob("*.java")),
        ]
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "CombatNavigationAcceptance"], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.task.PastimeAcceptance"], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.task.BattleAcceptance"], check=True)
    with tempfile.TemporaryDirectory() as output:
        sources = [
            ROOT / "common/gameplay" / PACKAGE / "glow/ActiveSearch.java",
            ROOT / "core" / PACKAGE / "glow/Locator.java",
            *sorted(Path(__file__).with_name("search").glob("*.java")),
        ]
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.glow.SearchAcceptance"], check=True)
    verify("legacy", "adapters/bindings/v116")
    verify("modern", "common/shared")
    with tempfile.TemporaryDirectory() as output:
        sources = [
            ROOT / "common/gameplay" / PACKAGE / "entity/CompanionMeetings.java",
            ROOT / "common/gameplay" / PACKAGE / "entity/CompanionVisits.java",
            ROOT / "core" / PACKAGE / "entity/SocialLife.java",
            ROOT / "core" / PACKAGE / "entity/EarStyle.java",
            ROOT / "core" / PACKAGE / "entity/PlayerRelations.java",
            ROOT / "core" / PACKAGE / "meter/Meter.java",
            ROOT / "core" / PACKAGE / "nodes/built/Belts.java",
            ROOT / "modules/api" / PACKAGE / "module/PlayerHits.java",
            ROOT / "modules/api" / PACKAGE / "module/emotecraft/BoryaGesture.java",
            *sorted(Path(__file__).with_name("meetings").glob("*.java")),
        ]
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.entity.MeetingAcceptance"], check=True)
    with tempfile.TemporaryDirectory() as output:
        sources = [
            ROOT / "common/gameplay" / PACKAGE / "entity/PersonalRoom.java",
            ROOT / "core" / PACKAGE / "entity/SocialLife.java",
            *sorted(Path(__file__).with_name("rooms").glob("*.java")),
        ]
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.entity.RoomAcceptance"], check=True)
    with tempfile.TemporaryDirectory() as output:
        sources = [
            ROOT / "core" / PACKAGE / "entity" / (name + ".java")
            for name in ("CompanionMode", "CompanionRegistry", "CompanionLooks", "SharedHousehold", "ErrandQueue")
        ]
        sources.append(Path(__file__).with_name("CompanionRulesAcceptance.java"))
        sources.append(ROOT / "core" / PACKAGE / "entity/EarStyle.java")
        sources.append(ROOT / "core" / PACKAGE / "client/EarMotion.java")
        sources.append(ROOT / "core" / PACKAGE / "platform/ClientOnly.java")
        sources.append(ROOT / "modules/api" / PACKAGE / "module/emotecraft/BoryaGesture.java")
        sources.append(ROOT / "common/gameplay" / PACKAGE / "client/BodyMotion.java")
        sources.append(Path(__file__).with_name("EarAcceptance.java"))
        sources.append(ROOT / "core" / PACKAGE / "client/SettingsFlow.java")
        sources.append(Path(__file__).with_name("SettingsFlowAcceptance.java"))
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.entity.CompanionRulesAcceptance"], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.client.SettingsFlowAcceptance"], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.client.EarAcceptance"], check=True)
    with tempfile.TemporaryDirectory() as output:
        sources = [
            ROOT / "core" / PACKAGE / "box/StorageLedger.java",
            ROOT / "core" / PACKAGE / "box/StockRouting.java",
            ROOT / "core" / PACKAGE / "skills/FriendshipRules.java",
            Path(__file__).with_name("StorageAcceptance.java"),
        ]
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.box.StorageAcceptance"], check=True)
    with tempfile.TemporaryDirectory() as output:
        task = ROOT / "common/gameplay" / PACKAGE / "task"
        sources = [
            task / "Task.java", task / "MinePreparation.java", task / "MinePrep.java",
            task / "ExpeditionProgress.java", task / "ExpeditionRun.java", task / "OreDelivery.java",
            Path(__file__).with_name("combat") / "McFriend.java",
            *sorted(Path(__file__).with_name("expedition").glob("*.java")),
        ]
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output, *sources], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.task.PreparationAcceptance"], check=True)
        subprocess.run(["java", "-cp", output, "net.donila.friend.task.RunAcceptance"], check=True)
