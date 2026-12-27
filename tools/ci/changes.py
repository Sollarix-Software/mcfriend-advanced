"""Plan jobs from the actual merge tree, including deletions and both sides of moves."""
import json
import os
import subprocess
from pathlib import Path

F16, G16 = "fabric-1.16.5", "forge-1.16.5"
G20, N20 = "forge-1.20.1", "neoforge-1.20.1"
F21, G21, N21 = "fabric-1.21.1", "forge-1.21.1", "neoforge-1.21.1"
LEGACY, BACKPORT, CURRENT = {F16, G16}, {G20, N20}, {F21, G21, N21}
ALL = LEGACY | BACKPORT | CURRENT
ASSETS = "common/src/main/resources/assets/mcfriend/"


def affected(path):
    if path.startswith(("docs/", ".github/ISSUE_TEMPLATE/")) or path in {
        "LICENSE", ".gitignore", ".gitattributes", ".github/CODEOWNERS",
        "versions/1.16.5/DELTA.md", "versions/forge-1.20.1/DELTA.md",
    } or ("/" not in path and path.endswith(".md")):
        return set()
    # Dialogue .md files are packaged resources, unlike repository documentation.
    if path.startswith((ASSETS + "lang/", ASSETS + "lines/", ASSETS + "lines_")):
        return ALL
    if path.startswith((ASSETS + "textures/entity/skins/", ASSETS + "textures/gui/glow/")):
        return CURRENT | BACKPORT
    if path.startswith("common/"):
        return CURRENT
    if path.startswith("versions/1.16.5/"):
        if path.startswith(("versions/1.16.5/forge/", "versions/1.16.5/tools/")):
            return {G16}
        return LEGACY  # Forge also consumes Fabric's exported inputs.
    if path.startswith("versions/forge-1.20.1/"):
        for loader, target in (("forge", G20), ("neoforge", N20)):
            if path.startswith(f"versions/forge-1.20.1/forge/src/{loader}/"):
                return {target}
        return BACKPORT
    if path.startswith("loaders/fabric-26.4.1/"):
        return set()  # Separate Java 25 workflow.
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
    if path.startswith(".github/actions/fabric-gradle/"):
        return {F16, F21}
    if path.startswith(".github/actions/forge-gradle/"):
        return {G21}
    if path in {".github/workflows/ci.yml", "tools/ci/changes.py", "tools/ci/client_assets.py", "tools/ci/release_assets.py",
                "tools/ci/gradle-retry.sh", "tools/ci/central-retry.gradle"}:
        return ALL
    if path in {"tools/ci/SettingsAcceptance.java", "tools/ci/settings-acceptance.gradle"}:
        return {F16, F21, G20}
    if path in {"tools/ci/LlmAcceptance.java", "tools/ci/llm-acceptance.gradle"}:
        return {F21, G20}
    if path.startswith((".github/workflows/", "tools/ci/", "tools/review", "tools/affected-targets")):
        return set()
    return ALL  # New build inputs and unknown layouts must not silently lose coverage.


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


def live_matrix(targets):
    rows = []
    for target in sorted(targets - {G16}):
        directory = "loaders/" + target
        if target in BACKPORT:
            directory = "versions/forge-1.20.1/forge"
        elif target == F16:
            directory = "versions/1.16.5/fabric"
        row = dict(target=target, dir=directory, java="21")
        if target == N20:
            row["loader"] = "neoforge"
        rows.append(row)
        if target in {F21, G20}:
            rows.append(dict(row, suite="history" if target == F21 else "mods"))
    return rows


if __name__ == "__main__":
    files = changes(os.environ["GITHUB_EVENT_NAME"], os.environ.get("BEFORE"))
    if files is not None and os.environ.get("LIVE") == "1":
        # Changing the PR selector or a packaging check does not change the game.
        files = [p for p in files if not p.startswith((".github/workflows/", "tools/ci/changes.py",
                                                        "tools/ci/client_assets.py", "tools/ci/release_assets.py"))]
    targets, analyze = plan(files)
    rows = live_matrix(targets)
    print("Selected builds:", sorted(targets), "CodeQL:", analyze)
    with Path(os.environ["GITHUB_OUTPUT"]).open("a") as out:
        print("targets=" + json.dumps(sorted(targets)), file=out)
        print("codeql=" + json.dumps(analyze), file=out)
        print("live=" + json.dumps(rows), file=out)
