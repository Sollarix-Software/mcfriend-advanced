#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Pass 8: areItemsAndComponentsEqual -> areEqual (1.16.5 item+damage+nbt compare).
Usage: python tools/legacy/1.16.5/port8.py"""
import os, re
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
COMMON = os.path.join(ROOT, "adapters", "bindings", "v116", "src", "main", "java")
ch = tot = 0
for dp, _d, fn in os.walk(COMMON):
    for n in fn:
        if n.endswith(".java"):
            p = os.path.join(dp, n); tot += 1
            t = open(p, encoding="utf-8").read()
            nt = t.replace("ItemStack.areItemsAndComponentsEqual(", "ItemStack.areEqual(")
            if nt != t:
                open(p, "w", encoding="utf-8", newline="\n").write(nt); ch += 1
print(f"port8: {ch}/{tot} files changed")