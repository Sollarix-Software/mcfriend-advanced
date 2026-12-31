"""Local front end for the same projects and target selection used by CI."""
import argparse
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

from ci.changes import TARGETS, experimental_targets, plan

ROOT = Path(__file__).resolve().parents[1]


def core_test():
    sources = sorted((ROOT / "core/src/main/java").rglob("*.java"))
    tests = ["entity.SocialLifeAcceptance", "food.RationsAcceptance", "skills.SkillProgressionAcceptance", "skills.FriendshipAcceptance", "settings.AiProviderAcceptance", "task.CraftingPlanAcceptance"]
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


def command(name, row, testing, *, retry=False):
    if "pipeline" in row:
        script = ROOT / row["pipeline"]
        return [sys.executable, str(script), "--jdk8", os.environ["JAVA_HOME_8_X64"],
                "--jdk21", os.environ["JAVA_HOME_21_X64"]]
    if retry:
        # CI matrix jobs use both the checked-in wrapper and setup-gradle's launcher.
        runner = ["bash", str(ROOT / "tools/ci/gradle-retry.sh"),
                  "gradle" if "gradle" in row else "./gradlew"]
    elif "gradle" in row:
        runner = ["gradle"]
    else:
        runner = ["cmd.exe", "/c", "gradlew.bat"] if os.name == "nt" else ["sh", "./gradlew"]
    tasks = ["build"]
    if testing and name.startswith("fabric-26."):
        tasks.append("savedDataAcceptance")
    if row["project"] == "loaders/ports" and name.startswith("forge-"):
        # Use the installer's hash-checked binary patches for batch builds.
        # The ForgeGradle project is still available for IDE/source workflows.
        tasks.append("-PforgeBinary")
    return runner + tasks + row.get("args", [])


def gradle_java(row):
    # Loom 1.20 runs on Java 25. The 1.21.x compiler toolchain still targets Java 21.
    return 25 if row["java"] == 25 or row.get("project") == "loaders/ports" else 21


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["list", "build", "test", "adapters", "sources", "matrix"])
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
    matrix = args.action == "matrix"
    if matrix:
        from ports import artifacts
        if args.affected or not (args.all or args.target or args.minecraft or args.loader):
            parser.error("Use matrix --all, --loader <loader>, --minecraft <version> or matrix <target>")
        selected = artifacts.targets()
        mod_version = artifacts.version()
        parent = ROOT / "build/ports"
        parent.mkdir(parents=True, exist_ok=True)
        directory = Path(tempfile.mkdtemp(prefix="matrix-", dir=parent))
        print("Verified JARs:", directory, flush=True)
    if args.action == "adapters":
        if args.target or args.affected or args.loader:
            parser.error("Use adapters --minecraft <version> or adapters --all (loader independent)")
        return subprocess.call([sys.executable, "-B", ROOT / "tools/ports/verify.py",
                                *([args.minecraft] if args.minecraft else [])], cwd=ROOT)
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
        if matrix:
            if name not in selected:
                continue
        elif args.action == "sources":
            if row.get("project") != "loaders/ports":
                continue
        elif row["status"] == "adapters" and not args.target:
            # An explicit target can be used to work on a port. A normal
            # build must never package unverified adapters as release JARs.
            continue
        if "project" not in row:
            if args.target or args.minecraft:
                print(name, row["status"], file=sys.stderr)
            continue
        count += 1
        print("==>", name, flush=True)
        env = os.environ.copy()
        jdk = gradle_java(row)
        if home := env.get(f"JAVA_HOME_{jdk}_X64"):
            env["JAVA_HOME"] = home
        try:
            run = (["gradle", *row["args"], "-PsourcesOnly", "prepareMinecraftPort"]
                   if args.action == "sources" else command(name, row, matrix or args.action == "test",
                       retry=matrix and env.get("GITHUB_ACTIONS") == "true" and os.name == "posix"))
            if matrix:
                run.extend(["worldSaveAcceptance", "-Pmod_version=" + mod_version])
                env["CI"] = "true"
                # The wrapper-based Fabric 1.21.1 build uses an older Loom.
                # Keep local matrix builds usable with offline Gradle caches.
                if env.get("GITHUB_ACTIONS") == "true" and loader == "fabric" and "gradle" in row:
                    from ports.verify import prefetch_loom
                    prefetch_loom(mc)
            subprocess.run(run, cwd=ROOT / row["project"],
                           env=env, check=True)
            if matrix:
                artifacts.collect(directory, name, mod_version)
        except (KeyError, OSError, ValueError, zipfile.BadZipFile, subprocess.CalledProcessError) as error:
            print(name, error, file=sys.stderr)
            failed.append(name)
    if matrix:
        print(f"Verified {count - len(failed)}/{count} JARs in {directory}")
    if failed:
        print("Failed:", ", ".join(failed), file=sys.stderr)
        return 1
    if not count and args.action != "list" and affected is None:
        parser.error("No buildable targets for this selection")
    return 0


if __name__ == "__main__":
    sys.exit(main())
