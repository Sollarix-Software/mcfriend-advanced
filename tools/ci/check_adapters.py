"""Guard the common gameplay boundary without a Java toolchain or Git history.

This is a source-level tripwire, not a Java parser. Check task entry points for
local decision trees, and look for nontrivial copied method bodies across source
sets. Ignore parameter and local renames, but retain member names and literals.
"""
from collections import Counter, defaultdict
import csv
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
    r"|'(?:\\.|[^'\\])*'|\d[\d_]*\.\d[\d_]*[fFdD]?|[\w$]+|&&|\|\||->|::|==|!=|<=|>=|\+\+|--|\S", re.S)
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
    params: tuple
    override: bool = False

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

    native = any((t == "minecraft" and tokens[i-2:i] == ["net", "."])
                 or (t == "blaze3d" and tokens[i-4:i] == ["com", ".", "mojang", "."])
                 for i, t in enumerate(tokens))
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
            if index < 1 or tokens[index] in CONTROL or not tokens[index].replace("$", "_").isidentifier():
                continue
            if tokens[index - 1] in {"new", ".", "@", "record"}:
                continue
            params = tuple(tokens[closed[tail] + 1:tail])
            declaration = index
            while declaration > 0 and tokens[declaration - 1] not in {";", "{", "}"}:
                declaration -= 1
            override = any(tokens[j:j+2] == ["@", "Override"] for j in range(declaration, index))
            yield Method(source, path, lines[index], tokens[index], tuple(tokens[start + 1:i]), native, params, override)


def signature(method):
    """Keep overloads distinct without recording argument names in the contract."""
    types = []
    param = []
    depth = 0
    for token in (*method.params, ","):
        if token == "," and not depth:
            if param:
                types.append("".join(param[:-1]))
                param.clear()
            continue
        if token in {"<", "("}:
            depth += 1
        elif token in {">", ")"}:
            depth -= 1
        if token != "final":
            param.append(token)
    return f"{method.name}({','.join(types)})"


def condition_contract(method):
    """Review the decision operators per overload, including branchless predicates."""
    body = method.body
    operators = Counter()
    for i, t in enumerate(body):
        if t in BRANCHES or t in {"case", "else", "&&", "||", "==", "!=", "instanceof", "<=", ">="}:
            operators[t] += 1
        elif t == "?" and ":" in body:
            operators["?:"] += 1
        elif t in {"<", ">"} and comparison(body, i):
            operators[t] += 1
    if operators:
        counts = " ".join(k if v == 1 else f"{k}*{v}" for k, v in sorted(operators.items()))
        return f"{signature(method)} {counts}"
    return None


def comparison(body, i):
    """Distinguish a comparison from shifts, diamonds and common type arguments."""
    if not i or i+1 == len(body):
        return False
    before, after = body[i-1], body[i+1]
    if before in {"<", ">"} or after in {"<", ">"}:
        return False
    return (before in {")", "]"} or before[0].isdigit() or after[0].isdigit()
            or after in {"-", "+"} or before[0].islower() and after.isidentifier())


def numeric_test(body):
    """Detect numeric cutoffs even when a native call or a decimal contains a dot."""
    for i, token in enumerate(body):
        if token in {"<", ">", "<=", ">=", "==", "!="}:
            if token in {"<", ">"} and not comparison(body, i):
                continue
            right = i + 1
            if right < len(body) and body[right] in {"+", "-"}:
                right += 1
            if (i and body[i-1][0].isdigit()) or (right < len(body) and body[right][0].isdigit()):
                return True
    return False


def normalized(method):
    """Compare by parameter position and declaration order across ports."""
    names = {}
    depth = 0
    for i, t in enumerate((*method.params, ",")):
        if t in {"<", "(", "{"}:
            depth += 1
        elif t in {">", ")", "}"}:
            depth -= 1
        elif t == "," and not depth and i and method.params[i - 1].isidentifier():
            names[method.params[i - 1]] = f"#arg{len(names)}"
    body = method.body
    local_types = {"var", "boolean", "byte", "short", "int", "long", "double", "float", "char"}
    for i, t in enumerate(body):
        prev = body[i - 1] if i else None
        if prev in local_types and t.isidentifier() and body[i + 1:i + 2] == ("=",):
            names[t] = f"#local{i}"
        if prev in {".", "::"} or body[i + 1:i + 2] == ("(",):
            yield t
        else:
            yield names.get(t, t)


def scan(root):
    variants = [p.relative_to(root).as_posix() for p in sorted((root / "adapters").glob("*/*")) if p.is_dir() and p.parent.name != "bindings"]
    for source in (*SOURCES, *variants):
        folder = root / source / PACKAGE
        if not folder.is_dir():
            if source.startswith("adapters/ports/") and (root / source / "api.json").is_file():
                continue  # Some API changes only rename a native method.
            raise ValueError(f"Missing Java sources in {folder}")
        for path in sorted(folder.rglob("*.java")):
            yield from methods(source, path.relative_to(folder).as_posix(), path.read_text(encoding="utf-8"))


