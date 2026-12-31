"""Offline publication checks. No token, repository writes or release API calls."""
import hashlib
import json
from contextlib import chdir
from unittest.mock import patch
import candidate
import release_assets
import os
from pathlib import Path
import re
import subprocess
import tempfile
from textwrap import dedent
import unittest
import zipfile

from release_assets import build_matrix, feeds, prepare, publication_targets, verify_refmaps, verify_revision

WORKFLOW = Path(".github/workflows/release.yml").read_text(encoding="utf-8")


class ReleaseSafety(unittest.TestCase):
    def test_refmaps_after_cache_restore(self):
        for mc, loader in (("1.16.5", "fabric"), ("1.20.1", "forge"), ("1.20.1", "neoforge"),
                           ("1.20.1", "fabric"), ("1.21.1", "fabric")):
            for fault in ("none", "missing", "no_reference", "empty"):
                with self.subTest(mc=mc, loader=loader, fault=fault), tempfile.TemporaryDirectory() as temp:
                    path = Path(temp, "mod.jar")
                    client = "mcfriend-client.mixins.json" if mc == "1.16.5" else "mcfriend.client.mixins.json"
                    with zipfile.ZipFile(path, "w") as jar:
                        config = json.dumps({"refmap": "test.json"})
                        jar.writestr("mcfriend.mixins.json", config)
                        jar.writestr(client, "{}" if fault == "no_reference" else config)
                        if fault != "missing":
                            mappings = {} if fault == "empty" else {"path/Mixin": {"method": "mapped"}}
                            jar.writestr("test.json", json.dumps({"mappings": mappings}))
                    with zipfile.ZipFile(path) as jar:
                        if fault == "none":
                            self.assertIn("test.json", verify_refmaps(jar, mc, loader))
                        else:
                            with self.assertRaises(ValueError):
                                verify_refmaps(jar, mc, loader)

    def test_publication_matrix(self):
        expected = {f"{mc}-{loader} {mc} {loader} {bytecode - 44}"
                    for mc, loaders in candidate.TARGETS.items() for loader, bytecode in loaders.items()}
        games = [f"1.21.{n}" for n in range(1, 12)] + ["26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4", "26.4.1"]
        rc2 = expected | {f"{mc}-{loader} {mc} {loader} {25 if mc.startswith('26.') else 21}"
                          for mc in games for loader in ("fabric", "forge", "neoforge")
                          if (mc, loader) != ("1.21.2", "forge")}
        self.assertEqual(len(rc2), 58)
        previous = expected - {"1.20.1-fabric 1.20.1 fabric 17"}
        for tag, assets in (("v1.0.4", previous - {"1.16.5-forge 1.16.5 forge 8",
                                                    "1.20.1-neoforge 1.20.1 neoforge 17"}),
                            ("v1.0.9", previous), ("v1.1.0-rc.1", previous),
                            ("v1.1.0-rc.2", rc2), ("v1.1.0", expected),
                            ("v1.1.1", rc2), ("v1.1.1-rc.1", rc2), ("v1.2.0", rc2), ("v2.0.0-beta.1", rc2)):
            rows = subprocess.check_output(
                ["bash", "-ec", "source tools/publish-common.sh; publish_targets"],
                env=dict(os.environ, TAG=tag), text=True).splitlines()
            self.assertCountEqual(rows, assets)
        matrix = build_matrix("1.1.1")
        self.assertEqual(matrix, build_matrix("1.1.0-rc.2"))
        self.assertCountEqual([row["asset_suffix"] for row in matrix] + ["1.16.5-forge"],
                              [item.split()[0] for item in rc2])
        self.assertEqual(sum(row["modern"] for row in matrix), 53)
        for row in matrix:
            mc, loader = row["asset_suffix"].split("-")
            self.assertEqual(row["target"], f"{loader}-{mc}")
            self.assertEqual(row["loader"], loader)
            self.assertTrue(Path(row["dir"], "build.gradle").is_file())
            self.assertEqual(row["modern"], mc in games)
            self.assertEqual(bool(row["gradle"]), mc in games[1:])
        self.assertIn("fromJSON(needs.verify-version.outputs.builds)", WORKFLOW)

    def test_future_port_cannot_replace_a_missing_build(self):
        registry = release_assets.REGISTRY
        with patch.dict(registry, {"fabric-26.5": registry["fabric-26.4.1"]}):
            self.assertIn("fabric-26.5", publication_targets("1.2.0"))
            self.assertNotIn("fabric-26.5", publication_targets("1.1.0-rc.2"))
            del registry["fabric-1.21.1"]
            with self.assertRaisesRegex(ValueError, "fabric-1.21.1"):
                publication_targets("1.2.0")

    def test_rehearsal_cannot_publish(self):
        rehearsal, publish = WORKFLOW.split("\n  publish:\n")
        self.assertNotIn("environment: release", rehearsal)
        self.assertIn("if: github.event_name == 'workflow_dispatch' && inputs.rehearse", rehearsal)
        self.assertIn("if: github.event_name == 'push'\n", publish.split("\n  publish-modrinth:")[0])
        self.assertEqual(WORKFLOW.count('release_assets.py --verify-dist dist "$VER" "$GITHUB_SHA"'), 2)

    def test_manual_retry_only_publishes_to_selected_destination(self):
        sites = ("modrinth", "curseforge", "discord")
        choice = WORKFLOW.split("\n      destination:\n", 1)[1].split("\n\n", 1)[0]
        self.assertIn("        type: choice\n", choice)
        self.assertIn("        default: all\n", choice)
        self.assertCountEqual(re.findall(r"^          - (.+)$", choice, re.MULTILINE), ("all", *sites))
        jobs = WORKFLOW.split("\n  publish-")[1:]
        self.assertCountEqual([job.split(":", 1)[0] for job in jobs], sites)
        for job in jobs:
            site = job.split(":", 1)[0]
            with self.subTest(site=site):
                header, steps = job.split("\n    steps:\n", 1)
                self.assertIn("\n    environment: release\n", header)
                guard = " ".join(header.split("\n    if: >-\n")[1].split())
                push = "github.event_name == 'push' && needs.publish.result == 'success'"
                if site == "curseforge":
                    push += " && needs.publish-modrinth.result != 'cancelled'"
                manual = ("github.event_name == 'workflow_dispatch' && !inputs.rehearse "
                          f"&& (inputs.destination == 'all' || inputs.destination == '{site}')")
                self.assertEqual(guard, f"always() && ( ({push}) || ({manual}) )")
                self.assertEqual(re.findall(r"tools/publish-([a-z]+)\.sh", steps), [site])

    def test_release_transfer(self):
        version = "1.1.1"
        for fault in ("none", "corrupt", "extra", "missing", "malformed", "mixed"):
            with self.subTest(fault=fault), tempfile.TemporaryDirectory() as temp:
                root = Path(temp)
                for target in publication_targets(version):
                    loader, mc = target.split("-")
                    jar = root / f"mcfriend-{version}-{mc}-{loader}.jar"
                    revision = "b" if fault == "mixed" and target == "forge-26.4" else "a"
                    with zipfile.ZipFile(jar, "w") as archive:
                        archive.writestr("assets/mcfriend/beta.txt", revision * 40 + "\n")
                    signature = root / f"{mc}-{loader}.sha256"
                    digest = hashlib.sha256(jar.read_bytes()).hexdigest()
                    signature.write_text(f"{digest}  {jar.name}\n")
                if fault == "corrupt":
                    jar.write_text("changed")
                elif fault == "extra":
                    (root / "extra.jar").touch()
                elif fault == "missing":
                    signature.unlink()
                elif fault == "malformed":
                    signature.write_text(f"{digest}  another.jar\n")
                with patch("release_assets.verify") as verify_jar:
                    if fault == "none":
                        prepare(root, version, "a" * 40, publication=True)
                        self.assertEqual(verify_jar.call_count, 58)
                        self.assertEqual(len(list(root.glob("*.jar"))), 58)
                        for filename, data in feeds(version).items():
                            self.assertEqual(json.loads((root / filename).read_text()), data)
                        self.assertFalse(list(root.glob("*.sha256")))
                    else:
                        with self.assertRaises(ValueError):
                            prepare(root, version, "a" * 40, publication=True)
                        verify_jar.assert_not_called()

    def test_candidate_transfer(self):
        for fault in ("none", "corrupt", "extra", "missing"):
            with self.subTest(fault=fault), tempfile.TemporaryDirectory() as temp, chdir(temp):
                root = Path("incoming")
                root.mkdir()
                source = Path("build.jar")
                for mc, loaders in candidate.TARGETS.items():
                    for loader in loaders:
                        target = f"{loader}-{mc}"
                        source.write_text(target)
                        candidate.stage(target, "1.1.0", source)
                        folder = root / ("candidate-" + target)
                        Path("candidate").rename(folder)
                if fault == "corrupt":
                    next(folder.glob("*.jar")).write_text("changed")
                elif fault == "extra":
                    (folder / "extra.jar").touch()
                elif fault == "missing":
                    (folder / "sha256").unlink()
                with patch.object(candidate, "prepare") as prepare_dist:
                    if fault == "none":
                        candidate.check("1.1.0", "a" * 40)
                        prepare_dist.assert_called_once_with(Path("dist"), "1.1.0", "a" * 40)
                        self.assertEqual(len(list(Path("dist").glob("*.jar"))), 8)
                    else:
                        with self.assertRaises(ValueError):
                            candidate.check("1.1.0", "a" * 40)
                        prepare_dist.assert_not_called()

    def test_require_the_same_checkout(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            names = ["first.jar", "second.jar"]
            def write(name, stamp):
                with zipfile.ZipFile(root / name, "w") as jar:
                    jar.writestr("assets/mcfriend/beta.txt", stamp + "\n")
            for name in names:
                write(name, "a" * 40)
            verify_revision(root, names, "a" * 40)
            with self.assertRaises(ValueError):
                verify_revision(root, names, "b" * 40)
            for stale in ["b" * 40, "source archive", "old beta"]:
                write(names[0], stale)
                with self.assertRaises(ValueError):
                    verify_revision(root, names)

    def shell(self, script, **env):
        with tempfile.TemporaryDirectory() as directory:
            return subprocess.run(
                ["bash", "-euc", script], cwd=directory, text=True, capture_output=True,
                env={"PATH": os.environ["PATH"], "TMPDIR": directory, **env},
            )

    def test_drafts(self):
        script = dedent(WORKFLOW[WORKFLOW.index('          notes="$(mktemp)"'):WORKFLOW.index('          body="$(mktemp)"')])
        mock = 'gh() { [[ "$1" == api ]] || exit 99; echo "$TEST"; }\n'
        for tags in [[], ["v2"], ["v2", "v3"], ["v1"], ["v1", "v2"], ["v1", "v1"], ["published"]]:
            with self.subTest(tags=tags):
                pages = [[dict(tag_name=t if t != "published" else "v1", name="v1",
                               draft=t != "published", body="notes " + t)] for t in tags]
                run = self.shell(mock + script + 'cat "$notes"', TAG="v1", GITHUB_REPOSITORY="fixture",
                                 TEST=json.dumps(pages))
                if "published" in tags or tags.count("v1") > 1:
                    self.assertEqual(run.returncode, 1)
                else:
                    self.assertEqual(run.returncode, 0, run.stderr)
                    self.assertEqual(run.stdout.strip(), "notes v1" if "v1" in tags else "Build v1.")
        self.assertNotIn("gh release delete", WORKFLOW)

    def test_wrong_version(self):
        script = dedent(WORKFLOW[WORKFLOW.index('          tag="${GITHUB_REF_NAME}"'):WORKFLOW.index("  build:\n")])
        run = self.shell("echo mod_version=1.2.3 > version.properties\n" + script,
                         GITHUB_REF_NAME="v1.2.4", GITHUB_OUTPUT="out")
        self.assertNotEqual(run.returncode, 0)
        self.assertIn("НЕСОВПАДЕНИЕ", run.stderr)

    def test_wrong_set(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory)
            for name in [None, "extra.jar", "mcfriend-1.0.0-1.21.1-fabric.jar"]:
                if name:
                    (path / name).touch()
                with self.assertRaisesRegex(ValueError, "Unexpected or missing"):
                    prepare(path, "1.0.0")

    def test_candidates(self):
        script = dedent(WORKFLOW[WORKFLOW.index('          mapfile -t jars'):WORKFLOW.index('      - name: jar\n')])
        for count in range(3):
            prefix = "mkdir -p dist build/libs; touch build/libs/mcfriend-sources.jar\n"
            prefix += "".join(f"touch build/libs/mcfriend-{n}.jar\n" for n in range(count))
            result = self.shell(prefix + script, VER="1.2.3", SUFFIX="1.21.1-fabric", DIR=".")
            self.assertEqual(result.returncode == 0, count == 1, result.stderr)

    def test_updates(self):
        self.assertEqual(feeds("1.2.3-rc.1"), {})
        stable = feeds("1.2.3")
        self.assertEqual(set(stable), {"updates-forge.json", "updates-neoforge.json"})
        self.assertNotIn("1.16.5-latest", stable["updates-neoforge.json"]["promos"])
        for loader in ("forge", "neoforge"):
            name = f"updates-{loader}.json"
            games = {t.split("-")[1] for t in publication_targets("1.2.3") if t.startswith(loader + "-")}
            self.assertEqual(len(games), 19)
            self.assertEqual(set(stable[name]) - {"homepage", "promos"}, games)
            self.assertEqual(stable[name]["promos"], {f"{mc}-{channel}": "1.2.3"
                             for mc in games for channel in ("latest", "recommended")})
            self.assertNotIn("1.21.2-latest", feeds("1.1.0")[name]["promos"])
        self.assertIn("1.21.2-latest", stable["updates-neoforge.json"]["promos"])
        self.assertNotIn("1.21.2-latest", stable["updates-forge.json"]["promos"])


if __name__ == "__main__":
    unittest.main()
