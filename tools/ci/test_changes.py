"""Regression cases for required job selection and the live matrix."""
import os
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from changes import (ALL, BACKPORT, CURRENT, F16, F20, F21, G16, G20, G21, LEGACY, N20, N21,
                     affected, changes, live_matrix, plan)


class Changes(unittest.TestCase):
    def test_isolated_changes(self):
        for path, want in {
            'README.ru.md': set(), 'docs/RELEASES.md': set(),
            'versions/1.16.5/DELTA.md': set(),
            'loaders/fabric-26.4.1/build.gradle': set(),
            'versions/1.16.5/common/src/main/java/Example.java': LEGACY,
            'versions/1.16.5/fabric/build.gradle': LEGACY,
            'versions/1.16.5/tools/forge_pipeline.py': {G16},
            'versions/forge-1.20.1/forge/src/neoforge/java/Entry.java': {N20},
            'versions/forge-1.20.1/common/src/main/java/Order.java': BACKPORT,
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

    def test_scope_and_fallback(self):
        self.assertEqual(plan(['docs/Guide.md']), (set(), False))
        self.assertEqual(plan(['versions/1.16.5/common/Old.java', 'common/Main.java']), (LEGACY | CURRENT, True))
        self.assertEqual(plan(None), (ALL, True))
        for event in ('workflow_dispatch', 'schedule'):
            self.assertEqual(plan(changes(event, '')), (ALL, True))
        with patch('builtins.print'), patch('changes.subprocess.run', return_value=subprocess.CompletedProcess([], 128)):
            self.assertEqual(plan(changes('push', 'missing')), (ALL, True))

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
                target = Path('versions/1.16.5/common/Новый.java')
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
