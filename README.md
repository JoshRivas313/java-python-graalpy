# graalpy-workshop

Hands-on workshop: **GraalPy** — run Python (and pandas) inside a Java application.
Common thread: sales CSV processing. Each folder runs on its own (there is no parent POM).

| Folder | What it is | Needs |
|---|---|---|
| `01-graalpy-fundamentals/` | Python scripts: same code on CPython and GraalPy | Python 3.13 (GraalPy launcher optional) |
| `02-java-python-interop/` | Java → Python: Context, Value, bindings, exceptions, PID | JDK 21+ |
| `03-python-java-interop/` | Python → Java with a least-privilege host | JDK 21+ |
| `04-databridge-api/solution/` | Spring Boot + GraalPy + pandas API (instructor version) | JDK 21+, internet on first build |
| `04-databridge-api/starter/` | Same app with 5 TODOs for participants | same |
| `05-benchmarks/` | Four scenarios compared (see its status below) | — |
| `06-datasets/` | Synthetic CSVs, fixed seed (`generate_datasets.py`) | Python |
| `07-postman/` | Collection + environment for DataBridge | Postman or Newman (see its README) |

## Versions checked on this machine (Windows 11 x64)

- GraalPy / Polyglot **25.3.4.1** — pandas 3.0.3 and numpy 2.4.4 wheels for GraalPy exist for 25.3 only
  (GraalPy wheel index). Newer GraalPy releases exist on Maven Central but have no pandas wheel there.
- Spring Boot 3.5.16, springdoc 2.8.17, JDK 21 target (run with Oracle JDK 22), Maven 3.9.11 (wrapper).
- Embedded GraalPy 25.3 runs interpreter-only on Oracle JDK 22 and on Temurin 25 (checked); the optimizing runtime needs
  GraalVM 25 or polyglot isolates per the official docs. GraalVM CE 25.0.2 was tried and is rejected by GraalPy 25.3.4.1
  (version check). A polyglot isolate does run pandas, but was slower in our DataBridge benchmark (see `05-benchmarks`).

## Quick start

```powershell
cd 02-java-python-interop
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=com.workshop.interop.ProcessIdExample"
```

DataBridge: see `04-databridge-api/solution/README.md`.

## Limits worth knowing

- pandas/NumPy under GraalPy are native extensions: experimental, first import is slow, and only **one**
  GraalPy context per JVM can load them (no context pool).
- Educational code: no authentication, local use only.

License: to be decided before publishing.
