"""Runs the benchmark scenarios and stores REAL measurements.

Run with the CPython tools venv (it has psutil):
  cpython\\.venv\\Scripts\\python scripts\\orchestrate.py env|scripts|http|compat|finalize

Raw results go to results/raw/*.json; `finalize` turns them into the CSV/JSON files.
Nothing here invents numbers: a step that cannot run is recorded as blocked with the reason.
"""
import csv
import json
import os
import platform
import socket
import statistics
import subprocess
import sys
import threading
import time
import urllib.request
from pathlib import Path

import psutil

sys.path.insert(0, str(Path(__file__).parent))
import load_test  # noqa: E402

BENCH = Path(__file__).resolve().parents[1]
ROOT = BENCH.parent
DATASETS = ROOT / "06-datasets"
RESULTS = BENCH / "results"
RAW = RESULTS / "raw"
CPY = BENCH / "cpython" / ".venv" / "Scripts" / "python.exe"
GRAAL_HOME = next((BENCH / "graalpy-standalone" / "dist" / "home").glob("graalpy*"), None)
GRAAL = GRAAL_HOME / "bin" / "graalpy.exe" if GRAAL_HOME else None
GRAAL_SITE = BENCH / "graalpy-standalone" / "site-packages"
FASTAPI_PY = BENCH / "fastapi" / ".venv" / "Scripts" / "python.exe"
DATABRIDGE_JAR = ROOT / "04-databridge-api" / "solution" / "target" / "databridge-api-1.0.0.jar"
PYTHON_ENV = ROOT / "04-databridge-api" / "solution" / "python-env"
D_JAR = Path(os.environ.get("BENCH_D_JAR", DATABRIDGE_JAR))
D_ARGS = os.environ.get("BENCH_D_ARGS", "").split()  # e.g. --databridge.runtime.isolate=true
GATEWAY_JAR = BENCH / "spring-fastapi" / "target" / "spring-fastapi-gateway-1.0.0.jar"
SCRATCH = BENCH / ".run"
JAVA = os.environ.get("BENCH_JAVA", "java")  # set BENCH_JAVA (and BENCH_TAG=jdk25) to repeat C and D on another JDK
TAG = os.environ.get("BENCH_TAG", "")
SUFFIX = f" [{TAG.upper().replace('JDK', 'JDK ')}]" if TAG else ""
JVM = [JAVA, "--enable-native-access=ALL-UNNAMED", "-Dpolyglot.engine.WarnInterpreterOnly=false"]

REQUESTS_PER = {"sales-1k": 20, "sales-10k": 20, "sales-100k": 3}
SCRIPT_RUNS = 10


def save(name, data):
    RAW.mkdir(parents=True, exist_ok=True)
    (RAW / f"{name}.json").write_text(json.dumps(data, indent=2), encoding="utf-8")


def load(name):
    p = RAW / f"{name}.json"
    return json.loads(p.read_text(encoding="utf-8")) if p.exists() else None


def sh(cmd, **kw):
    return subprocess.run(cmd, capture_output=True, text=True, **kw)


def kill_tree(proc):
    try:
        parent = psutil.Process(proc.pid)
        for c in parent.children(recursive=True):
            c.kill()
        parent.kill()
    except psutil.NoSuchProcess:
        pass


def port_free(port):
    with socket.socket() as s:
        return s.connect_ex(("127.0.0.1", port)) != 0


def mem_mb(pid):
    """(rss, peak working set) in MB for a process and its children."""
    try:
        procs = [psutil.Process(pid)] + psutil.Process(pid).children(recursive=True)
        rss = sum(p.memory_info().rss for p in procs)
        peak = sum(p.memory_info().peak_wset for p in procs)
        return round(rss / 1048576, 1), round(peak / 1048576, 1)
    except psutil.NoSuchProcess:
        return None, None


