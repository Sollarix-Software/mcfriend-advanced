"""Regression cases for neutral Java sources. Run directly from the repository root."""
from contextlib import redirect_stderr
from io import StringIO
from pathlib import Path
import tempfile
import unittest

from check_boundaries import CORE, GAMEPLAY, ROOTS, main, violations


class Boundaries(unittest.TestCase):
    def reject(self, layer, *examples):
        for source in examples:
            with self.subTest(layer=layer, source=source):
                self.assertTrue(list(violations(source, layer)))

    def test_core_has_no_game_classpath(self):
        self.reject(CORE, "import net.minecraft.server.MinecraftServer;",
                    "import com.mojang.brigadier.CommandDispatcher;",
                    "class Foo extends net.minecraft.server.MinecraftServer {}")

    def test_gameplay_has_no_mapped_types(self):
        self.reject(GAMEPLAY, "import net.minecraft.world.item.ItemStack;",
                    "import static net.minecraft.world.item.Items.STONE;",
                    "import net.minecraft.server.*;",
                    "import net.minecraft.server.MinecraftServerImpl;",
                    "import com.mojang.blaze3d.systems.RenderSystem;",
                    'Class.forName("net.minecraft.world.level.Level");',
                    "net /* mapped */ .minecraft.\nentity.player.PlayerEntity player;")
        stable = "import net.minecraft . server.MinecraftServer; import com.mojang.brigadier.CommandDispatcher;"
        self.assertEqual(list(violations(stable, GAMEPLAY)), [])
        self.assertEqual(list(violations("import net.minecraft.world.item.ItemStack;", "adapters")), [])

    def test_indirect_mapped_calls(self):
        self.reject(GAMEPLAY, "if (s.level.isNight()) offer();",
                    "builder.argument(name, IntegerArgumentType.integer(1, 100));",
                    "long time = world(actor).getDayTime();",
                    "player.displayClientMessage(message, true);")
        self.assertEqual(list(violations("if (s.night()) offer();", GAMEPLAY)), [])
        self.assertEqual(list(violations("return level.isNight();", "adapters")), [])

    def test_loader_branches_are_not_platform_capabilities(self):
        for layer in ROOTS:
            self.reject(layer, "if (Platform.get().isForge()) run();",
                        "return isFabric ? a : b;", "boolean IS_NEOFORGE = true;", "if (FORGE) start();",
                        "if (env.onQuilt()) return;", "if (env.isNeoForgeLoaded()) return;",
                        "switch (platform.getLoader()) {}", "switch (Platform.get().loader()) {}",
                        "return type == ModLoader.FABRIC;", "case FORGE -> run();",
                        'case "neoforge": return;', 'if ("fabric".equals(loader)) go();',
                        'if (Platform.get().isModLoaded("forge")) go();',
                        'if (Platform.get().isLoaded("fabric-api")) install();',
                        'loader.loadClass("net.fabricmc.loader.api.FabricLoader");',
                        "FabricLoader.getInstance();", "import net.donila.friend.forge.ForgePlatform;")

    def test_minecraft_selectors(self):
        self.reject(GAMEPLAY, "switch (minecraftVersion) {}", "if (MC_VERSION >= 12001) {}",
                    "getGameVersion();", "SharedConstants.getCurrentVersion();", "if (is1165()) {}",
                    "case MC_1_21_1: return;", "if (isMinecraft1201) {}",
                    'case "1.20.1": break;', 'if (version.equals("26.4.1")) {}')

    def test_not_code_or_not_a_selector(self):
        source = r'''
            /* import net.minecraft.world.item.ItemStack;
               if (isForge()) go(); */
            // case "fabric": isFabric();
            String example = "https://example.org/ \"isForge()\"";
            String documentedType = "net.minecraft.world.level.Level";
            String docs = """
                isNeoForge() // net.minecraft.entity.Player
                """;
            char quote = '"';
            if (Platform.get().isModLoaded("create")) go();
            boolean tests = System.getProperty("fabric-api.gametest") != null;
            boolean conventional = namespace.equals("forge");
            String build = Platform.get().modVersion();
            boolean forgot = block.forgets();
            ClassLoader loader = Foo.class.getClassLoader();
        '''
        self.assertEqual(list(violations(source, GAMEPLAY)), [])

    def test_diagnostic_and_failure(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            for layer in ROOTS:
                directory = root / layer
                directory.mkdir(parents=True, exist_ok=True)
                (directory / "Probe.java").write_text("class Probe {}", encoding="utf-8")
            (root / GAMEPLAY / "Probe.java").write_text(
                "/* a\ncomment */\nif (isForge()) return;", encoding="utf-8")
            (root / CORE / "Probe.java").unlink()
            errors = StringIO()
            with redirect_stderr(errors):
                self.assertEqual(main(root), 1)
            self.assertIn("Probe.java:3:", errors.getvalue())
            self.assertIn(f"{CORE}: missing Java sources", errors.getvalue())


if __name__ == "__main__":
    unittest.main()
