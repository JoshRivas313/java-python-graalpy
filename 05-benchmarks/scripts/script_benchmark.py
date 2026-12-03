"""Scenarios A and B: run the DataBridge analysis function directly in a Python interpreter.

Same algorithm for every scenario: it imports csv_analyzer from the DataBridge solution.
Usage: <python> script_benchmark.py <runs> <dataset.csv> [<dataset.csv> ...]
Prints one JSON object per line.
"""
import json
import sys
import time
from pathlib import Path

T0 = time.perf_counter()
SOLUTION_PY = Path(__file__).resolve().parents[2] / "04-databridge-api" / "solution" / "src" / "main" / "resources" / "python"
sys.path.insert(0, str(SOLUTION_PY))

import pandas  # noqa: E402,F401
import csv_analyzer  # noqa: E402

print(json.dumps({"event": "startup", "implementation": sys.implementation.name,
                  "import_pandas_ms": round((time.perf_counter() - T0) * 1000, 1)}), flush=True)

runs = int(sys.argv[1])
for name in sys.argv[2:]:
    text = Path(name).read_text(encoding="utf-8")
    for i in range(runs):
        start = time.perf_counter()
        result = csv_analyzer.analyze(text)
        ms = (time.perf_counter() - start) * 1000
        print(json.dumps({"event": "run", "dataset": Path(name).stem, "run": i + 1, "ms": round(ms, 2),
                          "validRows": result["summary"]["validRows"],
                          "totalSales": result["analytics"]["totalSales"]}), flush=True)
