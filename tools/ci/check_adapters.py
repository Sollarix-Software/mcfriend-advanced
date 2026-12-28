"""Guard the common gameplay boundary without a Java toolchain or Git history.

This is a source-level tripwire, not a Java parser. Check task entry points for
local decision trees, and look for nontrivial copied method bodies across source
sets. Do not equate differing field names, APIs, constants or string literals.
"""
from collections import defaultdict
from dataclasses import dataclass
from itertools import combinations
from pathlib import Path
import re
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


def violations(items):
    groups = defaultdict(list)
    for m in items:
        if local_decision(m):
            yield f"{m.location()}: move task decisions to common/gameplay; delegate from the adapter"
        if substantial(m):
            groups[m.body].append(m)

    for group in groups.values():
        for left, right in combinations(group, 2):
            roots = {left.source, right.source}
            if len(roots) == 1 or roots <= {GAMEPLAY, "core"}:
                continue
            yield duplicate(left, right)


def duplicate(left, right):
    return f"{left.location()}: duplicate of {right.location()}; share the method body"


def main():
    errors = list(violations(scan(ROOT)))
    if errors:
        print("\n".join(errors), file=sys.stderr)
        return 1
    print("Adapter decisions and shared gameplay duplication checks passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