def local_decision(method):
    adapter = method.source.startswith("adapters/") and method.source != LEGACY
    if method.source in {GAMEPLAY, "core"} or not (adapter or method.path.startswith(("task/", "move/"))):
        return False
    body = method.body
    # A decision tree in a class with no Minecraft dependency has no
    # platform reason to live here. Also check self-contained computations
    # in adapters that import Minecraft for unrelated methods.
    pure = not method.native or (adapter and "." not in body and "::" not in body)
    if method.source == BACKPORT:
        # A renderer can clamp UVs or loop over shader units. Its individual
        # decisions are reviewed in the per-overload contract below.
        if numeric_test(body) and (not method.path.startswith("client/") or not set(body) & (BRANCHES | {"?"})):
            return True
        # A constant gameplay threshold can fit in one expression even when the
        # enclosing class also uses Minecraft. Ignore unary signs on API defaults.
        if pure and "new" not in body and (set(body) & (BRANCHES | {"?", "&&", "||", ">", "<", ">=", "<=", "*", "/", "%", "+"})
                     or any(t == "-" and i and body[i-1] != "return" for i, t in enumerate(body))):
            return True
        if "?" in body and ":" in body:
            yes = body[body.index("?") + 1:body.index(":")]
            if yes and yes[0] in {"+", "-"}:
                yes = yes[1:]
            if len(yes) == 1 and yes[0][0].isdigit():
                return True
    if pure and sum(t in BRANCHES for t in body) >= 2:
        return True
    if method.name not in {"claims", "tick"} or not (adapter or method.path.startswith("task/")):
        return False
    # Optional tasks live in shared code. An adapter with the same name must
    # still delegate its decisions, even when the provider is version-specific.
    if method.source == MODERN and method.path in {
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


def binding_sets(source):
    # Compare co-compiled adapters only. A 1.21 method and its 1.20 equivalent
    # can use distinct, incompatible native types with the same spelling.
    if source in (BACKPORT, "adapters/game/v120", "adapters/minecraft/v120", "adapters/nbt/v120"):
        yield BACKPORT
    if source in ("common", "adapters/game/v121", "adapters/minecraft/v121", "adapters/nbt/v120",
                  "adapters/ids/v121", "adapters/furnace/v121", "adapters/bag/v121"):
        yield "common"


def violations(items):
    groups = defaultdict(list)
    wrappers = defaultdict(list)
    paired = defaultdict(list)
    for m in items:
        if local_decision(m):
            yield f"{m.location()}: move decisions to shared code; delegate from the adapter"
        if substantial(m):
            for key in {m.body, tuple(normalized(m))}:
                groups[key].append(m)

        # Bindings with the same native signature often repeat small pieces of
        # rendering or event code without a single branch. Parameter names vary.
        if m.source in {BACKPORT, "common"} and len(m.body) >= 7 and m.body[0] != "super":
            types = tuple(t for i, t in enumerate(m.params)
                          if not ((i + 1 == len(m.params) or m.params[i + 1] == ",") and t.isidentifier()))
            paired[m.path, types, tuple(normalized(m))].append(m)

        # Small factories and enchantment lookups can have no branches at all.
        # Keep field reads and trivial delegation out of this check.
        if len(m.body) >= 9 and m.body[0] == "return" and m.body.count(";") == 1 and "(" in m.body:
            for binding in binding_sets(m.source):
                wrappers[binding, tuple(normalized(m))].append(m)

    reported = set()
    for group in wrappers.values():
        for left, right in combinations(group, 2):
            if left.file != right.file and (left, right) not in reported:
                reported.add((left, right))
                yield duplicate(left, right)
    for group in groups.values():
        for left, right in combinations(group, 2):
            roots = {left.source, right.source}
            if len(roots) == 1 or roots <= {GAMEPLAY, "core"} or (left, right) in reported:
                continue
            reported.add((left, right))
            yield duplicate(left, right)

    for group in paired.values():
        for left, right in combinations(group, 2):
            if left.source != right.source and (left, right) not in reported:
                yield duplicate(left, right)


def duplicate(left, right):
    return f"{left.location()}: duplicate of {right.location()}; share the method body"


def numeric_fields(source):
    """Flag thresholds moved to constants, ignoring comments and method declarations."""
    tokens = [m.group() for m in TOKEN.finditer(source) if not m.group().startswith(("//", "/*"))]
    for i, t in enumerate(tokens[:-4]):
        if (t, tokens[i+1]) not in {("static", "final"), ("final", "static")}:
            continue
        if tokens[i+2] in {"byte", "short", "int", "long", "double", "float"} and tokens[i+4] == "=":
            yield tokens[i+3]


def contract_violations(root):
    """Keep the backport inventory and the shared owners reviewable together."""
    inventory = Path("docs/ADAPTERS_120.tsv")
    folder = root / BACKPORT / PACKAGE
    files = {path.relative_to(folder).with_suffix("").as_posix(): path
             for path in folder.rglob("*.java")}
    seen = set()
    with (root / inventory).open(encoding="utf-8", newline="") as stream:
        rows = csv.DictReader(stream, delimiter="\t")
        for number, row in enumerate(rows, 2):
            name = row.get("adapter")
            if not name or not all((row.get(field) or "").strip() for field in
                                   ("shared_owners", "conditional_methods", "native_requirement")):
                yield f"{inventory}:{number}: incomplete binding contract"
                continue
            if name in seen:
                yield f"{inventory}:{number}: duplicate contract for {name}"
                continue
            seen.add(name)
            if name not in files:
                yield f"{inventory}:{number}: obsolete binding {name}"
                continue
            for owner in row["shared_owners"].split(","):
                if not re.fullmatch(r"[\w/]+", owner) or owner.startswith("/") or not any(
                        (root / source / PACKAGE / (owner + ".java")).is_file()
                        for source in ("core", GAMEPLAY, MODERN)):
                    yield f"{inventory}:{number}: {name} has no shared owner {owner}"
            if (root / MODERN / PACKAGE / (name + ".java")).is_file():
                yield f"{name}: binding shadows a class already in common/shared"
            source = files[name].read_text(encoding="utf-8")
            # Moving a cutoff to a field must not bypass method checks. Protocol
            # limits are part of the 1.20.1 wire format, covered by PacketProbe.
            for field in numeric_fields(source):
                if name != "platform/PacketFormat" or field not in {"SKILL_BRANCH_LIMIT", "SKILL_NODE_LIMIT"}:
                    yield f"{name}.{field}: numeric binding constant requires a shared owner"
            declared = set(row["conditional_methods"].split("; ")) - {"-"}
            actual = set()
            for method in methods(BACKPORT, name + ".java", source):
                contract = condition_contract(method)
                if contract:
                    actual.add(contract)
                    if contract not in declared:
                        yield (f"{method.location()}: new conditional logic in a binding ({contract}). "
                               f"Move the rule to {row['shared_owners']} or document the native API requirement in {inventory}")
            for unused in sorted(declared - actual):
                yield f"{inventory}:{number}: remove obsolete conditional method {name}.{unused}"
    for name in sorted(files.keys() - seen):
        yield f"{files[name].relative_to(root)}: no binding contract in {inventory}"


def interpolation_violations(root):
    # An overload compiles but never receives packets dispatched via Entity.
    for tree, flag in ((BACKPORT, ",boolean"), ("common", "")):
        path = root / tree / PACKAGE / "entity/CompanionBindings.java"
        expected = f"lerpTo(double,double,double,float,float,int{flag})"
        hooks = [m for m in methods(tree, "entity/CompanionBindings.java", path.read_text(encoding="utf-8"))
                 if m.name == "lerpTo"]
        if len(hooks) != 1 or not hooks[0].override or signature(hooks[0]) != expected:
            yield f"{path.relative_to(root)}: expected one @Override {expected} for network movement"
    path = root / MODERN / PACKAGE / "entity/BoryaEntity.java"
    for hook in methods(MODERN, "entity/BoryaEntity.java", path.read_text(encoding="utf-8")):
        if hook.name == "lerpTo":
            yield f"{hook.location()}: use the native override in CompanionBindings for network movement"


def packet_ids(text):
    """Find literal message IDs, including records with no methods or state."""
    tokens = [m.group() for m in TOKEN.finditer(text) if not m.group().startswith(("//", "/*"))]
    if not {"Payload", "CustomPacketPayload", "WirePacket"}.intersection(tokens):
        return set()
    names = set()
    for i, token in enumerate(tokens):
        if tokens[i-4:i] != ["McFriend", ".", "id", "("]:
            continue
        if token.startswith('"') and tokens[i+1:i+2] == [")"]:
            names.add(token)
        if tokens[i:i+2] == ["PacketProtocol", "."] and tokens[i+3:i+4] == [")"]:
            names.add("PacketProtocol." + tokens[i+2])
    return names


def packet_violations(root):
    """The two alternative bindings must share payloads with the same wire ID."""
    registered = {}
    for source in ("common", BACKPORT, MODERN):
        for path in sorted((root / source / PACKAGE).rglob("*.java")):
            for name in sorted(packet_ids(path.read_text(encoding="utf-8"))):
                if name in registered:
                    yield (f"{path.relative_to(root)}: packet {name} also in {registered[name]}; "
                           "use a single WirePacket in common/shared")
                registered[name] = path.relative_to(root)


def main():
    errors = list(violations(scan(ROOT)))
    errors.extend(packet_violations(ROOT))
    errors.extend(contract_violations(ROOT))
    errors.extend(interpolation_violations(ROOT))
    if errors:
        print("\n".join(errors), file=sys.stderr)
        return 1
    print("Adapter decisions and shared gameplay duplication checks passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
