"""Regression cases for required job selection and the live matrix."""
import json
import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from changes import (ALL, BACKPORT, CURRENT, F16, F20, F21, G16, G20, G21, LEGACY, N20, N21,
                     affected, changes, live_matrix, plan, review_clients)


class Changes(unittest.TestCase):
    def test_isolated_changes(self):
        for path, want in {
            'README.ru.md': set(), 'docs/RELEASES.md': set(),
            'docs/ports/1.16.5.md': set(),
            'loaders/fabric-26.4.1/build.gradle': set(),
            'adapters/bindings/v116/src/main/java/Example.java': LEGACY,
            'loaders/fabric-1.16.5/build.gradle': LEGACY,
            'tools/legacy/1.16.5/forge_pipeline.py': {G16},
            'loaders/forge-1.20.1/src/neoforge/java/Entry.java': {N20},
            'adapters/bindings/v120/src/main/java/Order.java': BACKPORT,
            'tests/companions/fabric-1.20.1/PacketProbe.java': {F20},
            'tests/companions/fabric-1.16.5/RouteProbe.java': {F16},
            'tests/companions/ModernMiningAcceptance.java': {F20},
            'tests/companions/CompanionAcceptance.java': {F16, F20},
            'loaders/neoforge-1.21.1/build.gradle': {N21},
            'loaders/fabric-1.21.1/src/main/java/net/donila/friend/fabric/client/Entry.java': {F20, F21},
            'loaders/fabric-1.20.1/build.gradle': {F20},
            'loaders/fabric-1.21.1/src/main/java/Entry.java': {F21},
            'loaders/forge-1.21.1/src/main/resources/META-INF/mods.toml': {G21},
            'modules/boats/legacy/java/Boat.java': LEGACY,
            'modules/boats/modern/java/Boat.java': CURRENT | BACKPORT,
            'modules/jade/java/Tooltip.java': CURRENT | BACKPORT,
            'modules/api/src/main/java/Contract.java': ALL,
            'common/src/main/java/Entity.java': CURRENT,
            'common/src/main/resources/assets/mcfriend/lang/en_us.json': ALL,
            'common/src/main/resources/assets/mcfriend/lines_en/gift.md': ALL,
            'common/src/main/resources/assets/mcfriend/textures/gui/glow/bar.png': ALL,
            'tools/ci/companions/run.py': set(),
            'tools/ci/LlmAcceptance.java': {F16, F20, F21, G20},
            '.github/actions/fabric-gradle/action.yml': {F21, F16, F20},
            'version.properties': ALL, 'gradle/mod-version.gradle': ALL,
            'new-project/build.gradle': ALL,
        }.items():
            with self.subTest(path=path):
                self.assertEqual(affected(path), want)

    @unittest.skipUnless(shutil.which('pwsh'), 'requires PowerShell Core')
    def test_review_matches_ci_for_tracked_paths(self):
        root = Path(__file__).resolve().parents[2]
        if not (root / '.git').exists():
            self.skipTest('requires a Git checkout')
        paths = subprocess.check_output(['git', 'ls-files', '-z'], cwd=root).decode().split('\0')[:-1]
        # Load the registry only once. Send paths as data, including spaces and Unicode.
        script = """
            $ErrorActionPreference = 'Stop'
            . ./tools/affected-targets.ps1
            foreach ($path in (ConvertFrom-Json -InputObject ([Console]::In.ReadToEnd()))) {
                @(Get-ReviewTargetsForPath $path | Sort-Object -Unique) -join ','
            }
        """
        rows = subprocess.check_output(['pwsh', '-NoProfile', '-NonInteractive', '-Command', script],
                                       input=json.dumps(paths), text=True, cwd=root).splitlines()
        self.assertEqual(len(rows), len(paths))
        for path, row in zip(paths, rows):
            self.assertEqual(row, ','.join(sorted(affected(path))), path)

    def test_scope_and_fallback(self):
        self.assertEqual(plan(['docs/Guide.md']), (set(), False))
        self.assertEqual(plan(['adapters/bindings/v116/Old.java', 'common/Main.java']), (LEGACY | CURRENT, True))
        self.assertEqual(plan(None), (ALL, True))
        for event in ('workflow_dispatch', 'schedule'):
            self.assertEqual(plan(changes(event, '')), (ALL, True))
        with patch('builtins.print'), patch('changes.subprocess.run', return_value=subprocess.CompletedProcess([], 128)):
            self.assertEqual(plan(changes('push', 'missing')), (ALL, True))

    def test_review_clients(self):
        self.assertEqual(review_clients(["common/shared/src/main/java/entity/BoryaEntity.java"]), BACKPORT)
        self.assertEqual(review_clients(["adapters/bindings/v120/src/main/java/platform/SavedRecord.java"]), BACKPORT)
        for path in ("entity/AiStorage.java", "entity/Appearance.java", "entity/CompanionStorage.java",
                     "entity/ArrivalHooks.java", "entity/SpawnApi.java", "PacketRegistration.java", "platform/PacketProtocol.java",
                     "entity/WalkerBase.java", "entity/SackSlots.java", "entity/BoryaSack.java",
                     "entity/CompanionWorld.java", "task/StockItems.java", "task/StockTools.java",
                     "platform/PacketFormat.java", "entity/CompanionWear.java", "entity/CompanionDefaults.java",
                     "entity/WalkerEntity.java", "entity/ArrivalPolicy.java", "platform/PacketTransport.java",
                     "platform/PlatformTransport.java", "platform/Platform.java", "platform/Network.java"):
            with self.subTest(path=path):
                self.assertEqual(review_clients(["common/shared/src/main/java/" + path]), BACKPORT)
                self.assertEqual(review_clients(["adapters/bindings/v120/src/main/java/" + path]), BACKPORT)
                self.assertEqual(review_clients(["common/src/main/java/" + path]), set())
        for path in ("SkillSnapshot", "SkillSync", "SkillReplies", "SkillRequests", "StoredItems", "FriendshipStacks"):
            self.assertEqual(review_clients([f"common/shared/src/main/java/skills/{path}.java"]), BACKPORT | {F21})
        for name in ("FirstAppearance", "CompanionRegistry", "CompanionState", "SackRules", "CompanionBody"):
            self.assertEqual(review_clients([f"common/gameplay/src/main/java/entity/{name}.java"]), BACKPORT)
        for name in ("Blur", "Sprites", "TabTexture", "mixin/PlayerInfoTextures", "mixin/BoryaOptions",
                     "SceneVertices", "WalkerAppearance", "PortraitRenderer", "PortraitFrame", "PreviewVertices"):
            self.assertEqual(review_clients([f"adapters/bindings/v120/src/main/java/client/{name}.java"]), {G20})
        self.assertEqual(review_clients(["common/shared/src/main/java/client/GuiQuads.java"]), {F21, G20})
        for path in (".github/workflows/live.yml", ".github/actions/upload-evidence/action.yml",
                    "tools/world_upgrade_smoke.py", "tools/ci/serene_seasons.py"):
            self.assertEqual(review_clients([path]), BACKPORT | {F16, F21})
        self.assertEqual(review_clients(["docs/REVIEW.md"]), set())
        self.assertEqual(review_clients(["tools/ci/forge-client/java/Probe.java"]), {G20})
        self.assertEqual(review_clients(["adapters/bindings/v116/src/main/java/okno/Window.java"]), {F16})
        self.assertEqual(review_clients(["common/shared/src/main/java/client/skills/Hub.java"]), {F21, G20})
        self.assertEqual(review_clients(["common/gameplay/src/main/java/skills/A.java"]), {F16, F21, G20})
        self.assertEqual(affected("common/legacy/backports.json"), LEGACY | BACKPORT)
        self.assertEqual(affected("common/src/main/resources/assets/mcfriend/textures/entity/skins/borya.png"), ALL)

    def test_live_matrix(self):
        self.assertEqual(live_matrix(set()), [])
        self.assertEqual(live_matrix({G16}), [])  # dedicated Java 8 job
        rows = live_matrix(ALL)
        self.assertEqual(len(rows), 9)
        self.assertEqual({row['target'] for row in rows}, ALL - {G16})
        self.assertEqual({(r['target'], r['suite']) for r in rows if 'suite' in r},
                         {(F21, 'history'), (G20, 'mods')})
        self.assertEqual(live_matrix({N20})[0]['loader'], 'neoforge')
        self.assertEqual(len(live_matrix(LEGACY)), 1)

    def test_real_diff_includes_both_sides_of_move(self):
        with tempfile.TemporaryDirectory() as repo, patch.dict(os.environ, {
            'GIT_AUTHOR_NAME': 'test', 'GIT_AUTHOR_EMAIL': 'test@example.org',
            'GIT_COMMITTER_NAME': 'test', 'GIT_COMMITTER_EMAIL': 'test@example.org',
        }):
            old = Path.cwd()
            try:
                os.chdir(repo)
                def git(*args):
                    subprocess.run(['git', *args], check=True, stdout=subprocess.DEVNULL)
                git('init', '-q')
                source = Path('loaders/forge-1.21.1/Old file.java')
                target = Path('adapters/bindings/v116/Новый.java')
                source.parent.mkdir(parents=True)
                source.write_text('class Moved {}')
                git('add', '.')
                git('commit', '-qm', 'base')
                target.parent.mkdir(parents=True)
                source.rename(target)
                git('add', '-A')
                git('commit', '-qm', 'move')
                self.assertEqual(plan(changes('pull_request', None)), (LEGACY | {G21}, True))
                self.assertEqual(plan(changes('push', 'HEAD~1')), (LEGACY | {G21}, True))
            finally:
                os.chdir(old)


if __name__ == '__main__':
    unittest.main()
