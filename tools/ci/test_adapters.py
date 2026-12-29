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

    def test_optional_task_exemption_is_limited_to_shared_source(self):
        code = NATIVE + "boolean claims() { return kitchen.ready() && kitchen.hasOrder(); }"
        path = "task/KitchenOrder.java"
        self.assertFalse(list(guard.violations(sample(code, guard.MODERN, path))))
        for source in (guard.BACKPORT, "common", "adapters/game/v121", guard.PORT):
            with self.subTest(source=source):
                self.assertTrue(list(guard.violations(sample(code, source, path))))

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

    def test_short_decisions_and_native_expressions(self):
        for expression in ("food.isFastFood() ? 16 : 32", "amount * 4", "amount < 5", "amount - 1",
                           "Math.floor(amount) < 6", "5.5F >= entity.getHealth()",
                           "entity.getHealth() < -0.5", "entity.inBoat() ? -0.35 : super.offset()"):
            method = NATIVE + "int value(int amount) { return " + expression + "; }"
            with self.subTest(expression=expression):
                self.assertTrue(list(guard.violations(sample(method, guard.BACKPORT))))
        native = NATIVE + "int ticks(ItemStack stack) { return stack.getUseDuration(); }"
        self.assertFalse(list(guard.violations(sample(native, guard.BACKPORT))))
        graphics = """import com.mojang.blaze3d.vertex.VertexConsumer;
            void finish(VertexConsumer v, boolean tint) { if (tint) v.color(255); v.endVertex(); }"""
        self.assertFalse(list(guard.violations(sample(graphics, guard.BACKPORT))))

    def test_numeric_fields_and_shift_operands(self):
        source = NATIVE + """
            // static final int FAKE = 10;
            private static final double OFFSET = -0.35;
            final static int LIMIT = Math.max(1, count());
            static final int alpha(int argb) { return argb >>> 24; }
        """
        self.assertEqual(["OFFSET", "LIMIT"], list(guard.numeric_fields(source)))
        self.assertFalse(guard.numeric_test(sample(source)[0].body))

    def test_interpolation_requires_overrides_per_version(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            path = "entity/CompanionBindings.java"
            six = "@Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}"
            seven = six.replace("steps)", "steps, boolean teleport)")
            def write(tree, name, text):
                file = root / tree / guard.PACKAGE / name
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_text(text, encoding="utf-8")
            write("common", path, six)
            write(guard.MODERN, "entity/BoryaEntity.java", "class BoryaEntity {}")
            write(guard.BACKPORT, path, seven)
            self.assertFalse(list(guard.interpolation_violations(root)))
            for wrong in (six, six + seven, seven.replace("@Override", "/* @Override */"),
                          seven.replace("boolean teleport", "int teleport"), ""):
                with self.subTest(wrong=wrong):
                    write(guard.BACKPORT, path, wrong)
                    self.assertIn("expected one @Override", " ".join(guard.interpolation_violations(root)))
            write(guard.BACKPORT, path, seven)
            write(guard.MODERN, "entity/BoryaEntity.java", six)
            self.assertIn("use the native override", " ".join(guard.interpolation_violations(root)))

    def test_branchless_same_signature_copy(self):
        code = NATIVE + "void paint(Gui g) { tint(0.7F); blit(g, 10, 14); tint(1); }"
        other = code.replace("Gui g", "Gui canvas").replace("blit(g,", "blit(canvas,")
        pair = sample(code, "common", "client/Graphics.java")
        compare = lambda text: list(guard.violations(pair + sample(text, guard.BACKPORT, "client/Graphics.java")))
        self.assertEqual(len(compare(other)), 1)
        self.assertFalse(compare(other.replace("Gui canvas", "OldGui canvas")))
        self.assertFalse(compare(other.replace("0.7F", "0.5F")))

    def test_backport_contracts_require_a_shared_owner_and_explain_mixin_branches(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            path = root / guard.BACKPORT / guard.PACKAGE / "client/Options.java"
            path.parent.mkdir(parents=True)
            path.write_text(NATIVE + "void mod$add() { if (button.active) addWidget(); }", encoding="utf-8")
            inventory = root / "docs/ADAPTERS_120.tsv"
            inventory.parent.mkdir()
            header = "adapter\tshared_owners\tconditional_methods\tnative_requirement\n"
            row = "client/Options\tclient/Screen\tmod$add() if\tNative widget lookup\n"
            inventory.write_text(header, encoding="utf-8")
            self.assertIn("no binding contract", " ".join(guard.contract_violations(root)))
            inventory.write_text(header + row, encoding="utf-8")
            self.assertIn("no shared owner", " ".join(guard.contract_violations(root)))
            owner = root / guard.MODERN / guard.PACKAGE / "client/Screen.java"
            owner.parent.mkdir(parents=True)
            owner.touch()
            self.assertFalse(list(guard.contract_violations(root)))
            inventory.write_text(header + row.replace("mod$add() if", "-"), encoding="utf-8")
            self.assertIn("new conditional", " ".join(guard.contract_violations(root)))
            path.write_text("void mod$add() { shared.add(); }", encoding="utf-8")
            inventory.write_text(header + row + row, encoding="utf-8")
            errors = " ".join(guard.contract_violations(root))
            self.assertIn("obsolete conditional", errors)
            self.assertIn("duplicate contract", errors)
            path.unlink()
            self.assertIn("obsolete binding", " ".join(guard.contract_violations(root)))

    def test_allowed_method_cannot_gain_another_condition_or_overload(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            owner = root / guard.MODERN / guard.PACKAGE / "entity/Rules.java"
            owner.parent.mkdir(parents=True)
            owner.touch()
            path = root / guard.BACKPORT / guard.PACKAGE / "entity/Vehicle.java"
            path.parent.mkdir(parents=True)
            inventory = root / "docs/ADAPTERS_120.tsv"
            inventory.parent.mkdir()
            inventory.write_text("adapter\tshared_owners\tconditional_methods\tnative_requirement\n"
                                 "entity/Vehicle\tentity/Rules\tgetMyRidingOffset() ?:\tNative vehicle offset\n",
                                 encoding="utf-8")
            base = "double getMyRidingOffset() { return vehicle.boat() ? nativeOffset() : super.offset(); }"
            path.write_text(NATIVE + base, encoding="utf-8")
            self.assertFalse(list(guard.contract_violations(root)))
            for code in (base.replace("return", "if (this.getHealth() < 5) return -1.0; return"),
                         base + base.replace("getMyRidingOffset()", "getMyRidingOffset(float hp)"),
                         base + "boolean shouldEat(double hp) { return Math.floor(hp) < 6; }",
                         base + "boolean injured() { return entity.hp() < limit; }",
                         base + "static final float CUTOFF = 0.1F;"):
                with self.subTest(code=code):
                    path.write_text(NATIVE + code, encoding="utf-8")
                    self.assertTrue(list(guard.contract_violations(root)))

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
