"""Offline checks for per-job Forge installation reuse."""
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

from serene_seasons import install_loader


def fixture(directory, installer, java):
    (directory / "libraries").mkdir()
    (directory / "libraries/loader.jar").write_bytes(b"loader")
    for name in ("run.sh", "forge-shim.jar", "user_jvm_args.txt", "installer.jar", "server.properties"):
        (directory / name).write_text(name)


class LoaderAcceptance(unittest.TestCase):
    def test_isolation(self):
        with tempfile.TemporaryDirectory() as temp, patch.dict(os.environ, RUNNER_TEMP=temp, MCFRIEND_REUSE_LOADER="1"), \
                patch("serene_seasons.install_forge", side_effect=fixture) as install:
            first, second = Path(temp) / "first", Path(temp) / "second"
            install_loader(first, "forge-1.21.1", "java")
            (first / "libraries/loader.jar").write_bytes(b"changed")
            second.mkdir()
            (second / "user_jvm_args.txt").write_text("-Xmx2G")
            self.assertEqual(install_loader(second, "forge-1.21.1", "java"), ["bash", "run.sh", "nogui"])
            self.assertEqual(install.call_count, 1)
            self.assertEqual((second / "libraries/loader.jar").read_bytes(), b"loader")
            self.assertEqual((second / "user_jvm_args.txt").read_text(), "-Xmx2G")
            self.assertTrue((second / "forge-shim.jar").exists())
            self.assertFalse((second / "installer.jar").exists())
            self.assertFalse((second / "server.properties").exists())
            install_loader(Path(temp) / "third", "neoforge-1.21.1", "java")
            self.assertEqual(install.call_count, 2)


if __name__ == "__main__":
    unittest.main()
