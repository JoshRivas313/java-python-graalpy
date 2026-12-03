"""Tiny HTTP load generator (stdlib only) for scenarios C and D.

One keep-alive connection per client thread, multipart body built once.
"""
import http.client
import json
import statistics
import threading
import time
import uuid
from collections import Counter
from pathlib import Path


def build_multipart(path: Path):
    boundary = "----bench" + uuid.uuid4().hex
    head = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{path.name}\"\r\n"
            "Content-Type: text/csv\r\n\r\n").encode()
    body = head + path.read_bytes() + f"\r\n--{boundary}--\r\n".encode()
    return body, f"multipart/form-data; boundary={boundary}"


def percentile(values, q):
    ordered = sorted(values)
    return ordered[min(len(ordered) - 1, int(round(q * (len(ordered) - 1))))]


def one_request(conn, url_path, body, ctype):
    start = time.perf_counter()
    conn.request("POST", url_path, body=body, headers={"Content-Type": ctype, "Accept": "application/json"})
    resp = conn.getresponse()
    data = resp.read()
    return (time.perf_counter() - start) * 1000, resp.status, data


def run(host, port, url_path, dataset: Path, concurrency: int, total: int, timeout=600):
    """Returns stats dict plus the last successful response body (for equivalence checks)."""
    body, ctype = build_multipart(dataset)
    latencies, statuses, bodies = [], Counter(), []
    lock = threading.Lock()
    remaining = [total]

    def worker():
        conn = http.client.HTTPConnection(host, port, timeout=timeout)
        while True:
            with lock:
                if remaining[0] <= 0:
                    break
                remaining[0] -= 1
            try:
                ms, status, data = one_request(conn, url_path, body, ctype)
            except Exception:  # connection problems count as errors
                conn.close()
                conn = http.client.HTTPConnection(host, port, timeout=timeout)
                with lock:
                    statuses["exception"] += 1
                continue
            with lock:
                statuses[str(status)] += 1
                if status == 200:
                    latencies.append(ms)
                    bodies.append(data)
        conn.close()

    start = time.perf_counter()
    threads = [threading.Thread(target=worker) for _ in range(concurrency)]
    [t.start() for t in threads]
    [t.join() for t in threads]
    wall = time.perf_counter() - start
    errors = sum(n for s, n in statuses.items() if s != "200")
    out = {"requests": total, "concurrency": concurrency, "errors": errors,
           "statuses": dict(statuses), "throughput_rps": round(total / wall, 2) if wall else 0.0}
    if latencies:
        out.update(p50_ms=round(statistics.median(latencies), 1), p95_ms=round(percentile(latencies, 0.95), 1),
                   min_ms=round(min(latencies), 1), max_ms=round(max(latencies), 1))
    out["last_body"] = json.loads(bodies[-1]) if bodies else None
    return out