# ---------------------------------------------------------------------------- env
def cmd_env():
    java = sh([JAVA, "-version"]).stderr.splitlines()[0]
    ds = {p.name: {"bytes": p.stat().st_size} for p in sorted(DATASETS.glob("sales-*.csv")) if "oversized" not in p.name}
    prev = load("environment") or {}
    extra = {"java_alt": {**prev.get("java_alt", {}), TAG: java}} if TAG else {"java_alt": prev.get("java_alt", {})}
    save("environment", {**extra,
        "date": time.strftime("%Y-%m-%d %H:%M:%S"),
        "os": platform.platform(), "machine": platform.machine(),
        "cpu": sh(["powershell", "-NoProfile", "-Command", "(Get-CimInstance Win32_Processor).Name"]).stdout.strip(),
        "cpu_logical_cores": psutil.cpu_count(), "ram_gb": round(psutil.virtual_memory().total / 1024 ** 3, 1),
        "java": java, "java_flags": JVM[1:], "jvm_heap_flags": "default (no -Xmx/-Xms)",
        "cpython": sh([str(CPY), "--version"]).stdout.strip(),
        "graalpy_standalone": sh([str(GRAAL), "--version"]).stdout.strip() if GRAAL else "not installed",
        "graalpy_embedded": "org.graalvm.polyglot 25.3.4.1 on the JDK above (interpreter only: 25.3 needs JDK 25 for the optimizing runtime)",
        "pandas": "3.0.3 in every scenario", "numpy": "2.4.4 in every scenario",
        "spring_boot": "3.5.16", "datasets": ds, "script_runs": SCRIPT_RUNS, "http_requests_per_dataset": REQUESTS_PER,
        "notes": ["Single machine, other applications may be running", "One run per scenario: no confidence intervals"],
    })


# ------------------------------------------------------------------------ scripts
def run_script_scenario(label, argv, env_extra=None):
    env = {**os.environ, **(env_extra or {})}
    startups = []
    for _ in range(3):  # interpreter start + import pandas, separate processes
        t = time.perf_counter()
        r = sh(argv + ["-c", "import pandas"], env=env)
        if r.returncode != 0:
            return {"label": label, "blocked": f"import pandas failed: {r.stderr.strip()[:200]}"}
        startups.append(round((time.perf_counter() - t) * 1000))
    files = [str(DATASETS / f"{n}.csv") for n in REQUESTS_PER]
    cmd = argv + [str(Path(__file__).parent / "script_benchmark.py"), str(SCRIPT_RUNS)] + files
    t0 = time.perf_counter()
    proc = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, env=env)
    peak = [0.0]
    stop = threading.Event()

    def sample():
        while not stop.is_set():
            r, p = mem_mb(proc.pid)
            if p:
                peak[0] = max(peak[0], p)
            time.sleep(0.1)
    threading.Thread(target=sample, daemon=True).start()
    out, err = proc.communicate()
    stop.set()
    wall = round((time.perf_counter() - t0) * 1000)
    if proc.returncode != 0:
        return {"label": label, "blocked": f"benchmark failed: {err.strip()[-300:]}"}
    rows = [json.loads(l) for l in out.splitlines() if l.startswith("{")]
    return {"label": label, "startup_import_pandas_ms": startups, "process_wall_ms": wall,
            "peak_wset_mb": peak[0], "events": rows}


def cmd_scripts():
    res = {"A": run_script_scenario("A: CPython + pandas", [str(CPY)])}
    if GRAAL:
        res["B"] = run_script_scenario("B: GraalPy Standalone + pandas", [str(GRAAL)], {"PYTHONPATH": str(GRAAL_SITE)})
    else:
        res["B"] = {"label": "B", "blocked": "GraalPy Standalone not installed"}
    save("scripts", res)
    print(json.dumps({k: (v.get("blocked") or "ok") for k, v in res.items()}))


# --------------------------------------------------------------------------- http
def wait_health(url, proc, timeout=900):
    t0 = time.perf_counter()
    while time.perf_counter() - t0 < timeout:
        if proc.poll() is not None:
            return None
        try:
            with urllib.request.urlopen(url, timeout=2) as r:
                if r.status == 200 and b"UP" in r.read():
                    return round((time.perf_counter() - t0) * 1000)
        except Exception:
            pass
        time.sleep(0.2)
    return None


