"""Representative operation per library; prints one JSON line per library.
Run with each interpreter (PYTHONPATH points at the installed packages)."""
import json
import sys
import threading
import traceback
from http.server import BaseHTTPRequestHandler, HTTPServer


def numpy_op():
    import numpy as np
    a = np.arange(1_000_000, dtype="float64")
    return np.__version__, f"sum={a.sum():.0f} mean={a.mean():.1f}"


def pandas_op():
    import pandas as pd
    df = pd.DataFrame({"k": ["a", "b", "a"], "v": [1, 2, 3]})
    return pd.__version__, f"groupby={df.groupby('k')['v'].sum().to_dict()}"


def requests_op():
    import requests

    class H(BaseHTTPRequestHandler):
        def do_GET(self):
            self.send_response(200); self.end_headers(); self.wfile.write(b"pong")
        def log_message(self, *a):
            pass

    server = HTTPServer(("127.0.0.1", 0), H)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    r = requests.get(f"http://127.0.0.1:{server.server_port}/", timeout=10)
    server.shutdown()
    return requests.__version__, f"status={r.status_code} body={r.text}"


def pydantic_op():
    import pydantic
    class Sale(pydantic.BaseModel):
        product: str
        quantity: int
    s = Sale.model_validate({"product": "Mouse", "quantity": "5"})
    return pydantic.VERSION, f"validated={s.model_dump()}"


for name, op in (("numpy", numpy_op), ("pandas", pandas_op), ("requests", requests_op), ("pydantic", pydantic_op)):
    rec = {"library": name, "runtime": sys.implementation.name, "import_ok": False, "operation_ok": False}
    try:
        __import__(name)
        rec["import_ok"] = True
        mod = sys.modules[name]
        rec["version"] = str(getattr(mod, "__version__", getattr(mod, "VERSION", "")))
        rec["version"], rec["result"] = op()
        rec["operation_ok"] = True
    except BaseException as e:  # noqa: BLE001 - we want to record any failure
        rec["error"] = f"{type(e).__name__}: {str(e).strip().splitlines()[0] if str(e).strip() else ''}"[:300]
    print(json.dumps(rec), flush=True)
