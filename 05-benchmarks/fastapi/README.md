# Scenario C (Python side) – FastAPI + pandas

`main.py` exposes `POST /analyses` (raw CSV body) and `GET /health`, and calls the same
`csv_analyzer` as DataBridge (imported from the solution, not copied).

```powershell
python -m venv .venv
.\.venv\Scripts\python -m pip install -r requirements.txt
.\.venv\Scripts\python -m uvicorn main:app --host 127.0.0.1 --port 8101
```
