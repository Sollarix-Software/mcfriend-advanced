"""Regression cases for the adapter checks, runnable without Minecraft or Git."""
from pathlib import Path
import tempfile
import unittest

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
        for source in (guard.LEGACY, guard.MODERN, guard.BACKPORT, guard.PORT, "adapters/game/v121"):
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
        for source, path in (("adapters/game/v121", "platform/GameCompat.java"),
                             (guard.BACKPORT, "entity/ArrivalHooks.java")):
            self.assertTrue(list(guard.violations(sample(code, source, path))))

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

    def test_modern_duplicates_are_checked_without_history(self):
        for path in ("task/Sample.java", "client/Screen.java", "entity/Data.java"):
            pair = sample(NATIVE + RULE, "common", path) + sample(NATIVE + RULE, guard.BACKPORT, path)
            self.assertTrue(list(guard.violations(pair)), path)

    def test_renamed_parameters_and_locals(self):
        body = NATIVE + RULE.replace("int stock", "Map<K, V> bag, int stock").replace(
            "stock = stock + reserve();", "int delta = bag.reserve(); stock = stock + delta;")
        copy = body.replace("bag", "inventory").replace("stock", "count").replace("delta", "spare")
        first = sample(body, "common")
        self.assertEqual(1, len(list(guard.violations(first + sample(copy, guard.BACKPORT)))))
        for changed in (copy.replace("reserve()", "available()"), copy.replace("return -1", "return 0"),
                        copy.replace("int count, int wanted", "int wanted, int count")):
            self.assertFalse(list(guard.violations(first + sample(changed, guard.BACKPORT))))

    def test_co_compiled_factories_and_short_lookups(self):
        ids = "Object named(String ns, String path) { return new ResourceLocation(ns, path); }"
        one = sample(NATIVE + ids, guard.BACKPORT, "platform/GameIds.java")
        two = ids.replace("named", "of").replace("path", "id")
        for version in ("v120", "v121"):
            other = sample(NATIVE + two, "adapters/minecraft/" + version, "platform/ResourceIds.java")
            self.assertEqual(len(list(guard.violations(one + other))), int(version == "v120"))
        power = "int power(ItemStack stack) { return Enchantments.levelN(stack, Keys.POWER); }"
        for root in (guard.BACKPORT, "common"):
            first = sample(NATIVE + power, root, "entity/SackSlots.java")
            second = power.replace("power", "bowPower").replace("stack", "tool")
            self.assertEqual(1, len(list(guard.violations(first + sample(NATIVE + second, root)))))
            self.assertFalse(list(guard.violations(first + sample(NATIVE + second.replace("POWER", "SMITE"), root))))

    def test_packet_constants_also_checked_against_shared_code(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for source in (guard.BACKPORT, guard.MODERN):
                folder = root / source / guard.PACKAGE
                folder.mkdir(parents=True)
                (folder / "Request.java").write_text(
                    "record Request() implements WirePacket { Object id() { return McFriend.id(PacketProtocol.SKILL_BUY); } }",
                    encoding="utf-8")
            self.assertEqual(1, len(list(guard.packet_violations(root))))

    def test_packets_share_one_declaration_per_id(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for source, filename, contract in (("common", "Show.java", "CustomPacketPayload"),
                                               (guard.BACKPORT, "Open.java", "Network.Payload")):
                folder = root / source / guard.PACKAGE
                folder.mkdir(parents=True)
                path = folder / filename
                path.write_text(f'record Show() implements {contract} {{' +
                                'static final Object TYPE = McFriend.id("show"); }', encoding="utf-8")
            errors = list(guard.packet_violations(root))
            self.assertEqual(1, len(errors))
            self.assertIn("Open.java", errors[0])
            self.assertIn("Show.java", errors[0])
            path.write_text('record Open() implements WirePacket { /* McFriend.id("show") */' +
                            'static final Object TYPE = McFriend.id("open"); }', encoding="utf-8")
            self.assertFalse(list(guard.packet_violations(root)))

    def test_port_overlay_and_adapter_copies_need_no_git_history(self):
        for source in (guard.PORT, "adapters/nbt/v26"):
            pair = sample(NATIVE + RULE, "common") + sample(NATIVE + RULE, source)
            self.assertTrue(list(guard.violations(pair)))


if __name__ == "__main__":
    unittest.main()
