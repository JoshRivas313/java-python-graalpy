# 05 – Benchmarks

| Scenario | What runs | Measured as |
|---|---|---|
| A | CPython 3.13 + pandas 3.0.3 | in-process function call |
| B | GraalPy Standalone 25.3.4.1 + pandas 3.0.3 | in-process function call |
| C | Spring Boot gateway → HTTP → FastAPI + pandas | HTTP request |
| D | DataBridge solution (Spring Boot + embedded GraalPy) | HTTP request |

All four run `csv_analyzer.analyze` from `04-databridge-api/solution` on the same files from `06-datasets`.
`results/summary.json` checks that all scenarios return equivalent numbers.

**Compare C with D for HTTP latency.** A and B are function calls without HTTP: do not compare them with C or D.

## Reproduce

1. Set up A (`cpython/`), B (`graalpy-standalone/`), C (`fastapi/`, `spring-fastapi/`) following their READMEs.
2. Build the DataBridge jar (`04-databridge-api/solution`, `.\mvnw.cmd -DskipTests package`).
3. From this folder, with the CPython venv:

```powershell
$py = ".\cpython\.venv\Scripts\python"
& $py scripts\orchestrate.py env
& $py scripts\orchestrate.py scripts      # A and B
& $py scripts\orchestrate.py http D
& $py scripts\orchestrate.py http C
& $py scripts\orchestrate.py compat
& $py scripts\orchestrate.py finalize     # writes the CSV/JSON files in results/
```

Raw measurements: `results/raw/`. Close other heavy applications first; each scenario was run once.

## Method and limits

- Memory is the Windows working set (`psutil`); C adds FastAPI and the gateway. Peaks are not comparable between
  in-process runs (A/B) and servers (C/D).
- 10 calls per dataset for A/B; 20 requests for 1k/10k and 3 for 100k at concurrency 1; the concurrency test uses
  40 requests of `sales-1k` with 1, 4 and 8 clients (keep-alive connections).
- Throughput under errors (D at 8 clients returns many 503) counts rejected requests too: read it with the error column.
- **JDK and the optimizing runtime.** The main D/C runs use Oracle JDK 22. D was repeated on Temurin 25.0.5.1 (`BENCH_JAVA`/`BENCH_TAG=jdk25`
  in `orchestrate.py`): it did not get faster. With a stock OpenJDK 25 the official docs list the optimizing runtime for embedded
  GraalPy as *polyglot isolate only*; the plain embedding still uses the interpreter-only fallback (the engine warns about it with
  `-XX:+EnableJVMCI` too). GraalVM CE 25.0.2 was downloaded and tried: its compiler (25.0.2) is rejected by GraalPy 25.3.4.1 ("Version check failed"), and
  forcing it fails with `UnsatisfiedLinkError`, so there is **no** optimized-runtime measurement (see `blocked` in `results/summary.json`).
  **Polyglot isolate** (`python-isolate-windows-amd64-community`, 99 MB, DataBridge built with `-Pisolate` and
  `--databridge.runtime.isolate=true`, run with `BENCH_D_JAR`/`BENCH_D_ARGS`/`BENCH_TAG=isolate`) does work with pandas and compiles
  pure-Python loops (a 6M-iteration loop went from ~11.9 s to a few ms once warm), but DataBridge's pandas workload was *slower*
  in the isolate in our run (see `latency.csv`). We did not investigate why. Oracle GraalVM 25 was not tried.
- No confidence intervals, no repeated sessions: treat differences smaller than about 2x as noise.
