"""Guard the common gameplay boundary without a Java toolchain or Git history.

This is a source-level tripwire, not a Java parser. Check task entry points for
local decision trees, and look for nontrivial copied method bodies across source
sets. Do not equate differing field names, APIs, constants or string literals.
"""
import argparse
from collections import defaultdict
from dataclasses import dataclass
from itertools import combinations
from pathlib import Path
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[2]
PACKAGE = Path("src/main/java/net/donila/friend")
LEGACY = "adapters/bindings/v116"
MODERN = "common/shared"
GAMEPLAY = "common/gameplay"
BACKPORT = "adapters/bindings/v120"
PORT = "loaders/fabric-26.4.1"  # Source overlays only, never the generated port tree.
SOURCES = (LEGACY, MODERN, "common", BACKPORT, PORT, GAMEPLAY, "core")

# Keep literals atomic. A comment, escaped quote, or brace inside a translation
# must neither create a branch nor close a method.
TOKEN = re.compile(
    r'//[^\n]*|/\*.*?\*/|"""(?:\\.|(?!""")[^\\])*"""|"(?:\\.|[^"\\])*"'
    r"|'(?:\\.|[^'\\])*'|[\w$]+|&&|\|\||->|::|==|!=|<=|>=|\+\+|--|\S", re.S)
CONTROL = {"if", "for", "while", "catch", "switch", "synchronized", "try"}
BRANCHES = {"if", "for", "while", "switch"}


@dataclass(frozen=True)
class Method:
    source: str
    path: str
    line: int
    name: str
    body: tuple
    native: bool

    @property
    def file(self):
        return f"{self.source}/{PACKAGE}/{self.path}"

    def location(self):
        return f"{self.file}:{self.line} ({self.name})"


def methods(source, path, text):
    """Match declarations with balanced parameters, including anonymous overrides."""
    tokens, lines = [], []
    line = 1
    end = 0
    for match in TOKEN.finditer(text):
        value = match.group()
        line += text.count("\n", end, match.start())
        if not value.startswith(("//", "/*")):
            tokens.append(value)
            lines.append(line)
        line += value.count("\n")
        end = match.end()

    native = any(t == "minecraft" and tokens[i-2:i] == ["net", "."] for i, t in enumerate(tokens))
    parens, braces = [], []
    closed = {}
    for i, t in enumerate(tokens):
        if t == "(":
            parens.append(i)
        elif t == ")" and parens:
            closed[i] = parens.pop()
        elif t == "{":
            braces.append(i)
        elif t == "}" and braces:
            start = braces.pop()
            tail = start - 1
            if tail not in closed:
                while tail >= 0 and (tokens[tail].isidentifier() or tokens[tail] in {",", "."}):
                    tail -= 1
                if tail not in closed or tokens[tail + 1] != "throws":
                    continue
            index = closed[tail] - 1
            if index < 1 or tokens[index] in CONTROL or not tokens[index].isidentifier():
                continue
            if tokens[index - 1] in {"new", ".", "@", "record"}:
                continue
            yield Method(source, path, lines[index], tokens[index], tuple(tokens[start + 1:i]), native)


def scan(root):
    variants = [p.relative_to(root).as_posix() for p in sorted((root / "adapters").glob("*/*")) if p.is_dir() and p.parent.name != "bindings"]
    for source in (*SOURCES, *variants):
        folder = root / source / PACKAGE
        if not folder.is_dir():
            raise ValueError(f"Missing Java sources in {folder}")
        for path in sorted(folder.rglob("*.java")):
            yield from methods(source, path.relative_to(folder).as_posix(), path.read_text(encoding="utf-8"))


def local_decision(method):
    adapter = method.source.startswith("adapters/") and method.source not in {LEGACY, BACKPORT}
    if method.source in {GAMEPLAY, "core"} or not (adapter or method.path.startswith(("task/", "move/"))):
        return False
    body = method.body
    # A decision tree in a class with no Minecraft dependency has no
    # platform reason to live here. Also check self-contained computations
    # in adapters that import Minecraft for unrelated methods.
    pure = not method.native or (adapter and "." not in body and "::" not in body)
    if pure and sum(t in BRANCHES for t in body) >= 2:
        return True
    if method.name not in {"claims", "tick"} or not (adapter or method.path.startswith("task/")):
        return False
    # Modern-only integrations do not have a legacy implementation.
    if method.source != LEGACY and method.path in {
        "task/Ae2Module.java", "task/DeliverCarcass.java", "task/FogRetreat.java",
        "task/KitchenOrder.java", "task/LootrOrder.java",
    }:
        return False
    # Allow a side check before calling the shared implementation.
    return ("switch" in body or "for" in body or "while" in body or "else" in body
            or body.count("if") >= 2 or ("if" in body and body.count(";") >= 3)
            or (method.name == "claims" and any(t in body for t in ("?", "&&", "||", ">", "<", ">=", "<="))))


