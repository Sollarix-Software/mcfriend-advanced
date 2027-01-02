"""Exercise BL v1 on real pipes. Only the successful, decoded session goes to stdout."""
import json
import os
import select
import struct
import subprocess
import sys

HEADER = struct.Struct(">2sBBIIIII")
LIMIT = 1 << 20
RUN = 7
KINDS = {
    1: "init", 2: "source", 3: "seal", 4: "step", 6: "stop",
    0x81: "ready", 0x82: "stored", 0x83: "registered", 0x84: "plan", 0x86: "closed",
}
COMMANDS = (1, 2, 3, 4, 6)
INIT = {"api": "borya.v1", "lua": "5.4", "mode": "play", "vmLimit": LIMIT}
SOURCE = {
    "file": "scripts/main.lua",
    "text": 'map.flag("lit", false)\nmap.on("turn_on", event.use("panel"), function(e)\n'
            '    state.set("lit", true)\nend)\n',
}
SEAL = {"files": 1, "objects": {"panel": {"kind": "object", "type": "button"}}}
STEP = {
    "handler": "turn_on",
    "event": {"kind": "use", "target": "panel", "data": {"role": "player"}},
    "state": {"lit": False},
    "world": {"panel": {"powered": True}},
    "instructionsLeft": 100000, "microsLeft": 5000, "vmLimit": LIMIT,
}
BODIES = (INIT, SOURCE, SEAL, STEP, {})


def encode(value):
    return json.dumps(value, separators=(",", ":"), ensure_ascii=False).encode("utf-8")


def frame(index, *, body=None, code=None, size=None, run=RUN, request=None, tick=None, step=None):
    if body is None:
        body = encode(BODIES[index - 1])
    return HEADER.pack(
        b"BL", 1, COMMANDS[index - 1] if code is None else code,
        len(body) if size is None else size, run,
        (10 if index == 4 else 0) if tick is None else tick,
        (1 if index == 4 else 0) if step is None else step,
        index if request is None else request,
    ) + body


def read_exact(pipe, size):
    data = bytearray()
    while len(data) < size:
        if not select.select([pipe], [], [], 3)[0]:
            raise TimeoutError("no BL reply")
        part = os.read(pipe.fileno(), size - len(data))
        if not part:
            raise EOFError("short BL reply")
        data.extend(part)
    return bytes(data)


def decode(header, body):
    magic, version, code, size, run, tick, step, request = HEADER.unpack(header)
    assert (magic, version, size) == (b"BL", 1, len(body))
    return {"run": run, "tick": tick, "step": step, "request": request,
            "type": KINDS[code], "body": json.loads(body.decode("utf-8"))}


def check_reply(request, body):
    if request in (1, 2, 5):
        assert body == {}
        return
    if request == 3:
        assert body["declarations"] == ["lit", "turn_on"]
        usage = {k: v for k, v in body.items() if k != "declarations"}
    else:
        assert set(body) == {"calls", "result", "usage"}
        assert body["calls"] == [{"name": "state.set", "args": ["lit", True]}]
        assert body["calls"][0]["args"][1] is True and body["result"] is None
        usage = body["usage"]
    limits = {"instructions": 100000 if request == 3 else 20000,
              "vmBytes": LIMIT, "activeMicros": 5000}
    assert usage.keys() == limits.keys()
    for key, maximum in limits.items():
        assert type(usage[key]) is int and 0 <= usage[key] <= maximum


def session(binary, count, invalid=None, *, source=SOURCE):
    transcript = []
    with subprocess.Popen([binary], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                          stderr=subprocess.PIPE, bufsize=0) as worker:
        try:
            for index in range(1, count + 1):
                packet = frame(index, body=encode(source) if index == 2 else None)
                if invalid is None and index == 1:
                    # Split inside the header and again inside the JSON.
                    for part in (packet[:5], packet[5:31]):
                        worker.stdin.write(part)
                        assert not select.select([worker.stdout], [], [], 0.05)[0]
                    worker.stdin.write(packet[31:])
                else:
                    worker.stdin.write(packet)
                header = read_exact(worker.stdout, HEADER.size)
                magic, version, code, size, *numbers = HEADER.unpack(header)
                assert (magic, version, code) == (b"BL", 1, 0x80 | COMMANDS[index - 1])
                assert 2 <= size <= LIMIT
                assert numbers == list(HEADER.unpack_from(packet)[4:])
                reply = decode(header, read_exact(worker.stdout, size))
                check_reply(index, reply["body"])
                transcript.extend((decode(packet[:HEADER.size], packet[HEADER.size:]), reply))

            if invalid and len(invalid) >= HEADER.size and HEADER.unpack_from(invalid)[3] > LIMIT:
                # Reject oversized input from the header alone, without waiting for EOF.
                worker.stdin.write(invalid[:HEADER.size])
                worker.wait(timeout=3)
                tail, errors = worker.communicate(timeout=3)
            else:
                tail, errors = worker.communicate(input=invalid, timeout=3)
            assert worker.returncode == (0 if invalid is None else 1), worker.returncode
            assert not tail and not errors, (tail, errors)
        finally:
            if worker.poll() is None:
                worker.kill()
    return transcript


