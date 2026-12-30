import argparse
import contextlib
import json
import os
from pathlib import Path
import signal
import socket
import subprocess
import time


def wait_for(processes, expected, timeout=300):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        for process, filename in processes:
            text = filename.read_text(encoding="utf-8", errors="replace")
            if "CI_COMPANIONS_CLIENT_FAILED" in text or process.poll() is not None:
                raise RuntimeError(f"{filename.name} exited before the acceptance finished")
        if all(marker in filename.read_text(encoding="utf-8", errors="replace")
               for filename, marker in expected):
            return
        time.sleep(2)
    raise RuntimeError(f"Timed out waiting for {[(p.name, marker) for p, marker in expected]}")


@contextlib.contextmanager
def process(project, log, mode, evidence, port, user=None, address=None):
    evidence.mkdir(parents=True, exist_ok=True)
    env = dict(os.environ, MCFRIEND_COMPANION_TEST=mode, MCFRIEND_COMPANION_OUTPUT=str(evidence),
               MCFRIEND_COMPANION_PORT=str(port), LIBGL_ALWAYS_SOFTWARE="1")
    if not user and project.name == "fabric-1.21.1":
        env["MCFRIEND_COMPANION_FABRIC_SERVER"] = "1"
    gradle = [
        "./gradlew", "--console=plain", "--no-daemon", "--max-workers=2",
        "-PcompanionAcceptance", "-Dorg.gradle.jvmargs=-Xmx768m", "-x", "compileJava", "-x", "processResources",
    ]
    if user:
        instance = user.lower()
        # Each client extracts its own LWJGL binaries. Loading a shared .so while
        # the other process overwrites it can crash the native loader with SIGBUS.
        natives = project / "run" / f"natives-{instance}"
        natives.mkdir(parents=True, exist_ok=True)
        env["JAVA_TOOL_OPTIONS"] = env.get("JAVA_TOOL_OPTIONS", "") + f" -Dorg.lwjgl.system.SharedLibraryExtractPath={natives}"
        command = ["xvfb-run", "-a", "-s", "-screen 0 1024x640x24", *gradle, "runClient",
                   f"-PcompanionUsername={user}", f"-PcompanionInstance={instance}"]
        if address:
            command.append(f"-PcompanionAddress={address}")
        run = project / "run" / f"companions-{instance}"
        run.mkdir(parents=True, exist_ok=True)
        locale = "en_us" if user == "Alpha" else "ru_ru"
        (run / "options.txt").write_text(
            "onboardAccessibility:false\nrenderDistance:4\nsimulationDistance:5\nmaxFps:30\n"
            f"pauseOnLostFocus:false\ntutorialStep:none\nlang:{locale}\n", encoding="ascii")
    else:
        # Reverse the config on restart. A saved mode must always win, even for
        # legacy worlds without a mcfriend_companions.dat record.
        config = project / "run/companions-server/config/mcfriend.json"
        config.parent.mkdir(parents=True, exist_ok=True)
        config.write_text(json.dumps({"personalCompanions": mode in ("dedicated", "upgrade")}), encoding="utf-8")
        command = [*gradle, "runServer"]
    with log.open("w", encoding="utf-8") as output:
        child = subprocess.Popen(command, cwd=project, env=env, stdout=output, stderr=subprocess.STDOUT,
                                 stdin=subprocess.DEVNULL, start_new_session=True)
        try:
            yield child, log
        finally:
            if child.poll() is None:
                os.killpg(child.pid, signal.SIGTERM)
                try:
                    child.wait(timeout=12)
                except subprocess.TimeoutExpired:
                    os.killpg(child.pid, signal.SIGKILL)
                    child.wait()


def available_port():
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        return sock.getsockname()[1]


def dedicated(project, output, mode):
    output.mkdir(parents=True)
    port = available_port()
    run = project / "run" / "companions-server"
    run.mkdir(parents=True, exist_ok=True)
    (run / "eula.txt").write_text("eula=true\n", encoding="ascii")
    (run / "server.properties").write_text(
        f"server-port={port}\nserver-ip=127.0.0.1\nonline-mode=false\n"
        "level-type=flat\nview-distance=4\nsimulation-distance=5\nspawn-monsters=false\n", encoding="ascii")
    with process(project, output / "server.log", mode, output / "server", port) as server:
        wait_for([server], [(server[1], f"CI_COMPANIONS_SERVER_READY {mode}")])
        addr = f"127.0.0.1:{port}"
        client_mode = "restart-client" if mode == "restart" else "client"
        with process(project, output / "alpha.log", client_mode, output / "alpha", port, "Alpha", addr) as alpha:
            wait_for([server, alpha], [(alpha[1], "CI_COMPANIONS_CLIENT_JOINED Alpha")])
            with process(project, output / "beta.log", client_mode, output / "beta", port, "Beta", addr) as beta:
                wait_for([server, alpha, beta], [(server[1], f"CI_COMPANIONS_SERVER_OK {mode}"),
                    (alpha[1], "CI_COMPANIONS_CLIENT_OK Maple"), (beta[1], "CI_COMPANIONS_CLIENT_OK Spruce")])
                (output / "stop").touch()
                if server[0].wait(timeout=45) != 0:
                    raise RuntimeError("Dedicated server did not save and stop cleanly")


