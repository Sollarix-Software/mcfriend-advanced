"""Integration with the Java 8 client on loopback. GitHub is always mocked."""
from concurrent.futures import ThreadPoolExecutor
from io import BytesIO
import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from threading import Event, Thread
import unittest
from unittest.mock import patch
from urllib.parse import urlencode
from wsgiref.simple_server import make_server

import app

HERE = Path(__file__).resolve().parent
CLIENT = HERE.parents[1] / "core/src/main/java/net/donila/friend/client"
REPORT = dict(public="yes", target="neoforge-1.20.1", mod_version="1.1.0", side="singleplayer",
              what="Застрял", expected="Пройдёт", steps="Открыть дверь")


class Reports(unittest.TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.directory = Path(folder.name)
        env = patch.dict(os.environ, MCFRIEND_GITHUB_TOKEN="test-only",
                         MCFRIEND_REPORT_DB=str(self.directory / "cache.sqlite"))
        env.start()
        self.addCleanup(env.stop)
        github = patch.object(app, "HTTPSConnection")
        self.connection = github.start()
        self.addCleanup(github.stop)
        self.github = self.connection.return_value
        self.response = self.github.getresponse.return_value
        self.response.status = 201
        self.response.read.return_value = b'{"number":74}'

    def request(self, data=None, **options):
        if data is None:
            data = urlencode(REPORT).encode()
        env = {"REQUEST_METHOD": "POST", "PATH_INFO": "/v1/reports", "HTTP_X_MCFRIEND_REPORT": "1",
               "CONTENT_TYPE": "application/x-www-form-urlencoded", "CONTENT_LENGTH": str(len(data)),
               "wsgi.input": BytesIO(data)}
        return app.handle({**env, **options})

    def test_java_to_github(self):
        def relay(env, start):
            path = env["PATH_INFO"]
            if path == "/redirect":
                start("307 Temporary Redirect", [("Location", "/v1/reports")])
                return [b""]
            if path == "/bogus":
                start("200 OK", [])
                return [b"74 https://example.org"]
            if path == "/limited":
                start("429 Too Many Requests", [])
                return [b""]
            return app.application(env, start)

        (self.directory / "mcfriend-report.properties").write_text(
            "target=fabric-1.21.1\nurl=https://reports.example.org/v1/reports\n", encoding="ascii")
        subprocess.run(["javac", "--release", "8", "-encoding", "UTF-8", "-d", self.directory,
                        CLIENT / "BugReport.java", CLIENT / "ReportClient.java", HERE / "ReportAcceptance.java"],
                       check=True)
        with make_server("127.0.0.1", 0, relay) as server:
            thread = Thread(target=server.serve_forever)
            thread.start()
            try:
                subprocess.run(["java", "-cp", self.directory, "net.donila.friend.client.ReportAcceptance",
                                f"http://127.0.0.1:{server.server_port}"], check=True, timeout=30)
            finally:
                server.shutdown()
                thread.join()
        self.connection.assert_called_once_with("api.github.com", timeout=8)
        method, path, body, headers = self.github.request.call_args.args
        self.assertEqual((method, path), ("POST", "/repos/Sollarix-Software/mcfriend-advanced/issues"))
        self.assertEqual(headers["Authorization"], "Bearer test-only")
        payload = json.loads(body)
        self.assertEqual(payload["labels"], ["bug", "needs-triage"])
        self.assertNotIn("test-only", str(payload))
        for value in ("1.21.1 Fabric", "1.1.0-rc.2-dev+test", "Сервер", "Боря & + = 100% 🐈",
                      "Поставит блок", "Попросить строить"):
            self.assertIn(value, payload["body"])

    def test_invalid_requests_never_published(self):
        for bad in [dict(public="no"), dict(target="fake"), dict(mod_version="@test"), dict(side="unknown"),
                    dict(steps=" "), dict(expected="😀" * 251), dict(what="a\n# other"), dict(log="private")]:
            self.assertEqual(self.request(urlencode({**REPORT, **bad}).encode())[0], 400)
        for data in [b"what=%FF", b"what=%GG", urlencode(REPORT).encode() + b"&public=yes"]:
            self.assertEqual(self.request(data)[0], 400)
        self.assertEqual(self.request(CONTENT_LENGTH="50000")[0], 413)
        self.assertEqual(self.request(REQUEST_METHOD="GET")[0], 405)
        self.assertEqual(self.request(HTTP_ORIGIN="https://example.com")[0], 403)
        self.assertEqual(self.request(HTTP_X_MCFRIEND_REPORT="")[0], 403)
        self.assertEqual(self.request(CONTENT_TYPE="text/plain")[0], 415)
        self.assertEqual(self.request(PATH_INFO="/")[0], 404)
        with patch.dict(os.environ, MCFRIEND_GITHUB_TOKEN=""):
            self.assertEqual(self.request()[0], 503)
        self.connection.assert_not_called()

    def test_untrusted_text_and_rate_limit(self):
        text = "@someone #89 ![x](https://example.org) <details>"
        report = {**REPORT, "what": text}
        self.assertEqual(self.request(urlencode(report).encode()), (201, "74"))
        payload = json.loads(self.github.request.call_args.args[2])
        self.assertNotIn("@", payload["title"])
        self.assertIn("\n\n    " + text, payload["body"])
        self.assertIn("1.20.1 NeoForge", payload["body"])
        for i in range(app.MAX_PER_MINUTE - 1):
            self.assertEqual(self.request(urlencode({**REPORT, "what": str(i)}).encode())[0], 201)
        self.assertEqual(self.request()[0], 429)
        self.assertEqual(self.request(urlencode(report).encode()), (200, "74"))
        self.assertEqual(self.github.request.call_count, app.MAX_PER_MINUTE)

    def test_no_false_success_or_immediate_duplicate(self):
        self.response.status = 403
        self.assertEqual(self.request(), (502, ""))
        self.assertEqual(self.request(), (429, ""))
        self.response.status = 201
        self.response.read.return_value = b'{"number": "not a number"}'
        self.assertEqual(self.request(urlencode({**REPORT, "side": "menu"}).encode()), (502, ""))
        self.github.request.side_effect = TimeoutError
        self.assertEqual(self.request(urlencode({**REPORT, "side": "server"}).encode()), (502, ""))

    def test_simultaneous_submission_and_expiry(self):
        started, finish = Event(), Event()

        def wait_for_second_request(*args):
            started.set()
            self.assertTrue(finish.wait(10))

        self.github.request.side_effect = wait_for_second_request
        with ThreadPoolExecutor(max_workers=1) as pool:
            first = pool.submit(self.request)
            try:
                self.assertTrue(started.wait(10))
                self.assertEqual(self.request(), (429, ""))
            finally:
                finish.set()
            self.assertEqual(first.result(), (201, "74"))
        self.assertEqual(self.request(), (200, "74"))
        self.github.request.assert_called_once()
        with patch.object(app.time, "time", return_value=app.time.time() + 86401):
            self.assertEqual(self.request(), (201, "74"))
        self.assertEqual(self.github.request.call_count, 2)


if __name__ == "__main__":
    unittest.main()
