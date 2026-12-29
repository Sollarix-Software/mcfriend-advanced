"""Regression cases for Minecraft command output in the world upgrade checks."""
import unittest
from unittest.mock import Mock, patch

from serene_seasons import Server, announced


class ServerOutputTest(unittest.TestCase):
    def test_only_completed_announcements_count(self):
        marker = "CI_ARMOR_READY"
        error = ("[21:47:08] [Server thread/INFO]: Invalid NBT path element\n"
                 "[21:47:08] [Server thread/INFO]: ...orItems[3]{tag:{Damage:164}} run say CI_ARMOR_READY<--[HERE]\n")
        self.assertFalse(announced(error, marker))
        self.assertFalse(announced("[Server] CI_ARMOR_READY_EXTRA", marker))
        for prefix in ("[Server thread/INFO]: [Not Secure]", "[Server thread/INFO] [minecraft/MinecraftServer]:"):
            self.assertTrue(announced(error + prefix + " [Server] CI_ARMOR_READY\n", marker))

    def test_condition_retries_after_command_echo(self):
        process, log = Mock(), Mock()
        process.poll.return_value = None
        log.read_text.side_effect = ["...run say CI_DROP<--[HERE]", "[Server] CI_DROP"]
        with patch("serene_seasons.time.monotonic", side_effect=[0, 0, 2, 2, 2]), \
                patch("serene_seasons.time.sleep"), patch("builtins.print"):
            Server(process, log).condition("if entity @s", "CI_DROP")
        self.assertEqual(process.stdin.write.call_count, 2)


if __name__ == "__main__":
    unittest.main()
