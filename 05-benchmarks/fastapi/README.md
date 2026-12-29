# C: FastAPI con pandas

[Volver a Mediciones](../README.md)

Expone `POST /analyses` y `GET /health`. Usa el mismo `csv_analyzer` que DataBridge, sin copiarlo.

```powershell
python -m venv .venv
.\.venv\Scripts\python -m pip install -r requirements.txt
.\.venv\Scripts\python -m uvicorn main:app --host 127.0.0.1 --port 8101
```
