"""Loopback catalogue and installed story packages for the Forge client workflow."""
import hashlib
import json
import secrets
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from io import BytesIO
from pathlib import Path
from urllib.parse import parse_qs, urlsplit
from uuid import uuid4
from zipfile import ZipFile, ZipInfo


CURSOR = "page=2&map=Harbor"
PACKAGES = Path("run/boryasystem/stories/packages")
REVOKE = Path("run/ci-story/revoke")
OUTAGE = Path("run/ci-story/outage")
INSTALLATION = str(uuid4())
DEVICE = secrets.token_hex(32)
ACCESS = secrets.token_hex(32)
REFRESH = secrets.token_hex(32)
RENEWAL = Path("run/ci-story/renewal-visible")


def card(title, locale):
    key = title.lower().replace(" ", "-")
    return {
        "storyId": key,
        "title": title,
        "author": "Lantern Studio",
        "summary": ("По следам смотрителя маяка." if locale == "ru"
                    else "Follow the lighthouse keeper's trail."),
        "cover": f"http://127.0.0.1:18080/covers/{key}.png",
        "publishedAt": "2026-12-01T10:00:00Z",
        "versionId": key + "-v1",
        "version": "1.0.0",
        "genre": "adventure",
        "tags": ["mystery"],
        "durationMinutes": {"min": 15, "max": 30},
        "language": "en",
        "listingLanguages": ["en", "ru"],
        "playableLanguages": ["en", "ru"],
        "resolvedListingLanguage": locale,
        "compatibility": "unknown",
    }


def install(title, *, missing_archive=False, malformed=False):
    data = BytesIO()
    with ZipFile(data, "w") as archive:
        archive.writestr(ZipInfo("about.txt"), title)
    release = data.getvalue()
    directory = PACKAGES / hashlib.sha256(release).hexdigest()
    directory.mkdir(parents=True, exist_ok=True)
    if not missing_archive:
        (directory / "release.zip").write_bytes(release)
    text = "{" if malformed else json.dumps(card(title, "en"))
    (directory / "card.json").write_text(text, encoding="utf-8")


class Catalog(BaseHTTPRequestHandler):
    requests = 0
    access = ACCESS
    refresh = REFRESH
    requested = False
    paired = False

    def log_message(self, *args):
        pass

    def reply(self, status, payload, locale=None):
        body = json.dumps(payload).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        if locale:
            self.send_header("Content-Language", locale)
            self.send_header("Vary", "Accept-Language")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def do_POST(self):
        size = int(self.headers.get("Content-Length", "0"))
        if (not 0 < size <= 4096 or "Authorization" in self.headers or "Cookie" in self.headers
                or self.headers.get("Content-Type") != "application/json"):
            self.send_error(400)
            return
        data = json.loads(self.rfile.read(size))
        if self.path == "/v1/device-links" and data.get("name") and data.get("scopes") and not Catalog.requested:
            Catalog.requested = True
            self.reply(200, {
                "user_code": "ABCDEFGH", "device_code": DEVICE, "expires_in": 600, "interval": 1,
                "verification_uri": "http://127.0.0.1:4173/link",
            })
        elif (self.path == "/v1/device-links/token" and data == {"device_code": DEVICE}
              and Catalog.requested and not Catalog.paired):
            Catalog.paired = True
            self.reply(200, {
                "token_type": "Bearer", "access_token": Catalog.access, "refresh_token": Catalog.refresh,
                "expires_in": 900, "installationId": INSTALLATION, "scopes": [],
            })
            print("CI_STORY_PAIRED", flush=True)
        elif (self.path == "/v1/device-tokens/refresh" and Catalog.paired
              and data == {"refresh_token": Catalog.refresh}):
            # Keep renewal visible until the game has rendered the disabled submit button.
            for _ in range(150):
                if RENEWAL.exists():
                    break
                time.sleep(0.02)
            Catalog.access = secrets.token_hex(32)
            Catalog.refresh = secrets.token_hex(32)
            self.reply(200, {
                "token_type": "Bearer", "access_token": Catalog.access, "refresh_token": Catalog.refresh,
                "expires_in": 900, "installationId": INSTALLATION, "scopes": [],
            })
            print("CI_STORY_RENEWED", flush=True)
        else:
            self.send_error(400)

    def do_GET(self):
        if self.path == "/v1/me/installation":
            valid = Catalog.paired and self.headers.get("Authorization") == "Bearer " + Catalog.access
            if valid and REVOKE.is_file() and REVOKE.read_text(encoding="utf-8") == INSTALLATION:
                print("CI_STORY_REVOKED", flush=True)
                valid = False
            if not valid:
                self.reply(401, {"code": "authentication_required"})
            else:
                self.reply(200, {"deviceId": INSTALLATION, "name": "Forge CI", "scopes": [], "revision": 0})
                print("CI_STORY_INSTALLATION_OK", flush=True)
            return
        url = urlsplit(self.path)
        params = parse_qs(url.query, keep_blank_values=True)
        if (url.path != "/v1/stories" or self.headers.get("Accept") != "application/json"
                or "Authorization" in self.headers or "Cookie" in self.headers
                or set(params) - {"limit", "previewLocale", "q", "cursor"}
                or any(len(values) != 1 or not values[0] for values in params.values())
                or params.get("limit") != ["20"] or params.get("previewLocale") not in (["en"], ["ru"])):
            print("CI_STORY_CATALOG_REJECTED", flush=True)
            self.send_error(400)
            return
        locale = params["previewLocale"][0]
        query = params.get("q", [""])[0].casefold()
        cursor = params.get("cursor", [None])[0]
        if cursor is not None and (query != "harbor" or cursor != CURSOR):
            print("CI_STORY_CATALOG_REJECTED", flush=True)
            self.send_error(400)
            return

        if OUTAGE.is_file():
            OUTAGE.unlink()
            print("CI_STORY_CATALOG_OUTAGE", flush=True)
            self.reply(503, {"code": "temporarily_unavailable"})
            return
        Catalog.requests += 1
        next_cursor = None
        if query == "harbor":
            titles = ["Harbor Bridge" if cursor else "Harbor Lights"]
            if not cursor:
                next_cursor = CURSOR
        else:
            title = "Workshop Island" if Catalog.requests == 1 else "Workshop Harbor"
            titles = [title] if query in title.casefold() else []
        self.reply(200, {"items": [card(name, locale) for name in titles], "nextCursor": next_cursor}, locale)
        print(f"CI_STORY_CATALOG_REQUEST {Catalog.requests} {locale}", flush=True)


if __name__ == "__main__":
    with HTTPServer(("127.0.0.1", 18080), Catalog) as server:
        OUTAGE.unlink(missing_ok=True)
        RENEWAL.unlink(missing_ok=True)
        REVOKE.unlink(missing_ok=True)
        install("Local Hall")
        install("Incomplete Hall", missing_archive=True)
        install("Broken Hall", malformed=True)
        print("CI_STORY_CATALOG_READY", flush=True)
        server.serve_forever()
