"""Regression cases for the adapter checks, runnable without Minecraft or Git."""
import unittest
from unittest.mock import patch

import check_adapters as guard


NATIVE = "import net.minecraft.core.BlockPos;\n"
RULE = """int score(int stock, int wanted) {
    if (stock < wanted) {
        stock = stock + reserve();
        if (stock < wanted) return -1;
    }
    return Math.max(stock - wanted - reserved(), 0);
}"""


def sample(code, source=guard.LEGACY, path="task/Sample.java"):
    return list(guard.methods(source, path, code))


class AdapterTest(unittest.TestCase):
    def test_native_delegation(self):
        code = NATIVE + """class Sample {
            void tick() { if (isServer()) logic.tick(world()); }
            boolean claims() { return logic.claims(who()); }
            int shape(BlockPos p) {
                if (p == null) return 0;
                if (world.isEmpty(p)) return 1;
                return 2;
            }
        }"""
        self.assertEqual([], list(guard.violations(sample(code))))

    def test_task_selection_and_loop(self):
        for source in (guard.LEGACY, guard.MODERN, guard.PORT, "adapters/game/v121"):
            for method in ("boolean claims() { return hungry() && !fleeing(); }",
                           "void tick() { for (Task t : tasks) if (t.urgent()) t.run(); }",
                           "void tick() throws Exception { if (ready()) start(); else waitMore(); }"):
                with self.subTest(source=source, method=method):
                    errors = list(guard.violations(sample(NATIVE + method, source)))
                    self.assertEqual(1, len(errors))
                    self.assertIn("Sample.java:2", errors[0])

    def test_pure_decisions_belong_in_gameplay(self):
        for source, path in [(guard.LEGACY, "move/Jump.java"),
                             ("adapters/minecraft/v26", "platform/EntityCompat.java")]:
            code = "// net.minecraft is only a comment\n" + RULE
            self.assertTrue(list(guard.violations(sample(code, source, path))))
        self.assertFalse(list(guard.violations(sample(RULE, guard.GAMEPLAY))))

    def test_mixed_adapter_does_not_hide_local_arithmetic(self):
        code = NATIVE + """int choose(int energy, int risk) {
            if (energy < 10) return 1;
            if (risk > 20) return 2;
            return 0;
        }"""
        items = sample(code, "adapters/game/v121", "platform/GameCompat.java")
        self.assertTrue(list(guard.violations(items)))

    def test_anonymous_override_and_literals(self):
        code = r'''
            class Example {
                String hint = """
                    } if (hungry) { tick() // while
                    """;
                Task task = new Task() {
                    @Override public void tick(
                        @Named("if (x)") Player player) {
                        char c = '}';
                        log("say \"while\" // if }");
                        /* if (test) { } */ logic.tick(player);
                    }
                };
            }'''
        methods = sample(code)
        self.assertEqual(["tick"], [m.name for m in methods])
        self.assertFalse(list(guard.violations(methods)))

    def test_copied_body_ignores_comments_and_method_name(self):
        original = sample(NATIVE + RULE)
        copy = RULE.replace("score", "balance").replace("stock =", "stock /* } */\n=")
        for source in (guard.MODERN, guard.GAMEPLAY, guard.PORT):
            other = sample(NATIVE + copy, source, "move/Another.java")
            errors = list(guard.violations(original + other))
            self.assertEqual(1, len(errors))
            self.assertIn("Another.java:2", errors[0])
            self.assertIn("Sample.java:2", errors[0])
        other = sample(NATIVE + copy.replace("-1", "-2"), guard.MODERN)
        self.assertFalse(list(guard.violations(original + other)))

    def test_new_modern_duplicate_including_synchronized_edit(self):
        pair = sample(NATIVE + RULE, "common") + sample(NATIVE + RULE, guard.BACKPORT)
        self.assertTrue(list(guard.violations(pair, lambda files: {})))
        baseline = {(m.file, m.name): {m.body} for m in pair}
        self.assertFalse(list(guard.violations(pair, lambda files: baseline)))
        modified = [sample(NATIVE + RULE.replace("-1", "-3"), m.source)[0] for m in pair]
        self.assertTrue(list(guard.violations(modified, lambda files: baseline)))

    def test_port_overlay_and_adapter_copies_need_no_git_history(self):
        for source in (guard.PORT, "adapters/nbt/v26"):
            pair = sample(NATIVE + RULE, "common") + sample(NATIVE + RULE, source)
            self.assertTrue(list(guard.violations(pair)))

    def test_git_batch_handles_missing_and_utf8(self):
        item, = sample(NATIVE + RULE, "common")
        text = ("// мир\n" + NATIVE + RULE).encode("utf-8")
        batch = b"abc:a.java missing\n" + f"abc blob {len(text)}\n".encode() + text + b"\n"
        with patch("check_adapters.subprocess.check_output", side_effect=["abc\n", batch]):
            actual = guard.previous(".", "HEAD^1", {"a.java", item.file})
        self.assertEqual({(item.file, item.name): {item.body}}, actual)

    def test_move_preserves_original_method_for_comparison(self):
        item, = sample(NATIVE + RULE, guard.BACKPORT)
        text = (NATIVE + RULE).encode()
        moved = f"R100\0old/Sample.java\0{item.file}\0".encode()
        batch = f"abc blob {len(text)}\n".encode() + text + b"\n"
        with patch("check_adapters.subprocess.check_output", side_effect=["abc\n", moved, batch]) as git:
            actual = guard.previous(".", "HEAD^1", {item.file})
        self.assertEqual(b"abc:old/Sample.java\n", git.call_args.kwargs["input"])
        self.assertEqual({(item.file, item.name): {item.body}}, actual)


if __name__ == "__main__":
    unittest.main()
