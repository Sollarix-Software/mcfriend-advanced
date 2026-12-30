"""Small WSGI relay for public in-game reports. Serve behind the team's HTTPS proxy."""
from contextlib import closing
from hashlib import sha256
from http import HTTPStatus
from http.client import HTTPSConnection, HTTPException
import json
import os
from pathlib import Path
import re
import sqlite3
import time
from urllib.parse import parse_qsl

REPOSITORY = "Sollarix-Software/mcfriend-advanced"
TARGETS = {key for key, row in json.loads(
    (Path(__file__).resolve().parents[2] / "targets.json").read_text(encoding="utf-8")
).items() if "project" in row}
LOADERS = {"fabric": "Fabric", "forge": "Forge", "neoforge": "NeoForge"}
SIDES = {"singleplayer": "Одиночная игра", "server": "Сервер", "menu": "Главное меню"}
FIELDS = {"what": ("Что произошло", 2000), "expected": ("Что ожидалось", 500), "steps": ("Как повторить", 1000)}
MAX_BYTES = 32768  # Up to nine bytes per UTF-16 unit after form encoding.
MAX_PER_HOUR = 30
MAX_PER_MINUTE = 5


def parse_report(data):
    raw = data.decode("ascii")
    if re.search(r"%(?![0-9a-fA-F]{2})", raw):
        raise ValueError
    pairs = parse_qsl(raw, strict_parsing=True, errors="strict", keep_blank_values=True, max_num_fields=7)
    values = dict(pairs)
    if values.keys() != {"public", "target", "mod_version", "side", *FIELDS} or values["public"] != "yes":
        raise ValueError
    if values["target"] not in TARGETS or values["side"] not in SIDES:
        raise ValueError
    if not re.fullmatch(r"[0-9][0-9A-Za-z.+_-]{0,63}", values["mod_version"]):
        raise ValueError
    for name, (_, limit) in FIELDS.items():
        text = values[name].strip()
        if (not text or len(text.encode("utf-16-le")) > limit * 2
                or re.search(r"[\x00-\x1f\x7f-\x9f\u2028-\u202e\u2066-\u2069]", text)):
            raise ValueError
        values[name] = text
    return values


def issue(report):
    loader, game = report["target"].split("-", 1)
    # No user-controlled Markdown, mentions, commands, labels or destination.
    summary = " ".join(re.findall(r"\w+", report["what"]))[:100].strip()
    body = [
        f"### Версия и загрузчик\n\n{game} {LOADERS[loader]}",
        f"### Версия мода\n\n`{report['mod_version']}`",
        f"### Где\n\n{SIDES[report['side']]}",
        *(f"### {heading}\n\n    {report[name]}" for name, (heading, _) in FIELDS.items()),
    ]
    return {"title": "[Баг] " + (summary or report["target"]), "body": "\n\n".join(body),
            "labels": ["bug", "needs-triage"]}


def create_issue(payload, token):
    # A fixed HTTPS destination, with no redirects, retries or upstream error text sent to players.
    with closing(HTTPSConnection("api.github.com", timeout=8)) as github:
        github.request("POST", f"/repos/{REPOSITORY}/issues", json.dumps(payload).encode(), {
            "Authorization": "Bearer " + token,
            "User-Agent": "mcfriend-bug-reports",
            "Content-Type": "application/json",
            "Accept": "application/vnd.github+json",
            "X-GitHub-Api-Version": "2022-11-28",
        })
        result = github.getresponse()
        if result.status != 201:
            return None
        response = json.loads(result.read())
        number = response.get("number") if isinstance(response, dict) else None
        return number if type(number) is int and 0 < number < 10**9 else None


def deliver(report, token, database):
    key = sha256(json.dumps(report, sort_keys=True).encode()).digest()
    now = int(time.time())
    with closing(sqlite3.connect(database)) as db:
        # Reserve before contacting GitHub, also across concurrent WSGI workers.
        with db:
            db.execute("BEGIN IMMEDIATE")
            db.execute("CREATE TABLE IF NOT EXISTS reports (key BLOB PRIMARY KEY, created INTEGER, number INTEGER)")
            db.execute("DELETE FROM reports WHERE created <= ?", (now - 86400,))
            existing = db.execute("SELECT created, number FROM reports WHERE key = ?", (key,)).fetchone()
            if existing:
                if existing[1]:
                    return 200, str(existing[1])
                if now - existing[0] < 60:
                    return 429, ""
            hour, minute = db.execute("SELECT COUNT(*), COUNT(CASE WHEN created > ? THEN 1 END) "
                                      "FROM reports WHERE created > ?", (now - 60, now - 3600)).fetchone()
            if hour >= MAX_PER_HOUR or minute >= MAX_PER_MINUTE:
                return 429, ""
            db.execute("INSERT OR REPLACE INTO reports VALUES (?, ?, NULL)", (key, now))

        number = create_issue(issue(report), token)
        if not number:
            return 502, ""
        with db:
            db.execute("UPDATE reports SET number = ? WHERE key = ?", (number, key))
        return 201, str(number)


def handle(env):
    if env.get("PATH_INFO") != "/v1/reports":
        return 404, ""
    if env.get("REQUEST_METHOD") != "POST":
        return 405, ""
    # No browser origin or simple cross-site form submission. The header is public, not authentication.
    if env.get("HTTP_X_MCFRIEND_REPORT") != "1" or "HTTP_ORIGIN" in env:
        return 403, ""
    if env.get("CONTENT_TYPE", "").split(";")[0] != "application/x-www-form-urlencoded":
        return 415, ""
    try:
        length = int(env.get("CONTENT_LENGTH") or "0")
        if not 0 < length <= MAX_BYTES:
            return 413, ""
        data = env["wsgi.input"].read(length)
        if len(data) != length:
            return 400, ""
        report = parse_report(data)
    except ValueError:
        return 400, ""
    token = os.environ.get("MCFRIEND_GITHUB_TOKEN")
    database = os.environ.get("MCFRIEND_REPORT_DB")
    if not token or not database:
        return 503, ""
    try:
        return deliver(report, token, database)
    except (OSError, HTTPException, ValueError, sqlite3.Error):
        return 502, ""


def application(env, start_response):
    status, body = handle(env)
    start_response(f"{status} {HTTPStatus(status).phrase}", [
        ("Content-Type", "text/plain; charset=us-ascii"), ("Cache-Control", "no-store"),
        ("Content-Length", str(len(body))),
    ])
    return [body.encode("ascii")]
