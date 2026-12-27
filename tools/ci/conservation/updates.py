"""Run Forge's native version checker against disposable local feeds."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import subprocess
import sys
import threading
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from release_assets import feeds


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == "/offline":
            self.send_error(503)
            return
        data = feeds("1.2.3")["updates-forge.json"]
        if self.path == "/incompatible":
            del data["1.21.1"]
            for channel in ("latest", "recommended"):
                del data["promos"]["1.21.1-" + channel]
        body = json.dumps(data).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


def main():
    mods = Path("run/conservation/mods")
    mods.mkdir(exist_ok=True)
    with ThreadingHTTPServer(("127.0.0.1", 0), Handler) as server:
        for case in ("current", "old", "incompatible", "offline"):
            version = "1.2.3" if case == "current" else "1.0.9"
            with zipfile.ZipFile(mods / f"probe_{case}.jar", "x") as jar:
                jar.writestr("META-INF/mods.toml", f'''modLoader="lowcodefml"
loaderVersion="[52,)"
license="All-Rights-Reserved"
[[mods]]
modId="probe_{case}"
version="{version}"
displayName="Update test {case}"
updateJSONURL="http://127.0.0.1:{server.server_port}/{case}"
''')
        threading.Thread(target=server.serve_forever, daemon=True).start()
        try:
            return subprocess.call(sys.argv[1:])
        finally:
            server.shutdown()


if __name__ == "__main__":
    sys.exit(main())
