"""Scenario C (Python side): FastAPI service that runs the SAME pandas rules as DataBridge.

It imports csv_analyzer from the DataBridge solution, so the algorithm is not duplicated.
Run: .venv\Scripts\python -m uvicorn main:app --host 127.0.0.1 --port 8101
"""
import sys
from pathlib import Path

SOLUTION_PY = Path(__file__).resolve().parents[2] / "04-databridge-api" / "solution" / "src" / "main" / "resources" / "python"
sys.path.insert(0, str(SOLUTION_PY))

from fastapi import FastAPI, HTTPException, Request  # noqa: E402

import csv_analyzer  # noqa: E402
import csv_processor  # noqa: E402

app = FastAPI(title="bench-fastapi")


@app.get("/health")
def health():
    return {"status": "UP"}


@app.post("/analyses")
async def analyses(request: Request):
    text = (await request.body()).decode("utf-8")
    try:
        return csv_analyzer.analyze(text)
    except csv_processor.InvalidCsvError as e:
        raise HTTPException(status_code=400, detail=str(e))
