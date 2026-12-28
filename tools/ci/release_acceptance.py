"""Offline publication checks. No token, repository writes or release API calls."""
import json
from contextlib import chdir
from unittest.mock import patch
import candidate
import os
from pathlib import Path
import subprocess
import tempfile
from textwrap import dedent
import unittest
import zipfile

from release_assets import feeds, prepare, verify_revision

WORKFLOW = Path(".github/workflows/release.yml").read_text(encoding="utf-8")


class ReleaseSafety(unittest.TestCase):
    def test_publication_matrix(self):
        expected = {f"{mc}-{loader} {mc} {loader} {bytecode - 44}"
                    for mc, loaders in candidate.TARGETS.items() for loader, bytecode in loaders.items()}
        for tag, count in (("v1.0.4", 5), ("v1.0.9", 7), ("v1.1.0-rc.1", len(expected))):
            rows = subprocess.check_output(
                ["bash", "-ec", "source tools/publish-common.sh; publish_targets"],
                env=dict(os.environ, TAG=tag), text=True).splitlines()
            self.assertEqual(len(rows), count)
            if tag.startswith("v1.1."):
                self.assertEqual(set(rows), expected)
        for mc, loaders in candidate.TARGETS.items():
            for loader in loaders:
                if (mc, loader) != ("1.16.5", "forge"):
                    self.assertIn(f"asset_suffix: {mc}-{loader}", WORKFLOW)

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
        for feed in stable.values():
            self.assertEqual(feed["promos"]["1.21.1-recommended"], "1.2.3")
            self.assertNotIn("1.21.2-latest", feed["promos"])


if __name__ == "__main__":
    unittest.main()
