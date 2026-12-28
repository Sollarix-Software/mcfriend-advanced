import tempfile
import unittest
from pathlib import Path

from post_fixes import apply_sites
from mixin_srg import rewrite_selector
from transpile_java8 import transpile_records


class PostFixTests(unittest.TestCase):
    def test_explicit_record_display_name(self):
        source = """public record Order(String name) {
            @Override public String toString() { return name; }
        }"""
        converted, count = transpile_records(source)
        self.assertEqual(count, 1)
        self.assertEqual(converted.count("String toString()"), 1)
        self.assertIn("return name;", converted)
        self.assertIn("public int hashCode()", converted)

    def test_world_constructor_descriptor(self):
        tiny = {"net/minecraft/world/level/LevelInfo": "net/minecraft/world/WorldSettings"}
        selector = "<init>(Lnet/minecraft/world/level/LevelInfo;Lcom/mojang/serialization/Lifecycle;)V"
        result = rewrite_selector(selector, "LevelProperties", {}, {}, tiny, {}, [], "Inject")
        self.assertEqual(result, "<init>(Lnet/minecraft/world/WorldSettings;Lcom/mojang/serialization/Lifecycle;)V")

    def test_partial_conversion_and_repeat(self):
        with tempfile.TemporaryDirectory() as name:
            root = Path(name)
            source = root / "Sample.java"
            source.write_text("beforeA afterB")
            sites = [("Sample.java", "beforeA", "afterA"), ("Sample.java", "beforeB", "afterB")]
            self.assertEqual(apply_sites(root, sites), (1, 1))
            self.assertEqual(source.read_text(), "afterA afterB")
            self.assertEqual(apply_sites(root, sites), (0, 2))

    def test_drift_and_missing_file_stop_before_write(self):
        with tempfile.TemporaryDirectory() as name:
            root = Path(name)
            source = root / "Sample.java"
            source.write_text("beforeA beforeB beforeB")
            sites = [("Sample.java", "beforeA", "afterA"), ("Sample.java", "beforeB", "afterB"),
                     ("Deleted.java", "old", "new")]
            with self.assertRaises(ValueError) as error:
                apply_sites(root, sites)
            self.assertIn("Sample.java: unexpected source", str(error.exception))
            self.assertIn("Deleted.java: missing file", str(error.exception))
            self.assertEqual(source.read_text(), "beforeA beforeB beforeB")


if __name__ == "__main__":
    unittest.main()
