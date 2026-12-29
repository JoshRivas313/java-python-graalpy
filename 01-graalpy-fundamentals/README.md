# 1. Fundamentos

[Volver al README](../README.md)

Seis scripts de Python, sin Java. Sirven para ver que el mismo código funciona en Python normal y en GraalPy.

| Script | Qué muestra |
|---|---|
| `01_hello.py` | El primer programa |
| `02_runtime.py` | Qué Python está corriendo: `cpython` o `graalpy` |
| `03_sales.py` | Calcular ventas |
| `04_pandas_dataframe.py` | Una tabla con pandas |
| `05_csv_processing.py` | Leer y limpiar un CSV |
| `06_warmup.py` | Cómo cambia el tiempo al repetir |

## Con Python normal

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1        # Linux y macOS: source .venv/bin/activate
python -m pip install -r requirements.txt
python 01_hello.py
python 06_warmup.py 10
```

## Con GraalPy

Descárgalo de [sus versiones oficiales](https://github.com/oracle/graalpython/releases) y crea el entorno con `graalpy -m venv .venv`. Antes de instalar pandas, define:

```bash
export PIP_EXTRA_INDEX_URL=https://www.graalvm.org/python/wheels/
```
