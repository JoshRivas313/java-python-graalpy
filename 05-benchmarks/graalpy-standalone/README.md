# Scenario B – GraalPy Standalone + pandas

Official native standalone for Windows x64 (not installed by the repo; it is downloaded into `dist/`, git-ignored):

```powershell
$base = "https://github.com/oracle/graalpython/releases/download/graal-25.3.4"
New-Item -ItemType Directory dist | Out-Null; cd dist
curl.exe -L -o graalpy.zip "$base/graalpy3.13-25.3.4.1-windows-amd64.zip"
curl.exe -L -o graalpy.zip.sha256 "$base/graalpy3.13-25.3.4.1-windows-amd64.zip.sha256"   # compare with: Get-FileHash graalpy.zip
Expand-Archive graalpy.zip home; cd ..
$gp = (Get-ChildItem dist\home\*\bin\graalpy.exe).FullName
& $gp -m ensurepip
$env:PIP_EXTRA_INDEX_URL = "https://www.graalvm.org/python/wheels/"
& $gp -m pip install --target site-packages -r requirements.txt
$env:PYTHONPATH = "$PWD\site-packages"; & $gp -c "import pandas; print(pandas.__version__)"
```

Observed here: `graalpy -m venv` creates a launcher that cannot find `jvm.dll` (it needs the standalone layout),
so packages are installed with `pip --target` and used through `PYTHONPATH`. `psutil` has no GraalPy wheel and
fails to build, so memory is measured from outside (see `scripts/orchestrate.py`).
