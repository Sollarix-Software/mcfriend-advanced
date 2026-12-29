#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Pass 6: safe mechanical vanilla-API fixes on common. Idempotent.
Usage: python tools/legacy/1.16.5/port6.py"""
import os, re
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
COMMON = os.path.join(ROOT, "adapters", "bindings", "v116", "src", "main", "java")
RULES = [
    (r"\.getCommandTags\(\)", ".getScoreboardTags()"),
    (r"import net\.minecraft\.tag\.TagKey;", "import net.minecraft.tag.Tag;"),
    (r"\bTagKey<", "Tag<"),
    (r"\.sendMessage\(([^\n;]+?)\);", r".sendMessage(\1, false);"),
    (r"\.remove\(Entity\.RemovalReason\.[\w$]+\)", ".remove()"),
    (r"\.remove\(RemovalReason\.[\w$]+\)", ".remove()"),
    (r"import net\.minecraft\.entity\.Entity\.RemovalReason;\n", ""),
]
ch = tot = 0
for dp, _d, fn in os.walk(COMMON):
    for n in fn:
        if n.endswith(".java"):
            p = os.path.join(dp, n); tot += 1
            t = open(p, encoding="utf-8").read(); o = t
            for pat, rep in RULES: t = re.sub(pat, rep, t)
            if t != o:
                open(p, "w", encoding="utf-8", newline="\n").write(t); ch += 1
print(f"port6: {ch}/{tot} files changed")