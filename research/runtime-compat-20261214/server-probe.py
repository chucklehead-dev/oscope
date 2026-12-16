"""From oscope root, pass a new evidence directory. Set JOLT_BIN to stock 0.8.34.
Run under jolt-with-chez-10.4.1. The isolated apps exercise Ring, not oscope."""
import http.client
import os
from pathlib import Path
import re
import subprocess
import sys
import time

servers = [
    ("jlt-commons/plumeria", "4ecd647288a6535ff2b43bfe9656a57ea06865db",
     "plumeria.core", ":max-body"),
    ("jolt-lang/ring-chez-adapter", "1e8c5bc27af897110a9ccb20aa00dc4370e1b425",
     "ring-chez.adapter", ":max-request-bytes"),
]
source = """(require '[SERVER :as http])
(def listener
  (http/run-server
    (fn [r] {:status 200 :body (str (:uri r) (count (slurp (:body r))))})
    {:host "127.0.0.1" :port 0 LIMIT 1048576}))
(try
  (spit "port" (str (:port listener)))
  (read-line)
  (finally (http/stop-server listener)))
(println :stopped)
(shutdown-agents)
"""


def probe(root, repo, sha, ns, limit):
    name = repo.split("/")[1]
    app = root / name
    app.mkdir()
    deps, n = re.subn(r'io.github.casselc/jolt-http\s+\{[^}]+\}',
                      f'io.github.{repo} {{:git/url "https://github.com/{repo}.git" :git/sha "{sha}"}}',
                      Path("deps.edn").read_text())
    if n != 1:
        raise ValueError("Expected one direct jolt-http dependency")
    (app / "deps.edn").write_text(deps)
    (app / "probe.clj").write_text(source.replace("SERVER", ns).replace("LIMIT", limit))
    cmd = [os.environ["JOLT_BIN"], "-Srepro"]
    env = dict(os.environ, JOLT_CACHE_DIR=str(app / "cache"))
    paths = subprocess.check_output(cmd + ["-Spath"], cwd=app, env=env, text=True)
    (app / "paths").write_text(paths.replace(os.pathsep, "\n"))
    if sha not in paths or re.search(r'jolt-(net|tcp|http)\.git/', paths):
        raise RuntimeError(f"Unexpected dependency graph for {repo}")
    port = app / "port"
    log = app / "listener.log"
    with log.open("w") as output:
        child = subprocess.Popen(cmd + ["probe.clj"], cwd=app, env=env,
                                 stdin=subprocess.PIPE, stdout=output, stderr=subprocess.STDOUT)
        try:
            for _ in range(600):
                if child.poll() is not None:
                    raise RuntimeError(f"Listener exited, see {log}")
                if port.exists() and port.read_text():
                    break
                time.sleep(.1)
            else:
                raise TimeoutError(repo)
            for size in (5, 1048576, 1048577):
                for chunked in (False, True):
                    conn = http.client.HTTPConnection("127.0.0.1", int(port.read_text()), timeout=10)
                    try:
                        data = b"x" * size
                        body = [data[:-1], data[-1:]] if chunked else data
                        conn.request("POST", "/echo", body, encode_chunked=chunked)
                        response = conn.getresponse()
                        reply = response.read(128)
                        print(name, size, "chunked" if chunked else "fixed", response.status, flush=True)
                        if response.status == 200 and reply != f"/echo{size}".encode():
                            raise ValueError("Body length mismatch")
                        if size == 5 and response.status != 200:
                            raise ValueError("Small POST failed")
                    except (ConnectionError, TimeoutError) as err:
                        if size == 5:
                            raise
                        print(name, size, "chunked" if chunked else "fixed", type(err).__name__, flush=True)
                    finally:
                        conn.close()
        finally:
            try:
                child.communicate(b"\n", timeout=15)
            except subprocess.TimeoutExpired:
                child.kill()
                child.wait()
                raise
    if child.returncode or ":stopped" not in log.read_text():
        raise RuntimeError(f"Shutdown failed, see {log}")


if __name__ == "__main__":
    root = Path(sys.argv[1]).resolve()
    root.mkdir()
    for server in servers:
        probe(root, *server)
