"""Plan jobs from the actual merge tree, including deletions and both sides of moves."""
import json
import os
import subprocess
from pathlib import Path

F16, G16 = "fabric-1.16.5", "forge-1.16.5"
F20, G20, N20 = "fabric-1.20.1", "forge-1.20.1", "neoforge-1.20.1"
F21, G21, N21 = "fabric-1.21.1", "forge-1.21.1", "neoforge-1.21.1"
TARGETS = json.loads((Path(__file__).resolve().parents[2] / "targets.json").read_text(encoding="utf-8"))
ALL = {name for name, row in TARGETS.items() if row["status"] == "stable"}
LEGACY = {name for name in ALL if name.endswith("-1.16.5")}
BACKPORT = {name for name in ALL if name.endswith("-1.20.1")}
CURRENT = ALL - LEGACY - BACKPORT


def affected(path):
    if path.startswith(("docs/", ".github/ISSUE_TEMPLATE/")) or path in {
        "LICENSE", ".gitignore", ".gitattributes", ".github/CODEOWNERS",
        "docs/ports/1.16.5.md", "docs/ports/1.20.1.md",
    } or ("/" not in path and path.endswith(".md")):
        return set()
    # Dialogue .md files are packaged resources, unlike repository documentation.
    if path.startswith("common/src/main/resources/"):
        return ALL
    if path.startswith(("common/legacy/", "gradle/backport-resources.gradle", "tools/backport_resources.py")):
        return LEGACY | BACKPORT
    if path.startswith(("core/", "common/gameplay/")) or path in {"targets.json", "tools/build.py"}:
        return ALL
    if path.startswith("tests/companions/fabric-1.20.1/") or path == "tests/companions/ModernMiningAcceptance.java":
        return {F20}
    if path.startswith("tests/companions/fabric-1.16.5/"):
        return {F16}
    if path.startswith("tests/companions/"):
        return {F16, F20}
    if path.startswith("tests/nbt/"):
        return {name for name in ALL if name.startswith("fabric-") and "nbt" in TARGETS[name].get("adapters", {})}
    if path.startswith(("adapters/bindings/v116/", "loaders/fabric-1.16.5/")):
        return LEGACY  # Forge also consumes Fabric exports.
    if path.startswith("adapters/bindings/v120/"):
        return BACKPORT
    if path.startswith("adapters/"):
        return {name for name in ALL if any(path.startswith(f"adapters/{kind}/{variant}/")
                for kind, variant in TARGETS[name].get("adapters", {}).items())}
    if path.startswith("common/shared/"):
        return CURRENT | BACKPORT
    if path.startswith("common/"):
        return CURRENT
    if path.startswith(("loaders/forge-1.16.5/", "tools/legacy/1.16.5/")):
        return {G16}
    if path.startswith("loaders/forge-1.20.1/"):
        for loader, target in (("forge", G20), ("neoforge", N20)):
            if path.startswith(f"loaders/forge-1.20.1/src/{loader}/"):
                return {target}
        return BACKPORT
    if path.startswith("loaders/fabric-1.20.1/"):
        return {F20}
    if path.startswith(tuple(TARGETS[F20]["inputs"])) and path.startswith("loaders/"):
        return {F20, F21}
    if path.startswith(("loaders/fabric-26.4.1/", "loaders/ports/", "tools/ports/", "tests/ports/")):
        return set()  # Experimental builds have their own CI jobs.
    for target in CURRENT:
        if path.startswith(f"loaders/{target}/"):
            return {target}
    if path.startswith("loaders/"):
        return CURRENT
    if path.startswith("modules/"):
        if "/legacy/" in path:
            return LEGACY
        if "/modern/" in path or path.split("/")[2:3] == ["java"]:
            return CURRENT | BACKPORT
        return ALL
    if path == ".github/actions/upload-evidence/action.yml":
        return set()  # Selection for the live scenarios is handled by review_clients.
    if path.startswith(".github/actions/fabric-gradle/"):
        return {F16, F20, F21}
    if path.startswith(".github/actions/forge-gradle/"):
        return {G21}
    if path in {".github/workflows/ci.yml", "tools/ci/changes.py", "tools/ci/shared_classes.py", "tools/ci/client_assets.py", "tools/ci/release_assets.py",
                "tools/ci/gradle-retry.sh", "tools/ci/central-retry.gradle"}:
        return ALL
    if path in {"tools/ci/SettingsAcceptance.java", "tools/ci/settings-acceptance.gradle",
                "tools/ci/LlmAcceptance.java", "tools/ci/llm-acceptance.gradle"}:
        return {F16, F20, F21, G20}
    if path.startswith((".github/workflows/", "tools/ci/", "tools/review", "tools/affected-targets")):
        return set()
    return ALL  # New build inputs and unknown layouts must not silently lose coverage.


def experimental_targets(paths):
    ports = {name for name, row in TARGETS.items() if row["status"] in {"experimental", "testing"}}
    if paths is None:
        return ports
    selected = set()
    for path in paths:
        if path.startswith(("core/", "common/gameplay/", "modules/", "gradle/", "tests/nbt/", "common/shared/", "common/src/main/resources/")) or path in {
            "tools/build.py", "tools/ci/changes.py", "tools/ci/shared_classes.py", "targets.json", "version.properties",
        }:
            return ports
        for name in ports:
            row = TARGETS[name]
            if path.startswith(row["project"] + "/") or any(
                path.startswith(f"adapters/{kind}/{variant}/") for kind, variant in row.get("adapters", {}).items()
            ) or path.startswith(tuple(row.get("inputs", []))):
                selected.add(name)
    return selected