def start(cmd, logname, cwd=None):
    SCRATCH.mkdir(exist_ok=True)
    log = open(SCRATCH / logname, "wb")
    return subprocess.Popen(cmd, stdout=log, stderr=subprocess.STDOUT, cwd=cwd or SCRATCH)


def http_phase(label, port, path, procs):
    """procs: dict name -> Popen. Returns measurements for the HTTP scenario."""
    out = {"label": label, "latency": [], "concurrency": [], "memory": []}
    for name, p in procs.items():
        out["memory"].append({"process": name, "state": "idle after ready", "rss_mb": mem_mb(p.pid)[0], "peak_wset_mb": mem_mb(p.pid)[1]})
    for ds, n in REQUESTS_PER.items():
        first = load_test.run("127.0.0.1", port, path, DATASETS / f"{ds}.csv", 1, 1)
        rep = load_test.run("127.0.0.1", port, path, DATASETS / f"{ds}.csv", 1, n)
        body = rep.pop("last_body") or first.pop("last_body")
        first.pop("last_body", None)
        out["latency"].append({"dataset": ds, "first": first, "repeat": rep,
                               "result": {k: body[k] for k in ("summary", "quality", "analytics")} if body else None})
    for c in (1, 4, 8):
        r = load_test.run("127.0.0.1", port, path, DATASETS / "sales-1k.csv", c, 40)
        r.pop("last_body", None)
        out["concurrency"].append(r)
    for name, p in procs.items():
        out["memory"].append({"process": name, "state": "after load", "rss_mb": mem_mb(p.pid)[0], "peak_wset_mb": mem_mb(p.pid)[1]})
    return out


def cmd_http(which):
    res = load("http") or {}
    if "D" in which:
        res["D" + TAG] = run_d()
    if "C" in which:
        res["C" + TAG] = run_c()
    save("http", res)
    print(json.dumps({k: (v.get("blocked") or "ok") for k, v in res.items()}))


def run_d():
    if not port_free(8091):
        return {"label": "D", "blocked": "port 8091 busy"}
    if not D_JAR.exists():
        return {"label": "D", "blocked": "DataBridge jar not built"}
    t0 = time.perf_counter()
    proc = start(JVM + ["-jar", str(D_JAR), f"--databridge.python-env={PYTHON_ENV}"] + D_ARGS, "databridge.log")
    try:
        ready = wait_health("http://127.0.0.1:8091/actuator/health", proc)
        if ready is None:
            return {"label": "D: Spring Boot + GraalPy (embedded)" + SUFFIX, "blocked": "did not become healthy"}
        res = http_phase("D: Spring Boot + GraalPy (embedded)" + SUFFIX, 8091, "/api/v1/csv-analyses", {"databridge (java)": proc})
        res["startup_ms"] = {"databridge process start to health UP": ready}
        return res
    finally:
        kill_tree(proc)


def run_c():
    if not (port_free(8101) and port_free(8102)):
        return {"label": "C", "blocked": "port 8101/8102 busy"}
    if not (FASTAPI_PY.exists() and GATEWAY_JAR.exists()):
        return {"label": "C", "blocked": "FastAPI venv or gateway jar missing"}
    fa = start([str(FASTAPI_PY), "-m", "uvicorn", "main:app", "--host", "127.0.0.1", "--port", "8101", "--log-level", "warning"],
               "fastapi.log", cwd=BENCH / "fastapi")
    gw = None
    try:
        fa_ready = wait_health("http://127.0.0.1:8101/health", fa)
        if fa_ready is None:
            return {"label": "C", "blocked": "FastAPI did not start"}
        gw = start([JAVA, "-jar", str(GATEWAY_JAR)], "gateway.log")
        gw_ready = wait_health("http://127.0.0.1:8102/actuator/health", gw)
        if gw_ready is None:
            return {"label": "C", "blocked": "gateway did not start"}
        res = http_phase("C: Spring Boot + FastAPI (HTTP between services)" + SUFFIX, 8102, "/api/v1/csv-analyses",
                         {"fastapi (python)": fa, "gateway (java)": gw})
        res["startup_ms"] = {"fastapi process start to /health": fa_ready, "gateway process start to health UP": gw_ready}
        return res
    finally:
        if gw:
            kill_tree(gw)
        kill_tree(fa)


