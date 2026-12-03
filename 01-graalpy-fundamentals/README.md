# 01 – GraalPy fundamentals

Plain Python scripts, to run with CPython and (when installed) GraalPy. No Java here.

## Run with CPython (isolated venv)

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python 01_hello.py
python 02_runtime.py
python 03_sales.py
python 04_pandas_dataframe.py
python 05_csv_processing.py
python 06_warmup.py 10
```

Linux/macOS: `source .venv/bin/activate`.

## Run with GraalPy

Install a GraalPy launcher from <https://github.com/oracle/graalpython/releases> (not installed by this repo), then:

```bash
graalpy --version
graalpy -c "print(10 + 20)"
graalpy 01_hello.py
graalpy -m venv .venv
python -m pip install -r requirements.txt   # inside the activated venv
python -m pip list
python -m pip show pandas
python -m pip freeze
```

pandas for GraalPy 25.3 comes from the GraalPy wheel index; set
`PIP_EXTRA_INDEX_URL=https://www.graalvm.org/python/wheels/` before installing.
Pandas/NumPy support in GraalPy is experimental.

`02_runtime.py` prints `graalpy` or `cpython` as `sys.implementation.name`.
