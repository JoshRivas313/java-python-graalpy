# DataBridge API – Starter

About 80% of the application is ready. You complete **5 small TODOs** and run **1 Postman exercise**.
The project compiles from the start; the tests tell you what is still missing.

Same build and run commands as `../solution` (see its README). Build once:

```powershell
.\mvnw.cmd -DskipTests package        # ~6 min the first time (installs pandas for GraalPy into python-env/)
```

Fast loop while exercising (no Maven lifecycle): compile with your IDE, restart the app, call it.

## Exercises

| # | Where | What to do | Proof it works |
|---|---|---|---|
| 1 | `runtime/GraalPyExecutor.java` | Call the Python function (`getMember` + `execute`) and convert the result | `GET /api/v1/runtime` stops failing with 500 |
| 2 | `service/CsvAnalysisService.java` | Read the Python dict with `Value.getHashValue` and build `AnalysisResponse` | `POST /api/v1/csv-analyses` returns the numbers |
| 3 | `validation/CsvFileValidator.java` | Reject binary content (NUL character) | `CsvFileValidatorTest` |
| 4 | `resources/python/csv_processor.py` | Flag duplicate rows with pandas | `sales-dirty.csv` → `duplicateRows: 1` |
| 5 | `service/RuntimeService.java` | `embedded` = Java PID equals Python PID | `embedded: true` in `/runtime` |
| 6 | `../../07-postman` | Import the collection, run **Analyze dirty CSV** | all its tests are green |

After editing a Python file, rebuild (`process-resources`) or copy it into `python-env/src/`.

Expected result for `06-datasets/sales-dirty.csv`: 6 original, 1 duplicate, 2 invalid, 3 valid, total 5325, average 1775, top product Laptop.

Full check: `.\mvnw.cmd test` – all tests green means the starter reached the solution.
