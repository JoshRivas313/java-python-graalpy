# DataBridge API – Solution

Spring Boot + GraalPy + pandas in **one process**. No Python service, no `ProcessBuilder`, no HTTP to Python.

```
HTTP client → Controller → Service → GraalPyExecutor → GraalPy Context → Python → pandas
```

Requirements: JDK 21+ (tested with Oracle JDK 22), Maven Wrapper included, internet on the first build.

## Build and run

```powershell
.\mvnw.cmd -DskipTests package      # first build is slow (~6 min): installs pandas for GraalPy into python-env/
java --enable-native-access=ALL-UNNAMED -Dpolyglot.engine.WarnInterpreterOnly=false -jar target\databridge-api-1.0.0.jar
```

- Listens on `http://127.0.0.1:8091` (local only). Port and limits: `src/main/resources/application.yml`.
- The Python environment is the **folder `python-env/`** (created by the build). The jar looks for it in the
  working directory; elsewhere use `--databridge.python-env=C:\path\to\python-env`.
- The Python runtime needs about a minute to start (pandas import). Until then `503 RUNTIME_UNAVAILABLE`
  with `Retry-After`; `/actuator/health` is `DOWN` until ready.
- Why a real folder and not the jar: native extensions (numpy/pandas) did not load from GraalPy's virtual
  file system on Windows in our tests.

Swagger UI: `/swagger-ui.html` · OpenAPI: `/v3/api-docs` (committed copy: `openapi.yaml`).

## Endpoints

```powershell
curl.exe -F "file=@..\..\06-datasets\sales-dirty.csv;type=text/csv" http://127.0.0.1:8091/api/v1/csv-analyses
curl.exe -F "file=@..\..\06-datasets\sales-dirty.csv;type=text/csv" -H "Accept: text/csv" http://127.0.0.1:8091/api/v1/csv-cleanups
curl.exe http://127.0.0.1:8091/api/v1/runtime
```

Errors are `application/problem+json` with a stable `code`
(`EMPTY_FILE`, `MISSING_FILE_PART`, `INVALID_CSV_STRUCTURE`, `FILE_TOO_LARGE`, `UNSUPPORTED_MEDIA_TYPE`,
`NOT_ACCEPTABLE`, `PYTHON_EXECUTION_ERROR`, `INTERNAL_ERROR`, `RUNTIME_UNAVAILABLE`, `RUNTIME_BUSY`).

## Rules (illustrative, not accounting rules)

- Duplicate = same `product, quantity, price` (trimmed) as an earlier row; the first is kept.
- Invalid = empty product, quantity not an integer ≥ 1, price not a finite number ≥ 0 (counted after duplicates).
- Amounts are rounded to 2 decimals. No valid rows → zeros and `topProduct: null`.
- All rules live in `src/main/resources/python/csv_processor.py`.

## Tests

```powershell
.\mvnw.cmd test        # ~3 min: starts the real GraalPy + pandas runtime once
```

38 tests, no mocks for interoperability: validation, HTTP contract, ProblemDetail, limits, OpenAPI,
concurrency and shutdown.

## Optional: polyglot isolate

```powershell
.\mvnw.cmd -Pisolate -DskipTests package          # adds python-isolate (~99 MB)
java ... -jar target\databridge-api-1.0.0.jar --databridge.runtime.isolate=true
```

Runs Python as a native image in an isolate (the optimizing runtime on a stock JDK). All 38 tests pass in this mode, but on our
benchmark it was slower than the default for the pandas workload (`05-benchmarks/results`). Default is `false`.

## Known limits

- One Python context, one worker thread: requests are serialised. A second context in the same JVM cannot load
  native modules (`python.IsolateNativeModules=false`), so there is no context pool.
- Without JDK 25 the GraalPy 25.3 runtime has no optimizing compiler (interpreter only).
- Educational app: no authentication; `/runtime` shows process ids.
