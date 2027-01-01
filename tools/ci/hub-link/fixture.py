"""Loopback CI fixture with synthetic codes. No browser, accounts or real credentials."""
import json
from http.server import BaseHTTPRequestHandler, HTTPServer
from time import monotonic

SCOPES = ["appearance:read", "appearance:write", "presence:read", "presence:publish",
          "settings:read", "settings:write", "relationship:read", "relationship:write",
          "library:read", "library:write"]
DEVICE = "f629a466-ab0e-404d-8807-261c4bf43575"
RETRY_AFTER = 6
PRESETS = [
    {"id": "p_winter", "title": "Snow", "skin": "silver", "scarf": "blue", "shoulder": "right",
     "ears": {"shape": "folded", "moving": False}},
    {"id": "p_summer", "title": "Sunset", "skin": "ginger", "scarf": "red", "shoulder": "left",
     "ears": {"shape": "tufted", "moving": True}},
]


class Hub(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def send(self, status, data):
        body = json.dumps(data).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        if status == 429:
            self.send_header("Retry-After", str(RETRY_AFTER))
        self.end_headers()
        self.wfile.write(body)

    def tokens(self, generation):
        self.server.generation = generation
        self.send(200, {
            "access_token": f"test-access-{generation}",
            "refresh_token": f"test-refresh-{generation}",
            "token_type": "Bearer", "expires_in": 12 if generation == 1 and self.server.attempt == 3 else 900,
            "installationId": self.server.device, "scopes": self.server.scopes,
        })

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        state = self.server
        if self.path == "/v1/device-links" and body.get("scopes") == SCOPES and body.get("name"):
            state.name = body["name"]
            state.attempt += 1
            state.device = DEVICE[:-2] + f"9{state.attempt}" if state.attempt != 3 else DEVICE
            state.revision = 0
            state.extensions = 0
            state.scopes = ["appearance:write"] if state.attempt == 4 else ["appearance:read"]
            if state.attempt == 7:
                state.scopes = ["settings:read", "relationship:read", "relationship:write"]
                state.actions = set()
                state.applied = False
            state.wardrobe_reads = 0
            state.polls = 0
            state.generation = 0
            state.due = monotonic() + 1
            # The sixth attempt deliberately violates the eight-letter contract.
            self.send(200, {
                "user_code": "DEMO1234" if state.attempt == 6 else "DEMOLINK", "device_code": "test-device",
                "verification_uri": "http://127.0.0.1:4173/link", "expires_in": 60, "interval": 1,
            })
        elif self.path == "/v1/device-links/extension" and state.attempt == 4:
            if (self.headers.get("Authorization") != f"Bearer test-access-{state.generation}"
                    or body != {"baseRevision": state.revision, "scopes": SCOPES}):
                self.send(422, {"code": "validation_failed"})
                return
            state.extensions += 1
            if state.extensions == 3:
                state.revision += 1
                self.send(409, {"code": "revision_conflict"})
                return
            state.due = monotonic() + 1
            self.send(200, {
                "user_code": "PLUSCODE", "device_code": f"extension-{state.extensions}",
                "verification_uri": "http://127.0.0.1:4173/link", "expires_in": 60, "interval": 1,
                "baseRevision": state.revision,
            })
        elif (self.path == "/v1/device-links/token" and state.attempt == 4
              and body == {"device_code": f"extension-{state.extensions}"}):
            if monotonic() + 0.05 < state.due:
                self.send(400, {"code": "too_early"})
            elif state.extensions == 1:
                self.send(400, {"code": "access_denied"})
            else:
                state.revision = 1
                state.scopes = ["appearance:write", "appearance:read", "relationship:read"]
                self.tokens(3)
        elif self.path == "/v1/device-links/token" and body == {"device_code": "test-device"}:
            if monotonic() + 0.05 < state.due:
                self.send(400, {"code": "too_early"})
                return
            state.polls += 1
            if state.attempt == 1:
                self.send(400, {"code": "access_denied"})
            elif state.attempt == 2:
                self.send(400, {"code": "expired_token"})
            elif state.attempt == 3 and state.polls == 1:
                state.due = monotonic() + 1
                self.send(400, {"code": "authorization_pending"})
            elif state.attempt == 3 and state.polls == 2:
                state.due = monotonic() + RETRY_AFTER
                self.send(429, {"code": "slow_down"})
            else:
                self.tokens(1)
        elif (self.path == "/v1/device-tokens/refresh" and body == {"refresh_token": "test-refresh-1"}
              and state.generation == 1 and state.attempt == 3 and state.read_device):
            if self.limited("refresh"):
                return
            print("CI_HUB_ROTATION_OK", flush=True)
            self.tokens(2)
        elif self.memory(body):
            return
        else:
            self.send(400, {"code": "unexpected_request"})

    def memory(self, body=None):
        state = self.server
        if state.attempt != 7 or self.headers.get("Authorization") != "Bearer test-access-1":
            return False
        context = "ci-memory"
        if self.path == "/v1/me/sync/capabilities" and "behavior.singleplayer.v1" in body["features"]:
            self.send(200, {"settings": {"syncContext": context, "features": ["behavior.singleplayer.v1"]}})
        elif self.path == "/v1/me/settings":
            self.send(200, {"syncContext": context, "revision": 1, "behavior": {"reactToHits": False}})
        elif self.path == "/v1/me/sync/ack":
            state.applied |= "behavior" in body["saved"]
            self.send_response(204)
            self.end_headers()
        elif self.path == "/v1/me/relationship/events":
            for event in body["events"]:
                state.actions.add(event["type"])
            self.send(200, {"accepted": [event["eventId"] for event in body["events"]]})
        elif self.path == "/v1/me/relationship":
            actions = state.actions
            self.send(200, {"revision": len(actions), "memories": [], "attitude": "known",
                            "metAt": "2026-01-01T00:00:00Z" if "met" in actions else None,
                            "friendship": 2 if "gift" in actions else int("fed" in actions),
                            "trust": 5, "togetherSeconds": int("together" in actions and state.applied)})
        else:
            return False
        return True

    def limited(self, operation):
        state = self.server
        if operation not in state.deadlines:
            state.deadlines[operation] = monotonic() + RETRY_AFTER
            self.send(429, {"code": "rate_limited"})
            return True
        if monotonic() + 0.05 < state.deadlines[operation]:
            self.send(401, {"code": "too_early"})
            return True
        return False

    def wardrobe(self):
        state = self.server
        if "appearance:read" not in state.scopes:
            self.send(401, {"code": "unexpected_read"})
            return
        state.wardrobe_reads += 1
        step = state.wardrobe_reads if state.attempt == 5 else 2
        if step == 4:
            self.send(503, {"code": "temporarily_unavailable"})
            return
        if step == 6:
            self.send(403, {"code": "insufficient_scope"})
            return
        if step == 7:
            print("CI_HUB_WARDROBE_OK", flush=True)
            self.send(401, {"code": "authentication_required"})
            return
        selected = None if step == 1 else "p_summer" if step == 2 else "p_winter"
        self.send(200, {
            "schemaVersion": 1, "syncContext": "test-session", "revision": step, "omitted": [],
            "appearanceRevision": step,
            "appearance": {"name": "Mica" if step <= 2 else "Luna", "activePresetId": selected,
                           "presets": PRESETS if selected else []},
        })

    def do_GET(self):
        state = self.server
        if self.headers.get("Authorization") != f"Bearer test-access-{state.generation}":
            self.send(400, {"code": "unexpected_request"})
        elif self.path == "/v1/me/appearance":
            self.wardrobe()
        elif self.path == "/v1/me/relationship" and state.attempt == 4 and "relationship:read" in state.scopes:
            self.send(200, {"revision": 8, "memories": [], "attitude": "warm", "metAt": None,
                            "friendship": 13, "trust": 7, "togetherSeconds": 24})
        elif self.memory():
            return
        elif self.path != "/v1/me/installation":
            self.send(400, {"code": "unexpected_request"})
        elif state.generation == 2:
            print("CI_HUB_ROTATED_ACCESS_REVOKED", flush=True)
            self.send(401, {"code": "authentication_required"})
        elif state.attempt == 3 and self.limited("read"):
            return
        else:
            state.read_device = True
            if state.attempt == 4 and state.wardrobe_reads and state.revision == 1:
                state.scopes = ["appearance:write", "relationship:read"]
                state.revision = 2
            elif state.attempt == 4 and state.revision == 2:
                state.scopes = []
                state.revision = 3
            if state.attempt == 4 and state.revision == 4:
                print("CI_HUB_EXTENSION_RECHECKED", flush=True)
            self.send(200, {
                "deviceId": state.device, "name": state.name, "revision": state.revision,
                "lastSeenAt": "2026-01-01T00:00:00Z", "scopes": state.scopes,
            })


if __name__ == "__main__":
    with HTTPServer(("127.0.0.1", 18080), Hub) as server:
        server.attempt = 0
        server.deadlines = {}
        server.read_device = False
        server.serve_forever()
