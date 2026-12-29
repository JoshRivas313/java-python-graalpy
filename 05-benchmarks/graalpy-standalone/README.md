# B: GraalPy sin Java

[Volver a Mediciones](../README.md)

Descarga GraalPy para Windows en `dist/`, que Git ignora:

```powershell
$base = "https://github.com/oracle/graalpython/releases/download/graal-25.3.4"
New-Item -ItemType Directory dist | Out-Null; cd dist
curl.exe -L -o graalpy.zip "$base/graalpy3.13-25.3.4.1-windows-amd64.zip"
curl.exe -L -o graalpy.zip.sha256 "$base/graalpy3.13-25.3.4.1-windows-amd64.zip.sha256"   # compáralo con: Get-FileHash graalpy.zip
Expand-Archive graalpy.zip home; cd ..
$gp = (Get-ChildItem dist\home\*\bin\graalpy.exe).FullName
& $gp -m ensurepip
$env:PIP_EXTRA_INDEX_URL = "https://www.graalvm.org/python/wheels/"
& $gp -m pip install --target site-packages -r requirements.txt
$env:PYTHONPATH = "$PWD\site-packages"; & $gp -c "import pandas; print(pandas.__version__)"
```

Los paquetes van en `site-packages` porque en esta prueba `graalpy -m venv` creó un entorno que no encontraba `jvm.dll`. `psutil` tampoco se pudo instalar en GraalPy, así que la memoria se mide desde fuera.