# ------------------------------------------------------------------------- compat
LIBS = [("numpy", "numpy==2.4.4"), ("pandas", "pandas==3.0.3"), ("requests", "requests"), ("pydantic", "pydantic")]


def cmd_compat():
    site = BENCH / ".compat-site"
    rows = []
    runtimes = {"cpython": ([str(CPY)], {}), }
    if GRAAL:
        runtimes["graalpy-standalone"] = ([str(GRAAL)], {"PIP_EXTRA_INDEX_URL": "https://www.graalvm.org/python/wheels/"})
    for rt, (argv, envx) in runtimes.items():
        env = {**os.environ, **envx}
        installs, paths = {}, []
        for lib, spec in LIBS:
            target = site / rt / lib
            r = sh(argv + ["-m", "pip", "install", "--target", str(target), "--no-warn-script-location", "--only-binary=:all:", spec], env=env)
            installs[lib] = {"ok": r.returncode == 0, "spec": spec,
                             "error": next((l.strip() for l in reversed(r.stderr.splitlines()) if "ERROR" in l), "")[:250] if r.returncode else ""}
            if r.returncode == 0:
                paths.append(str(target))
        env["PYTHONPATH"] = os.pathsep.join(paths)
        r = sh(argv + [str(Path(__file__).parent / "compat_check.py")], env=env)
        checks = {j["library"]: j for j in (json.loads(l) for l in r.stdout.splitlines() if l.startswith("{"))}
        for lib, _ in LIBS:
            c = checks.get(lib, {})
            rows.append({"library": lib, "version": c.get("version", ""), "runtime": rt,
                         "platform": "windows-amd64", "install": "ok" if installs[lib]["ok"] else "failed",
                         "import": "ok" if c.get("import_ok") else "failed",
                         "operation": "ok" if c.get("operation_ok") else "failed",
                         "result": c.get("result", ""), "error": installs[lib]["error"] or c.get("error", "")})
    save("compat", rows)
    print(json.dumps([(r["library"], r["runtime"], r["install"], r["import"], r["operation"]) for r in rows]))


# ----------------------------------------------------------------------- finalize
def write_csv(name, header, rows):
    with open(RESULTS / name, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=header)
        w.writeheader()
        w.writerows(rows)


def stats(ms):
    s = sorted(ms)
    return {"p50_ms": round(statistics.median(s), 1), "p95_ms": round(s[min(len(s) - 1, int(round(0.95 * (len(s) - 1))))], 1),
            "min_ms": round(s[0], 1), "max_ms": round(s[-1], 1)}


def scen_id(label):
    import re
    m = re.search(r"\[(.*)\]", label)
    return label.split(":")[0] + ("@" + m.group(1).replace(" ", "") if m else "")