def substantial(method):
    body = method.body
    if len(body) < 40 or sum(t in BRANCHES for t in body) < 2:
        return False
    # Native packet layout and platform input callbacks are not gameplay.
    return not (method.name in {"read", "write", "readIt"} and "buf" in body
                or method.name == "mouseClicked" and "SkillSelection" in body
                or "NetworkInterface" in body)


def previous(root, base, files):
    """Read only the candidate files at the base, without a second checkout."""
    revision = subprocess.check_output(
        ["git", "rev-parse", "--verify", "--end-of-options", base + "^{commit}"],
        cwd=root, text=True).strip()
    if not files:
        return {}
    names = sorted(files)
    # Compare moved bindings to their actual predecessors. Only Git-detected
    # moves qualify, and violations() still checks the exact method bodies.
    moved = {}
    if any(file.startswith(BACKPORT + "/") for file in names):
        changes = subprocess.check_output(
            ["git", "diff", "--diff-filter=R", "-M", "--name-status", "-z", revision, "--", "*.java"],
            cwd=root).decode("utf-8").split("\0")
        for old, new in zip(changes[1::3], changes[2::3]):
            moved[new] = old
    batch = "".join(f"{revision}:{moved.get(file, file)}\n" for file in names).encode()
    output = subprocess.check_output(["git", "cat-file", "--batch"], cwd=root, input=batch)
    offset = 0
    known = defaultdict(set)
    for file in names:
        end = output.index(b"\n", offset)
        header = output[offset:end]
        offset = end + 1
        if header.endswith(b" missing"):
            continue
        size = int(header.split()[-1])
        text = output[offset:offset + size].decode("utf-8")
        offset += size + 1
        source, path = file.split(f"/{PACKAGE}/")
        for m in methods(source, path, text):
            if substantial(m):
                known[file, m.name].add(m.body)
    return known


def violations(items, baseline=None):
    groups = defaultdict(list)
    for m in items:
        if local_decision(m):
            yield f"{m.location()}: move task decisions to common/gameplay; delegate from the adapter"
        if substantial(m):
            groups[m.body].append(m)

    # The legacy migration and shared code must stay clean even in a shallow
    # checkout. Existing 1.20/1.21 platform copies are checked for regressions.
    pairs = []
    for group in groups.values():
        for left, right in combinations(group, 2):
            roots = {left.source, right.source}
            if len(roots) == 1 or roots <= {GAMEPLAY, "core"}:
                continue
            if roots != {"common", BACKPORT}:
                yield duplicate(left, right)
            # Small modern bindings often use the same Mojang names (pose,
            # entity data, etc.). Apply the tighter threshold to task code.
            elif baseline and (len(left.body) >= 70 or any(
                    m.path.startswith(("task/", "move/")) for m in (left, right))):
                pairs.append((left, right))
    if baseline:
        old = baseline({m.file for pair in pairs for m in pair})
        for left, right in pairs:
            a = old.get((left.file, left.name), set())
            b = old.get((right.file, right.name), set())
            if left.body in a and right.body in b:
                continue
            # The 1.20/1.21 port still has paired UI and NBT implementations.
            # Allow maintaining those bindings and extracting shorter wrappers,
            # but never grandfather matching edits to task/navigation rules.
            if (left.native and right.native and left.path == right.path and left.name == right.name
                    and not left.path.startswith(("task/", "move/"))):
                if a & b and (left.path.startswith("client/") or left.name in {"load", "save"}):
                    continue
                if (any(len(x) > len(left.body) for x in a)
                        and any(len(x) > len(right.body) for x in b)):
                    continue
            yield duplicate(left, right)


def duplicate(left, right):
    return f"{left.location()}: duplicate of {right.location()}; share the method body"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", help="also catch new 1.20.1/1.21.1 copies since this commit")
    args = parser.parse_args()
    baseline = (lambda files: previous(ROOT, args.base, files)) if args.base else None
    errors = list(violations(scan(ROOT), baseline))
    if errors:
        print("\n".join(errors), file=sys.stderr)
        return 1
    print("Adapter decisions and shared gameplay duplication checks passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
