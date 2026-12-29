from pathlib import Path
s = Path("loaders/forge-1.16.5/build/src8/net/donila/friend/item/ModItems.java").read_text(encoding="utf-8")
i = s.find("switch", 11500)
print("switch at", i)
print(repr(s[max(0,i-200):i+400]))
