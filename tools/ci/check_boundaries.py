"""Check source boundaries without Gradle or a Minecraft installation.

This lexical guard catches explicit dependencies and runtime switches. It does
not infer the mapped types returned by a platform method; builds still check that.
"""
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[2]
CORE = "core/src/main/java"
GAMEPLAY = "common/gameplay/src/main/java"
ROOTS = (
    CORE, GAMEPLAY, "common/shared/src/main/java", "common/src/main/java",
    "versions/1.16.5/common/src/main/java", "versions/forge-1.20.1/common/src/main/java",
    "modules", "adapters",
)

# Keep offsets intact, including newlines in comments and text blocks. Only
# exact selector literals matter; dialogue, URLs and examples are not code.
LEXEME = re.compile(
    r'//[^\n]*|/\*.*?\*/|"""(?:\\.|(?!""").)*"""|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'',
    re.DOTALL,
)
LOADER = r'(?:neo_?forge|forge|fabric|quilt)'
GAME = r'(?:1[._]1[6-9]|1[._]2\d|2[6-9][._]\d{1,2})(?:[._]\d{1,2})?'
SELECTOR = re.compile(rf'"(?:{LOADER}|fabricloader|fabric-api|quilt_loader|{GAME}\.?)"', re.I)
CLASS_NAME = re.compile(r'"(?:net\.(?:minecraft|minecraftforge|neoforged|fabricmc)|com\.mojang|org\.quiltmc)\.[\w.$]+"')
DOT = r'\s*\.\s*'
MINECRAFT = re.compile(
    rf'\b(?:net{DOT}minecraft\b(?!{DOT}server{DOT}MinecraftServer\b)|com{DOT}mojang\b(?!{DOT}brigadier\b))'
)
GAME_API = re.compile(rf'\b(?:net{DOT}minecraft|com{DOT}mojang)\b')
# A field on a platform object can expose the underlying world without an import.
# These calls require API conversions on the 26.4.1 port.
MAPPED_CALL = re.compile(
    r'\.\s*(?:isDay|isNight|getDayTime|setDayTime|getMaxBuildHeight|getMinBuildHeight|'
    r'getSoundType|displayClientMessage|chunkPosition)\s*\('
)
COMMAND_ARGUMENT = re.compile(r'\b(?:Integer|String|Long|Bool|Double|Float)ArgumentType\b')
LOADER_API = re.compile(
    rf'\b(?:net{DOT}(?:fabricmc|minecraftforge|neoforged)|org{DOT}quiltmc|'
    rf'net{DOT}donila{DOT}friend{DOT}{LOADER})\b', re.I,
)
LOADER_SWITCH = re.compile(
    rf'\b(?:(?:is|on|runningOn|uses|has)_?{LOADER}(?:_?(?:loader|platform|loaded))?|'
    rf'{LOADER}(?:Loader|Platform)|FMLLoader|LoaderType|(?:get)?(?:mod)?loader(?:Name|Id|Type)?(?=\s*\()|'
    rf'(?:loader|platform|loaderType|modLoader){DOT}{LOADER}|case\s+{LOADER})\b'
    rf'|(?:==|!=)\s*{LOADER}\b|\b{LOADER}\s*(?:==|!=|\?|&&|\|\|)'
    rf'|\bif\s*\(\s*!?\s*{LOADER}\s*\)', re.I,
)
VERSION_SWITCH = re.compile(
    r'\b(?:(?:get|is)?(?:mc|minecraft|game)_?version\w*|SharedConstants\s*\.\s*getCurrentVersion|'
    r'(?:is_?(?:(?:mc|minecraft|v)_?)?|(?:mc|minecraft|v)_?)(?:1_?[12]\d_?\d?|2[6-9]_?\d_?\d?))\b', re.I,
)
LITERAL_SWITCH = re.compile(
    rf'(?:\bcase\s+|(?:==|!=)\s*|\b(?:equals|equalsIgnoreCase|isModLoaded|isLoaded|isLoader|startsWith|contains)\s*\(\s*)'
    rf'{SELECTOR.pattern}|{SELECTOR.pattern}\s*(?:==|!=|\.\s*equals(?:IgnoreCase)?\s*\()', re.I,
)


def mask(match):
    value = match.group()
    if SELECTOR.fullmatch(value):
        return value
    if CLASS_NAME.fullmatch(value) and re.search(r'\b(?:forName|loadClass)\s*\(\s*$', match.string[:match.start()]):
        return value
    return re.sub(r'[^\n]', ' ', value)


def violations(source, layer):
    """Yield (line, reason) for a Java source in a neutral source root."""
    code = LEXEME.sub(mask, source)
    checks = [
        (LOADER_API, "loader API belongs in a loader project"),
        (LOADER_SWITCH, "select loader behavior through the platform SPI"),
        (VERSION_SWITCH, "select the Minecraft adapter at build time"),
    ]
    if layer == CORE:
        checks.append((GAME_API, "core must compile without Minecraft or Mojang libraries"))
    elif layer == GAMEPLAY:
        # The unchanged server handle is used on every target. Brigadier has
        # its own stable API; mapped world, item and entity names stay outside.
        checks.append((MINECRAFT, "mapped Minecraft types belong in a version adapter"))
        checks.append((MAPPED_CALL, "delegate the version-specific Minecraft call to an adapter"))
        checks.append((COMMAND_ARGUMENT, "create serializable command argument types in a version adapter"))
    for pattern, reason in checks:
        for match in pattern.finditer(code):
            yield code.count("\n", 0, match.start()) + 1, reason
    for match in LITERAL_SWITCH.finditer(code):
        # Forge's conventional item tag namespace also occurs on other loaders.
        if (re.fullmatch(r'equals\s*\(\s*"forge"', match.group())
                and re.search(r'\bnamespace\s*\.\s*$', code[:match.start()])):
            continue
        yield code.count("\n", 0, match.start()) + 1, "do not branch on loader or Minecraft version literals"


def main(root=ROOT):
    files = 0
    failed = False
    for layer in ROOTS:
        count = 0
        for path in sorted((root / layer).rglob("*.java")):
            relative = path.relative_to(root)
            if set(relative.parts) & {"build", ".gradle"}:
                continue
            count += 1
            for line, reason in violations(path.read_text(encoding="utf-8"), layer):
                print(f"{relative}:{line}: {reason}", file=sys.stderr)
                failed = True
        if not count:
            print(f"{layer}: missing Java sources", file=sys.stderr)
            failed = True
        files += count
    if not failed:
        print(f"Checked source boundaries in {files} Java files.")
    return int(failed)


if __name__ == "__main__":
    sys.exit(main())
