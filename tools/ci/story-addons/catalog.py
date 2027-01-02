"""Loopback catalogue, installation and account library for the Forge client workflow."""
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
LIBRARY = "/v1/me/library"
MEDIA = "/v1/story-media/"
IMAGES = ("avatar.png", "lighthouse.png", "bridge.png")
ASSETS = Path(__file__).with_name("media")
PAGE = "next=2&before=lights"
READ = "library:read"
WRITE = "library:write"
SCOPES = ["appearance:read", "appearance:write", "presence:read", "presence:publish",
          "settings:read", "settings:write", "relationship:read", "relationship:write", READ, WRITE]
RENEWAL = Path("run/ci-story/renewal-visible")


def card(title, locale):
    key = title.lower().replace(" ", "-")
    return {
        "storyId": key,
        "title": title,
        "author": "Lantern Studio",
        "summary": ("По следам смотрителя маяка." if locale == "ru"
                    else "Follow the lighthouse keeper's trail."),
        "cover": "http://127.0.0.1:18080/v1/story-media/lighthouse.png",
        "avatar": "http://127.0.0.1:18080/v1/story-media/avatar.png",
        "screenshots": ["http://127.0.0.1:18080/v1/story-media/lighthouse.png",
                        "http://127.0.0.1:18080/v1/story-media/bridge.png"],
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


def install_decoy():
    """An intact package on disk must not confer library membership."""
    title = "Local Hall"
    data = BytesIO()
    with ZipFile(data, "w") as archive:
        archive.writestr(ZipInfo("about.txt"), title)
    release = data.getvalue()
    directory = PACKAGES / hashlib.sha256(release).hexdigest()
    directory.mkdir(parents=True, exist_ok=True)
    (directory / "release.zip").write_bytes(release)
    text = json.dumps(card(title, "en"))
    (directory / "card.json").write_text(text, encoding="utf-8")


class Catalog(BaseHTTPRequestHandler):
    requests = 0
    access = None
    refresh = None
    pending = None
    scopes = []
    revision = 0
    library = {"unlisted": {
        "storyId": "unlisted", "addedAt": "2026-12-01T10:00:00Z", "reason": "unavailable",
    }}

    def log_message(self, *args):
        pass

    def reply(self, status, payload, locale=None):
        body = b"" if status == 204 else json.dumps(payload).encode()
        self.send_response(status)
        if status != 204:
            self.send_header("Content-Type", "application/json")
        if locale:
            self.send_header("Content-Language", locale)
            self.send_header("Vary", "Accept-Language")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def authorized(self, scope=None):
        revoked = REVOKE.is_file() and REVOKE.read_text(encoding="utf-8") == INSTALLATION
        if revoked:
            print("CI_STORY_REVOKED", flush=True)
        if revoked or not Catalog.access or self.headers.get("Authorization") != "Bearer " + Catalog.access:
            self.reply(401, {"code": "authentication_required"})
            return False
        if scope and scope not in Catalog.scopes:
            self.reply(403, {"code": "scope_required"})
            return False
        return True

    def reject(self):
        print("CI_STORY_CATALOG_REJECTED", flush=True)
        self.send_error(400)

    def issue_tokens(self):
        Catalog.access = secrets.token_hex(32)
        Catalog.refresh = secrets.token_hex(32)
        self.reply(200, {
            "token_type": "Bearer", "access_token": Catalog.access, "refresh_token": Catalog.refresh,
            "expires_in": 900, "installationId": INSTALLATION, "scopes": Catalog.scopes,
        })

    def do_POST(self):
        size = int(self.headers.get("Content-Length", "0"))
        if self.path == "/v1/me/sync/capabilities" and 0 < size <= 4096:
            self.rfile.read(size)
            if self.authorized("settings:read"):
                self.reply(200, {"settings": {"syncContext": "ci-story", "features": []}, "writeRevision": 0})
            return
        if (not 0 < size <= 4096 or "Cookie" in self.headers
                or "Authorization" in self.headers
                or self.headers.get("Content-Type") != "application/json"):
            return self.reject()
        data = json.loads(self.rfile.read(size))
        if self.path == "/v1/device-links":
            if data.get("scopes") != SCOPES or Catalog.pending or Catalog.access or not data.get("name"):
                return self.reject()
            Catalog.pending = secrets.token_hex(32)
            link = {
                "user_code": "ABCDEFGH", "device_code": Catalog.pending, "expires_in": 600, "interval": 3,
                "verification_uri": "http://127.0.0.1:4173/link",
            }
            self.reply(200, link)
        elif self.path == "/v1/device-links/token" and Catalog.pending and data == {"device_code": Catalog.pending}:
            Catalog.pending = None
            Catalog.scopes = SCOPES
            print("CI_STORY_PAIRED", flush=True)
            self.issue_tokens()
        elif (self.path == "/v1/device-tokens/refresh" and Catalog.access
              and data == {"refresh_token": Catalog.refresh}):
            # Keep renewal visible until the game has rendered the disabled submit button.
            for _ in range(150):
                if RENEWAL.exists():
                    break
                time.sleep(0.02)
            self.issue_tokens()
            print("CI_STORY_RENEWED", flush=True)
        else:
            self.reject()

    def library_mutation(self, remove):
        if not self.authorized(WRITE):
            return
        story = self.path.removeprefix(LIBRARY + "/")
        if (int(self.headers.get("Content-Length", "0")) or "Cookie" in self.headers
                or not self.path.startswith(LIBRARY + "/")):
            return self.reject()
        if remove and story in Catalog.library:
            del Catalog.library[story]
            self.reply(204, None)
            print(f"CI_STORY_REMOVED {story}", flush=True)
        elif not remove and story == "harbor-lights":
            entry = Catalog.library.setdefault(story, {
                "storyId": story, "addedAt": "2026-12-02T10:00:00Z", "card": card("Harbor Lights", "ru"),
            })
            self.reply(200, entry)
            print("CI_STORY_ADDED", flush=True)
        else:
            self.reject()

    def do_PUT(self):
        self.library_mutation(False)

    def do_DELETE(self):
        self.library_mutation(True)

    def read_library(self, params):
        if not self.authorized(READ):
            return
        query = params.get("q", [""])[0].casefold()
        cursor = params.get("cursor", [None])[0]
        if (set(params) - {"limit", "cursor", "q", "previewLocale"} or "Cookie" in self.headers
                or params.get("previewLocale") != ["ru"]
                or params.get("limit", ["20"]) != ["20"]
                or any(len(values) != 1 or not values[0] for values in params.values())
                or cursor not in (PAGE, None)):
            return self.reject()
        rows = [entry for entry in reversed(Catalog.library.values())
                if not query or query in entry.get("card", {}).get("title", "").casefold()]
        if cursor:
            rows = rows[1:]
        self.reply(200, {"items": rows[:1], "nextCursor": PAGE if len(rows) > 1 else None})
        print("CI_STORY_LIBRARY", "page" if cursor else "search" if query else "list", flush=True)

    def do_GET(self):
        if self.path.startswith(MEDIA):
            image = self.path.removeprefix(MEDIA)
            if image not in IMAGES or "Authorization" in self.headers or "Cookie" in self.headers:
                return self.reject()
            body = (ASSETS / image).read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "image/png")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            print(f"CI_STORY_IMAGE {image}", flush=True)
            return
        if self.path == "/v1/me/appearance":
            if self.authorized("appearance:read"):
                self.reply(200, {"schemaVersion": 1, "syncContext": "ci-story", "revision": 0,
                                 "appearanceRevision": 0, "omitted": [],
                                 "appearance": {"name": "Боря", "activePresetId": None, "presets": []}})
            return
        if self.path == "/v1/me/relationship":
            if self.authorized("relationship:read"):
                self.reply(200, {"revision": 0, "memories": [], "attitude": "known", "metAt": None,
                                 "friendship": 0, "trust": 0, "togetherSeconds": 0})
            return
        if self.path == "/v1/me/installation":
            if self.authorized():
                self.reply(200, {"deviceId": INSTALLATION, "name": "Forge CI",
                                 "scopes": Catalog.scopes, "revision": Catalog.revision})
                print("CI_STORY_INSTALLATION_OK", flush=True)
            return
        url = urlsplit(self.path)
        params = parse_qs(url.query, keep_blank_values=True)
        if url.path == LIBRARY:
            return self.read_library(params)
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
        install_decoy()
        print("CI_STORY_CATALOG_READY", flush=True)
        server.serve_forever()
