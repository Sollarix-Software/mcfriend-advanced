#!/usr/bin/env python3
"""Deterministic post-fixes for the Java 8 copy of the shared sources.

After the generic record/switch passes a few constructs still need
site-specific rewriting:

  * Java 16 `instanceof` pattern variables (6 sites)
  * switch expressions used as a call argument / inside a parenthesised
    assignment (3 sites)

Each entry is an exact (old, new) pair so the fix is auditable and re-runs
produce the same file.  Nothing here touches the original sources.
"""

import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import transpile_switch as T

ROOT = Path(__file__).resolve().parents[3] / "loaders" / "forge-1.16.5" / "build" / "src8"

SITES = [
    (
        "net/donila/friend/okno/WindowParticles.java",
        """        if (!(player.currentScreenHandler instanceof BoryaWindow window)) {
            return false;
        }
""",
        """        if (!(player.currentScreenHandler instanceof BoryaWindow)) {
            return false;
        }
        BoryaWindow window = (BoryaWindow) player.currentScreenHandler;
""",
    ),
    (
        "net/donila/friend/okno/BoryaDoll.java",
        '        return was instanceof ItemStack a && arrived instanceof ItemStack b ? ItemStack.areEqual(a, b) : Objects.equals(was, arrived);',
        '        return was instanceof ItemStack && arrived instanceof ItemStack ? ItemStack.areEqual((ItemStack) was, (ItemStack) arrived) : Objects.equals(was, arrived);',
    ),
    (
        "net/donila/friend/okno/BoryaWindowBeings.java",
        """        if (e instanceof LivingEntity alive) {
            return tookOffAlive(alive);
""",
        """        if (e instanceof LivingEntity) {
            LivingEntity alive = (LivingEntity) e;
            return tookOffAlive(alive);
""",
    ),
    (
        "net/donila/friend/okno/BoryaWindowBeings.java",
        """        if (e instanceof FallingBlockEntity falls) {
            return Block.getRawIdFromState(falls.getBlockState());
        } else if (e instanceof AbstractDecorationEntity hangs) {
            return hangs.getHorizontalFacing().getId();
        } else {
            return e instanceof ExperienceOrbEntity bead ? bead.getExperienceAmount() : 0;
        }
""",
        """        if (e instanceof FallingBlockEntity) {
            FallingBlockEntity falls = (FallingBlockEntity) e;
            return Block.getRawIdFromState(falls.getBlockState());
        } else if (e instanceof AbstractDecorationEntity) {
            AbstractDecorationEntity hangs = (AbstractDecorationEntity) e;
            return hangs.getHorizontalFacing().getId();
        } else {
            return e instanceof ExperienceOrbEntity ? ((ExperienceOrbEntity) e).getExperienceAmount() : 0;
        }
""",
    ),
    (
        "net/donila/friend/okno/TaskLine.java",
        '        ItemStack what = b.tasks().current() instanceof Crafts m ? m.master() : ItemStack.EMPTY;',
        '        ItemStack what = b.tasks().current() instanceof Crafts ? ((Crafts) b.tasks().current()).master() : ItemStack.EMPTY;',
    ),
    (
        "net/donila/friend/okno/BoryaWindowBeings.java",
        'e instanceof PlayerEntity player ? player.getGameProfile() : null,',
        'e instanceof PlayerEntity ? ((PlayerEntity) e).getGameProfile() : null,',
    ),
]

# The one switch expression that lives inside a parenthesised assignment in an
# `if` condition: `if (yes = (switch (condition = iterator.next()) { ... })) {`.
LINES_FILE = "net/donila/friend/talk/LineWorld.java"
LINES_PREFIX = "if (yes = (switch (condition = iterator.next()) {"


def apply_sites(root=ROOT, sites=SITES):
    changed = already = 0
    updates = {}
    errors = []
    for rel, old, new in sites:
        path = root / rel
        if not path.is_file():
            errors.append(f"{rel}: missing file")
            continue
        if path not in updates:
            updates[path] = path.read_text(encoding="utf-8")
        text = updates[path]
        if text.count(old) == 1 and new not in text:
            updates[path] = text.replace(old, new, 1)
            changed += 1
        elif old not in text and text.count(new) == 1:
            already += 1
        else:
            errors.append(f"{rel}: unexpected source (old={text.count(old)}, new={text.count(new)}): {old[:80]!r}")
    if errors:
        raise ValueError("\n".join(errors))
    for path, text in updates.items():
        if path.read_text(encoding="utf-8") != text:
            path.write_text(text, encoding="utf-8")
    return changed, already


def fix_lines():
    path = ROOT / LINES_FILE
    text = path.read_text(encoding="utf-8")
    idx = text.find(LINES_PREFIX)
    if idx < 0:
        return 0
    # Locate the switch body and its terminator `)) {`.
    sw = text.index("switch (", idx)
    par = T.find_matching(text, sw + len("switch "))
    brace = text.index("{", par)
    end = T.find_matching(text, brace)
    body = text[brace + 1:end]
    tail = text[end + 1:]
    m = tail.lstrip()
    if not m.startswith("))"):
        return 0
    used = len(tail) - len(m)
    rest = m[2:].lstrip()

    segments = T.split_cases(body)
    out = []
    for seg in segments:
        ai = T.arrow_index(seg)
        if ai < 0 or not T.case_is_arrow(seg):
            # Already a classic `case X:` segment.
            out.append(seg.rstrip())
            continue
        lab = T.labels(seg[:ai])
        out.append(T.emit_case(lab, seg[ai + 2:], lambda e: "yes = " + e + "; break;", "            "))

    selector = text[sw + len("switch ("):par]
    indent = "            "
    classic = ("switch (" + selector + ") {\n" + "\n".join(out) + "\n" + indent + "}")
    head = text[:idx]
    new = head + classic + "\n" + indent + "if (yes) " + rest
    path.write_text(new, encoding="utf-8")
    return 1


def main():
    changed, already = apply_sites()
    lines_fixed = fix_lines()
    print("post-fix sites applied: %d, already converted: %d, Lines switch: %d"
          % (changed, already, lines_fixed))


if __name__ == "__main__":
    main()