def changes(event, before):
    # checkout@v4 fetch-depth:2 includes the base parent of the synthetic PR merge.
    # A multi-commit push can have an unfetched base. Fall back to the full build.
    base = "HEAD^1" if event == "pull_request" else before
    if event not in {"pull_request", "push"} or not base:
        return None
    diff = subprocess.run(["git", "diff", "--no-renames", "--name-only", "-z", base, "HEAD", "--"],
                          stdout=subprocess.PIPE)
    if diff.returncode:
        print("::warning::Cannot compare base commit, running all checks")
        return None
    return [os.fsdecode(p) for p in diff.stdout.split(b"\0") if p]


def plan(paths):
    if paths is None:
        return ALL, True
    targets = set()
    analyze = False
    for path in paths:
        targets.update(affected(path))
        if path.endswith((".java", ".kt", ".kts", ".gradle", ".properties", ".jar", "/gradlew")) or path in {
            ".github/workflows/codeql.yml", "tools/ci/changes.py", "tools/ci/gradle-retry.sh",
            "tools/ci/central-retry.gradle",
        }:
            analyze = True
    return targets, analyze


def review_clients(paths):
    """Run client probes and exercise all 1.20.1 save formats on persistence changes."""
    clients = {F16, F21, G20}
    upgrades = clients | BACKPORT
    if paths is None:
        return upgrades
    selected = set()
    for path in paths:
        if path in {".github/workflows/live.yml", ".github/actions/upload-evidence/action.yml",
                    "tools/world_upgrade_smoke.py", "tools/ci/serene_seasons.py"}:
            return upgrades
        if path.endswith(("/BoryaEntity.java", "/WorldSkills.java", "/SavedRecord.java",
                          "/CompanionBindings.java", "/McFriend.java", "/AiStorage.java", "/Appearance.java",
                          "/ArrivalHooks.java", "/SpawnApi.java", "/CompanionStorage.java", "/CompanionTags.java", "/CompanionMode.java",
                          "/WalkerBase.java", "/SackSlots.java", "/SackRules.java", "/BoryaSack.java",
                          "/StockItems.java", "/StockTools.java", "/CompanionBody.java", "/CompanionWorld.java",
                          "/PacketRegistration.java", "/PacketProtocol.java", "/PacketFormat.java", "/SkillSnapshot.java",
                          "/StoredItems.java", "/FriendshipStacks.java", "/WalkerEntity.java", "/SavedBag.java",
                          "/ArrivalPolicy.java", "/CompanionWear.java", "/CompanionDefaults.java",
                          "/PlatformTransport.java", "/PacketTransport.java", "/Platform.java", "/Network.java",
                          "/FirstAppearance.java", "/CompanionRegistry.java", "/CompanionState.java",
                          "/CompanionStyle.java", "/SkillRequests.java", "/SkillReplies.java", "/SkillSync.java",
                          "/SkillPackets.java")) or path.startswith("adapters/nbt/"):
            selected.update(BACKPORT & affected(path))
        if path.endswith(("/mcfriend.client.mixins.json", "/PlayerInfoTextures.java", "/TabTexture.java",
                          "/Sprites.java", "/Blur.java", "/GuiQuads.java", "/QuadVertices.java",
                          "/PortraitRenderer.java", "/PortraitFrame.java", "/PreviewVertices.java",
                          "/CoatModel.java", "/CompanionLooks.java", "/ClientBindings.java",
                          "/WalkerAppearance.java", "/SceneVertices.java", "/BoryaOptions.java",
                          "/SettingsBase.java", "/ClientApi.java", "/Client.java")):
            selected.update(clients & affected(path))
        if path.startswith("tools/ci/fabric-client/"):
            selected.add(F21)
        if path.startswith("tools/ci/forge-client/"):
            selected.add(G20)
        if path.startswith("tools/ci/world-upgrade/"):
            selected.update(clients)
        if path.endswith(".java") and any(part in path for part in (
                "/client/skills/", "/skills/", "/okno/", "/client/glow/", "/client/wheel/")):
            selected.update(clients & affected(path))
    return selected


def live_matrix(targets):
    rows = []
    for target in sorted(targets - {G16}):
        directory = TARGETS[target]["project"]
        row = dict(target=target, dir=directory, java="21")
        if target == N20:
            row["loader"] = "neoforge"
        rows.append(row)
        if target in {F21, G20}:
            rows.append(dict(row, suite="history" if target == F21 else "mods"))
    return rows


if __name__ == "__main__":
    files = changes(os.environ["GITHUB_EVENT_NAME"], os.environ.get("BEFORE"))
    original = files
    if files is not None and os.environ.get("LIVE") == "1":
        # Changing the PR selector or a packaging check does not change the game.
        files = [p for p in files if not p.startswith((".github/workflows/", "tools/ci/changes.py",
                                                        "tools/ci/shared_classes.py", "tools/ci/client_assets.py", "tools/ci/release_assets.py"))]
    targets, analyze = plan(files)
    if os.environ.get("LIVE") == "1" and os.environ["GITHUB_EVENT_NAME"] == "pull_request":
        rows = [row for row in live_matrix(review_clients(original)) if "suite" not in row]
    else:
        rows = live_matrix(targets)
    print("Selected builds:", sorted(targets), "CodeQL:", analyze)
    with Path(os.environ["GITHUB_OUTPUT"]).open("a") as out:
        print("experimental=" + json.dumps(sorted(experimental_targets(files))), file=out)
        print("targets=" + json.dumps(sorted(targets)), file=out)
        print("codeql=" + json.dumps(analyze), file=out)
        print("live=" + json.dumps(rows), file=out)