def household(project, output):
    """Opt-in shared-world probe with three real clients. Keep the two-player matrix unchanged."""
    output.mkdir(parents=True)
    port = available_port()
    run = project / "run" / "companions-server"
    run.mkdir(parents=True, exist_ok=True)
    (run / "eula.txt").write_text("eula=true\n", encoding="ascii")
    (run / "server.properties").write_text(
        f"server-port={port}\nserver-ip=127.0.0.1\nonline-mode=false\nlevel-name=household-fixture-{port}\n"
        "level-type=flat\nview-distance=4\nsimulation-distance=5\nspawn-monsters=false\n", encoding="ascii")
    with contextlib.ExitStack() as stack:
        server = stack.enter_context(process(project, output / "server.log", "household", output / "server", port))
        running = [server]
        wait_for(running, [(server[1], "CI_HOUSEHOLD_READY")])
        expected = []
        for user in ("Alpha", "Beta", "Gamma"):
            name = user.lower()
            client = stack.enter_context(process(project, output / f"{name}.log", "household-client",
                                                 output / name, port, user, f"127.0.0.1:{port}"))
            running.append(client)
            wait_for(running, [(client[1], f"CI_HOUSEHOLD_JOINED {user}")])
            expected.append((client[1], f"CI_HOUSEHOLD_CLIENT_OK {user}"))
        wait_for(running, [(server[1], "CI_COMPANIONS_SERVER_OK household")])
        (output / "roles-ready").touch()
        wait_for(running, expected)
        (output / "stop").touch()
        if server[0].wait(timeout=45) != 0:
            raise RuntimeError("Household server did not save and stop cleanly")


def lan(project, output):
    output.mkdir(parents=True)
    port = available_port()
    with process(project, output / "host.log", "host", output / "alpha", port, "Alpha") as host:
        wait_for([host], [(host[1], "CI_COMPANIONS_LAN_READY")])
        with process(project, output / "guest.log", "client", output / "beta", port, "Beta", f"127.0.0.1:{port}") as guest:
            wait_for([host, guest], [(host[1], "CI_COMPANIONS_SERVER_OK host"),
                (host[1], "CI_COMPANIONS_CLIENT_OK Maple"), (guest[1], "CI_COMPANIONS_CLIENT_OK Spruce")])


def main():
    parser = argparse.ArgumentParser(description="Run Minecraft companion server and multiplayer acceptance scenarios")
    parser.add_argument("project", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("mode", choices=["dedicated", "lan", "shared", "shared-ui", "household"])
    args = parser.parse_args()
    project, output = args.project.resolve(), args.output.resolve()
    try:
        if args.mode == "shared-ui":
            out = output / "shared-ui"
            out.mkdir(parents=True)
            with process(project, out / "host.log", "shared-ui", out / "alpha", available_port(), "Alpha") as host:
                wait_for([host], [(host[1], "CI_COMPANIONS_SHARED_UI_OK")])
        elif args.mode == "shared":
            run = project / "run" / "companions-server"
            run.mkdir(parents=True, exist_ok=True)
            port = available_port()
            (run / "eula.txt").write_text("eula=true\n", encoding="ascii")
            (run / "server.properties").write_text(
                f"server-port={port}\nserver-ip=127.0.0.1\nonline-mode=false\nlevel-name=shared-fixture-{port}\n"
                "level-type=flat\nview-distance=4\nsimulation-distance=5\nspawn-monsters=false\n", encoding="ascii")
            for mode in ("shared", "shared-restart", "upgrade"):
                out = output / mode
                out.mkdir(parents=True)
                with process(project, out / "server.log", mode, out / "server", port) as server:
                    wait_for([server], [(server[1], f"CI_COMPANIONS_SERVER_OK {mode}"),
                                        (server[1], f"CI_SHARED_ROLES_OK {mode}")])
                    (out / "stop").touch()
                    if server[0].wait(timeout=45) != 0:
                        raise RuntimeError("Shared server failed to stop")
                if mode == "shared-restart":
                    # Simulate the old save format without a mode marker.
                    (run / f"shared-fixture-{port}/data/mcfriend_companions.dat").unlink()
        elif args.mode == "household":
            household(project, output / "household")
        elif args.mode == "dedicated":
            dedicated(project, output / "dedicated", "dedicated")
            dedicated(project, output / "restart", "restart")
        else:
            lan(project, output / "lan")
    finally:
        for report in sorted(project.glob("run/companions-*/crash-reports/*.txt")):
            print(report.read_text(encoding="utf-8", errors="replace")[:3200])
        for log in sorted(output.glob("*/*.log")):
            print(f"\n{log.relative_to(output)}")
            print("\n".join(log.read_text(encoding="utf-8", errors="replace").splitlines()[-160:]))


if __name__ == "__main__":
    main()