def cmd_finalize():
    env = load("environment")
    (RESULTS / "environment.json").write_text(json.dumps(env, indent=2), encoding="utf-8")
    scripts, http, compat = load("scripts") or {}, load("http") or {}, load("compat") or []
    startup, latency, memory, conc, results = [], [], [], [], {}
    blocked = {}

    for key, r in scripts.items():
        if "blocked" in r:
            blocked[key] = r["blocked"]
            continue
        sc = r["label"]
        startup.append({"scenario": sc, "metric": "interpreter start + import pandas (median of 3 processes)",
                        "value_ms": int(statistics.median(r["startup_import_pandas_ms"])), "notes": f"runs: {r['startup_import_pandas_ms']}"})
        by = {}
        for e in r["events"]:
            if e["event"] == "run":
                by.setdefault(e["dataset"], []).append(e)
        for ds, runs in by.items():
            latency.append({"scenario": sc, "kind": "in-process function call", "dataset": ds, "mode": "first call",
                            "requests": 1, "p50_ms": runs[0]["ms"], "p95_ms": runs[0]["ms"], "min_ms": runs[0]["ms"],
                            "max_ms": runs[0]["ms"], "errors": 0})
            st = stats([x["ms"] for x in runs[1:]])
            latency.append({"scenario": sc, "kind": "in-process function call", "dataset": ds, "mode": "later calls",
                            "requests": len(runs) - 1, **st, "errors": 0})
            results.setdefault(ds, {})[scen_id(sc)] = {"validRows": runs[0]["validRows"], "totalSales": runs[0]["totalSales"]}
        memory.append({"scenario": sc, "process": "interpreter", "state": "peak working set during whole run",
                       "rss_mb": "", "peak_wset_mb": r["peak_wset_mb"]})

    for key, r in http.items():
        if "blocked" in r:
            blocked[key] = r["blocked"]
            continue
        sc = r["label"]
        for metric, v in r["startup_ms"].items():
            startup.append({"scenario": sc, "metric": metric, "value_ms": v, "notes": ""})
        for item in r["latency"]:
            f, rep = item["first"], item["repeat"]
            latency.append({"scenario": sc, "kind": "HTTP request", "dataset": item["dataset"], "mode": "first request",
                            "requests": 1, "p50_ms": f.get("p50_ms", ""), "p95_ms": f.get("p95_ms", ""), "min_ms": f.get("min_ms", ""),
                            "max_ms": f.get("max_ms", ""), "errors": f["errors"]})
            latency.append({"scenario": sc, "kind": "HTTP request", "dataset": item["dataset"], "mode": "later requests",
                            "requests": rep["requests"], "p50_ms": rep.get("p50_ms", ""), "p95_ms": rep.get("p95_ms", ""),
                            "min_ms": rep.get("min_ms", ""), "max_ms": rep.get("max_ms", ""), "errors": rep["errors"]})
            if item["result"]:
                a = item["result"]
                results.setdefault(item["dataset"], {})[scen_id(sc)] = {"validRows": a["summary"]["validRows"], "totalSales": a["analytics"]["totalSales"]}
        for c in r["concurrency"]:
            conc.append({"scenario": sc, "dataset": "sales-1k", "concurrency": c["concurrency"], "requests": c["requests"],
                         "throughput_rps": c["throughput_rps"], "p50_ms": c.get("p50_ms", ""), "p95_ms": c.get("p95_ms", ""),
                         "errors": c["errors"], "statuses": json.dumps(c["statuses"])})
        for m in r["memory"]:
            memory.append({"scenario": sc, "process": m["process"], "state": m["state"], "rss_mb": m["rss_mb"], "peak_wset_mb": m["peak_wset_mb"]})

    blocked.update(load("blocked") or {})
    write_csv("startup.csv", ["scenario", "metric", "value_ms", "notes"], startup)
    write_csv("latency.csv", ["scenario", "kind", "dataset", "mode", "requests", "p50_ms", "p95_ms", "min_ms", "max_ms", "errors"], latency)
    write_csv("memory.csv", ["scenario", "process", "state", "rss_mb", "peak_wset_mb"], memory)
    write_csv("concurrency.csv", ["scenario", "dataset", "concurrency", "requests", "throughput_rps", "p50_ms", "p95_ms", "errors", "statuses"], conc)
    write_csv("compatibility.csv", ["library", "version", "runtime", "platform", "install", "import", "operation", "result", "error"], compat)

    equivalence = {ds: {"values": v, "all_equal": len({json.dumps(x, sort_keys=True) for x in v.values()}) == 1} for ds, v in results.items()}
    (RESULTS / "summary.json").write_text(json.dumps({
        "equivalence_of_results": equivalence, "blocked": blocked,
        "comparison_rules": ["Compare C with D on HTTP latency; A and B are in-process calls and are NOT comparable to HTTP latency",
                             "RSS is the Windows working set; C sums two processes", "Single run per scenario on one machine"],
        "files": ["environment.json", "startup.csv", "latency.csv", "memory.csv", "concurrency.csv", "compatibility.csv"],
    }, indent=2), encoding="utf-8")
    print("finalized; blocked:", blocked or "none")


if __name__ == "__main__":
    cmd = sys.argv[1]
    {"env": cmd_env, "scripts": cmd_scripts, "compat": cmd_compat, "finalize": cmd_finalize,
     "http": lambda: cmd_http(sys.argv[2] if len(sys.argv) > 2 else "CD")}[cmd]()
