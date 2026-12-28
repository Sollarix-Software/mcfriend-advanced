import sys
from pathlib import Path

try:
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
except Exception:
    pass

g = Path("loaders/forge-1.16.5/build/src8/net/donila/friend/nodes/Words.java").read_text(encoding="utf-8").splitlines()
print("=== generated Words 440-490 ===")
for i in range(439, min(len(g), 490)):
    print("%4d %s" % (i + 1, g[i]))

o = Path("adapters/bindings/v116/src/main/java/net/donila/friend/nodes/Words.java").read_text(encoding="utf-8").splitlines()
print()
print("=== original Words: giveTo body ===")
for i, line in enumerate(o):
    if "giveTo(" in line and "static" in line:
        for j in range(i, min(len(o), i + 40)):
            print("%4d %s" % (j + 1, o[j]))
        break