def rejected():
    init = frame(1)
    yield "empty stream", 0, b""
    yield "short header", 0, init[:23]
    yield "short body", 0, init[:-1]
    yield "magic", 0, b"LB" + init[2:]
    yield "version", 0, b"BL\x02" + init[3:]
    yield "reply direction", 0, frame(1, code=0x81)
    yield "unknown command", 0, frame(1, code=7)
    for size in (0, 1, LIMIT + 1, 0xffffffff):
        yield f"size {size}", 0, frame(1, size=size)
    yield "zero run", 0, frame(1, run=0)
    yield "first request", 0, frame(1, request=2)
    yield "tick outside step", 0, frame(1, tick=10)
    yield "step outside call", 0, frame(1, step=1)
    payload = encode(INIT)
    for name, body in (
        ("array", b"[]"),
        ("second object", payload + b"{}"),
        ("trailing newline", payload + b"\n"),
        ("BOM", b"\xef\xbb\xbf" + payload),
        ("raw NUL", payload + b"\x00{}"),
        ("broken UTF-8", payload.replace(b"play", b"play\xe2\x82")),
        ("unpaired surrogate", payload.replace(b"play", b"play\\ud800")),
        ("duplicate", b'{"api":"borya.v1",' + payload[1:]),
        ("escaped duplicate", b'{"\\u0061pi":"borya.v1",' + payload[1:]),
        ("excess depth", b'{"api":' + b"[" * 16 + b"]" * 16 + b"}"),
        ("nonfinite", payload.replace(b"1048576", b"NaN")),
        ("unknown member", encode({**INIT, "extra": False})),
    ):
        yield name, 0, frame(1, body=body)
    yield "repeated init", 1, frame(2, code=1, body=payload)
    yield "changed run", 1, frame(2, run=RUN + 1)
    yield "corrupt source encoding", 1, frame(2, body=encode(SOURCE).replace(b"map.flag", b"\xc0\xaf"))
    yield "invalid source path", 1, frame(2, body=encode({**SOURCE, "file": "../main.lua"}))
    yield "source over 64 KiB", 1, frame(2, body=encode({**SOURCE, "text": "a" * 65537}))
    yield "repeated request", 1, frame(2, request=1)
    yield "request gap", 1, frame(2, request=3)
    yield "seal before source", 1, frame(3, request=2)
    yield "duplicate nested key", 2, frame(3, body=encode(SEAL).replace(
        b'"kind":', b'"kind":"object","kind":'))
    yield "tick mismatch", 3, frame(4, tick=11)
    yield "step mismatch", 3, frame(4, step=0)
    yield "debug in play", 3, frame(4, body=encode(
        {**STEP, "debug": {"command": "continue", "stops": []}}))
    yield "resume without pause", 4, frame(5, code=5, tick=10, step=1,
                                           body=encode({"command": "continue", "stops": []}))
    yield "nonzero stop", 4, frame(5, tick=10, step=1)


def main(binary):
    frames = session(binary, len(COMMANDS))
    # Count bytes after JSON decoding, including the two-byte UTF-8 characters in the comment.
    text = (SOURCE["text"] + "--" + "я" * 10)
    text += " " * (65536 - len(text.encode("utf-8")))
    session(binary, len(COMMANDS), source={**SOURCE, "text": text})
    session(binary, 1, frame(2, body=encode({**SOURCE, "text": text + " "})))
    for name, count, invalid in rejected():
        try:
            session(binary, count, invalid)
        except Exception as error:
            raise AssertionError(f"BL rejection failed: {name}") from error
    print(json.dumps({"frames": frames}, separators=(",", ":"), allow_nan=False))
    print("BL v1 play session and invalid frames passed", file=sys.stderr)


if __name__ == "__main__":
    main(sys.argv[1])
