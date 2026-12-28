"""Local front end for the same projects and target selection used by CI."""
import argparse
import os
from pathlib import Path
import subprocess
import sys
import tempfile

from ci.changes import TARGETS, experimental_targets, plan

ROOT = Path(__file__).resolve().parents[1]


def core_test():
    sources = sorted((ROOT / "core/src/main/java").rglob("*.java"))
    tests = ["food.RationsAcceptance", "skills.SkillProgressionAcceptance", "skills.FriendshipAcceptance", "settings.AiProviderAcceptance", "task.CraftingPlanAcceptance"]
    probes = [ROOT / "tools/ci" / (test.split(".")[-1] + ".java") for test in tests]
    with tempfile.TemporaryDirectory() as output:
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", output,
                        *sources, *probes], check=True)
        for test in tests:
            subprocess.run(["java", "-cp", output, "net.donila.friend." + test], check=True)


def affected_targets():
    # Include added, deleted, staged and untracked files.
    paths = set()
    for args in (["diff", "--no-renames", "--name-only", "HEAD"],
                 ["ls-files", "--others", "--exclude-standard"]):
        data = subprocess.check_output(["git", *args, "-z"], cwd=ROOT)
        paths.update(os.fsdecode(path) for path in data.split(b"\0") if path)
    result, _ = plan(paths)
    return result | experimental_targets(paths)


def command(name, row, testing):
    if "pipeline" in row:
        script = ROOT / row["project"] / "../tools" / row["pipeline"]
        return [sys.executable, str(script), "--jdk8", os.environ["JAVA_HOME_8_X64"],
                "--jdk21", os.environ["JAVA_HOME_21_X64"]]
    if "gradle" in row:
        runner = ["gradle"]
    else:
        runner = ["cmd.exe", "/c", "gradlew.bat"] if os.name == "nt" else ["sh", "./gradlew"]
    tasks = ["build"]
    if testing and name == "fabric-26.4.1":
        tasks.append("savedDataAcceptance")
    return runner + tasks + row.get("args", [])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["list", "build", "test"])
    select = parser.add_mutually_exclusive_group()
    select.add_argument("target", nargs="?", choices=sorted(TARGETS))
    select.add_argument("--all", action="store_true")
    select.add_argument("--minecraft", choices=sorted({n.split("-")[1] for n in TARGETS}))
    select.add_argument("--loader", choices=["fabric", "forge", "neoforge"])
    select.add_argument("--affected", action="store_true")
    select.add_argument("--core", action="store_true")
    args = parser.parse_args()
    if args.core and args.action != "test":
        parser.error("--core requires test")
    if args.action == "test":
        core_test()
        if args.core:
            return 0
        subprocess.run([sys.executable, ROOT / "tools/ci/test_gameplay.py"], cwd=ROOT, check=True)
    affected = affected_targets() if args.affected else None
    failed = []
    count = 0
    for name, row in TARGETS.items():
        loader, mc = name.split("-")
        if ((args.target and name != args.target) or (args.minecraft and args.minecraft != mc)
                or (args.loader and args.loader != loader) or (affected is not None and name not in affected)):
            continue
        if args.action == "list":
            print(f"{name:20} Java {row['java']:2}  {row['status']}")
            continue
        if "project" not in row:
            if args.target or args.minecraft:
                print(name, row["status"], file=sys.stderr)
            continue
        count += 1
        print("==>", name, flush=True)
        env = os.environ.copy()
        jdk = 25 if row["java"] == 25 else 21
        if home := env.get(f"JAVA_HOME_{jdk}_X64"):
            env["JAVA_HOME"] = home
        try:
            subprocess.run(command(name, row, args.action == "test"), cwd=ROOT / row["project"],
                           env=env, check=True)
        except (KeyError, OSError, subprocess.CalledProcessError) as error:
            print(name, error, file=sys.stderr)
            failed.append(name)
    if failed:
        print("Failed:", ", ".join(failed), file=sys.stderr)
        return 1
    if not count and args.action != "list" and affected is None:
        parser.error("No buildable targets for this selection")
    return 0


if __name__ == "__main__":
    sys.exit(main())
