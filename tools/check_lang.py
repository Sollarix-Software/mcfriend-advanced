#!/usr/bin/env python3
"""Проверка английской локализации мода «Боря» (common/, 1.21.1).

Что проверяет:
  1. en_us.json и ru_ru.json: валидный JSON, одинаковые наборы ключей, ни одного пустого значения;
     каждый ключ, который код передаёт в Component.translatable(...) или KeyMapping(...), есть в en_us.json.
  2. ui_en.json: валидный JSON, значения не пустые, число плейсхолдеров (%s, %d, %.1f) совпадает с ключом,
     каждый ключ реально встречается в коде как строка-литерал (иначе перевод мёртвый).
  3. lines_en/*.md: у каждого файла есть русский двойник в lines/, совпадают число пронумерованных реплик,
     метки в квадратных скобках и метки подстановки ({где} → {where}) у каждой реплики,
     а также служебные строки («взгляд …», «голос …»).
  4. versions/*/common: свои lines/, lines_en/, lang/ версии (перекрывают общие из common/, #70) —
     валидный JSON, у lines_en есть русский двойник; точная копия общего файла — предупреждение.

Запуск из корня репозитория:  python3 tools/check_lang.py
Код возврата 1, если есть ошибки; предупреждения (extra/untranslated) его не меняют.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
COMMON = ROOT / "common" / "src" / "main"
RES = COMMON / "resources" / "assets" / "mcfriend"
errors, warnings = [], []


def load(path):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception as e:  # noqa: BLE001
        errors.append(f"{path.relative_to(ROOT)}: не JSON — {e}")
        return {}


def java_unescape(s):
    return s.encode("utf-8").decode("unicode_escape", errors="ignore") if "\\u" in s else s.replace('\\"', '"').replace("\\\\", "\\").replace("\\n", "\n").replace("\\t", "\t")


code = "\n".join(p.read_text(encoding="utf-8") for p in (COMMON / "java").rglob("*.java"))
literals = {java_unescape(m) for m in re.findall(r'"((?:[^"\\\n]|\\.)*)"', code)}

# 1. vanilla lang
en = load(RES / "lang" / "en_us.json")
ru = load(RES / "lang" / "ru_ru.json")
for k in sorted(set(en) ^ set(ru)):
    errors.append(f"lang: ключ {k} есть не в обоих файлах (en_us/ru_ru)")
for name, d in (("en_us", en), ("ru_ru", ru)):
    for k, v in d.items():
        if not str(v).strip():
            errors.append(f"lang/{name}.json: пустое значение у {k}")
used = set()
for call in re.findall(r"(?:translatable|KeyMapping)\(([^;]*?)\)", code):
    used.update(re.findall(r'"((?:entity|item|key|category|screen|block)?\.?mcfriend[a-z0-9_.]*)"', call))
for k in sorted(used):
    if k not in en:
        errors.append(f"lang: ключ {k} используется в коде, но его нет в en_us.json")

# 2. ui_en.json
ui = load(RES / "lang" / "ui_en.json")
ph = re.compile(r"%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[sdfxXn%]")
for k, v in ui.items():
    if not str(v).strip():
        errors.append(f"ui_en.json: пустой перевод у «{k}»")
    elif sorted(ph.findall(k)) != sorted(ph.findall(v)):
        errors.append(f"ui_en.json: плейсхолдеры не совпадают: «{k}» → «{v}»")
    if k not in literals:
        warnings.append(f"ui_en.json: ключ «{k}» не найден в коде как литерал (мёртвый перевод)")

# 3. lines_en
ru_dir, en_dir = RES / "lines", RES / "lines_en"
# Метки подстановки в русских репликах и их английские имена (см. Lines.АНГЛ_МЕТКИ).
PLACEHOLDERS = {"где": "where", "вещь": "item", "руда": "ore", "кирка": "pickaxe"}
tag = re.compile(r"\[[^\]]+\]")
num = re.compile(r"^\d+\.")
ru_files = {p.name for p in ru_dir.glob("*.md")}
en_files = {p.name for p in en_dir.glob("*.md")}
for n in sorted(en_files - ru_files):
    errors.append(f"lines_en/{n}: нет русского двойника в lines/")
for n in sorted(ru_files - en_files):
    warnings.append(f"lines/{n}: нет английского перевода (останется русский)")
for n in sorted(ru_files & en_files):
    a = (ru_dir / n).read_text(encoding="utf-8").splitlines()
    b = (en_dir / n).read_text(encoding="utf-8").splitlines()
    ra = [l for l in a if num.match(l)]
    rb = [l for l in b if num.match(l)]
    if len(ra) != len(rb):
        errors.append(f"lines_en/{n}: реплик {len(rb)}, в русском {len(ra)}")
        continue
    for i, (x, y) in enumerate(zip(ra, rb), 1):
        if tag.findall(x) != tag.findall(y):
            errors.append(f"lines_en/{n}: у реплики {i} другие метки: {tag.findall(x)} / {tag.findall(y)}")
        pa = [PLACEHOLDERS.get(x, x) for x in re.findall(r"\{([^}]*)\}", x)]
        pb = re.findall(r"\{([^}]*)\}", y)
        if pa != pb:
            errors.append(f"lines_en/{n}: у реплики {i} другие метки подстановки: {pa} / {pb}")
    ha = [l for l in a[1:] if l.strip() and not num.match(l)]
    hb = [l for l in b[1:] if l.strip() and not num.match(l)]
    if ha != hb:
        errors.append(f"lines_en/{n}: служебные строки отличаются: {ha} / {hb}")

# 4. Оверлеи версий (#70). forge-1.20.1 и 1.16.5 при сборке берут lines/, lines_en/ и lang/ из корневого
# common/; в versions/*/common остаются только свои отличия, и они перекрывают общий файл.
overlays = 0
for ver in sorted((ROOT / "versions").glob("*/common/src/main/resources/assets/mcfriend")):
    for d in ("lines", "lines_en", "lang"):
        if not (ver / d).is_dir():
            continue
        for p in sorted(x for x in (ver / d).iterdir() if x.is_file()):
            overlays += 1
            rel = p.relative_to(ROOT)
            shared = RES / d / p.name
            if shared.is_file() and shared.read_bytes() == p.read_bytes():
                warnings.append(f"{rel}: точная копия общего файла из common/, её можно удалить")
            if p.suffix == ".json":
                load(p)
            if d == "lines_en" and not (ver / "lines" / p.name).is_file() and not (RES / "lines" / p.name).is_file():
                errors.append(f"{rel}: нет русского двойника ни в версии, ни в common/")

print(f"en_us/ru_ru: {len(en)}/{len(ru)} ключей; ui_en: {len(ui)} строк; lines_en: {len(en_files)} из {len(ru_files)} файлов; своих файлов у версий: {overlays}")
for w in warnings:
    print("предупреждение:", w)
for e in errors:
    print("ОШИБКА:", e)
sys.exit(1 if errors else 0)
