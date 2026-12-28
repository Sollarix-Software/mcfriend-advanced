#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Pass 12: BiomeTags.IS_X -> getCategory()==Category.X; ButtonBlock -> AbstractButtonBlock.
Usage: python tools/legacy/1.16.5/port12.py"""
import os, re
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
COMMON = os.path.join(ROOT, "adapters", "bindings", "v116", "src", "main", "java")
BIOME = re.compile(r"\.isIn\(BiomeTags\.IS_(RIVER|FOREST|TAIGA|JUNGLE|SAVANNA|OCEAN|BEACH)\)")
ch = tot = 0
for dp, _d, fn in os.walk(COMMON):
    for n in fn:
        if n.endswith(".java"):
            p = os.path.join(dp, n); tot += 1
            t = open(p, encoding="utf-8").read(); o = t
            t = BIOME.sub(lambda m: ".getCategory() == Biome.Category." + m.group(1), t)
            t = t.replace("import net.minecraft.block.ButtonBlock;", "import net.minecraft.block.AbstractButtonBlock;")
            t = re.sub(r"\bButtonBlock\b", "AbstractButtonBlock", t)
            t = re.sub(r"import net\.minecraft\.tag\.BiomeTags;\n", "", t)
            if "Biome.Category." in t and "import net.minecraft.world.biome.Biome;" not in t:
                ls = t.split("\n")
                for i, l in enumerate(ls):
                    if l.startswith("package "):
                        ls.insert(i + 1, "import net.minecraft.world.biome.Biome;"); break
                t = "\n".join(ls)
            if t != o:
                open(p, "w", encoding="utf-8", newline="\n").write(t); ch += 1
print(f"port12: {ch}/{tot} files changed")